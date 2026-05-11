# 06 — Data Flow

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [07 — UI & Navigation](07-ui-navigation.md) | [08 — ViewModels](08-viewmodels.md)

This chapter traces values across the whole stack — both for reads (database → screen) and writes (user action → database).

## Core Reactive Primitives

Before tracing data, here are the three reactive types used throughout the app:

- `Flow` (≈ a stream of values emitted over time; like a pipe that delivers new data whenever the source changes — similar to RxJava Observable or a JavaScript async iterator).
- `StateFlow` (≈ a live-value container that always holds the latest value and notifies observers when it changes; like a `Flow` that also exposes `.value` for synchronous reads).
- `SharedFlow` (≈ a broadcast channel for one-shot events; unlike `StateFlow` it has no "current value" and is used for events that should be consumed once, such as error notifications).

A `coroutine` (≈ a lightweight concurrent task managed by the Kotlin runtime; it can be paused and resumed without blocking a thread) executes `suspend` (≈ a function that can pause without blocking its thread) operations such as Room queries.

## Read Path: Database → Screen

```mermaid
sequenceDiagram
    participant DB as Room DAO
    participant Repo as Repository
    participant VM as ViewModel
    participant UI as Composable Screen

    DB->>Repo: Flow<PagingData<T>> (via PagingSource)
    Repo->>VM: Flow<PagingData<T>> (Pager.flow)
    VM->>VM: .cachedIn(viewModelScope)
    VM->>UI: LazyPagingItems<T> (collectAsLazyPagingItems)
    UI->>UI: LazyColumn renders visible items
```

1. The DAO returns a `PagingSource` from a `@Query`-annotated method.
2. The repository wraps it in a `Pager` and exposes `Pager.flow`.
3. The ViewModel calls `.cachedIn(viewModelScope)` to cache the `PagingData` across recompositions.
4. The Composable calls `collectAsLazyPagingItems()` to get a `LazyPagingItems` object.
5. A `LazyColumn` renders only visible items.

For non-paged lists (e.g. the vehicle dropdown), the DAO returns `Flow<List<T>>` and the ViewModel converts it to `StateFlow` via `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())`.

## Filtered Paged List with `flatMapLatest`

Refuels, services, and reminders can be filtered by vehicle. The filter is a `StateFlow<String?>` in the ViewModel. Whenever the filter changes, `flatMapLatest` (≈ a Flow operator that, when a new value arrives, cancels any ongoing downstream collection and starts a new one — so only the latest filter value ever produces results) restarts the paging query:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 45-47
val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

When `_vehicleFilter` emits `null`, the repository passes `null` to the DAO and the SQL `WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)` clause matches all rows.

```mermaid
flowchart LR
    Filter["_vehicleFilter\nStateFlow<String?>"] -- "flatMapLatest" --> Pager["repository.getAllPaged(vehicleId)"]
    Pager -- "Flow<PagingData>" --> Cache[".cachedIn(viewModelScope)"]
    Cache --> UI["LazyColumn"]
```

## Write Path: User Action → Database

```mermaid
sequenceDiagram
    participant U as User
    participant Screen as Composable Screen
    participant VM as ViewModel
    participant Repo as Repository
    participant DB as Room DAO

    U->>Screen: taps "Save" in dialog
    Screen->>VM: calls onAddRefuel(refuel)
    VM->>VM: validates odometer
    alt odometer too low
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.OdometerTooLow)
    else valid
        VM->>Repo: repository.insert(refuel)  [suspend]
        Repo->>DB: dao.insert(refuel)  [suspend]
        DB-->>Repo: (completes)
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.Success)
    end
```

Screens never call repositories directly. They receive callbacks (`onAdd`, `onEdit`, `onDelete`) as lambda parameters, which call ViewModel functions. The ViewModel launches a `coroutine` in `viewModelScope` (≈ a coroutine scope tied to the ViewModel's lifecycle — coroutines are cancelled automatically when the ViewModel is cleared) for every write operation.

## One-Shot Events with `SharedFlow`

When a write produces a meaningful outcome (validation failure, delete error), the ViewModel emits an event on a `MutableSharedFlow`. The screen collects it in a `LaunchedEffect` (≈ a Compose side-effect block that runs a coroutine when a key changes):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 82-91
LaunchedEffect(deleteError) {
    deleteError?.collect { error ->
        val message = when (error) {
            DeleteVehicleError.HasRefuels -> errorHasRefuels
            DeleteVehicleError.HasServices -> errorHasServices
            DeleteVehicleError.HasServiceReminders -> errorHasServiceReminders
        }
        snackbarHostState.showSnackbar(message)
    }
}
```

The `SharedFlow` replays nothing (default `replay = 0`), so the snackbar message appears once and is not re-shown after a configuration change.

## Settings Data Flow

Settings follow a simpler path because they are not paged and rarely change:

```
AppSettingsDataStore.settings (Flow<AppSettings>)
    → SettingsViewModel.settings (StateFlow<AppSettings>)
        → MyVehiclesApp (collectAsState)
            → passed as parameter to every screen that needs it
```

The `AppSettings` object is collected at the root `MyVehiclesApp` composable and passed down to screens as a plain parameter, so screens do not depend on `SettingsViewModel` directly.

## Live vs Snapshot Queries

| Pattern | Return type | When used |
|---------|------------|-----------|
| Paged live query | `Flow<PagingData<T>>` | Main entity lists (vehicles, refuels, services, reminders) |
| Live list query | `Flow<List<T>>` | Full vehicle list for dropdowns, service type list |
| Snapshot query | `suspend fun → List<T>` | Report computations (one-shot, not live) |
| Live aggregate | `Flow<List<VehicleMaxOdometer>>` | Max-odometer per vehicle for reminder progress |
