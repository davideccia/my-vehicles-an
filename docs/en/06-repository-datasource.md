# 06 — Repository, DAO, and Datasource

> See also: [03 — Data Flow](03-data-flow.md), [07 — Models](07-domain-models.md), [05 — ViewModel](05-viewmodels.md).

The data layer is organized into three families:

1. **Local persistence**: Room (`data/local/`) + DataStore (`data/preferences/`).
2. **Networking**: Retrofit + Gson (`data/remote/` + `data/repository/BackupRepository.kt`).
3. **Domain repositories**: wrap DAOs for ViewModels (`data/repository/`).

---

## Room Database

### `AppDatabase`

**File**: `app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt`

```kotlin
@Database(
    entities = [
        Vehicle::class, VehicleRefuel::class, VehicleServiceType::class,
        VehicleService::class, VehicleServiceReminder::class
    ],
    version = 5,
    exportSchema = false
)
@TypeConverters(VehicleTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleRefuelDao(): VehicleRefuelDao
    abstract fun vehicleServiceTypeDao(): VehicleServiceTypeDao
    abstract fun vehicleServiceDao(): VehicleServiceDao
    abstract fun vehicleServiceReminderDao(): VehicleServiceReminderDao
    …
}
```

- **DB file name**: `myvehicles.db`.
- **Manual singleton** (`@Volatile var instance` + `synchronized`).
- `exportSchema = false` to avoid generating the `schemas/` folder.
- Inline migrations: `MIGRATION_1_2 → MIGRATION_4_5` registered via `addMigrations(...)`.

> **Note**: the `CLAUDE.md` file mentions "schema version 8". The current state of the code is
`version = 5` with four migrations; the documentation here reflects the actual source.

### Migrations (summary)

| From → To | Effect                                        |
|-----------|-----------------------------------------------|
| 1→2       | Creates `vehicle_refuels` table.              |
| 2→3       | Creates `vehicle_service_types` table.        |
| 3→4       | Creates `vehicle_services` table.             |
| 4→5       | Creates `vehicle_service_reminders` table.    |

All use `CREATE TABLE IF NOT EXISTS …` with a `TEXT NOT NULL` primary key `id`.

### `VehicleTypeConverters`

**File**: `data/local/VehicleTypeConverters.kt`

| `@TypeConverter`                        | Conversion                        |
|-----------------------------------------|-----------------------------------|
| `fuelTypeToString` / `stringToFuelType` | `FuelType` ↔ `String` (enum name) |
| `fuelUnitToString` / `stringToFuelUnit` | `FuelUnit` ↔ `String`             |
| `localDateToLong` / `longToLocalDate`   | `LocalDate?` ↔ epoch day `Long?`  |

---

## DAOs

All DAOs are `interface`s annotated with `@Dao`. Summary of responsibilities.

### `VehicleDao`

**File**: `data/local/dao/VehicleDao.kt`

- `getAllPaged(): PagingSource<Int, Vehicle>` ordered by `brand, model`.
- `getAll(): Flow<List<Vehicle>>` for dropdowns.
- `insert / update / delete` with `OnConflictStrategy.ABORT`.
- `getById(id)`.
- `backupData()` / `deleteAll()` / `insertAll(items, REPLACE)` for backup-restore.

### `VehicleRefuelDao`

**File**: `data/local/dao/VehicleRefuelDao.kt`

- `getAllPaged(vehicleId: String?)` with nullable filter:
  `WHERE :vehicleId IS NULL OR vehicle_id = :vehicleId ORDER BY date DESC`.
- `countByVehicleId(vid)`.
- `getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>` — live aggregate.
- `getMaxOdometerForVehicle(vid): Long?` — `suspend`, used by the ViewModel for validation.
- Standard backup/restore.

### `VehicleServiceDao`

**File**: `data/local/dao/VehicleServiceDao.kt`

In addition to CRUD and the refuel pattern:

- `getLastServiceByVehicleAndType(): Flow<List<ServiceTypeLastService>>` — query with sub-select on
  `MAX(date)` to obtain the last service for each (vehicle, type) pair. This is the data that feeds
  the reminder UI.

### `VehicleServiceTypeDao`

**File**: `data/local/dao/VehicleServiceTypeDao.kt`

- Only `getAll()` as `Flow<List<VehicleServiceType>>` (no pagination: low cardinality assumed).
- `insert / update / delete`, `backupData / deleteAll / insertAll`.

### `VehicleServiceReminderDao`

**File**: `data/local/dao/VehicleServiceReminderDao.kt`

- `getAllPaged(vid?)`, `countByVehicleId(vid)`.
- `insert / update / delete`, standard backup/restore.

---

## Domain Repositories

All repositories are `class`es with a primary constructor that accepts the corresponding DAO.
They wrap `Pager(PagingConfig(pageSize = 20))` to expose `Flow<PagingData<…>>`.

### `VehicleRepository`

**File**: `data/repository/VehicleRepository.kt`

```kotlin
fun getAllPaged(): Flow<PagingData<Vehicle>>
fun getAll(): Flow<List<Vehicle>>
suspend fun getById(id): Vehicle?
suspend fun insert/update/delete(...)
```

### `VehicleRefuelRepository`

**File**: `data/repository/VehicleRefuelRepository.kt`

```kotlin
fun getAllPaged(vehicleId: String? = null): Flow<PagingData<VehicleRefuel>>
suspend fun insert/update/delete(refuel)
suspend fun countByVehicleId(vid): Int
suspend fun getMaxOdometerForVehicle(vid): Long?
```

### `VehicleServiceRepository`

**File**: `data/repository/VehicleServiceRepository.kt` — mirrors the previous one.

### `VehicleServiceTypeRepository`

**File**: `data/repository/VehicleServiceTypeRepository.kt`

Exposes `getAll()` (non-paginated), and `insert / update / delete`.

### `VehicleServiceReminderRepository`

**File**: `data/repository/VehicleServiceReminderRepository.kt`

`getAllPaged(vid?)`, `insert / update / delete`, `countByVehicleId(vid)`.

---

## DataStore — `AppSettingsDataStore`

**File**: `data/preferences/AppSettingsDataStore.kt`

```kotlin
val Context.settingsDataStore by preferencesDataStore(name = "app_settings")

class AppSettingsDataStore(private val context: Context) {
    private object Keys {
        val LOCALE = stringPreferencesKey("locale_key")
        val COLOR_SEED = intPreferencesKey("color_seed_key")
        val DATE_FORMAT = stringPreferencesKey("date_format_key")
        val CURRENCY = stringPreferencesKey("currency_key")
        val BACKUP_AGENT_URL = stringPreferencesKey("backup_agent_url_key")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { …mapping… }

    suspend fun setLocale(tag: String)
    suspend fun setColorSeed(seed: Int?)        // remove(Keys.COLOR_SEED) if null
    suspend fun setDateFormat(format: String)
    suspend fun setCurrency(currency: String)
    suspend fun setBackupAgentUrl(url: String)
}
```

Default values are embedded in the mapping (`?: ""`, `?: "d/m/Y"`, `?: "EUR"`).

---

## Networking — HTTP Backup

### `BackupApiService`

**File**: `data/remote/BackupApiService.kt`

Retrofit interface with:

- `GET ping`
- `POST backup/<table>` with `@Body TableBackupRequest`
- `GET backup/<table>?version=<x>` for restore

The five covered tables are: `vehicles`, `vehicle_refuels`, `vehicle_services`,
`vehicle_service_types`, `vehicle_service_reminders`. Each endpoint returns `Response<…>` to allow
inspection of HTTP codes (notably 409).

### DTOs

**Files**: `data/remote/BackupRequest.kt` / `PingResponse.kt`

```kotlin
data class TableBackupRequest(val version: String, val data: List<Any>)
data class BackupResponse(@SerializedName("upsertedCount") val upsertedCount: Int)
data class RestoreTableResponse<T>(val data: List<T>)
data class PingResponse(val status: String, val timestamp: String)
```

### `BackupRepository`

**File**: `data/repository/BackupRepository.kt`

Coordinates `AppDatabase` and all DAOs with the dynamic Retrofit client. It is the only repository
that depends on `AppDatabase` directly (for `db.withTransaction`).

#### Dynamic client construction

```kotlin
private fun buildService(baseUrl: String): BackupApiService {
    val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ ->
            if (src == null) JsonNull.INSTANCE else JsonPrimitive(src.toString())
        })
        .registerTypeAdapter(LocalDate::class.java, JsonDeserializer<LocalDate> { json, _, _ ->
            if (json.isJsonNull) null else LocalDate.parse(json.asString)
        })
        .create()
    return Retrofit.Builder()
        .baseUrl(normalizedUrl)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(BackupApiService::class.java)
}
```

The client is **recreated on every operation**: the user can change the URL in settings without
recreating the ViewModel.

#### Public Methods

```kotlin
suspend fun ping(baseUrl: String): Result<PingResponse>
suspend fun backup(baseUrl: String): Result<BackupResponse>          // sum of upserted
suspend fun restore(baseUrl: String): Result<Int>                    // sum of restored
```

All return `Result<T>` obtained with `runCatching { ... }`.

#### Backup flow

For each table:

1. `dao.backupData()` → `List<Entity>`.
2. `service.backup<Table>(TableBackupRequest(BuildConfig.VERSION_NAME, data))`.
3. `postTable(response)` → extracts `upsertedCount` or throws exception (`409` → "Payload version
   incompatible with server", other non-2xx → "Server error: <code>").

#### Restore flow

1. `service.restore<Table>(version)` for all tables.
2. `db.withTransaction { … }` with the following order:
    - **Deletion**: reminders → services → refuels → vehicles → types.
    - **Insertion**: types → vehicles → refuels → services → reminders (
      `OnConflictStrategy.REPLACE`).
3. Returns the sum of all list sizes.

The order is required because reminders/services logically reference `vehicles` and
`vehicle_service_types` (even though no `FOREIGN KEY`s are declared, the order avoids transient
inconsistent states during potential schema evolution).

---

## Dependency Map

```mermaid
flowchart TD
    AppDB[AppDatabase] --> VDao[VehicleDao]
    AppDB --> RDao[VehicleRefuelDao]
    AppDB --> SDao[VehicleServiceDao]
    AppDB --> TDao[VehicleServiceTypeDao]
    AppDB --> RmDao[VehicleServiceReminderDao]

    VDao --> VRepo[VehicleRepository]
    RDao --> RRepo[VehicleRefuelRepository]
    SDao --> SRepo[VehicleServiceRepository]
    TDao --> TRepo[VehicleServiceTypeRepository]
    RmDao --> RmRepo[VehicleServiceReminderRepository]

    AppDB --> BR[BackupRepository]
    VDao --> BR
    RDao --> BR
    SDao --> BR
    TDao --> BR
    RmDao --> BR
    API[BackupApiService] --> BR

    DS[(DataStore)] --> SDS[AppSettingsDataStore]

    VRepo --> VVM[VehicleViewModel]
    RRepo --> RVM[VehicleRefuelViewModel]
    VRepo --> RVM
    SRepo --> RVM
    SRepo --> SVM[VehicleServiceViewModel]
    VRepo --> SVM
    RRepo --> SVM
    TRepo --> TVM[VehicleServiceTypeViewModel]
    RmRepo --> RmVM[VehicleServiceReminderViewModel]
    AppDB --> RmVM
    SDS --> StgVM[SettingsViewModel]
    BR --> StgVM
```
