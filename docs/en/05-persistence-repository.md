# 05 — Persistence & Repository

> See also: [04 — Domain Models](04-domain-models.md) | [06 — Data Flow](06-data-flow.md) | [DB.md](../../DB.md)

## Room Overview

Room (≈ an Android library that generates type-safe SQLite code from Kotlin annotations, so you never write JDBC boilerplate) is the persistence layer. The database file is named `myvehicles.db` and lives in the app's private storage directory.

The single database class is `AppDatabase`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt, lines 93-116
@Database(entities = [Vehicle::class, VehicleRefuel::class, VehicleServiceType::class,
    VehicleService::class, VehicleServiceReminder::class], version = 5, exportSchema = false)
@TypeConverters(VehicleTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun vehicleDao(): VehicleDao
    abstract fun vehicleRefuelDao(): VehicleRefuelDao
    abstract fun vehicleServiceTypeDao(): VehicleServiceTypeDao
    abstract fun vehicleServiceDao(): VehicleServiceDao
    abstract fun vehicleServiceReminderDao(): VehicleServiceReminderDao

    companion object {
        @Volatile private var instance: AppDatabase? = null
        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) { /* double-checked singleton */ }
    }
}
```

`@Volatile` + `synchronized` implements a thread-safe singleton so only one database connection exists per process.

## Type Converters

Room stores only primitive SQLite types (TEXT, INTEGER, REAL, BLOB). `VehicleTypeConverters` handles the three non-primitive types used by the entities:

| Kotlin type | SQLite type | Conversion |
|-------------|------------|------------|
| `FuelType` (enum) | TEXT | `.name` / `FuelType.valueOf()` |
| `FuelUnit` (enum) | TEXT | `.name` / `FuelUnit.valueOf()` |
| `LocalDate` | INTEGER | `toEpochDay()` / `LocalDate.ofEpochDay()` |

`LocalDate` is stored as days elapsed since 1970-01-01, which makes date comparisons in SQL trivial (they reduce to integer comparisons).

## Migrations

The database started at schema version 1 (only `vehicles` table) and has grown to version 5 via four inline migrations. Each `Migration(from, to)` block contains raw DDL:

| Migration | Change |
|-----------|--------|
| 1 → 2 | Add `vehicle_refuels` table |
| 2 → 3 | Add `vehicle_service_types` table |
| 3 → 4 | Add `vehicle_services` table |
| 4 → 5 | Add `vehicle_service_reminders` table |

All migrations live in `AppDatabase.kt` alongside the database class. To add a new migration, define a new `Migration(5, 6)` object and pass it to `addMigrations(...)`.

## DAOs

A `@Dao` (≈ a Kotlin interface annotated so that Room generates the SQL execution code — you describe what you want, Room writes the JDBC equivalent) interface exists for each entity.

### Common Patterns Across All DAOs

| Method pattern | SQL | Conflict strategy |
|----------------|-----|-------------------|
| `insert(item)` | `INSERT` | `ABORT` (fails if duplicate PK) |
| `update(item)` | `UPDATE` | — |
| `delete(item)` | `DELETE` | — |
| `backupData()` | `SELECT *` | — |
| `deleteAll()` | `DELETE FROM <table>` | — |
| `insertAll(items)` | `INSERT` | `REPLACE` (used during restore) |

### `VehicleDao`

Notable methods beyond the common pattern:

- `getAllPaged()` → `PagingSource<Int, Vehicle>` (sorted by brand, model)
- `getAll()` → `Flow<List<Vehicle>>` (live list for dropdowns)
- `getById(id)` → `Vehicle?`

### `VehicleRefuelDao`

- `getAllPaged(vehicleId?)` — optional vehicle filter; `NULL` means all vehicles.
- `getMaxOdometerByVehicle()` → `Flow<List<VehicleMaxOdometer>>` — live aggregate.
- Report queries (snapshot `suspend` functions): `getAveragePriceByFuelUnit`, `getTotalSpendByVehicle`, `getMostExpensiveRefuel`, `getRefuelDates`, `getRefuelsWithOdometer`.

### `VehicleServiceDao`

- `getAllPaged(vehicleId?)` — same optional filter as refuels.
- `getLastServiceByVehicleAndType()` → `Flow<List<ServiceTypeLastService>>` — live; used by reminders.
- `getLastServiceByVehicleAndTypeSnapshot()` → `List<ServiceTypeLastService>` — one-shot; used by reports.
- Report queries: `getSpendByServiceType`, `getTotalSpendByVehicle`, `getMostExpensiveService`.

### `VehicleServiceTypeDao`

- No paging — service types are few enough to load entirely: `getAll()` → `Flow<List<VehicleServiceType>>`.

### `VehicleServiceReminderDao`

- `getAllPaged(vehicleId?)` — same optional vehicle filter.

## Paging 3

`PagingSource<Int, T>` (≈ an object that Room generates to load data in pages) is used for all lists that can grow long: vehicles, refuels, services, and reminders.

Repositories wrap the DAO source in a `Pager` (≈ the coordinator that requests pages from a `PagingSource` and emits a `Flow<PagingData<T>>`):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/VehicleRepository.kt, lines 11-12
fun getAllPaged(): Flow<PagingData<Vehicle>> =
    Pager(PagingConfig(pageSize = 7, initialLoadSize = 7)) { dao.getAllPaged() }.flow
```

Page size is 7 for all entity lists. `PagingData<T>` is consumed in Compose via `collectAsLazyPagingItems()` and rendered with a `LazyColumn` (≈ a vertically scrolling list that only composes items currently visible, analogous to `RecyclerView`).

`VehicleServiceTypeDao` does not use paging because service types are typically few (< 20) and are needed in full for form dropdowns.

## The 8 Repositories

| Repository | DAO(s) used | Notes |
|-----------|-------------|-------|
| `VehicleRepository` | `VehicleDao` | CRUD + `getAll()` live list + `getById()` |
| `VehicleRefuelRepository` | `VehicleRefuelDao` | CRUD + max-odometer lookup + count |
| `VehicleServiceRepository` | `VehicleServiceDao` | CRUD + max-odometer lookup + count |
| `VehicleServiceTypeRepository` | `VehicleServiceTypeDao` | CRUD only; no paging |
| `VehicleServiceReminderRepository` | `VehicleServiceReminderDao` | CRUD + count |
| `RefuelReportsRepository` | `VehicleRefuelDao` | Computed reports: cost/km, consumption, spend, interval |
| `ServiceReportsRepository` | `VehicleServiceDao` | Computed reports: spend by type, last service, most expensive |
| `BackupRepository` | All five DAOs + `AppDatabase` | Builds Retrofit, orchestrates backup/restore transactions |

`RefuelReportsRepository` and `ServiceReportsRepository` do in-memory computation (e.g. `zipWithNext` to compute km deltas between refuels) on top of snapshot queries.

`BackupRepository` is the most complex: it constructs a Retrofit instance on every call (using the URL from settings), registers a custom `Gson TypeAdapter` (≈ a class that tells Gson how to serialize/deserialize a type it cannot handle natively) for `LocalDate`, and wraps the entire restore import in a `db.withTransaction` block so that either all tables are replaced or none.
