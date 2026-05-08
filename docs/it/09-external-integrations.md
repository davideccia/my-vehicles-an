# 09 — Integrazioni esterne

> Vedi anche: [05 — Persistenza & Repository](05-persistence-repository.md), [08 — ViewModel](08-viewmodels.md), [10 — Configurazione & Settings](10-configuration-env.md).

L'app parla con **un solo** sistema esterno: un *agente di backup self-hosted* il cui URL è
configurato dall'utente in *Impostazioni*. Niente analytics, niente crash reporter, niente auth
provider. Se l'URL è vuoto, la funzione di backup è silenziosamente disabilitata.

## L'interfaccia Retrofit

Retrofit (≈ client HTTP tipato; descrivi gli endpoint come interfaccia e lui ne genera
l'implementazione) sta dietro `BackupApiService`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/remote/BackupApiService.kt, righe 14-50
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

`suspend fun` (≈ funzione async) permette a Retrofit di sospendere la coroutine chiamante fino
all'arrivo della response, senza callback.

### Riepilogo endpoint

| Verbo | Path | Scopo |
|-------|------|-------|
| GET | `/ping` | Health check; ritorna `{ timestamp }`. Obbligatorio prima di backup/restore. |
| GET | `/dashboard/stats` | Recupera uno snapshot `DashboardStatsData` mostrato in *Impostazioni*. |
| POST | `/backup/<table>` | Push di un dump completo. Request: `{ version, items: [...] }`. Response: `{ upsertedCount }`. |
| GET | `/backup/<table>?version=<v>` | Pull di un dump completo. Response: `{ data: [...] }`. |

Le cinque tabelle sono: `vehicles`, `vehicle_refuels`, `vehicle_services`, `vehicle_service_types`,
`vehicle_service_reminders`.

## L'istanza Retrofit è costruita per chiamata

`BackupRepository.buildService` (righe 101-126) costruisce un nuovo `Retrofit` ad ogni chiamata,
perché URL e API key possono cambiare in qualsiasi momento da *Impostazioni*:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, righe 101-126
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

Tre cose da notare:

1. **Normalizzazione del trailing slash.** Retrofit rifiuta base URL senza `/` finale.
2. **Adapter custom per `LocalDate`.** Gson (≈ serializzatore JSON, simile a Newtonsoft su .NET)
   non sa gestire `java.time.LocalDate`; l'adapter serializza in ISO-8601 (`2025-12-31`).
3. **Header API key.** Un interceptor OkHttp inietta `x-api-key` in ogni richiesta — nessun
   handshake.

## Flusso di backup

```mermaid
sequenceDiagram
    participant UI as SettingsScreen
    participant VM as SettingsViewModel
    participant BR as BackupRepository
    participant Agent as Agente di Backup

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
    Agent-->>BR: 200 { upsertedCount } (per ognuna)
    BR-->>VM: Success(totalUpserted)
    VM->>VM: state = Progress(UPLOAD=Success(count), isFinished=true)
```

Un `409 Conflict` su una qualsiasi POST viene mappato in un errore tipato che significa "versione
del payload non compatibile col server" (vedi `BackupRepository.kt:87`). La versione viaggia nel
campo `version` di `TableBackupRequest` ed è uguale a `BuildConfig.VERSION_NAME`.

## Flusso di restore

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, righe 58-83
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

- **Tutto-o-niente.** Incartare l'intero truncate-and-reload in `db.withTransaction { … }`
  garantisce che un'eccezione abortisca la transazione e lasci il DB intatto.
- **Truncate ordinato, insert ordinato.** Anche se non ci sono FK a livello DB, l'ordine rispetta
  le dipendenze logiche descritte in [04 — Modelli di dominio](04-domain-models.md): tipi e
  veicoli devono esistere prima delle righe che li referenziano.

## Mappatura errori

`runCatching { … }` (≈ try/catch incartato in un `Result<T>`) è usato in tutto `BackupRepository`,
così il ViewModel riceve sempre un `Result.success(value)` o `Result.failure(throwable)`. Il VM
trasforma il throwable in un `BackupStepStatus.Error(message)` e lo renderizza nello
`StepProgressDialog`. Non c'è retry — l'utente rilancia manualmente.
