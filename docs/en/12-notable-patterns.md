# 12 — Notable Patterns

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [06 — Data Flow](06-data-flow.md) | [08 — ViewModels](08-viewmodels.md)

This chapter collects the key idioms a reader new to the codebase should recognise. Each is small in isolation but appears in multiple places.

## Manual Dependency Injection

There is no DI framework (no Hilt, Koin, or Dagger). Dependencies are wired directly inside each ViewModel constructor using `AppDatabase.getInstance(app)`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 28-33
class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val refuelRepository = VehicleRefuelRepository(
        AppDatabase.getInstance(app).vehicleRefuelDao()
    )
    // …
```

`AppDatabase.getInstance(app)` is safe to call multiple times because the singleton uses double-checked locking with `@Volatile`. The consequence of manual wiring is that constructor injection for testing requires an internal secondary constructor annotated `@VisibleForTesting` (as seen in `VehicleRefuelViewModel` and `VehicleServiceViewModel`).

## Sealed Classes for Typed States

All multi-outcome states use `sealed class` (≈ a Kotlin class whose all subclasses are known at compile time, making `when` expressions exhaustive without a `else` branch) or `sealed interface`:

| Sealed type | Subtypes | Used in |
|-------------|---------|---------|
| `DeleteVehicleError` | `HasRefuels`, `HasServices`, `HasServiceReminders` | `VehicleViewModel` → `VehiclesScreen` |
| `SaveRecordResult` | `Success`, `OdometerTooLow(maxOdometer)` | `VehicleRefuelViewModel`, `VehicleServiceViewModel` |
| `PingState` | `Idle`, `Loading`, `Success(timestamp)`, `Error(message)` | `SettingsViewModel` |
| `BackupState` | `Idle`, `Progress(steps, isFinished)` | `SettingsViewModel` |
| `RestoreState` | `Idle`, `Progress(steps, isFinished)` | `SettingsViewModel` |
| `DashboardStatsState` | `Idle`, `Loading`, `Success(data)`, `Error(message)` | `SettingsViewModel` |
| `ReportSection<T>` | `Idle`, `Loading`, `Ready(value)`, `Empty`, `Error(messageRes)` | `ReportsViewModel` |

Using sealed types means the compiler warns if a new subtype is added but a `when` branch is not updated.

## `flatMapLatest` for Filtered Paged Lists

Three ViewModels (refuels, services, reminders) expose a `_vehicleFilter: MutableStateFlow<String?>`. The paged list is derived from this filter using `flatMapLatest`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleServiceViewModel.kt, lines 45-47
val services: Flow<PagingData<VehicleService>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

When the user selects a different vehicle in the filter dropdown, `_vehicleFilter` emits a new value. `flatMapLatest` (≈ a Flow operator that cancels the current downstream collection and immediately starts collecting from the new upstream produced by the transform function) cancels the previous paging stream and starts a fresh one. This means the list always shows only the data matching the current filter with no stale pages.

## No-FK Deletion Safety

SQLite foreign key constraints are not enabled. Instead, the `VehicleViewModel` checks for linked records before deleting a vehicle:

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

The check uses three separate `countByVehicleId` queries (one per dependent table), each a cheap `SELECT COUNT(*)`. If any count is positive, deletion is refused and an error is emitted on `_deleteError: MutableSharedFlow`. The screen shows this error as a `Snackbar` message.

## Odometer Monotonicity Enforcement

When adding a new *refuel* or *service*, the ViewModel validates that the provided odometer reading is not lower than the existing maximum. The maximum is computed as the highest of: the vehicle's `purchaseOdometer`, the max odometer across all refuels, and the max odometer across all services:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 70-74
private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
    val vehicle = vehicleRepository.getById(vehicleId)
    val maxRefuel = repository.getMaxOdometerForVehicle(vehicleId)
    val maxService = serviceRepository.getMaxOdometerForVehicle(vehicleId)
    return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
}
```

If validation fails, `SaveRecordResult.OdometerTooLow(maxOdometer)` is emitted, and the dialog shows an error message with the current maximum.

## Transactional Restore

The restore operation is wrapped in a Room transaction to ensure atomicity. If any step fails, the entire database is left unchanged:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, lines 68-82
db.withTransaction {
    vehicleServiceReminderDao.deleteAll()
    vehicleServiceDao.deleteAll()
    vehicleRefuelDao.deleteAll()
    vehicleDao.deleteAll()
    vehicleServiceTypeDao.deleteAll()

    vehicleServiceTypeDao.insertAll(types)
    vehicleDao.insertAll(vehicles)
    vehicleRefuelDao.insertAll(refuels)
    vehicleServiceDao.insertAll(services)
    vehicleServiceReminderDao.insertAll(reminders)
}
```

Delete order is reverse-dependency (reminders → services → refuels → vehicles → types). Insert order is forward-dependency (types → vehicles → refuels → services → reminders). `REPLACE` conflict strategy in `insertAll` handles duplicate IDs gracefully.

## Callback-Based Screen Interface

Screens are pure composables: they receive data and callbacks, never ViewModel references. This simplifies testing (you can call the screen composable directly with mock data and lambdas) and enforces a clean separation between presentation and logic. The pattern is:

```
VehiclesScreen(
    vehicles = ...,          // data
    onAddVehicle = ...,      // callback
    onEditVehicle = ...,     // callback
    onDeleteVehicle = ...,   // callback
    deleteError = ...        // one-shot event stream
)
```
