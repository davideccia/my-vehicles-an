# 03 — Flusso dei dati

> Vedi
>
anche: [05 — ViewModel](05-viewmodels.md), [06 — Repository](06-repository-datasource.md), [07 — Modelli](07-modelli-dominio.md).

Questo capitolo descrive **come i dati attraversano i layer**, dalla sorgente persistente fino al
rendering Compose, e in senso inverso per le scritture.

## Diagramma generale

```mermaid
flowchart LR
    subgraph "Persistenza"
        DB[(SQLite\nmyvehicles.db)]
        DS[(DataStore\napp_settings)]
        HTTP[(Backup HTTP\nRetrofit)]
    end

    DB --> DAO
    DAO --> Repo[Repository di dominio]
    DS --> SettingsDS[AppSettingsDataStore]
    HTTP --> BackupRepo[BackupRepository]

    Repo -->|Flow / PagingData / suspend| VM[ViewModel]
    SettingsDS --> SettingsVM[SettingsViewModel]
    BackupRepo --> SettingsVM

    VM -->|StateFlow / SharedFlow / Flow<PagingData>| Screen[Composable Screen]
    SettingsVM --> SettingsScreen
    Screen -->|callback onAdd/onEdit/onDelete| VM
```

## Letture: dal DB all'UI

### 1. Liste paginate (rifornimenti, servizi, promemoria, veicoli)

```mermaid
sequenceDiagram
    participant UI as Screen Composable
    participant VM as VehicleRefuelViewModel
    participant Repo as VehicleRefuelRepository
    participant Dao as VehicleRefuelDao
    participant Room as Room/SQLite

    UI->>VM: refuelViewModel.refuels<br/>(Flow<PagingData>)
    Note over VM: collectAsLazyPagingItems()
    VM->>Repo: Pager(PagingConfig(20))<br/>{ dao.getAllPaged(filter) }
    Repo->>Dao: PagingSource<Int, VehicleRefuel>
    Dao->>Room: SELECT * FROM vehicle_refuels<br/>WHERE :vid IS NULL OR vehicle_id = :vid<br/>ORDER BY date DESC
    Room-->>Dao: rows
    Dao-->>Repo: PagingSource page
    Repo-->>VM: PagingData
    VM-->>UI: LazyPagingItems
```

Punto chiave: il `VehicleRefuelViewModel` (file
`app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt`, righe 45-47)
usa `flatMapLatest` su `_vehicleFilter: MutableStateFlow<String?>` per **rilanciare la query**
quando cambia il filtro per veicolo, mantenendo `cachedIn(viewModelScope)` per sopravvivere alle
ricomposizioni.

```kotlin
val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

Lo stesso schema è usato in `VehicleServiceViewModel` e `VehicleServiceReminderViewModel`.

### 2. Liste non paginate (veicoli "all", tipi di servizio)

I veicoli completi servono come sorgente per i dropdown nei dialog di rifornimento e servizio.
Vengono esposti come `StateFlow<List<Vehicle>>`:

```kotlin
// VehicleViewModel.kt
val allVehicles: StateFlow<List<Vehicle>> = repository.getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
```

`SharingStarted.WhileSubscribed(5000)` mantiene viva la sottoscrizione per 5 secondi dopo l'ultimo
subscriber, evitando re-fetch su rotazioni rapide.

### 3. Aggregazioni reattive per i promemoria

`VehicleServiceReminderViewModel` espone tre stream aggregati che alimentano la schermata dei
promemoria:

| Stream                        | DAO sottostante                                      | Tipo                                      |
|-------------------------------|------------------------------------------------------|-------------------------------------------|
| `maxRefuelOdometerByVehicle`  | `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `StateFlow<List<VehicleMaxOdometer>>`     |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()`        | `StateFlow<List<VehicleMaxOdometer>>`     |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | `StateFlow<List<ServiceTypeLastService>>` |

Lo Screen `VehicleServiceReminderListScreen.kt` calcola lato UI la percentuale di consumo del
periodo di un promemoria intersecando i km massimi del veicolo con `every` e l'ultimo intervento.

### 4. Settings utente (DataStore)

```text
DataStore<Preferences>
        │  Flow<Preferences>
        ▼
AppSettingsDataStore.settings: Flow<AppSettings>
        │  stateIn (Eagerly)
        ▼
SettingsViewModel.settings: StateFlow<AppSettings>
        │  collectAsState
        ▼
MainActivity → MyVehiclesTheme(colorSeed)
                LaunchedEffect → LocaleManager.applicationLocales
                Pass-through agli Screen → formatDate(), currencySymbol()
```

Cambio di lingua: `SettingsViewModel.setLocale("it" | "en")` → DataStore → `MainActivity` lancia un
`LaunchedEffect(settings.locale)` che invoca
`LocaleManager.applicationLocales = LocaleList.forLanguageTags(...)` (API ≥ 34).

## Scritture: dall'UI al DB

```mermaid
sequenceDiagram
    participant UI as Screen / Dialog
    participant Act as MainActivity
    participant VM as ViewModel
    participant Repo as Repository
    participant Dao as DAO

    UI->>Act: callback (onAddRefuel, onEditService, …)
    Act->>VM: vm::addRefuel(refuel)
    VM->>VM: viewModelScope.launch {<br/> validate odometer }
    alt Odometro < max storico
        VM-->>UI: SharedFlow.emit(SaveRecordResult.OdometerTooLow(max))
    else OK
        VM->>Repo: repository.insert(refuel)
        Repo->>Dao: dao.insert(refuel)
        Dao->>Room: INSERT
        VM-->>UI: SharedFlow.emit(SaveRecordResult.Success)
    end
```

### Validazione contachilometri

In `VehicleRefuelViewModel.addRefuel(...)` (righe 54-65) e in
`VehicleServiceViewModel.addService(...)`:

1. Se il record ha un `odometer` non `null` …
2. … si calcola il **massimo storico** del veicolo come
   `max(purchaseOdometer, MAX(refuel.odometer), MAX(service.odometer))`.
3. Se il nuovo `odometer < max`, viene emesso `SaveRecordResult.OdometerTooLow(max)` su `SharedFlow`
   e l'inserimento è abortito.
4. Altrimenti l'inserimento procede e viene emesso `SaveRecordResult.Success`.

Il calcolo è in `maxOdometerForVehicle(vehicleId)`:

```kotlin
private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
    val vehicle = vehicleRepository.getById(vehicleId)
    val maxRefuel = repository.getMaxOdometerForVehicle(vehicleId)
    val maxService = serviceRepository.getMaxOdometerForVehicle(vehicleId)
    return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
}
```

### Cancellazione di un veicolo (regola di integrità)

`VehicleViewModel.deleteVehicle` (righe 44-51) emette su `SharedFlow<DeleteVehicleError>` se
esistono dati dipendenti:

```kotlin
when {
    refuelRepository.countByVehicleId(...)> 0-> emit(HasRefuels)
    serviceRepository.countByVehicleId(...)> 0-> emit(HasServices)
    serviceReminderRepo.countByVehicleId(...)> 0-> emit(HasServiceReminders)
    else -> repository.delete(vehicle)
}
```

Lo Screen reagisce mostrando uno snackbar (`VehiclesScreen.kt`).

## Backup e restore (flusso multi-step)

```mermaid
sequenceDiagram
    participant UI as SettingsScreen
    participant VM as SettingsViewModel
    participant Backup as BackupRepository
    participant API as BackupApiService (Retrofit)

    UI->>VM: performBackup()
    VM->>VM: _backupState = Progress(PING/Running)
    VM->>Backup: ping(url)
    Backup->>API: GET /ping
    API-->>Backup: PingResponse
    VM->>VM: _backupState = Progress(PING/Success, UPLOAD/Running)
    VM->>Backup: backup(url)
    Backup->>API: POST /backup/vehicles<br/>POST /backup/vehicle_refuels<br/>POST /backup/vehicle_services<br/>POST /backup/vehicle_service_types<br/>POST /backup/vehicle_service_reminders
    API-->>Backup: BackupResponse{upsertedCount}×N
    Backup-->>VM: BackupResponse(totale)
    VM->>VM: _backupState = Progress(…, isFinished=true)
    VM-->>UI: collectAsState ⇒ dialog di progresso
```

Il restore è simmetrico ma esegue **prima** il GET di ogni tabella, poi un'unica
`db.withTransaction { … }` con l'ordine:
`deleteAll(reminders → services → refuels → vehicles → types) → insertAll(types → vehicles → refuels → services → reminders)`.
L'ordine è obbligato per rispettare i riferimenti logici tra entity (
vedi [06 — Repository](06-repository-datasource.md)).

Il payload include `BuildConfig.VERSION_NAME`; in caso di HTTP 409 (versione incompatibile) il
`BackupRepository` solleva eccezione che diventa `BackupStepStatus.Error(...)`.

> I messaggi di errore in `BackupRepository` e `SettingsViewModel` sono in italiano:
> `"Versione payload non compatibile con il server"`, `"Errore server: <code>"`,
> `"Server non raggiungibile"`, `"Errore sconosciuto"`.

## Conversioni di tipo

Lungo il percorso DB ↔ Kotlin ↔ JSON intervengono tre punti di conversione:

| Passaggio                         | Convertitore                                              | File                                  |
|-----------------------------------|-----------------------------------------------------------|---------------------------------------|
| `LocalDate` ↔ `Long` (epoch day)  | `VehicleTypeConverters.localDateToLong / longToLocalDate` | `data/local/VehicleTypeConverters.kt` |
| `FuelType`, `FuelUnit` ↔ `String` | `VehicleTypeConverters.*ToString / stringTo*`             | idem                                  |
| `LocalDate` ↔ JSON ISO            | `GsonBuilder.registerTypeAdapter(LocalDate, …)`           | `data/repository/BackupRepository.kt` |

## Tabella riassuntiva: chi consuma cosa

| Sorgente                                             | Chi la legge                                                                | Forma esposta                              |
|------------------------------------------------------|-----------------------------------------------------------------------------|--------------------------------------------|
| `VehicleDao.getAllPaged`                             | `VehicleRepository` → `VehicleViewModel.vehicles`                           | `Flow<PagingData<Vehicle>>`                |
| `VehicleDao.getAll`                                  | idem → `VehicleViewModel.allVehicles`                                       | `StateFlow<List<Vehicle>>`                 |
| `VehicleRefuelDao.getAllPaged(vid)`                  | `VehicleRefuelRepository` → `VehicleRefuelViewModel.refuels`                | `Flow<PagingData<VehicleRefuel>>`          |
| `VehicleServiceDao.getAllPaged(vid)`                 | `VehicleServiceRepository` → `VehicleServiceViewModel.services`             | `Flow<PagingData<VehicleService>>`         |
| `VehicleServiceTypeDao.getAll`                       | `VehicleServiceTypeRepository` → `VehicleServiceTypeViewModel.serviceTypes` | `StateFlow<List<VehicleServiceType>>`      |
| `VehicleServiceReminderDao.getAllPaged(vid)`         | `…ReminderRepository` → `…ReminderViewModel.reminders`                      | `Flow<PagingData<VehicleServiceReminder>>` |
| `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `VehicleServiceReminderViewModel`                                           | `StateFlow<List<VehicleMaxOdometer>>`      |
| `VehicleServiceDao.getLastServiceByVehicleAndType()` | idem                                                                        | `StateFlow<List<ServiceTypeLastService>>`  |
| `AppSettingsDataStore.settings`                      | `SettingsViewModel.settings`                                                | `StateFlow<AppSettings>`                   |
| `BackupApiService`                                   | `BackupRepository` → `SettingsViewModel.{ping,backup,restore}State`         | `StateFlow<…>` di stato multi-step         |
