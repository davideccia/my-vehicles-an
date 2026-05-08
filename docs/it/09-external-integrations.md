# 09 — Integrazioni Esterne

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md), [08 — ViewModel](08-viewmodels.md), [10 — Configurazione e Impostazioni](10-configuration-env.md).

L'app dialoga con **un solo** sistema esterno: un *backup agent self-hosted* il cui URL viene
configurato dall'utente nelle *Impostazioni*. Non c'è analytics, non c'è crash reporter, non c'è
provider di autenticazione. Se l'URL è vuoto, la funzionalità di backup è silenziosamente
disabilitata.

## L'interfaccia Retrofit

Retrofit (un client HTTP tipizzato; gli endpoint si descrivono come interfaccia e Retrofit ne
genera l'implementazione) sta dietro a `BackupApiService`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/remote/BackupApiService.kt, lines 14-50
interface BackupApiService {
    @GET("ping")            suspend fun ping(): PingResponse
    @GET("dashboard/stats") suspend fun dashboardStats(): DashboardStatsResponse

    @POST("backup/vehicles")                 suspend fun backupVehicles(@Body request: TableBackupRequest): Response<BackupResponse>
    @POST("backup/vehicle_refuels")          suspend fun backupVehicleRefuels(...): Response<BackupResponse>
    @POST("backup/vehicle_services")         suspend fun backupVehicleServices(...): Response<BackupResponse>
    @POST("backup/vehicle_service_types")    suspend fun backupVehicleServiceTypes(...): Response<BackupResponse>
    @POST("backup/vehicle_service_reminders")suspend fun backupVehicleServiceReminders(...): Response<BackupResponse>

    @GET("backup/vehicles")                  suspend fun restoreVehicles(@Query("version") version: String): Response<RestoreTableResponse<Vehicle>>
    @GET("backup/vehicle_refuels")           suspend fun restoreVehicleRefuels(...): Response<RestoreTableResponse<VehicleRefuel>>
    @GET("backup/vehicle_services")          suspend fun restoreVehicleServices(...): Response<RestoreTableResponse<VehicleService>>
    @GET("backup/vehicle_service_types")     suspend fun restoreVehicleServiceTypes(...): Response<RestoreTableResponse<VehicleServiceType>>
    @GET("backup/vehicle_service_reminders") suspend fun restoreVehicleServiceReminders(...): Response<RestoreTableResponse<VehicleServiceReminder>>
}
```

`suspend fun` (l'analogo di una funzione async) consente a Retrofit di sospendere la coroutine
chiamante fino all'arrivo della risposta HTTP, senza acrobazie con i callback.

### Riepilogo degli endpoint

| Verbo | Path | Scopo |
|------|------|---------|
| GET | `/ping` | Health check; ritorna `{ timestamp }`. Obbligatorio prima di ogni backup/restore. |
| GET | `/dashboard/stats` | Recupera uno snapshot `DashboardStatsData` mostrato in *Impostazioni*. |
| POST | `/backup/<table>` | Invia il dump completo di una tabella in JSON. Richiesta: `{ version, items: [...] }`. Risposta: `{ upsertedCount }`. |
| GET | `/backup/<table>?version=<v>` | Scarica il dump completo di una tabella. Risposta: `{ data: [...] }`. |

Le cinque tabelle sono: `vehicles`, `vehicle_refuels`, `vehicle_services`,
`vehicle_service_types`, `vehicle_service_reminders`.

## L'istanza Retrofit viene costruita per ogni chiamata

`BackupRepository.buildService` (righe 101-126) costruisce un nuovo `Retrofit` per ogni chiamata
all'API, perché la base URL e l'API key possono cambiare in qualsiasi momento dalle
*Impostazioni*:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, lines 101-126
private fun buildService(baseUrl: String, apiKey: String): BackupApiService {
    val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
    val gson = GsonBuilder()
        .registerTypeAdapter(LocalDate::class.java, JsonSerializer<LocalDate> { src, _, _ ->
            if (src == null) JsonNull.INSTANCE else JsonPrimitive(src.toString())
        })
        .registerTypeAdapter(LocalDate::class.java, JsonDeserializer<LocalDate> { json, _, _ ->
            if (json.isJsonNull) null else LocalDate.parse(json.asString)
        })
        .create()
    val client = OkHttpClient.Builder()
        .addInterceptor { chain ->
            chain.proceed(chain.request().newBuilder()
                .addHeader("x-api-key", apiKey)
                .build())
        }
        .build()
    return Retrofit.Builder()
        .baseUrl(normalizedUrl)
        .client(client)
        .addConverterFactory(GsonConverterFactory.create(gson))
        .build()
        .create(BackupApiService::class.java)
}
```

Tre dettagli da segnalare:

1. **Normalizzazione dello slash finale.** Retrofit rifiuta base URL che non terminano con `/`.
2. **`TypeAdapter` custom per `LocalDate`.** Gson (un serializzatore JSON, paragonabile a
   Newtonsoft su .NET) non conosce `java.time.LocalDate`; l'adapter lo serializza in formato
   ISO-8601 (`2025-12-31`).
3. **Header con API key.** Un interceptor OkHttp inserisce `x-api-key` su ogni richiesta — niente
   handshake di autenticazione.

## Flusso di backup

```mermaid
sequenceDiagram
    participant UI as SettingsScreen
    participant VM as SettingsViewModel
    participant BR as BackupRepository
    participant Agent as Backup Agent

    UI->>VM: performBackup()
    VM->>BR: ping(url, apiKey)
    BR->>Agent: GET /ping
    Agent-->>BR: 200 { timestamp }
    BR-->>VM: Success
    VM->>VM: state = Progress(PING=Success, UPLOAD=Running)
    VM->>BR: backup(url, apiKey)
    BR->>Agent: POST /backup/vehicles {version, items}
    BR->>Agent: POST /backup/vehicle_refuels …
    BR->>Agent: POST /backup/vehicle_services …
    BR->>Agent: POST /backup/vehicle_service_types …
    BR->>Agent: POST /backup/vehicle_service_reminders …
    Agent-->>BR: 200 { upsertedCount } (each)
    BR-->>VM: Success(totalUpserted)
    VM->>VM: state = Progress(UPLOAD=Success(count), isFinished=true)
```

Un `409 Conflict` da una qualsiasi POST viene mappato a un errore tipizzato che significa
"versione del payload non compatibile con il server" (vedi `BackupRepository.kt:87`). La versione
viaggia nel campo `version` di `TableBackupRequest` ed è uguale a `BuildConfig.VERSION_NAME`.

## Flusso di restore

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, lines 58-83
suspend fun restore(baseUrl: String, apiKey: String): Result<Int> = runCatching {
    val service = buildService(baseUrl, apiKey)
    val version = BuildConfig.VERSION_NAME

    val vehicles  = getTable(service.restoreVehicles(version))
    val refuels   = getTable(service.restoreVehicleRefuels(version))
    val services  = getTable(service.restoreVehicleServices(version))
    val types     = getTable(service.restoreVehicleServiceTypes(version))
    val reminders = getTable(service.restoreVehicleServiceReminders(version))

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

    vehicles.size + refuels.size + services.size + types.size + reminders.size
}
```

Due proprietà importanti:

- **Tutto-o-niente.** Avvolgere l'intera sequenza di truncate-and-reload in
  `db.withTransaction { … }` significa che un'eccezione lanciata aborta la transazione e il DB
  resta intatto.
- **Truncate ordinato, insert ordinato.** Anche se non ci sono FK a livello di DB, l'ordine
  rispetta le dipendenze logiche descritte in [04 — Modelli di Dominio](04-domain-models.md): i
  tipi e i veicoli devono esistere prima delle righe che li referenziano.

## Mappatura degli errori

`runCatching { … }` (concettualmente un try/catch racchiuso in un `Result<T>`) è usato in tutto
`BackupRepository`, così il ViewModel riceve sempre un `Result.success(value)` o un
`Result.failure(throwable)`. Il VM trasforma il throwable in un `BackupStepStatus.Error(message)`
e lo renderizza nello `StepProgressDialog`. Non c'è alcuna logica di retry: l'utente riesegue
l'operazione manualmente.
