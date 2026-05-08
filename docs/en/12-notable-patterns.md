# 12 — Notable Patterns

> See also: [05 — Persistence & Repositories](05-persistence-repository.md), [06 — Data Flow](06-data-flow.md), [08 — ViewModels](08-viewmodels.md).

Idioms a reader new to the codebase should recognise. Each one is small in isolation but
load-bearing across the project.

## 1. Manual dependency injection

There is **no DI framework**. ViewModels build their repositories from
`AppDatabase.getInstance(app)` in their constructor:

```kotlin
class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    ...
}
```

Why it works here: there are seven ViewModels and one database; the wiring fits in a constructor.
Hilt or Koin would add boilerplate without a payoff.

Trade-off: testing a ViewModel in isolation requires a fake `Application` and an in-memory Room
DB rather than a fake repository — there is no constructor-injection seam.

## 2. App-enforced referential integrity (no FK constraints)

Schemas omit `FOREIGN KEY` declarations entirely (see [`DB.md`](../../DB.md)). Deletion safety
lives in the ViewModel:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 44-51
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> repository.delete(vehicle)
    }
}
```

The user gets a typed error explaining *which* table blocks deletion, instead of an opaque SQLite
constraint error. The same approach lets the restore flow drop tables in any order without
fighting cascade rules.

## 3. `StateFlow` for state, `SharedFlow` for events

| Concept | Type | Behaviour |
|---------|------|-----------|
| Continuous state (settings, filter, list) | `StateFlow<T>` | Always has a value; new subscribers get the latest. |
| One-shot event (delete error, save result) | `SharedFlow<T>` | No replay — fires once, drops if no subscriber. |

The convention is universal in this codebase. `MutableStateFlow` / `MutableSharedFlow` are kept
private, and the public counterpart is the read-only base type.

## 4. Sealed hierarchies for typed state machines

Multi-step states (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`,
`DeleteVehicleError`, `SaveRecordResult`) are modelled as `sealed interface` / `sealed class`
hierarchies. The Kotlin compiler then forces every `when` to handle every case:

```kotlin
when (state) {
    is PingState.Idle    -> …
    is PingState.Loading -> …
    is PingState.Success -> "ok at ${state.timestamp}"
    is PingState.Error   -> state.message
    // No `else` needed — compiler knows the set is closed.
}
```

This catches "I added a new state but forgot to render it" at compile time.

## 5. Filter via `flatMapLatest` over a `StateFlow`

To make a paginated list reactively follow a filter dropdown:

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

`flatMapLatest` cancels the previous downstream `Flow` whenever a new filter arrives. The Paging
infrastructure handles re-issuing page 0 transparently.

## 6. Paging via `Pager` + `cachedIn(viewModelScope)`

```kotlin
val refuels: Flow<PagingData<VehicleRefuel>> =
    vehicleFilter.flatMapLatest { id ->
        Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(id) }.flow
    }.cachedIn(viewModelScope)
```

`cachedIn` is *required* whenever the ViewModel re-emits paged data: without it, every Activity
recreation (rotation, locale change) drops every loaded page.

## 7. Single Activity, single Compose tree, no `NavController`

There is no Jetpack Navigation, no nav graph, no deep links. The current tab is a single
`var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }` and a
plain `when` (`MainActivity.kt:86, 120-174`). This is enough because:

- Every "destination" is a top-level tab — there is no detail screen with its own back stack.
- Add/edit flows are *dialogs*, not screens, so no back-stack management is needed.

## 8. Callbacks down, state up

Screens never see ViewModels; they receive `(...) -> Unit` callbacks and `Flow<T>` / `StateFlow<T>`
inputs from their parent (`MyVehiclesApp`). This makes screens trivially Previewable and keeps
the wiring auditable in a single file.

## 9. Form dialogs as self-contained Composables

Each form dialog `remember`s its own draft state and only emits the finished entity through
`onConfirm(...)`. The parent screen just toggles a `var dialog: Dialog? by remember { … }` flag
to show/hide. There is no "form ViewModel" pattern.

## 10. Backup/restore is one `withTransaction` block

The restore path truncates and re-inserts five tables in dependency order, all wrapped in
`db.withTransaction { … }` (`BackupRepository.kt:68-80`). A failure anywhere rolls everything
back, so a half-imported state cannot exist on disk. Together with point 2, this lets the app get
away without DB-level FKs while still being safe.

## 11. Per-call Retrofit instance

`BackupRepository.buildService(baseUrl, apiKey)` constructs a new `Retrofit` for every call. The
URL and API key live in user settings and can change at any time, and Retrofit's `baseUrl` is
immutable. The cost (a Gson + OkHttp build) is negligible for an action the user triggers
manually.

## 12. Locale switching via `LocaleManager`

The app does not restart itself when the user changes language; instead it asks the platform to
switch via `localeManager.applicationLocales = LocaleList.forLanguageTags(tag)`
(`MainActivity.kt:76-83`). Android then re-creates the Activity with the new locale and the app
picks up `res/values-it/`, `res/values-en/`, etc. transparently.
