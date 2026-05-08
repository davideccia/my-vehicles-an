# 09 — External Integrations

> See also: [05 — Persistence & Repositories](05-persistence-repository.md), [08 — ViewModels](08-viewmodels.md), [10 — Configuration & Settings](10-configuration-env.md).

The app talks to **one** external system: a *self-hosted backup agent* whose URL the user
configures in *Settings*. There is no analytics, no crash reporter, no auth provider. If the URL
is blank, the backup feature is silently disabled.

## The Retrofit interface

Retrofit (≈ a typed HTTP client; you describe endpoints as an interface and it generates the
implementation) lives behind `BackupApiService`:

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

`suspend fun` (≈ async function) lets Retrofit suspend the calling coroutine until the HTTP
response arrives, with no callback gymnastics.

### Endpoint summary

| Verb | Path | Purpose |
|------|------|---------|
| GET | `/ping` | Health check; returns `{ timestamp }`. Required before any backup/restore. |
| GET | `/dashboard/stats` | Pulls a `DashboardStatsData` snapshot rendered in *Settings*. |
| POST | `/backup/<table>` | Push a full table dump as JSON. Request: `{ version, items: [...] }`. Response: `{ upsertedCount }`. |
| GET | `/backup/<table>?version=<v>` | Pull a full table dump. Response: `{ data: [...] }`. |

The five tables are: `vehicles`, `vehicle_refuels`, `vehicle_services`, `vehicle_service_types`,
`vehicle_service_reminders`.

## The Retrofit instance is built per call

`BackupRepository.buildService` (lines 101-126) constructs a fresh `Retrofit` for every API call,
because the base URL and the API key may change at any time from *Settings*:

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

Three things worth noting:

1. **Trailing slash normalisation.** Retrofit refuses base URLs without a trailing `/`.
2. **Custom `LocalDate` adapter.** Gson (≈ a JSON serializer, similar to Newtonsoft on .NET)
   doesn't know about `java.time.LocalDate`; the adapter serialises it as ISO-8601 (`2025-12-31`).
3. **API key header.** An OkHttp interceptor injects `x-api-key` on every request — no auth
   handshake.

## Backup flow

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

A `409 Conflict` from any POST is mapped to a typed error meaning "payload version not compatible
with the server" (see `BackupRepository.kt:87`). The version travels in the `version` field of
`TableBackupRequest` and equals `BuildConfig.VERSION_NAME`.

## Restore flow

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

Two important properties:

- **All-or-nothing.** Wrapping the whole truncate-and-reload in `db.withTransaction { … }` means a
  thrown exception aborts the transaction and the DB is left untouched.
- **Ordered truncate, ordered insert.** Even though there are no DB-level FKs, the order matches
  the logical dependencies in [04 — Domain Models](04-domain-models.md): types and vehicles must
  exist before the rows that reference them.

## Error mapping

`runCatching { … }` (≈ try/catch wrapped into a `Result<T>`) is used throughout `BackupRepository`
so the ViewModel always receives a `Result.success(value)` or `Result.failure(throwable)`. The VM
turns the throwable into a `BackupStepStatus.Error(message)` and renders it in the
`StepProgressDialog`. There is no retry logic — the user re-runs the operation manually.
