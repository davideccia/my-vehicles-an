# 06 — Flusso dei dati

> Vedi anche: [05 — Persistenza & Repository](05-persistence-repository.md), [07 — UI & Navigazione](07-ui-navigation.md), [08 — ViewModel](08-viewmodels.md).

Questo capitolo segue i valori attraverso tutto lo stack — sia in lettura (DB → schermata) che in
scrittura (schermata → DB). È il capitolo da leggere se il tuo modello mentale dell'app è ancora
incompleto.

## Percorso standard di lettura

Una schermata-elenco mostra di solito uno stream paginato di righe da una tabella, opzionalmente
filtrato.

```mermaid
flowchart LR
    SQL[("SQLite<br/>myvehicles.db")] -->|"PagingSource"| DAO["DAO<br/>@Query getAllPaged(filter)"]
    DAO -->|"Pager(PagingConfig).flow"| Repo["Repository.getAllPaged()"]
    Repo -->|"Flow&lt;PagingData&gt;"| VM["ViewModel<br/>val items = ...cachedIn(viewModelScope)"]
    VM -->|"Flow&lt;PagingData&gt;"| Screen["Composable schermata"]
    Screen -->|"collectAsLazyPagingItems()"| Lazy["LazyPagingItems"]
    Lazy -->|"items(...)"| LC["righe LazyColumn"]
```

Esempio concreto per i rifornimenti:

| Livello | Codice |
|---------|--------|
| DAO | `VehicleRefuelDao.getAllPaged(vehicleId)` ritorna `PagingSource<Int, VehicleRefuel>` (`data/local/dao/VehicleRefuelDao.kt:20-21`) |
| Repository | `VehicleRefuelRepository` costruisce `Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(filter) }.flow` |
| ViewModel | `VehicleRefuelViewModel.refuels: Flow<PagingData<VehicleRefuel>>`, scoped con `.cachedIn(viewModelScope)` perché il cambio configurazione non ricarichi le pagine |
| `MyVehiclesApp` | `val refuels = refuelViewModel.refuels.collectAsLazyPagingItems()` (`MainActivity.kt:89`) |
| Schermata | `VehicleRefuelsScreen` consuma `LazyPagingItems<VehicleRefuel>` e renderizza |

### Lettura filtrata

Il filtro è realizzato con `flatMapLatest` su uno `StateFlow<String?>` (≈ stream caldo che
contiene sempre l'ultimo valore):

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

Quando l'utente seleziona un altro veicolo nel dropdown:

1. `refuelViewModel.setVehicleFilter(id)` aggiorna il `MutableStateFlow`.
2. `flatMapLatest` cancella la `PagingSource` precedente e si abbona alla nuova.
3. La lista si ridisegna con le righe filtrate.

## Percorso standard di scrittura

```mermaid
sequenceDiagram
    participant U as Utente
    participant Dlg as Dialog (es. VehicleFormDialog)
    participant Scr as Schermata
    participant VM as ViewModel
    participant Repo as Repository
    participant DB as Room DB

    U->>Dlg: tap "Salva"
    Dlg->>Scr: onConfirm(Vehicle)
    Scr->>VM: addVehicle(vehicle)
    VM->>Repo: viewModelScope.launch { repository.insert(vehicle) }
    Repo->>DB: dao.insert(vehicle)
    DB-->>Repo: row inserita
    DB-->>Scr: il Flow ri-emette → la lista si ridisegna
```

Le schermate Compose non chiamano mai i ViewModel direttamente — ricevono callback (`onAdd`,
`onEdit`, `onDelete`) come parametri. Il wiring avviene una sola volta, in `MyVehiclesApp`
(`MainActivity.kt:120-174`).

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 121-127
AppDestinations.VEHICLES -> VehiclesScreen(
    vehicles = vehicles,
    onAddVehicle = vehicleViewModel::addVehicle,
    onEditVehicle = vehicleViewModel::editVehicle,
    onDeleteVehicle = vehicleViewModel::deleteVehicle,
    deleteError = vehicleViewModel.deleteError
)
```

`::method` è una *function reference* (≈ method handle, simile alla freccia JS `() =>
vm.addVehicle`) — passata per riferimento così la schermata non cattura il ViewModel.

## Eventi una tantum vs. stato continuo

Si usano due tipi di Flow a seconda dell'intento (vedi [12 — Pattern notevoli](12-notable-patterns.md)):

| Tipo | Uso | Comportamento |
|------|-----|---------------|
| `StateFlow<T>` | Stato continuo (settings correnti, filtro, lista) | Ha sempre un valore; il più recente viene replayato ai nuovi subscriber. |
| `SharedFlow<T>` | Eventi una tantum (errore eliminazione, esito salvataggio) | Nessun replay di default; la UI deve essere subscribed quando l'evento è emesso. |

Esempio concreto: tentativo di eliminare un veicolo con rifornimenti collegati:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, righe 39-51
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

`DeleteVehicleError` è una *sealed class* (≈ una gerarchia chiusa che permette al compilatore di
verificare l'esaustività dei `when`, simile a una discriminated union o a un `enum` di Rust).

## Flusso settings

`AppSettings` viene letto come singolo `StateFlow` e propagato ovunque serva.

```mermaid
flowchart LR
    DS[("DataStore<br/>app_settings.preferences_pb")] -->|"Flow&lt;Preferences&gt;.map"| ASD["AppSettingsDataStore.settings"]
    ASD -->|"Flow&lt;AppSettings&gt;"| SVM["SettingsViewModel.settings (StateFlow)"]
    SVM -->|"collectAsState"| App["MyVehiclesApp"]
    App -->|"settings.locale"| Locale["LocaleManager.applicationLocales"]
    App -->|"settings.colorSeed"| Theme["MyVehiclesTheme(colorSeed)"]
    App -->|"settings"| AnyScreen["…passato a ogni schermata che formatta valori"]
```

Il cambio di locale è reattivo: `LaunchedEffect(settings.locale) { … }` (`MainActivity.kt:76-83`)
rigira ogni volta che la stringa locale cambia, chiedendo al `LocaleManager` di switchare lingua
UI.

## Combinazioni di Flow

`VehicleServiceReminderViewModel` è il caso più complesso: combina i promemoria con tre
proiezioni (max odometro rifornimenti, max odometro manutenzioni, ultimo intervento per tipo) per
calcolare in UI quanto manca a ogni promemoria senza un round-trip al DB. Vedi
[08 — ViewModel](08-viewmodels.md) per i dettagli per VM.
