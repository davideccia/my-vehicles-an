# 08 — ViewModel

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md), [06 — Flusso dei Dati](06-data-flow.md), [09 — Integrazioni Esterne](09-external-integrations.md).

Esistono **sette** sottoclassi di `AndroidViewModel`, ognuna proprietaria dello stato di una
schermata. Condividono un piccolo insieme di convenzioni:

- Sono costruite tramite `viewModel()` a livello di Activity (vedi [07 — UI e Navigazione](07-ui-navigation.md)).
- Ricevono `Application` nel costruttore → usano `AppDatabase.getInstance(app)` per ottenere i DAO.
- Espongono lo stato come `StateFlow<T>` e gli eventi one-shot come `SharedFlow<T>`.
- Modificano lo stato all'interno di `viewModelScope.launch { … }`; una coroutine lanciata lì
  viene cancellata automaticamente quando il ViewModel viene rilasciato.

## Inventario

| ViewModel | Possiede | Stato di rilievo |
|-----------|------|--------------|
| `VehicleViewModel` | Schermata Veicoli | `vehicles: Flow<PagingData<Vehicle>>`, `allVehicles: StateFlow<List<Vehicle>>`, `deleteError: SharedFlow<DeleteVehicleError>` |
| `VehicleRefuelViewModel` | Schermata Rifornimenti | `refuels: Flow<PagingData<VehicleRefuel>>` (filtrato), `vehicleFilter: StateFlow<String?>`, `addRefuelResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceViewModel` | Lista Interventi | analogo a refuels |
| `VehicleServiceTypeViewModel` | Catalogo dei tipi di intervento | `serviceTypes: StateFlow<List<VehicleServiceType>>`, CRUD |
| `VehicleServiceReminderViewModel` | Sotto-schermata Reminder | reminder + `StateFlow` di proiezione cross-table per il calcolo dello "scade tra…" |
| `ReportsViewModel` | Schermata Report | `StateFlow` di filtri + `state: StateFlow<ReportsState>` aggregato |
| `SettingsViewModel` | Schermata Impostazioni | `settings`, `pingState`, `backupState`, `restoreState`, `dashboardStatsState` |

## Scheletro comune

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 22-52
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

Alcuni pattern da notare:

- **`.cachedIn(viewModelScope)`** — mantiene vivi i dati paginati attraverso le ricollezioni
  successive (per esempio quando l'Activity viene ricreata). Senza, ogni rebuild della schermata
  rifarebbe la pagina 0.
- **`.stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)`** — converte un `Flow` freddo
  in uno `StateFlow` caldo che colleziona dall'upstream solo quando c'è un sottoscrittore, con un
  margine di 5 s (così i cambi di configurazione non causano uno stop/start).
- **Coppia private + public** — `_deleteError` è un `MutableSharedFlow`, esposto come
  `SharedFlow` di sola lettura ai consumatori. In questo modo il diritto di emissione resta dentro
  il VM.

## ViewModel per liste filtrate

`VehicleRefuelViewModel`, `VehicleServiceViewModel` e `VehicleServiceReminderViewModel` espongono
tutti un `vehicleFilter: StateFlow<String?>` e usano `flatMapLatest` per cambiare il proprio
stream paginato quando il filtro cambia. Il pattern è identico nei tre casi.

## `SettingsViewModel`

È l'unico ViewModel che chiama un'API remota. Espone quattro stati multi-step tipizzati come
gerarchie sealed (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`) più un
piccolo insieme di enum di step (`BackupStepKey`, `RestoreStepKey`, `BackupStepStatus`).

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, lines 21-26
sealed interface PingState {
    object Idle : PingState
    object Loading : PingState
    data class Success(val timestamp: String) : PingState
    data class Error(val message: String) : PingState
}
```

I flussi di `Backup` / `Restore` sono macchine a stati: un valore `Progress(steps, isFinished)`
viene riemesso man mano che ogni step transita. `StepProgressDialog` (`ui/dialog/`) renderizza la
lista corrente. Il protocollo completo è descritto in [09 — Integrazioni Esterne](09-external-integrations.md);
la logica di orchestrazione vive in `SettingsViewModel.performBackup()` (righe 173-223) e
`performRestore()` (righe 225-274).

`init { … }` (righe 87-95) inizializza il locale al primo avvio:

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

Mantiene tre `StateFlow` di filtri (veicolo, anno, mese) e un `state: StateFlow<…>` aggregato che
si ricalcola ogni volta che uno qualsiasi dei filtri cambia, combinando tutti e tre con `combine`
e dirottando verso la chiamata di repository appropriata. L'azione `toggleCluster` espande/comprime
i raggruppamenti dei grafici sulla schermata.

## Eventi di esito di salvataggio

`SaveRecordResult` (`ui/viewmodel/SaveRecordResult.kt`) è una gerarchia sealed usata dai ViewModel
di refuel e service per riportare ai propri dialog gli errori di validazione (per esempio
"l'odometro deve essere ≥ rispetto all'ultimo rifornimento"). Viaggia come `SharedFlow`, così i
dialog reagiscono solo a esiti freschi e non a esiti stantii rieseguiti dopo una rotazione.
