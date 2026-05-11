# 08 — ViewModel

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md) | [06 — Flusso dei Dati](06-data-flow.md) | [09 — Integrazioni Esterne](09-external-integrations.md)

Ci sono sette `AndroidViewModel` (≈ una sottoclasse di ViewModel che riceve l'oggetto `Application` Android come argomento del costruttore, consentendo l'accesso al singleton del database e ad altre risorse a livello di applicazione senza perdere un contesto `Activity`) subclasses. Tutti vengono istanziati una sola volta in `MyVehiclesApp` tramite `viewModel()` e passati verso il basso come parametri.

## Collegamento in `MainActivity`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 64-72
@Composable
fun MyVehiclesApp(
    vehicleViewModel: VehicleViewModel = viewModel(),
    refuelViewModel: VehicleRefuelViewModel = viewModel(),
    serviceTypeViewModel: VehicleServiceTypeViewModel = viewModel(),
    serviceViewModel: VehicleServiceViewModel = viewModel(),
    reminderViewModel: VehicleServiceReminderViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    reportsViewModel: ReportsViewModel = viewModel(),
)
```

La chiamata `viewModel()` predefinita (da `lifecycle-viewmodel-compose`) crea ogni ViewModel una volta per `Activity` e lo mantiene tra le ricomposizioni. Poiché i ViewModel sono costruiti con `Application`, possono accedere a `AppDatabase.getInstance(app)`.

## Riepilogo dei ViewModel

| ViewModel | Stato principale | Eventi |
|-----------|-----------------|--------|
| `VehicleViewModel` | `vehicles: Flow<PagingData<Vehicle>>`, `allVehicles: StateFlow<List<Vehicle>>` | `deleteError: SharedFlow<DeleteVehicleError>` |
| `VehicleRefuelViewModel` | `refuels: Flow<PagingData<VehicleRefuel>>`, `vehicleFilter: StateFlow<String?>` | `addRefuelResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceViewModel` | `services: Flow<PagingData<VehicleService>>`, `vehicleFilter: StateFlow<String?>` | `addServiceResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceTypeViewModel` | `serviceTypes: StateFlow<List<VehicleServiceType>>` | — |
| `VehicleServiceReminderViewModel` | `reminders: Flow<PagingData<VehicleServiceReminder>>`, flow odometro | — |
| `SettingsViewModel` | `settings: StateFlow<AppSettings>`, `pingState`, `backupState`, `restoreState`, `dashboardStatsState` | — |
| `ReportsViewModel` | `state: StateFlow<ReportsUiState>`, `vehicles`, `serviceTypes` | — |

## `VehicleViewModel`

Gestisce la lista dei veicoli e la sicurezza nell'eliminazione. Prima di eliminare un veicolo conta i rifornimenti, i servizi e i promemoria collegati:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 44-51
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> repository.delete(vehicle)
    }
}
```

`DeleteVehicleError` è una `sealed class` (≈ una classe Kotlin le cui sottoclassi sono tutte note al momento della compilazione, rendendo le espressioni `when` esaustive senza ramo `else`) con tre sottotipi: `HasRefuels`, `HasServices`, `HasServiceReminders`.

## `VehicleRefuelViewModel`

Traccia un `_vehicleFilter: MutableStateFlow<String?>` e usa `flatMapLatest` per riavviare la paginazione quando il filtro cambia. Prima di inserire un rifornimento valida che la nuova lettura dell'odometro non sia inferiore al massimo esistente:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 54-65
fun addRefuel(refuel: VehicleRefuel) = viewModelScope.launch {
    val newOdometer = refuel.odometer
    if (newOdometer != null) {
        val max = maxOdometerForVehicle(refuel.vehicleId)
        if (max != null && newOdometer < max) {
            _addRefuelResult.emit(SaveRecordResult.OdometerTooLow(max))
            return@launch
        }
    }
    repository.insert(refuel)
    _addRefuelResult.emit(SaveRecordResult.Success)
}
```

`maxOdometerForVehicle` restituisce il massimo tra `purchaseOdometer`, il massimo odometro dei rifornimenti e il massimo odometro dei servizi. `SaveRecordResult` è una sealed class con `Success` e `OdometerTooLow(maxOdometer: Long)`.

## `VehicleServiceViewModel`

Rispecchia `VehicleRefuelViewModel`: stesso pattern di filtro con `flatMapLatest` e stessa logica di validazione dell'odometro, applicati ai servizi.

## `VehicleServiceTypeViewModel`

Il ViewModel più semplice. Espone `serviceTypes: StateFlow<List<VehicleServiceType>>` e tre funzioni di scrittura (`add`, `edit`, `delete`). I tipi di servizio vengono caricati per intero perché il loro numero è ridotto.

## `VehicleServiceReminderViewModel`

Oltre al filtro con `flatMapLatest`, questo ViewModel espone tre aggregati live necessari per il calcolo del progresso dei promemoria:

| Flow | Sorgente | Usato per |
|------|--------|-----------|
| `maxRefuelOdometerByVehicle` | `VehicleRefuelDao.getMaxOdometerByVehicle()` | Odometro massimo corrente dai rifornimenti |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()` | Odometro massimo corrente dai servizi |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | Data e odometro dell'ultimo servizio per tipo |

L'interfaccia combina questi tre flow per calcolare i "km rimanenti" per ogni promemoria.

## `SettingsViewModel`

Il ViewModel più complesso. Coordina quattro valori `StateFlow` che rappresentano lo stato di operazioni asincrone multi-step:

| StateFlow | Tipo | Stati |
|-----------|------|-------|
| `pingState` | `PingState` | `Idle`, `Loading`, `Success(timestamp)`, `Error(message)` |
| `backupState` | `BackupState` | `Idle`, `Progress(steps, isFinished)` |
| `restoreState` | `RestoreState` | `Idle`, `Progress(steps, isFinished)` |
| `dashboardStatsState` | `DashboardStatsState` | `Idle`, `Loading`, `Success(data)`, `Error(message)` |

Backup e ripristino passano entrambi per due fasi (PING poi UPLOAD/IMPORT). Ogni fase è una data class `BackupStep` / `RestoreStep` con un `BackupStepStatus` (`Running`, `Success`, `Error`). Il `StepProgressDialog` nell'interfaccia renderizza la lista `steps` corrente. Vedi [09 — Integrazioni Esterne](09-external-integrations.md) per la sequenza completa.

## `ReportsViewModel`

Gestisce un unico `ReportsUiState` che aggrega tutte le sezioni di rapporto. I rapporti vengono caricati in due cluster nominati: `REFUELS` e `SERVICES`. Un cluster viene caricato (o ricaricato) quando:

- L'utente lo espande (`toggleCluster`), oppure
- Cambia un filtro mentre il cluster è già espanso (`reloadExpandedClusters`).

Ogni sezione all'interno dello stato usa `ReportSection<T>`, una sealed interface con gli stati `Idle`, `Loading`, `Ready(value)`, `Empty` e `Error(messageRes)` — questo permette all'interfaccia di mostrare un indicatore di caricamento per sezione in modo indipendente.

I caricamenti concorrenti per un cluster sono gestiti con una mappa `Job`: caricare un cluster cancella qualsiasi `Job` precedente per quel cluster prima di avviare una nuova coroutine.
