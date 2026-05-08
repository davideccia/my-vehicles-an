# 08 — ViewModels

> See also: [05 — Persistence & Repositories](05-persistence-repository.md), [06 — Data Flow](06-data-flow.md), [09 — External Integrations](09-external-integrations.md).

There are **seven** `AndroidViewModel` subclasses, each owning one screen's state. They share a
small set of conventions:

- Constructed via `viewModel()` at the Activity level (see [07 — UI & Navigation](07-ui-navigation.md)).
- Receive `Application` in their constructor → use `AppDatabase.getInstance(app)` to get DAOs.
- Expose state as `StateFlow<T>` and one-shot events as `SharedFlow<T>`.
- Mutate state inside `viewModelScope.launch { … }`; a coroutine launched there is automatically
  cancelled when the ViewModel is cleared.

## Inventory

| ViewModel | Owns | Notable state |
|-----------|------|--------------|
| `VehicleViewModel` | Vehicles screen | `vehicles: Flow<PagingData<Vehicle>>`, `allVehicles: StateFlow<List<Vehicle>>`, `deleteError: SharedFlow<DeleteVehicleError>` |
| `VehicleRefuelViewModel` | Refuels screen | `refuels: Flow<PagingData<VehicleRefuel>>` (filtered), `vehicleFilter: StateFlow<String?>`, `addRefuelResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceViewModel` | Services list | analogous to refuels |
| `VehicleServiceTypeViewModel` | Service type catalogue | `serviceTypes: StateFlow<List<VehicleServiceType>>`, CRUD |
| `VehicleServiceReminderViewModel` | Reminders sub-screen | reminders + cross-table projection `StateFlow`s for "due in" calculations |
| `ReportsViewModel` | Reports screen | filter `StateFlow`s + aggregated `state: StateFlow<ReportsState>` |
| `SettingsViewModel` | Settings screen | `settings`, `pingState`, `backupState`, `restoreState`, `dashboardStatsState` |

## Common skeleton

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

A few patterns to notice:

- **`.cachedIn(viewModelScope)`** — keeps the paged data alive across re-collection (e.g. when the
  Activity is recreated). Without it, every screen rebuild would re-issue page 0.
- **`.stateIn(scope, SharingStarted.WhileSubscribed(5000), initial)`** — converts a cold `Flow`
  to a hot `StateFlow` that only collects from upstream while there's a subscriber, plus a 5 s
  grace period (so config changes don't cause a stop/start).
- **Backing private + public pair** — `_deleteError` is a `MutableSharedFlow`, exposed as
  read-only `SharedFlow` to consumers. This keeps emission rights inside the VM.

## Filtered list ViewModels

`VehicleRefuelViewModel`, `VehicleServiceViewModel`, and `VehicleServiceReminderViewModel` all
expose a `vehicleFilter: StateFlow<String?>` and use `flatMapLatest` to switch their paged stream
when the filter changes. The pattern is identical across the three.

## `SettingsViewModel`

This is the only ViewModel that calls a remote API. It exposes four typed multi-step states as
sealed hierarchies (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`) plus a
small set of step enums (`BackupStepKey`, `RestoreStepKey`, `BackupStepStatus`).

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, lines 21-26
sealed interface PingState {
    object Idle : PingState
    object Loading : PingState
    data class Success(val timestamp: String) : PingState
    data class Error(val message: String) : PingState
}
```

The `Backup` / `Restore` flows are state machines: a `Progress(steps, isFinished)` value is
re-emitted as each step transitions. `StepProgressDialog` (`ui/dialog/`) renders the current
list. The full protocol is described in [09 — External Integrations](09-external-integrations.md);
the orchestration logic lives in `SettingsViewModel.performBackup()` (lines 173-223) and
`performRestore()` (lines 225-274).

`init { … }` (lines 87-95) seeds the locale on first launch:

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

Holds three filter `StateFlow`s (vehicle, year, month) and one aggregated `state: StateFlow<…>`
that re-computes when any filter changes by combining all three with `combine` and switching to
the appropriate repository call. The `toggleCluster` action expands/collapses chart groupings on
the screen.

## Save-result events

`SaveRecordResult` (`ui/viewmodel/SaveRecordResult.kt`) is a sealed hierarchy used by refuel and
service ViewModels to surface validation errors back to their dialogs (e.g. "odometer must be ≥
last refuel"). It travels as a `SharedFlow`, so dialogs only react to fresh results, not stale
ones replayed after rotation.
