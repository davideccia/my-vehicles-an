# 08 — ViewModel

> Vedi anche: [05 — Persistenza & Repository](05-persistence-repository.md), [06 — Flusso dei dati](06-data-flow.md), [09 — Integrazioni esterne](09-external-integrations.md).

Ci sono **sette** sottoclassi di `AndroidViewModel`, ciascuna proprietaria dello stato di una
schermata. Condividono un piccolo set di convenzioni:

- Costruite via `viewModel()` a livello Activity (vedi [07 — UI & Navigazione](07-ui-navigation.md)).
- Ricevono `Application` nel costruttore → usano `AppDatabase.getInstance(app)` per i DAO.
- Espongono lo stato come `StateFlow<T>` e gli eventi una tantum come `SharedFlow<T>`.
- Mutano lo stato dentro `viewModelScope.launch { … }`; le coroutine lanciate lì sono cancellate
  automaticamente quando il ViewModel viene distrutto.

## Inventario

| ViewModel | Possiede | Stato notevole |
|-----------|----------|----------------|
| `VehicleViewModel` | Schermata Veicoli | `vehicles: Flow<PagingData<Vehicle>>`, `allVehicles: StateFlow<List<Vehicle>>`, `deleteError: SharedFlow<DeleteVehicleError>` |
| `VehicleRefuelViewModel` | Schermata Rifornimenti | `refuels: Flow<PagingData<VehicleRefuel>>` (filtrato), `vehicleFilter: StateFlow<String?>`, `addRefuelResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceViewModel` | Lista manutenzioni | analoga a quella rifornimenti |
| `VehicleServiceTypeViewModel` | Catalogo tipi intervento | `serviceTypes: StateFlow<List<VehicleServiceType>>`, CRUD |
| `VehicleServiceReminderViewModel` | Sotto-schermata promemoria | promemoria + `StateFlow` di proiezioni cross-tabella per i calcoli "manca tot" |
| `ReportsViewModel` | Schermata Report | `StateFlow` di filtri + `state: StateFlow<ReportsState>` aggregato |
| `SettingsViewModel` | Schermata Impostazioni | `settings`, `pingState`, `backupState`, `restoreState`, `dashboardStatsState` |

## Scheletro comune

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, righe 22-52
sealed class DeleteVehicleError {
    object HasRefuels : DeleteVehicleError()
    object HasServices : DeleteVehicleError()
    object HasServiceReminders : DeleteVehicleError()
}

class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val refuelRepository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private val serviceRepository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
    private val serviceReminderRepository = VehicleServiceReminderRepository(AppDatabase.getInstance(app).vehicleServiceReminderDao())

    val vehicles: Flow<PagingData<Vehicle>> = repository.getAllPaged().cachedIn(viewModelScope)

    val allVehicles: StateFlow<List<Vehicle>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deleteError = MutableSharedFlow<DeleteVehicleError>()
    val deleteError: SharedFlow<DeleteVehicleError> = _deleteError

    fun addVehicle(vehicle: Vehicle) = viewModelScope.launch { repository.insert(vehicle) }
    fun editVehicle(vehicle: Vehicle) = viewModelScope.launch { repository.update(vehicle) }
    fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch { … }
}
```

Pattern da notare:

- **`.cachedIn(viewModelScope)`** — mantiene vivi i dati paginati attraverso le ri-collezioni (es.
  ricreazione dell'Activity). Senza, ogni rebuild rifà la pagina 0.
- **`.stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)`** — converte un `Flow`
  freddo in un `StateFlow` caldo che colleziona dall'upstream solo finché c'è almeno un
  subscriber, più 5 s di grazia (così i cambi di configurazione non causano stop/start).
- **Coppia private + public** — `_deleteError` è `MutableSharedFlow`, esposto in lettura come
  `SharedFlow`. Mantiene il diritto di emettere dentro il VM.

## ViewModel di lista filtrata

`VehicleRefuelViewModel`, `VehicleServiceViewModel` e `VehicleServiceReminderViewModel` espongono
tutti un `vehicleFilter: StateFlow<String?>` e usano `flatMapLatest` per cambiare lo stream
paginato quando il filtro cambia. Lo schema è identico nei tre.

## `SettingsViewModel`

È l'unico ViewModel a chiamare un'API remota. Espone quattro stati multi-step tipati come
gerarchie sealed (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`) più piccoli
enum di step (`BackupStepKey`, `RestoreStepKey`, `BackupStepStatus`).

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, righe 21-26
sealed interface PingState {
    object Idle : PingState
    object Loading : PingState
    data class Success(val timestamp: String) : PingState
    data class Error(val message: String) : PingState
}
```

Backup e Restore sono macchine a stati: un valore `Progress(steps, isFinished)` viene ri-emesso
ad ogni transizione. `StepProgressDialog` (`ui/dialog/`) renderizza la lista corrente. Il
protocollo completo è in [09 — Integrazioni esterne](09-external-integrations.md);
l'orchestrazione sta in `SettingsViewModel.performBackup()` (righe 173-223) e `performRestore()`
(righe 225-274).

`init { … }` (righe 87-95) imposta il locale al primo avvio:

```kotlin
init {
    viewModelScope.launch {
        val saved = dataStore.settings.first()
        if (saved.locale.isEmpty()) {
            val lang = java.util.Locale.getDefault().language
            dataStore.setLocale(if (lang == "it") "it" else "en")
        }
    }
}
```

## `ReportsViewModel`

Tiene tre `StateFlow` di filtro (veicolo, anno, mese) e un `state: StateFlow<…>` aggregato che si
ricomputa quando un qualsiasi filtro cambia, combinando i tre con `combine` e chiamando il
repository giusto. L'azione `toggleCluster` espande/comprime i raggruppamenti dei chart.

## Eventi di salvataggio

`SaveRecordResult` (`ui/viewmodel/SaveRecordResult.kt`) è una gerarchia sealed usata dai VM di
rifornimenti e manutenzioni per riportare errori di validazione ai loro dialog (es. "il
contachilometri deve essere ≥ ultimo rifornimento"). Viaggia come `SharedFlow`, così i dialog
reagiscono solo a esiti freschi e non a quelli replayati dopo una rotazione.
