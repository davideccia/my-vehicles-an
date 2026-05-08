# 06 — Flusso dei Dati

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md), [07 — UI e Navigazione](07-ui-navigation.md), [08 — ViewModel](08-viewmodels.md).

Questo capitolo segue i valori attraverso l'intero stack — sia in lettura (DB → schermo) sia in
scrittura (schermo → DB). È il capitolo da leggere se il tuo modello mentale dell'app è ancora
incompleto.

## Il percorso di lettura standard

Una schermata a lista mostra tipicamente uno stream paginato di righe da una tabella, eventualmente
filtrato.

```mermaid
flowchart LR
    SQL[("SQLite<br/>myvehicles.db")] -->|"PagingSource"| DAO["DAO<br/>@Query getAllPaged(filter)"]
    DAO -->|"Pager(PagingConfig).flow"| Repo["Repository.getAllPaged()"]
    Repo -->|"Flow&lt;PagingData&gt;"| VM["ViewModel<br/>val items = ...cachedIn(viewModelScope)"]
    VM -->|"Flow&lt;PagingData&gt;"| Screen["Composable screen"]
    Screen -->|"collectAsLazyPagingItems()"| Lazy["LazyPagingItems"]
    Lazy -->|"items(...)"| LC["LazyColumn rows"]
```

Esempio concreto per i rifornimenti:

| Livello | Codice |
|-------|------|
| DAO | `VehicleRefuelDao.getAllPaged(vehicleId)` ritorna `PagingSource<Int, VehicleRefuel>` (`data/local/dao/VehicleRefuelDao.kt:20-21`) |
| Repository | `VehicleRefuelRepository` costruisce un `Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(filter) }.flow` |
| ViewModel | `VehicleRefuelViewModel.refuels: Flow<PagingData<VehicleRefuel>>`, con `.cachedIn(viewModelScope)` così i cambi di configurazione non ricaricano le pagine |
| `MyVehiclesApp` | `val refuels = refuelViewModel.refuels.collectAsLazyPagingItems()` (`MainActivity.kt:89`) |
| Schermata | `VehicleRefuelsScreen` consuma `LazyPagingItems<VehicleRefuel>` e renderizza le righe |

### Lettura filtrata

Il filtro è realizzato con `flatMapLatest` su un `StateFlow<String?>` (uno stream caldo che
mantiene sempre l'ultimo valore):

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

Quando l'utente sceglie un veicolo diverso dal dropdown del filtro:

1. `refuelViewModel.setVehicleFilter(id)` aggiorna il `MutableStateFlow`.
2. `flatMapLatest` cancella il `PagingSource` precedente e si sottoscrive a uno nuovo.
3. La lista viene rigenerata con le righe filtrate.

## Il percorso di scrittura standard

```mermaid
sequenceDiagram
    participant U as User
    participant Dlg as Dialog (e.g. VehicleFormDialog)
    participant Scr as Screen
    participant VM as ViewModel
    participant Repo as Repository
    participant DB as Room DB

    U->>Dlg: tap "Save"
    Dlg->>Scr: onConfirm(Vehicle)
    Scr->>VM: addVehicle(vehicle)
    VM->>Repo: viewModelScope.launch { repository.insert(vehicle) }
    Repo->>DB: dao.insert(vehicle)
    DB-->>Repo: row inserted
    DB-->>Scr: Flow re-emits → list re-renders
```

Le schermate Compose non chiamano mai i ViewModel direttamente: ricevono callback (`onAdd`,
`onEdit`, `onDelete`) come parametri. Il cablaggio avviene una sola volta, in `MyVehiclesApp`
(`MainActivity.kt:120-174`).

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 121-127
AppDestinations.VEHICLES -> VehiclesScreen(
    vehicles = vehicles,
    onAddVehicle = vehicleViewModel::addVehicle,
    onEditVehicle = vehicleViewModel::editVehicle,
    onDeleteVehicle = vehicleViewModel::deleteVehicle,
    deleteError = vehicleViewModel.deleteError
)
```

La sintassi `::method` è un *function reference* (un riferimento a metodo, simile a una arrow
function JS `() => vm.addVehicle`): viene passata per riferimento, così la schermata non cattura
direttamente il ViewModel.

## Eventi one-shot vs. stato continuo

Si usano due tipi di Flow diversi a seconda dell'intento (vedi [12 — Pattern Notevoli](12-notable-patterns.md)
per maggiori dettagli):

| Tipo | Usato per | Comportamento |
|------|----------|-----------|
| `StateFlow<T>` | Stato continuo (impostazioni correnti, filtro corrente, lista corrente) | Mantiene sempre un valore; l'ultimo viene replicato ai nuovi sottoscrittori. |
| `SharedFlow<T>` | Eventi one-shot (errore di cancellazione, esito di un salvataggio) | Nessun replay di default; la UI deve essere sottoscritta nel momento dell'emissione. |

Esempio concreto: cancellare un veicolo che ha ancora dei rifornimenti:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 39-51
private val _deleteError = MutableSharedFlow<DeleteVehicleError>()
val deleteError: SharedFlow<DeleteVehicleError> = _deleteError

fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> repository.delete(vehicle)
    }
}
```

`DeleteVehicleError` è una *sealed class* (una gerarchia di tipi chiusa che permette al
compilatore di verificare l'esaustività dei rami `when`, simile a un'unione discriminata o a una
`enum` di Rust).

## Flusso delle impostazioni

`AppSettings` è letto come singolo `StateFlow` e si propaga ovunque sia necessario.

```mermaid
flowchart LR
    DS[("DataStore<br/>app_settings.preferences_pb")] -->|"Flow&lt;Preferences&gt;.map"| ASD["AppSettingsDataStore.settings"]
    ASD -->|"Flow&lt;AppSettings&gt;"| SVM["SettingsViewModel.settings (StateFlow)"]
    SVM -->|"collectAsState"| App["MyVehiclesApp"]
    App -->|"settings.locale"| Locale["LocaleManager.applicationLocales"]
    App -->|"settings.colorSeed"| Theme["MyVehiclesTheme(colorSeed)"]
    App -->|"settings"| AnyScreen["…passed down to every screen that formats values"]
```

Il cambio di locale è reattivo: `LaunchedEffect(settings.locale) { … }` (`MainActivity.kt:76-83`)
viene rieseguito ogni volta che la stringa di locale cambia e chiede al `LocaleManager` della
piattaforma di scambiare la lingua della UI.

## Combinazioni tra Flow

`VehicleServiceReminderViewModel` è il caso più complesso: combina le righe dei reminder con tre
flow di proiezione (massimo odometro dei rifornimenti, massimo odometro degli interventi, ultimo
intervento per tipo) così che la UI possa calcolare i delta "scadenza tra…" senza dover tornare al
DB. Vedi [08 — ViewModel](08-viewmodels.md) per i dettagli dei singoli VM.
