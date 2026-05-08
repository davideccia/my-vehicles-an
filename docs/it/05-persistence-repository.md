# 05 — Persistenza & Repository

> Vedi anche: [04 — Modelli di dominio](04-domain-models.md), [06 — Flusso dei dati](06-data-flow.md), [`DB.md`](../../DB.md).

Lo stack di persistenza è **Room** sopra **SQLite**, paginato con **Paging 3** e wrappato da
repository scritti a mano. Niente cache ORM, niente DI framework, niente FK constraint — tutte
semplificazioni intenzionali.

## `AppDatabase`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt, righe 93-117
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

Note:

- `companion object` (≈ il contesto "statico" di una classe Kotlin, simile ai `static` Java)
  ospita il singleton. Il *double-checked locking* lo rende thread-safe.
- Il DB è chiamato `myvehicles.db` e aperto sul context di applicazione, quindi vive quanto il
  processo.
- Lo schema è alla **versione 5**. Aggiungere un'entità o una colonna richiede di bumpare la
  versione e aggiungere un `Migration(N, N+1)` accanto agli altri quattro (righe 21-91).
- `exportSchema = false` evita di scrivere lo schema in JSON — coerente con il fatto che le
  migrazioni non sono testate.

> CLAUDE.md afferma che lo schema è alla versione 8; nel codice è alla 5. Fidarsi del codice.

## DAO

I cinque DAO stanno in `data/local/dao/`. Ognuno è una `interface` Kotlin annotata con `@Dao`;
Room genera l'implementazione a build-time. Condividono un piccolo vocabolario:

| Annotation | Effetto |
|------------|---------|
| `@Insert(onConflict = OnConflictStrategy.ABORT)` | Insert semplice — i duplicati lanciano. |
| `@Insert(onConflict = OnConflictStrategy.REPLACE)` | Insert massivo usato dal `restore()`. |
| `@Update` / `@Delete` | Match per chiave primaria. |
| `@Query("…")` | SQL scritta a mano; tipi controllati a compile-time. |

Tre forme di ritorno usate:

- `suspend fun … : T` — read/write una tantum, esegue su dispatcher IO (Coroutines, ≈ async/await
  sulla JVM).
- `Flow<T>` — stream osservabile che ri-emette quando le tabelle cambiano (≈ subscription SQL,
  simile a un `Observable` RxJava).
- `PagingSource<Int, T>` — alimenta Paging 3; carica le pagine on-demand mentre la UI scrolla.

Esempio — `VehicleRefuelDao` mescola tutto e tre più diverse proiezioni report:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/dao/VehicleRefuelDao.kt, righe 18-40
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

L'idioma `(:vehicleId IS NULL OR vehicle_id = :vehicleId)` è usato ovunque per rendere le query
opzionalmente filtrabili passando `null`.

### Metodi DAO bulk dedicati al backup/restore

Ogni DAO entità espone anche:

- `suspend fun backupData(): List<T>` — dump completo, usato da `BackupRepository.backup()`.
- `suspend fun deleteAll()` — truncate, usato all'inizio del `restore()`.
- `suspend fun insertAll(items: List<T>)` con `REPLACE` — usato alla fine del `restore()`.

## Repository

I repository stanno tra DAO e ViewModel. La maggior parte sono passa-passa; il loro valore è (a)
incartare le `PagingSource` in un `Pager` e (b) dare al resto del codice un punto unico in cui
sostituire le sorgenti dati.

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/VehicleRepository.kt, righe 10-20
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

La page size è scelta repository per repository (es. `7` per i veicoli, più grande per
rifornimenti e manutenzioni).

### Inventario repository

| Repository | DAO incartati | Metodi notevoli |
|------------|---------------|-----------------|
| `VehicleRepository` | `VehicleDao` | `getAllPaged()`, `getAll()`, CRUD |
| `VehicleRefuelRepository` | `VehicleRefuelDao` | `getAllPaged(vehicleId?)` filtrato, `countByVehicleId()` |
| `VehicleServiceRepository` | `VehicleServiceDao` | lista filtrata, proiezione max odometro |
| `VehicleServiceTypeRepository` | `VehicleServiceTypeDao` | `Flow` lista completa, CRUD |
| `VehicleServiceReminderRepository` | `VehicleServiceReminderDao` + DAO fratelli | promemoria + proiezioni necessarie alla UI |
| `RefuelReportsRepository` | query report `VehicleRefuelDao` | KPI e grafici |
| `ServiceReportsRepository` | query report `VehicleServiceDao` | totali manutenzione |
| `BackupRepository` | tutti i 5 DAO + `BackupApiService` | trattato in [09 — Integrazioni esterne](09-external-integrations.md) |

## Threading

I metodi DAO `suspend` di Room dispatchano automaticamente su IO. I repository li ri-espongono,
quindi non serve cambiare thread. I ViewModel lanciano in `viewModelScope` (≈ scope di coroutine
legato alla vita del ViewModel, cancellato quando il ViewModel viene distrutto).

Le chiamate di `BackupRepository` forzano `Dispatchers.IO` dal ViewModel — vedi
`SettingsViewModel` righe 146, 160, 181, 233, 277.

## Il restore è transazionale

`BackupRepository.restore()` incarta truncate-and-reload in `db.withTransaction { … }`
(`BackupRepository.kt:68-80`) per garantire che un import fallito non lasci l'utente con un DB
vuoto. Vedi [09 — Integrazioni esterne](09-external-integrations.md) per il razionale dell'ordinamento.
