# 05 — Persistenza e Repository

> Vedi anche: [04 — Modelli di Dominio](04-domain-models.md) | [06 — Flusso dei Dati](06-data-flow.md) | [DB.md](../../DB.md)

## Panoramica su Room

Room (≈ una libreria Android che genera codice SQLite type-safe a partire da annotazioni Kotlin, eliminando il boilerplate JDBC) è lo strato di persistenza. Il file di database si chiama `myvehicles.db` e risiede nella directory privata dell'app.

L'unica classe database è `AppDatabase`:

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
            instance ?: synchronized(this) { /* singleton con double-checked locking */ }
    }
}
```

`@Volatile` + `synchronized` implementa un singleton thread-safe, garantendo che esista una sola connessione al database per processo.

## Convertitori di Tipo

Room gestisce solo tipi SQLite primitivi (TEXT, INTEGER, REAL, BLOB). `VehicleTypeConverters` si occupa dei tre tipi non primitivi usati dalle entity:

| Tipo Kotlin | Tipo SQLite | Conversione |
|-------------|------------|-------------|
| `FuelType` (enum) | TEXT | `.name` / `FuelType.valueOf()` |
| `FuelUnit` (enum) | TEXT | `.name` / `FuelUnit.valueOf()` |
| `LocalDate` | INTEGER | `toEpochDay()` / `LocalDate.ofEpochDay()` |

`LocalDate` viene memorizzato come giorni trascorsi dal 1970-01-01, il che rende i confronti di date in SQL banali (si riducono a confronti tra interi).

## Migrazioni

Il database ha iniziato dalla versione 1 (solo tabella `vehicles`) e è cresciuto fino alla versione 5 tramite quattro migrazioni inline. Ogni blocco `Migration(da, a)` contiene DDL grezzo:

| Migrazione | Modifica |
|-----------|---------|
| 1 → 2 | Aggiunge la tabella `vehicle_refuels` |
| 2 → 3 | Aggiunge la tabella `vehicle_service_types` |
| 3 → 4 | Aggiunge la tabella `vehicle_services` |
| 4 → 5 | Aggiunge la tabella `vehicle_service_reminders` |

Tutte le migrazioni risiedono in `AppDatabase.kt` accanto alla classe database. Per aggiungere una nuova migrazione, definire un oggetto `Migration(5, 6)` e passarlo a `addMigrations(...)`.

## DAO

Un'interfaccia `@Dao` (≈ un'interfaccia Kotlin annotata in modo che Room generi il codice di esecuzione SQL — si descrive cosa si vuole, Room scrive l'equivalente JDBC) esiste per ogni entity.

### Pattern Comuni a Tutti i DAO

| Pattern del metodo | SQL | Strategia in caso di conflitto |
|--------------------|-----|-------------------------------|
| `insert(item)` | `INSERT` | `ABORT` (fallisce se PK duplicata) |
| `update(item)` | `UPDATE` | — |
| `delete(item)` | `DELETE` | — |
| `backupData()` | `SELECT *` | — |
| `deleteAll()` | `DELETE FROM <tabella>` | — |
| `insertAll(items)` | `INSERT` | `REPLACE` (usato durante il ripristino) |

### `VehicleDao`

Metodi aggiuntivi rispetto al pattern comune:

- `getAllPaged()` → `PagingSource<Int, Vehicle>` (ordinato per brand, model)
- `getAll()` → `Flow<List<Vehicle>>` (lista live per i menu a tendina)
- `getById(id)` → `Vehicle?`

### `VehicleRefuelDao`

- `getAllPaged(vehicleId?)` — filtro veicolo opzionale; `NULL` significa tutti i veicoli.
- `getMaxOdometerByVehicle()` → `Flow<List<VehicleMaxOdometer>>` — aggregato live.
- Query di report (funzioni `suspend` snapshot): `getAveragePriceByFuelUnit`, `getTotalSpendByVehicle`, `getMostExpensiveRefuel`, `getRefuelDates`, `getRefuelsWithOdometer`.

### `VehicleServiceDao`

- `getAllPaged(vehicleId?)` — stesso filtro opzionale dei rifornimenti.
- `getLastServiceByVehicleAndType()` → `Flow<List<ServiceTypeLastService>>` — live; usato dai promemoria.
- `getLastServiceByVehicleAndTypeSnapshot()` → `List<ServiceTypeLastService>` — one-shot; usato dai rapporti.
- Query di report: `getSpendByServiceType`, `getTotalSpendByVehicle`, `getMostExpensiveService`.

### `VehicleServiceTypeDao`

- Nessuna paginazione — i tipi di servizio sono pochi e vengono caricati per intero: `getAll()` → `Flow<List<VehicleServiceType>>`.

### `VehicleServiceReminderDao`

- `getAllPaged(vehicleId?)` — stesso filtro veicolo opzionale.

## Paging 3

`PagingSource<Int, T>` (≈ un oggetto generato da Room per caricare i dati in pagine) viene usato per tutti gli elenchi che possono crescere a lungo: veicoli, rifornimenti, servizi e promemoria.

I repository avvolgono la sorgente DAO in un `Pager` (≈ il coordinatore che richiede pagine da un `PagingSource` ed emette un `Flow<PagingData<T>>`):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/VehicleRepository.kt, lines 11-12
fun getAllPaged(): Flow<PagingData<Vehicle>> =
    Pager(PagingConfig(pageSize = 7, initialLoadSize = 7)) { dao.getAllPaged() }.flow
```

La dimensione della pagina è 7 per tutti gli elenchi di entity. `PagingData<T>` viene consumato in Compose tramite `collectAsLazyPagingItems()` e reso con una `LazyColumn` (≈ un elenco a scorrimento verticale che compone solo gli elementi visibili, analogo a `RecyclerView`).

`VehicleServiceTypeDao` non usa la paginazione perché i tipi di servizio sono generalmente pochi (< 20) e sono necessari per intero nei menu a tendina dei form.

## Gli 8 Repository

| Repository | DAO utilizzati | Note |
|-----------|---------------|------|
| `VehicleRepository` | `VehicleDao` | CRUD + lista live `getAll()` + `getById()` |
| `VehicleRefuelRepository` | `VehicleRefuelDao` | CRUD + ricerca odometro massimo + conteggio |
| `VehicleServiceRepository` | `VehicleServiceDao` | CRUD + ricerca odometro massimo + conteggio |
| `VehicleServiceTypeRepository` | `VehicleServiceTypeDao` | Solo CRUD; nessuna paginazione |
| `VehicleServiceReminderRepository` | `VehicleServiceReminderDao` | CRUD + conteggio |
| `RefuelReportsRepository` | `VehicleRefuelDao` | Rapporti calcolati: costo/km, consumo, spesa, intervallo |
| `ServiceReportsRepository` | `VehicleServiceDao` | Rapporti calcolati: spesa per tipo, ultimo servizio, più costoso |
| `BackupRepository` | Tutti e cinque i DAO + `AppDatabase` | Costruisce Retrofit, orchestra le transazioni backup/ripristino |

`RefuelReportsRepository` e `ServiceReportsRepository` eseguono calcoli in memoria (es. `zipWithNext` per calcolare i delta km tra i rifornimenti) sui risultati di query snapshot.

`BackupRepository` è il più complesso: costruisce un'istanza Retrofit a ogni chiamata (usando l'URL dalle impostazioni), registra un `Gson TypeAdapter` (≈ una classe che insegna a Gson come serializzare/deserializzare un tipo che non sa gestire nativamente) per `LocalDate`, e avvolge l'intero import di ripristino in un blocco `db.withTransaction` in modo che o tutte le tabelle vengano rimpiazzate o nessuna.
