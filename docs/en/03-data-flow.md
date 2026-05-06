# 03 — Data Flow

> See also: [05 — ViewModel](05-viewmodels.md), [06 — Repository](06-repository-datasource.md), [07 — Models](07-domain-models.md).

This chapter describes **how data travels through the layers**, from the persistent source all the
way to Compose rendering, and in the reverse direction for writes.

## General Diagram

```mermaid
flowchart LR
    subgraph "Persistence"
        DB[(SQLite\nmyvehicles.db)]
        DS[(DataStore\napp_settings)]
        HTTP[(Backup HTTP\nRetrofit)]
    end

    DB --> DAO
    DAO --> Repo[Domain Repository]
    DS --> SettingsDS[AppSettingsDataStore]
    HTTP --> BackupRepo[BackupRepository]

    Repo -->|Flow / PagingData / suspend| VM[ViewModel]
    SettingsDS --> SettingsVM[SettingsViewModel]
    BackupRepo --> SettingsVM

    VM -->|StateFlow / SharedFlow / Flow<PagingData>| Screen[Composable Screen]
    SettingsVM --> SettingsScreen
    Screen -->|callback onAdd/onEdit/onDelete| VM
```

## Reads: from DB to UI

### 1. Paginated lists (refuels, services, reminders, vehicles)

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

Key point: `VehicleRefuelViewModel` (file
`app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt`, lines 45-47)
uses `flatMapLatest` on `_vehicleFilter: MutableStateFlow<String?>` to **re-execute the query**
when the vehicle filter changes, keeping `cachedIn(viewModelScope)` to survive recompositions.

```kotlin
val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

The same pattern is used in `VehicleServiceViewModel` and `VehicleServiceReminderViewModel`.

### 2. Non-paginated lists (all vehicles, service types)

The full vehicle list serves as a source for dropdowns in refuel and service dialogs.
It is exposed as `StateFlow<List<Vehicle>>`:

```kotlin
// VehicleViewModel.kt
val allVehicles: StateFlow<List<Vehicle>> = repository.getAll()
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
```

`SharingStarted.WhileSubscribed(5000)` keeps the subscription alive for 5 seconds after the last
subscriber, avoiding re-fetches on quick rotations.

### 3. Reactive aggregations for reminders

`VehicleServiceReminderViewModel` exposes three aggregated streams that feed the reminder screen:

| Stream                        | Underlying DAO                                       | Type                                      |
|-------------------------------|------------------------------------------------------|-------------------------------------------|
| `maxRefuelOdometerByVehicle`  | `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `StateFlow<List<VehicleMaxOdometer>>`     |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()`        | `StateFlow<List<VehicleMaxOdometer>>`     |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | `StateFlow<List<ServiceTypeLastService>>` |

`VehicleServiceReminderListScreen.kt` calculates on the UI side the consumption percentage of a
reminder's interval by intersecting the vehicle's max odometer with `every` and the last service.

### 4. User settings (DataStore)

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
                Pass-through to Screens → formatDate(), currencySymbol()
```

Language change: `SettingsViewModel.setLocale("it" | "en")` → DataStore → `MainActivity` launches a
`LaunchedEffect(settings.locale)` that calls
`LocaleManager.applicationLocales = LocaleList.forLanguageTags(...)` (API ≥ 34).

## Writes: from UI to DB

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
    alt Odometer < historical max
        VM-->>UI: SharedFlow.emit(SaveRecordResult.OdometerTooLow(max))
    else OK
        VM->>Repo: repository.insert(refuel)
        Repo->>Dao: dao.insert(refuel)
        Dao->>Room: INSERT
        VM-->>UI: SharedFlow.emit(SaveRecordResult.Success)
    end
```

### Odometer Validation

In `VehicleRefuelViewModel.addRefuel(...)` (lines 54-65) and in
`VehicleServiceViewModel.addService(...)`:

1. If the record has a non-`null` `odometer` …
2. … the **historical maximum** of the vehicle is calculated as
   `max(purchaseOdometer, MAX(refuel.odometer), MAX(service.odometer))`.
3. If the new `odometer < max`, `SaveRecordResult.OdometerTooLow(max)` is emitted on `SharedFlow`
   and the insert is aborted.
4. Otherwise the insert proceeds and `SaveRecordResult.Success` is emitted.

The calculation is in `maxOdometerForVehicle(vehicleId)`:

```kotlin
private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
    val vehicle = vehicleRepository.getById(vehicleId)
    val maxRefuel = repository.getMaxOdometerForVehicle(vehicleId)
    val maxService = serviceRepository.getMaxOdometerForVehicle(vehicleId)
    return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
}
```

### Vehicle Deletion (Integrity Rule)

`VehicleViewModel.deleteVehicle` (lines 44-51) emits on `SharedFlow<DeleteVehicleError>` if
dependent data exists:

```kotlin
when {
    refuelRepository.countByVehicleId(...) > 0 -> emit(HasRefuels)
    serviceRepository.countByVehicleId(...) > 0 -> emit(HasServices)
    serviceReminderRepo.countByVehicleId(...) > 0 -> emit(HasServiceReminders)
    else -> repository.delete(vehicle)
}
```

The Screen reacts by showing a snackbar (`VehiclesScreen.kt`).

## Backup and Restore (multi-step flow)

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
    Backup-->>VM: BackupResponse(total)
    VM->>VM: _backupState = Progress(…, isFinished=true)
    VM-->>UI: collectAsState ⇒ progress dialog
```

The restore is symmetric but **first** performs a GET for each table, then a single
`db.withTransaction { … }` in the following order:
`deleteAll(reminders → services → refuels → vehicles → types) → insertAll(types → vehicles → refuels → services → reminders)`.
The order is required to respect logical references between entities
(see [06 — Repository](06-repository-datasource.md)).

The payload includes `BuildConfig.VERSION_NAME`; in case of HTTP 409 (incompatible version),
`BackupRepository` raises an exception that becomes `BackupStepStatus.Error(...)`.

> Note: error messages in `BackupRepository` and `SettingsViewModel` are in Italian:
> `"Versione payload non compatibile con il server"` ("Payload version incompatible with server"),
> `"Errore server: <code>"` ("Server error"), `"Server non raggiungibile"` ("Server unreachable"),
> `"Errore sconosciuto"` ("Unknown error").

## Type Conversions

Along the DB ↔ Kotlin ↔ JSON path, three conversion points are involved:

| Step                              | Converter                                                 | File                                  |
|-----------------------------------|-----------------------------------------------------------|---------------------------------------|
| `LocalDate` ↔ `Long` (epoch day)  | `VehicleTypeConverters.localDateToLong / longToLocalDate` | `data/local/VehicleTypeConverters.kt` |
| `FuelType`, `FuelUnit` ↔ `String` | `VehicleTypeConverters.*ToString / stringTo*`             | same                                  |
| `LocalDate` ↔ JSON ISO            | `GsonBuilder.registerTypeAdapter(LocalDate, …)`           | `data/repository/BackupRepository.kt` |

## Summary Table: Who Consumes What

| Source                                               | Consumer                                                                    | Exposed form                               |
|------------------------------------------------------|-----------------------------------------------------------------------------|--------------------------------------------|
| `VehicleDao.getAllPaged`                             | `VehicleRepository` → `VehicleViewModel.vehicles`                           | `Flow<PagingData<Vehicle>>`                |
| `VehicleDao.getAll`                                  | same → `VehicleViewModel.allVehicles`                                       | `StateFlow<List<Vehicle>>`                 |
| `VehicleRefuelDao.getAllPaged(vid)`                  | `VehicleRefuelRepository` → `VehicleRefuelViewModel.refuels`                | `Flow<PagingData<VehicleRefuel>>`          |
| `VehicleServiceDao.getAllPaged(vid)`                 | `VehicleServiceRepository` → `VehicleServiceViewModel.services`             | `Flow<PagingData<VehicleService>>`         |
| `VehicleServiceTypeDao.getAll`                       | `VehicleServiceTypeRepository` → `VehicleServiceTypeViewModel.serviceTypes` | `StateFlow<List<VehicleServiceType>>`      |
| `VehicleServiceReminderDao.getAllPaged(vid)`         | `…ReminderRepository` → `…ReminderViewModel.reminders`                      | `Flow<PagingData<VehicleServiceReminder>>` |
| `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `VehicleServiceReminderViewModel`                                           | `StateFlow<List<VehicleMaxOdometer>>`      |
| `VehicleServiceDao.getLastServiceByVehicleAndType()` | same                                                                        | `StateFlow<List<ServiceTypeLastService>>`  |
| `AppSettingsDataStore.settings`                      | `SettingsViewModel.settings`                                                | `StateFlow<AppSettings>`                   |
| `BackupApiService`                                   | `BackupRepository` → `SettingsViewModel.{ping,backup,restore}State`         | `StateFlow<…>` multi-step state            |
