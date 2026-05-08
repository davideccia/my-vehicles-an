# 05 — Persistenza e Repository

> Vedi anche: [04 — Modelli di Dominio](04-domain-models.md), [06 — Flusso dei Dati](06-data-flow.md), [`DB.md`](../../DB.md).

Lo stack di persistenza si basa su **Room** sopra **SQLite**, paginato con **Paging 3** e
incapsulato da repository scritti a mano. Non c'è cache ORM, non c'è framework di DI, non ci sono
vincoli di chiave esterna: tutte semplificazioni volute.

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

Note:

- Il `companion object` (l'equivalente Kotlin del contesto statico di una classe, simile ai membri
  `static` in Java) custodisce il singleton. Il *double-checked locking* mantiene `getInstance`
  thread-safe.
- Il database si chiama `myvehicles.db` ed è aperto sull'application context, quindi vive quanto
  il processo.
- Lo schema è attualmente alla **versione 5**. Aggiungere una nuova entità o colonna richiede di
  incrementare il numero di versione e di aggiungere un oggetto `Migration(N, N+1)` accanto ai
  quattro già presenti (righe 21-91).
- `exportSchema = false` evita di scrivere il dump JSON dello schema in una cartella: scelta
  appropriata per un'app che non testa le migrazioni con unit test.

## DAO

I cinque DAO si trovano in `data/local/dao/`. Ognuno è un `interface` Kotlin annotato con `@Dao`:
Room ne genera l'implementazione a tempo di build. Condividono un piccolo vocabolario:

| Annotazione | Effetto |
|------------|--------|
| `@Insert(onConflict = OnConflictStrategy.ABORT)` | Insert semplice — i duplicati lanciano eccezione. |
| `@Insert(onConflict = OnConflictStrategy.REPLACE)` | Insert in blocco usato da `restore()`. |
| `@Update` / `@Delete` | Match sulla chiave primaria. |
| `@Query("…")` | SQL scritto a mano; i tipi sono verificati a tempo di compilazione. |

Vengono utilizzate tre forme di ritorno:

- `suspend fun … : T` — letture/scritture one-shot, eseguite sul dispatcher IO (Coroutines,
  l'analogo di async/await sulla JVM).
- `Flow<T>` — stream osservabile che ri-emette valori quando le tabelle sottostanti cambiano
  (concettualmente una sottoscrizione SQL, simile a un `Observable` di RxJava).
- `PagingSource<Int, T>` — alimenta la libreria Paging 3 caricando le pagine pigramente mentre la
  UI scorre.

Esempio — `VehicleRefuelDao` mescola tutti e tre i casi più alcune proiezioni per i report:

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

L'idioma `(:vehicleId IS NULL OR vehicle_id = :vehicleId)` è usato ovunque per rendere le query
filtrabili in modo opzionale passando `null`.

### Metodi DAO bulk riservati al backup/restore

Ogni DAO di entità espone inoltre:

- `suspend fun backupData(): List<T>` — dump completo della tabella, usato da
  `BackupRepository.backup()`.
- `suspend fun deleteAll()` — truncate della tabella, usato all'inizio di `restore()`.
- `suspend fun insertAll(items: List<T>)` con conflitto `REPLACE` — usato alla fine di
  `restore()`.

## Repository

I repository stanno tra i DAO e i ViewModel. La maggior parte sono semplici pass-through; il loro
valore è (a) avvolgere le chiamate `PagingSource` in un `Pager` e (b) offrire al resto del codice
un unico punto in cui sostituire la fonte dati.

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

Le dimensioni di pagina sono scelte per repository (ad esempio `7` per i veicoli, valori più
grandi per rifornimenti e interventi).

### Inventario dei repository

| Repository | DAO incapsulati | Metodi degni di nota |
|------------|---------------|-----------------|
| `VehicleRepository` | `VehicleDao` | `getAllPaged()`, `getAll()`, CRUD |
| `VehicleRefuelRepository` | `VehicleRefuelDao` | `getAllPaged(vehicleId?)` filtrato, `countByVehicleId()` |
| `VehicleServiceRepository` | `VehicleServiceDao` | lista filtrata, proiezione del massimo dell'odometro |
| `VehicleServiceTypeRepository` | `VehicleServiceTypeDao` | `Flow` con la lista completa, CRUD |
| `VehicleServiceReminderRepository` | `VehicleServiceReminderDao` + DAO correlati | reminder e proiezioni richieste dalla UI |
| `RefuelReportsRepository` | query di report di `VehicleRefuelDao` | KPI e grafici |
| `ServiceReportsRepository` | query di report di `VehicleServiceDao` | totali sugli interventi |
| `BackupRepository` | tutti e cinque i DAO + `BackupApiService` | trattato in [09 — Integrazioni Esterne](09-external-integrations.md) |

## Threading

I metodi `suspend` dei DAO di Room vengono dispatchati automaticamente sul context IO. I
repository si limitano a riesporli, quindi non serve alcun ulteriore cambio di thread. I ViewModel
lanciano il proprio lavoro su `viewModelScope` (uno scope di coroutine legato al ciclo di vita del
ViewModel, che viene cancellato quando il ViewModel viene rilasciato).

Le chiamate di `BackupRepository` forzano `Dispatchers.IO` dal ViewModel — vedi
`SettingsViewModel` alle righe 146, 160, 181, 233, 277.

## Il restore è transazionale

`BackupRepository.restore()` racchiude la sequenza truncate + insert in `db.withTransaction { … }`
(`BackupRepository.kt:68-80`), in modo che un import fallito non possa lasciare l'utente con un
database vuoto. Vedi [09 — Integrazioni Esterne](09-external-integrations.md) per la motivazione
completa dell'ordinamento.