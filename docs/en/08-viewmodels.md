# 08 — ViewModels

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [06 — Data Flow](06-data-flow.md) | [09 — External Integrations](09-external-integrations.md)

There are eight `AndroidViewModel` (≈ a ViewModel that receives the Android `Application` object as a constructor argument, enabling access to the database singleton and other application-level resources without leaking an `Activity` context) subclasses. All are instantiated once in `MyVehiclesApp` using `viewModel()` and passed down as parameters.

## Wiring in `MainActivity`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 64-73
@Composable
fun MyVehiclesApp(
    vehicleViewModel: VehicleViewModel = viewModel(),
    refuelViewModel: VehicleRefuelViewModel = viewModel(),
    serviceTypeViewModel: VehicleServiceTypeViewModel = viewModel(),
    serviceViewModel: VehicleServiceViewModel = viewModel(),
    reminderViewModel: VehicleServiceReminderViewModel = viewModel(),
    attachmentViewModel: AttachmentViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    reportsViewModel: ReportsViewModel = viewModel(),
)
```

The default `viewModel()` call (from `lifecycle-viewmodel-compose`) creates each ViewModel once per `Activity` and retains it across recompositions. Because the ViewModels are constructed with `Application` they can access `AppDatabase.getInstance(app)`.

## ViewModel Summary

| ViewModel | Primary state | Events |
|-----------|--------------|--------|
| `VehicleViewModel` | `vehicles: Flow<PagingData<Vehicle>>`, `allVehicles: StateFlow<List<Vehicle>>` | `deleteError: SharedFlow<DeleteVehicleError>` |
| `VehicleRefuelViewModel` | `refuels: Flow<PagingData<VehicleRefuel>>`, `vehicleFilter: StateFlow<String?>` | `addRefuelResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceViewModel` | `services: Flow<PagingData<VehicleService>>`, `vehicleFilter: StateFlow<String?>` | `addServiceResult: SharedFlow<SaveRecordResult>` |
| `VehicleServiceTypeViewModel` | `serviceTypes: StateFlow<List<VehicleServiceType>>` | — |
| `VehicleServiceReminderViewModel` | `reminders: Flow<PagingData<VehicleServiceReminder>>`, odometer flows | — |
| `AttachmentViewModel` | stateless — each call to `observe(type, id)` returns a new `Flow<List<Attachment>>` | `error: SharedFlow<Throwable>` |
| `SettingsViewModel` | `settings: StateFlow<AppSettings>`, `pingState`, `backupState`, `restoreState`, `dashboardStatsState` | — |
| `ReportsViewModel` | `state: StateFlow<ReportsUiState>`, `vehicles`, `serviceTypes` | — |

## `VehicleViewModel`

Manages the vehicle list and deletion safety. Before deleting a vehicle it counts linked refuels, services, and reminders. If none exist, it also removes the vehicle's attachments before deleting the record:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 47-57
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> {
            attachmentRepository.removeAllForOwner(AttachmentOwnerType.VEHICLE.name, vehicle.id)
            repository.delete(vehicle)
        }
    }
}
```

`DeleteVehicleError` is a `sealed class` (≈ a Kotlin class whose subclasses are all known at compile time, enabling exhaustive `when` expressions with no default branch) with three subtypes: `HasRefuels`, `HasServices`, `HasServiceReminders`.

## `VehicleRefuelViewModel`

Tracks a `_vehicleFilter: MutableStateFlow<String?>` and uses `flatMapLatest` to restart paging when the filter changes. Before inserting a refuel it validates that the new odometer reading is not lower than the existing maximum:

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

`maxOdometerForVehicle` takes the maximum across `purchaseOdometer`, max refuel odometer, and max service odometer. `SaveRecordResult` is a sealed class with `Success` and `OdometerTooLow(maxOdometer: Long)`.

## `VehicleServiceViewModel`

Mirrors `VehicleRefuelViewModel`: same `flatMapLatest` filter pattern and same odometer validation logic, applied to services.

## `VehicleServiceTypeViewModel`

The simplest ViewModel. Exposes `serviceTypes: StateFlow<List<VehicleServiceType>>` and three write functions (`add`, `edit`, `delete`). Service types are loaded entirely because their count is small.

## `VehicleServiceReminderViewModel`

In addition to the `flatMapLatest` filter, this ViewModel exposes three live aggregates needed for the reminder progress calculation:

| Flow | Source | Used for |
|------|--------|---------|
| `maxRefuelOdometerByVehicle` | `VehicleRefuelDao.getMaxOdometerByVehicle()` | Current max odometer from refuels |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()` | Current max odometer from services |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | Date and odometer of the last service per type |

The UI combines these three flows to compute "km remaining" for each reminder.

## `SettingsViewModel`

The most complex ViewModel. It coordinates four `StateFlow` values representing the state of multi-step async operations:

| StateFlow | Type | States |
|-----------|------|--------|
| `pingState` | `PingState` | `Idle`, `Loading`, `Success(timestamp)`, `Error(message)` |
| `backupState` | `BackupState` | `Idle`, `Progress(steps, isFinished)` |
| `restoreState` | `RestoreState` | `Idle`, `Progress(steps, isFinished)` |
| `dashboardStatsState` | `DashboardStatsState` | `Idle`, `Loading`, `Success(data)`, `Error(message)` |

Backup and restore each go through two steps (PING then UPLOAD/IMPORT). Each step is a `BackupStep` / `RestoreStep` data class with a `BackupStepStatus` (`Running`, `Success`, `Error`). The `StepProgressDialog` in the UI renders the current `steps` list. See [09 — External Integrations](09-external-integrations.md) for the sequence.

## `AttachmentViewModel`

`AttachmentViewModel` is simpler than the others: it holds no persistent state of its own. Instead, it acts as a thin bridge between the UI and `AttachmentRepository`.

| Method | Description |
|--------|-------------|
| `observe(type, id)` | Returns `Flow<List<Attachment>>` — callers collect this to stay up to date |
| `add(type, ownerId, collection, uri)` | Launches an I/O coroutine; failure is emitted on `error` |
| `remove(att)` | Deletes one attachment (file + DB row) |
| `removeAllForOwner(type, ownerId)` | Deletes all attachments for an owner; called when the owner is deleted |
| `exportTo(att, dest)` | Copies the attachment file to a caller-supplied destination URI on `Dispatchers.IO`; failure is emitted on `error` |
| `resolveContentUri(att)` | Returns a `content://` URI for opening the file in an external app |
| `resolveFile(att)` | Returns the raw `File` reference (used internally) |

Errors are emitted on `error: SharedFlow<Throwable>`. The `@VisibleForTesting` secondary constructor accepts an injected `AttachmentRepository`, following the same testability pattern used by `VehicleRefuelViewModel` and `VehicleServiceViewModel`.

## `ReportsViewModel`

Manages a single `ReportsUiState` that aggregates all report sections. Reports are loaded in two named clusters: `REFUELS` and `SERVICES`. A cluster is loaded (or reloaded) when:

- The user expands it (`toggleCluster`), or
- Any filter changes while the cluster is already expanded (`reloadExpandedClusters`).

Each section inside the state uses `ReportSection<T>`, a sealed interface with `Idle`, `Loading`, `Ready(value)`, `Empty`, and `Error(messageRes)` states — this allows the UI to show a spinner per section independently.

Concurrent loads for a cluster are managed with a `Job` map: loading a cluster cancels any previous `Job` for that cluster before starting a new coroutine.
