# 06 — Repository, DAO e datasource

> Vedi
>
anche: [03 — Flusso dati](03-flusso-dati.md), [07 — Modelli](07-modelli-dominio.md), [05 — ViewModel](05-viewmodels.md).

Il layer dati è organizzato in tre famiglie:

1. **Persistenza locale**: Room (`data/local/`) + DataStore (`data/preferences/`).
2. **Networking**: Retrofit + Gson (`data/remote/` + `data/repository/BackupRepository.kt`).
3. **Repository di dominio**: avvolgono i DAO per i ViewModel (`data/repository/`).

---

## Database Room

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

- **Nome file DB**: `myvehicles.db`.
- **Singleton manuale** (`@Volatile var instance` + `synchronized`).
- `exportSchema = false` per evitare la cartella `schemas/`.
- Migrazioni inline: `MIGRATION_1_2 → MIGRATION_4_5` registrate via `addMigrations(...)`.

> **Nota**: il file `CLAUDE.md` cita "schema version 8". Lo stato corrente del codice è
`version = 5` con quattro migrazioni; la documentazione qui rispecchia il sorgente attuale.

### Migrazioni (riassunto)

| Da → A | Effetto                                   |
|--------|-------------------------------------------|
| 1→2    | Crea tabella `vehicle_refuels`.           |
| 2→3    | Crea tabella `vehicle_service_types`.     |
| 3→4    | Crea tabella `vehicle_services`.          |
| 4→5    | Crea tabella `vehicle_service_reminders`. |

Tutte usano `CREATE TABLE IF NOT EXISTS …` con la chiave primaria `id TEXT NOT NULL`.

### `VehicleTypeConverters`

**File**: `data/local/VehicleTypeConverters.kt`

| `@TypeConverter`                        | Conversione                       |
|-----------------------------------------|-----------------------------------|
| `fuelTypeToString` / `stringToFuelType` | `FuelType` ↔ `String` (nome enum) |
| `fuelUnitToString` / `stringToFuelUnit` | `FuelUnit` ↔ `String`             |
| `localDateToLong` / `longToLocalDate`   | `LocalDate?` ↔ epoch day `Long?`  |

---

## DAO

Tutti i DAO sono `interface` annotate `@Dao`. Riassunto delle responsabilità.

### `VehicleDao`

**File**: `data/local/dao/VehicleDao.kt`

- `getAllPaged(): PagingSource<Int, Vehicle>` ordinato per `brand, model`.
- `getAll(): Flow<List<Vehicle>>` per i dropdown.
- `insert / update / delete` con `OnConflictStrategy.ABORT`.
- `getById(id)`.
- `backupData()` / `deleteAll()` / `insertAll(items, REPLACE)` per backup-restore.

### `VehicleRefuelDao`

**File**: `data/local/dao/VehicleRefuelDao.kt`

- `getAllPaged(vehicleId: String?)` con filtro nullable:
  `WHERE :vehicleId IS NULL OR vehicle_id = :vehicleId ORDER BY date DESC`.
- `countByVehicleId(vid)`.
- `getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>>` — aggregato live.
- `getMaxOdometerForVehicle(vid): Long?` — `suspend`, usato dal ViewModel per la validazione.
- backup/restore standard.

### `VehicleServiceDao`

**File**: `data/local/dao/VehicleServiceDao.kt`

Oltre alle CRUD e al pattern del refuel:

- `getLastServiceByVehicleAndType(): Flow<List<ServiceTypeLastService>>` — query con sub-select su
  `MAX(date)` per ottenere l'ultimo intervento di ciascuna coppia (veicolo, tipo). È il dato che
  alimenta la UI dei promemoria.

### `VehicleServiceTypeDao`

**File**: `data/local/dao/VehicleServiceTypeDao.kt`

- Solo `getAll()` come `Flow<List<VehicleServiceType>>` (non c'è paginazione: si presume cardinalità
  bassa).
- `insert / update / delete`, `backupData / deleteAll / insertAll`.

### `VehicleServiceReminderDao`

**File**: `data/local/dao/VehicleServiceReminderDao.kt`

- `getAllPaged(vid?)`, `countByVehicleId(vid)`.
- `insert / update / delete`, backup/restore standard.

---

## Repository di dominio

Tutti i repository sono `class` con costruttore primario che accetta il rispettivo DAO. Wrappano
`Pager(PagingConfig(pageSize = 20))` per esporre `Flow<PagingData<…>>`.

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

**File**: `data/repository/VehicleServiceRepository.kt` — speculare al precedente.

### `VehicleServiceTypeRepository`

**File**: `data/repository/VehicleServiceTypeRepository.kt`

Espone `getAll()` (non paginato), e `insert / update / delete`.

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
    suspend fun setColorSeed(seed: Int?)        // remove(Keys.COLOR_SEED) se null
    suspend fun setDateFormat(format: String)
    suspend fun setCurrency(currency: String)
    suspend fun setBackupAgentUrl(url: String)
}
```

I valori di default sono incorporati nel mapping (`?: ""`, `?: "d/m/Y"`, `?: "EUR"`).

---

## Networking — backup HTTP

### `BackupApiService`

**File**: `data/remote/BackupApiService.kt`

Interfaccia Retrofit con:

- `GET ping`
- `POST backup/<table>` con `@Body TableBackupRequest`
- `GET backup/<table>?version=<x>` per il restore

Le tabelle coperte sono cinque: `vehicles`, `vehicle_refuels`, `vehicle_services`,
`vehicle_service_types`, `vehicle_service_reminders`. Ogni endpoint restituisce `Response<…>` per
consentire l'ispezione dei codici HTTP (in particolare 409).

### DTO

**File**: `data/remote/BackupRequest.kt` / `PingResponse.kt`

```kotlin
data class TableBackupRequest(val version: String, val data: List<Any>)
data class BackupResponse(@SerializedName("upsertedCount") val upsertedCount: Int)
data class RestoreTableResponse<T>(val data: List<T>)
data class PingResponse(val status: String, val timestamp: String)
```

### `BackupRepository`

**File**: `data/repository/BackupRepository.kt`

Coordina `AppDatabase` e tutti i DAO con il client Retrofit dinamico. È l'unico repository che
dipende dal `AppDatabase` direttamente (per `db.withTransaction`).

#### Costruzione client dinamica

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

Il client viene **ricreato a ogni operazione**: l'utente può cambiare URL nelle impostazioni senza
ricreare il ViewModel.

#### Metodi pubblici

```kotlin
suspend fun ping(baseUrl: String): Result<PingResponse>
suspend fun backup(baseUrl: String): Result<BackupResponse>          // somma degli upserted
suspend fun restore(baseUrl: String): Result<Int>                    // somma dei restored
```

Tutti restituiscono `Result<T>` ottenuto con `runCatching { ... }`.

#### Flusso di backup

Per ciascuna tabella:

1. `dao.backupData()` → `List<Entity>`.
2. `service.backup<Table>(TableBackupRequest(BuildConfig.VERSION_NAME, data))`.
3. `postTable(response)` → estrae `upsertedCount` o lancia eccezione (`409` → "Versione payload non
   compatibile con il server", altri non-2xx → "Errore server: <code>").

#### Flusso di restore

1. `service.restore<Table>(version)` per tutte le tabelle.
2. `db.withTransaction { … }` con l'ordine:
    - **Cancellazione**: reminders → services → refuels → vehicles → types.
    - **Inserimento**: types → vehicles → refuels → services → reminders (
      `OnConflictStrategy.REPLACE`).
3. Restituisce la somma delle dimensioni di tutte le liste.

L'ordine è obbligato perché reminders/services puntano logicamente a `vehicles` e
`vehicle_service_types` (anche se non ci sono FOREIGN KEY dichiarate, l'ordine evita stati
transitori inconsistenti durante una potenziale evoluzione dello schema).

---

## Mappa dipendenze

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
