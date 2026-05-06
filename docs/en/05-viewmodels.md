# 05 — ViewModel

> See also: [03 — Data Flow](03-data-flow.md), [06 — Repository](06-repository-datasource.md), [04 — UI](04-ui-navigation.md).

All project ViewModels live in `app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/`
and extend **`AndroidViewModel`** (they require `Application` to obtain
`AppDatabase.getInstance(...)`). Dependencies are **instantiated manually** inside the
constructor — no DI framework.

There are six ViewModels + one support types file:

| ViewModel                         | File                                 | Domain                                                          |
|-----------------------------------|--------------------------------------|-----------------------------------------------------------------|
| `VehicleViewModel`                | `VehicleViewModel.kt`                | Vehicle registry + referential integrity on deletion            |
| `VehicleRefuelViewModel`          | `VehicleRefuelViewModel.kt`          | Refuels + odometer validation                                   |
| `VehicleServiceViewModel`         | `VehicleServiceViewModel.kt`         | Services + odometer validation                                  |
| `VehicleServiceTypeViewModel`     | `VehicleServiceTypeViewModel.kt`     | Service types                                                   |
| `VehicleServiceReminderViewModel` | `VehicleServiceReminderViewModel.kt` | Reminders + reactive aggregations                               |
| `SettingsViewModel`               | `SettingsViewModel.kt`               | Settings + HTTP backup/restore + seed                           |
| —                                 | `SaveRecordResult.kt`                | Shared sealed class for save result                             |

---

## `VehicleViewModel`

**Path**: `ui/viewmodel/VehicleViewModel.kt`

### Internal Dependencies

```kotlin
private val repository = VehicleRepository(db.vehicleDao())
private val refuelRepository = VehicleRefuelRepository(db.vehicleRefuelDao())
private val serviceRepository = VehicleServiceRepository(db.vehicleServiceDao())
private val serviceReminderRepository =
    VehicleServiceReminderRepository(db.vehicleServiceReminderDao())
```

### Exposed State

| Property      | Type                             | Notes                                           |
|---------------|----------------------------------|-------------------------------------------------|
| `vehicles`    | `Flow<PagingData<Vehicle>>`      | `cachedIn(viewModelScope)`                      |
| `allVehicles` | `StateFlow<List<Vehicle>>`       | `WhileSubscribed(5000)` — used by dropdowns     |
| `deleteError` | `SharedFlow<DeleteVehicleError>` | one-shot events                                 |

### Key Methods

- `addVehicle(v)` / `editVehicle(v)` — pass-through to the repository.
- `deleteVehicle(v)` — checks for associated refuels / services / reminders and if found
  emits `DeleteVehicleError.HasRefuels | HasServices | HasServiceReminders`; otherwise deletes.

### `sealed class DeleteVehicleError`

```kotlin
sealed class DeleteVehicleError {
    object HasRefuels : DeleteVehicleError()
    object HasServices : DeleteVehicleError()
    object HasServiceReminders : DeleteVehicleError()
}
```

---

## `VehicleRefuelViewModel`

**Path**: `ui/viewmodel/VehicleRefuelViewModel.kt`

### Characteristics

- Annotated `@OptIn(ExperimentalCoroutinesApi::class)` for `flatMapLatest`.
- Exposes a second `internal` constructor annotated `@VisibleForTesting` that allows injecting fake
  repositories. Used in `VehicleRefuelViewModelOdometerTest`.

### Exposed State

| Property          | Type                                                                                 |
|-------------------|--------------------------------------------------------------------------------------|
| `vehicleFilter`   | `StateFlow<String?>` (selected vehicle id or `null`)                                 |
| `refuels`         | `Flow<PagingData<VehicleRefuel>>` derived via `flatMapLatest(_vehicleFilter) { … }`  |
| `addRefuelResult` | `SharedFlow<SaveRecordResult>`                                                       |

### Key Methods

| Method                                 | Description                                                                                        |
|----------------------------------------|----------------------------------------------------------------------------------------------------|
| `setVehicleFilter(vid)`                | updates `_vehicleFilter`, recalculates `refuels`                                                   |
| `addRefuel(refuel)`                    | validates `odometer` ≥ historical max, then `repository.insert`; emits `Success` or `OdometerTooLow(max)` |
| `editRefuel(refuel)`                   | `repository.update`                                                                                |
| `deleteRefuel(refuel)`                 | `repository.delete`                                                                                |
| `maxOdometerForVehicle(vid)` *private* | `max(vehicle.purchaseOdometer, MAX(refuel.odo), MAX(service.odo))`                                 |

---

## `VehicleServiceViewModel`

**Path**: `ui/viewmodel/VehicleServiceViewModel.kt`

Structurally identical to `VehicleRefuelViewModel`:

- vehicle filter via `flatMapLatest`;
- `addService` with the same `odometer` validation (`SaveRecordResult.OdometerTooLow`);
- `@VisibleForTesting` constructor for fakes.

| Property           | Type                               |
|--------------------|------------------------------------|
| `vehicleFilter`    | `StateFlow<String?>`               |
| `services`         | `Flow<PagingData<VehicleService>>` |
| `addServiceResult` | `SharedFlow<SaveRecordResult>`     |

Methods: `setVehicleFilter`, `addService`, `editService`, `deleteService`.

---

## `VehicleServiceTypeViewModel`

**Path**: `ui/viewmodel/VehicleServiceTypeViewModel.kt`

The smallest: a single repository, a single `StateFlow`, three operations.

```kotlin
val serviceTypes: StateFlow<List<VehicleServiceType>> =
    repository.getAll().stateIn(viewModelScope, WhileSubscribed(5000), emptyList())

fun add(t: VehicleServiceType)
fun edit(t: VehicleServiceType)
fun delete(t: VehicleServiceType)
```

Types are exposed as a full list because the domain is small (typically < 20 items) and populates
both `VehicleServiceTypesScreen` and the dropdowns in dialogs.

---

## `VehicleServiceReminderViewModel`

**Path**: `ui/viewmodel/VehicleServiceReminderViewModel.kt`

The most "reactive" ViewModel in the project: in addition to reminder CRUD, it exposes three
aggregated streams that feed the progress UI.

| Property                      | Source                                               | Type                                       |
|-------------------------------|------------------------------------------------------|--------------------------------------------|
| `vehicleFilter`               | local                                                | `StateFlow<String?>`                       |
| `reminders`                   | `flatMapLatest(_vehicleFilter)`                      | `Flow<PagingData<VehicleServiceReminder>>` |
| `maxRefuelOdometerByVehicle`  | `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `StateFlow<List<VehicleMaxOdometer>>`      |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()`        | `StateFlow<List<VehicleMaxOdometer>>`      |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | `StateFlow<List<ServiceTypeLastService>>`  |

Methods: `setVehicleFilter`, `addReminder`, `editReminder`, `deleteReminder`.

All streams use `SharingStarted.WhileSubscribed(5000)` to optimize resource consumption.

---

## `SettingsViewModel`

**Path**: `ui/viewmodel/SettingsViewModel.kt` (238 lines — the largest)

Orchestrates user preferences, HTTP ping/backup/restore, and the seed action.

### Dependencies

```kotlin
private val dataStore = AppSettingsDataStore(application)
private val db = AppDatabase.getInstance(application)
private val backupRepository = BackupRepository(db, dao1, dao2, dao3, dao4, dao5)
```

### Exposed State

| Property       | Type                                                                 |
|----------------|----------------------------------------------------------------------|
| `settings`     | `StateFlow<AppSettings>`                                             |
| `pingState`    | `StateFlow<PingState>` (sealed: `Idle/Loading/Success/Error`)        |
| `backupState`  | `StateFlow<BackupState>` (sealed: `Idle/Progress(steps,isFinished)`) |
| `restoreState` | `StateFlow<RestoreState>` (same)                                     |

### Multi-step States

```kotlin
enum class BackupStepKey { PING, UPLOAD }
enum class RestoreStepKey { PING, IMPORT }

sealed interface BackupStepStatus { Running; Success; Error(message) }

data class BackupStep(key: BackupStepKey, status, detail)
data class RestoreStep(key: RestoreStepKey, status, detail)  // status reuses BackupStepStatus

sealed interface BackupState { Idle; Progress(steps, isFinished) }
sealed interface RestoreState { Idle; Progress(steps, isFinished) }
```

### Key Methods

| Method                                              | Effect                                                                      |
|-----------------------------------------------------|-----------------------------------------------------------------------------|
| `setLocale(tag)`                                    | writes to DataStore; `MainActivity` reacts via `LocaleManager`              |
| `setColorSeed(seed?)`                               | updates color seed                                                          |
| `setDateFormat(fmt)`, `setCurrency(code)`           | format preferences                                                          |
| `setBackupAgentUrl(url)`                            | updates URL and resets `pingState` / `backupState`                          |
| `resetPingState/resetBackupState/resetRestoreState` | resets state to `Idle` (dialog close)                                       |
| `pingBackupAgent()`                                 | `Dispatchers.IO`; updates `pingState` with `Result.fold`                    |
| `performBackup()`                                   | executes ping → sequential upload, updating `backupState` step by step      |
| `performRestore()`                                  | executes ping → import (atomic Room transaction), updating `restoreState`   |
| `seedDatabase()`                                    | invokes `seedDatabase(db)` from `data/DatabaseSeeder.kt` (debug)            |

### Init: initial language

```kotlin
init {
    viewModelScope.launch {
        if (dataStore.settings.first().locale.isEmpty()) {
            val lang = Locale.getDefault().language
            dataStore.setLocale(if (lang == "it") "it" else "en")
        }
    }
}
```

On first launch, maps the system language to `it` / `en`, avoiding leaving the value empty.

---

## `SaveRecordResult`

**Path**: `ui/viewmodel/SaveRecordResult.kt`

```kotlin
sealed class SaveRecordResult {
    object Success : SaveRecordResult()
    data class OdometerTooLow(val max: Long) : SaveRecordResult()
}
```

Shared between `VehicleRefuelViewModel.addRefuelResult` and `VehicleServiceViewModel.addServiceResult`.
Allows Screens to show a "minimum value: XXXX km" message without coupling the UI to the
calculation logic.

---

## Synoptic Table: Recurring Patterns

| Pattern                                                                       | Where                                                                                                                |
|-------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| `AndroidViewModel(app)` + `AppDatabase.getInstance(app)`                      | all                                                                                                                  |
| `StateFlow` for persistent state                                              | all                                                                                                                  |
| `SharedFlow` for one-shot events                                              | `VehicleViewModel.deleteError`, `VehicleRefuelViewModel.addRefuelResult`, `VehicleServiceViewModel.addServiceResult` |
| `flatMapLatest(filter) { repo.getAllPaged(filter) }.cachedIn(viewModelScope)` | refuel, service, reminder                                                                                            |
| `stateIn(scope, WhileSubscribed(5000), default)`                              | `allVehicles`, `serviceTypes`, reminder aggregations                                                                 |
| Explicit `Dispatchers.IO`                                                     | only in network calls (`SettingsViewModel`)                                                                          |
| Sealed class/interface for multi-step state                                   | `SettingsViewModel`, `VehicleViewModel`, `SaveRecordResult`                                                          |
