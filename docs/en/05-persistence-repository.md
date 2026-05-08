# 05 — Persistence & Repositories

> See also: [04 — Domain Models](04-domain-models.md), [06 — Data Flow](06-data-flow.md), [`DB.md`](../../DB.md).

The persistence stack is **Room** on top of **SQLite**, paginated with **Paging 3**, and wrapped
by hand-written repositories. There is no ORM cache, no DI framework, and no FK constraints — all
intentional simplifications.

## `AppDatabase`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt, lines 93-117
@Database(entities = [Vehicle::class, VehicleRefuel::class, VehicleServiceType::class,
                      VehicleService::class, VehicleServiceReminder::class],
          version = 5, exportSchema = false)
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
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext,
                    AppDatabase::class.java, "myvehicles.db")
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5)
                    .build()
                    .also { instance = it }
            }
    }
}
```

Notes:

- `companion object` (≈ a Kotlin class's static context, similar to Java `static` members) holds
  the singleton. Double-checked locking keeps `getInstance` thread-safe.
- The DB is named `myvehicles.db` and opened against the application context, so its lifetime
  matches the process.
- Schema is currently at **version 5**. Adding a new entity or column requires bumping the
  version and adding a `Migration(N, N+1)` object alongside the existing four (lines 21-91).
- `exportSchema = false` skips writing the JSON schema dump to a folder — appropriate for an app
  that does not unit-test its migrations.

> CLAUDE.md states the schema is at version 8; the actual code is version 5. Trust the code.

## DAOs

The five DAOs live in `data/local/dao/`. Each one is a Kotlin `interface` annotated with `@Dao`;
Room generates the implementation at build time. They share a small vocabulary:

| Annotation | Effect |
|------------|--------|
| `@Insert(onConflict = OnConflictStrategy.ABORT)` | Plain insert — duplicates throw. |
| `@Insert(onConflict = OnConflictStrategy.REPLACE)` | Bulk insert used by `restore()`. |
| `@Update` / `@Delete` | Match on primary key. |
| `@Query("…")` | Hand-written SQL; types are checked at compile time. |

Three return shapes are used:

- `suspend fun … : T` — one-shot reads/writes, runs on the IO dispatcher (Coroutines, ≈ async/await
  on the JVM).
- `Flow<T>` — observable stream that re-emits when the underlying tables change (≈ a SQL
  subscription, similar to RxJava `Observable`).
- `PagingSource<Int, T>` — feeds the Paging 3 library; loads pages lazily as the UI scrolls.

Example — `VehicleRefuelDao` mixes all three plus several reports projections:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/dao/VehicleRefuelDao.kt, lines 18-40
@Dao
interface VehicleRefuelDao {
    @Query("SELECT * FROM vehicle_refuels WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId) ORDER BY date DESC")
    fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleRefuel>

    @Insert(onConflict = OnConflictStrategy.ABORT) suspend fun insert(refuel: VehicleRefuel)
    @Update suspend fun update(refuel: VehicleRefuel)
    @Delete suspend fun delete(refuel: VehicleRefuel)

    @Query("SELECT COUNT(*) FROM vehicle_refuels WHERE vehicle_id = :vehicleId")
    suspend fun countByVehicleId(vehicleId: String): Int

    @Query("SELECT vehicle_id AS vehicleId, MAX(odometer) AS maxOdometer FROM vehicle_refuels WHERE odometer IS NOT NULL GROUP BY vehicle_id")
    fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>
    ...
}
```

The `(:vehicleId IS NULL OR vehicle_id = :vehicleId)` idiom is used throughout to make queries
optionally filterable by passing `null`.

### Bulk DAO methods reserved for backup/restore

Each entity DAO also exposes:

- `suspend fun backupData(): List<T>` — full table dump, used by `BackupRepository.backup()`.
- `suspend fun deleteAll()` — table truncate, used at the start of `restore()`.
- `suspend fun insertAll(items: List<T>)` with `REPLACE` conflict — used at the end of `restore()`.

## Repositories

Repositories sit between the DAOs and the ViewModels. Most are thin pass-throughs; their value is
that they (a) wrap `PagingSource` calls in a `Pager` and (b) give the rest of the code one place
to swap data sources.

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/VehicleRepository.kt, lines 10-20
class VehicleRepository(private val dao: VehicleDao) {
    fun getAllPaged(): Flow<PagingData<Vehicle>> =
        Pager(PagingConfig(pageSize = 7, initialLoadSize = 7)) { dao.getAllPaged() }.flow

    fun getAll(): Flow<List<Vehicle>> = dao.getAll()
    suspend fun getById(id: String): Vehicle? = dao.getById(id)
    suspend fun insert(vehicle: Vehicle) = dao.insert(vehicle)
    suspend fun update(vehicle: Vehicle) = dao.update(vehicle)
    suspend fun delete(vehicle: Vehicle) = dao.delete(vehicle)
}
```

Page sizes are chosen per repository (e.g. `7` for vehicles, larger for refuels and services).

### Repository inventory

| Repository | DAO(s) wrapped | Notable methods |
|------------|---------------|-----------------|
| `VehicleRepository` | `VehicleDao` | `getAllPaged()`, `getAll()`, CRUD |
| `VehicleRefuelRepository` | `VehicleRefuelDao` | filtered `getAllPaged(vehicleId?)`, `countByVehicleId()` |
| `VehicleServiceRepository` | `VehicleServiceDao` | filtered list, max-odometer projection |
| `VehicleServiceTypeRepository` | `VehicleServiceTypeDao` | full-list `Flow`, CRUD |
| `VehicleServiceReminderRepository` | `VehicleServiceReminderDao` + sibling DAOs | reminders + projections needed by the UI |
| `RefuelReportsRepository` | `VehicleRefuelDao` reports queries | KPIs and charts |
| `ServiceReportsRepository` | `VehicleServiceDao` reports queries | service totals |
| `BackupRepository` | All five DAOs + `BackupApiService` | covered in [09 — External Integrations](09-external-integrations.md) |

## Threading

Room's `suspend` DAO methods automatically dispatch to the IO context. The repositories simply
re-expose them, so no extra thread switching is needed. ViewModels launch their work on
`viewModelScope` (≈ a coroutine scope tied to the ViewModel's lifecycle that is cancelled when
the ViewModel is cleared).

`BackupRepository` calls force `Dispatchers.IO` from the ViewModel — see `SettingsViewModel`
lines 146, 160, 181, 233, 277.

## Restore is transactional

`BackupRepository.restore()` wraps the truncate-then-insert sequence in `db.withTransaction { … }`
(`BackupRepository.kt:68-80`) so a failed import cannot leave the user with an empty database. See
[09 — External Integrations](09-external-integrations.md) for the full ordering rationale.
