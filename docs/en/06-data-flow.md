# 06 — Data Flow

> See also: [05 — Persistence & Repositories](05-persistence-repository.md), [07 — UI & Navigation](07-ui-navigation.md), [08 — ViewModels](08-viewmodels.md).

This chapter traces values across the whole stack — both for reads (DB → screen) and writes
(screen → DB). It's the chapter to read if your mental model of the app is incomplete.

## The standard read path

A list screen typically displays a paginated stream of rows from one table, optionally filtered.

```mermaid
flowchart LR
    SQL[("SQLite<br/>myvehicles.db")] -->|"PagingSource"| DAO["DAO<br/>@Query getAllPaged(filter)"]
    DAO -->|"Pager(PagingConfig).flow"| Repo["Repository.getAllPaged()"]
    Repo -->|"Flow&lt;PagingData&gt;"| VM["ViewModel<br/>val items = ...cachedIn(viewModelScope)"]
    VM -->|"Flow&lt;PagingData&gt;"| Screen["Composable screen"]
    Screen -->|"collectAsLazyPagingItems()"| Lazy["LazyPagingItems"]
    Lazy -->|"items(...)"| LC["LazyColumn rows"]
```

Concrete example for refuels:

| Layer | Code |
|-------|------|
| DAO | `VehicleRefuelDao.getAllPaged(vehicleId)` returns `PagingSource<Int, VehicleRefuel>` (`data/local/dao/VehicleRefuelDao.kt:20-21`) |
| Repository | `VehicleRefuelRepository` builds a `Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(filter) }.flow` |
| ViewModel | `VehicleRefuelViewModel.refuels: Flow<PagingData<VehicleRefuel>>`, scoped with `.cachedIn(viewModelScope)` so configuration changes don't re-load pages |
| `MyVehiclesApp` | `val refuels = refuelViewModel.refuels.collectAsLazyPagingItems()` (`MainActivity.kt:89`) |
| Screen | `VehicleRefuelsScreen` consumes `LazyPagingItems<VehicleRefuel>` and renders rows |

### Filtered read

Filtering is done with `flatMapLatest` on a `StateFlow<String?>` filter (≈ a hot stream that
always holds the latest value):

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

When the user picks a different vehicle in the filter dropdown:

1. `refuelViewModel.setVehicleFilter(id)` updates the `MutableStateFlow`.
2. `flatMapLatest` cancels the previous `PagingSource` and subscribes to a new one.
3. The list re-renders with the filtered rows.

## The standard write path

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

Compose screens never call ViewModels directly — they receive callbacks (`onAdd`, `onEdit`,
`onDelete`) as parameters. The wiring happens once, in `MyVehiclesApp` (`MainActivity.kt:120-174`).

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

The `::method` syntax is a *function reference* (≈ a method handle, similar to a JS arrow `() =>
vm.addVehicle`) — passed by reference so the screen does not capture the ViewModel.

## One-shot events vs. continuous state

Two different Flow types are used depending on intent (see [12 — Notable Patterns](12-notable-patterns.md)
for more):

| Type | Used for | Behaviour |
|------|----------|-----------|
| `StateFlow<T>` | Continuous state (current settings, current filter, current list) | Always holds a value; latest is replayed to new subscribers. |
| `SharedFlow<T>` | One-shot events (delete error, save result) | No replay by default; the UI must be subscribed at emit time. |

Concrete example: deleting a vehicle that still has refuels:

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

`DeleteVehicleError` is a *sealed class* (≈ a closed type hierarchy that lets the compiler verify
exhaustive `when` branches, similar to a discriminated union or Rust `enum`).

## Settings flow

`AppSettings` is read as a single `StateFlow` and propagates everywhere it's needed.

```mermaid
flowchart LR
    DS[("DataStore<br/>app_settings.preferences_pb")] -->|"Flow&lt;Preferences&gt;.map"| ASD["AppSettingsDataStore.settings"]
    ASD -->|"Flow&lt;AppSettings&gt;"| SVM["SettingsViewModel.settings (StateFlow)"]
    SVM -->|"collectAsState"| App["MyVehiclesApp"]
    App -->|"settings.locale"| Locale["LocaleManager.applicationLocales"]
    App -->|"settings.colorSeed"| Theme["MyVehiclesTheme(colorSeed)"]
    App -->|"settings"| AnyScreen["…passed down to every screen that formats values"]
```

The locale change is reactive: `LaunchedEffect(settings.locale) { … }` (`MainActivity.kt:76-83`)
re-runs whenever the locale string changes and asks the platform `LocaleManager` to swap UI
languages.

## Cross-Flow combinations

`VehicleServiceReminderViewModel` is the most complex case: it combines reminder rows with three
projection flows (max refuel odometer, max service odometer, last service per type) so the UI can
compute "due in" deltas without round-tripping to the DB. See [08 — ViewModels](08-viewmodels.md)
for the per-VM details.
