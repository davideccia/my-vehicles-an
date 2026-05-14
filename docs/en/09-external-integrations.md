# 09 — External Integrations

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [08 — ViewModels](08-viewmodels.md) | [10 — Configuration & Env](10-configuration-env.md)

The app talks to **one** external system: a self-hosted *backup agent* whose URL the user configures in Settings. The reference server implementation is at `codeberg.org/davideccia/my-vehicles-an-backup-agent`.

## Retrofit Interface

Retrofit (≈ a type-safe HTTP client for Android and Java that generates implementation code from annotated interface methods, so you describe API endpoints as function signatures) is the HTTP library. The interface is `BackupApiService`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/remote/BackupApiService.kt, lines 14-50
interface BackupApiService {
    @GET("ping")
    suspend fun ping(): PingResponse

    @POST("backup/vehicles")
    suspend fun backupVehicles(@Body request: TableBackupRequest): Response<BackupResponse>

    @GET("backup/vehicles")
    suspend fun restoreVehicles(@Query("version") version: String): Response<RestoreTableResponse<Vehicle>>
    // … one POST and one GET per table
}
```

The interface has eleven methods: one ping, five POST endpoints (one per table for backup), and five GET endpoints (one per table for restore).

## DTOs

| Class | Direction | Fields |
|-------|----------|--------|
| `PingResponse` | server → app | `status: String`, `timestamp: String` |
| `TableBackupRequest` | app → server | `version: String`, `data: List<Any>` |
| `BackupResponse` | server → app | `upsertedCount: Int` |
| `RestoreTableResponse<T>` | server → app | `data: List<T>` |
| `DashboardStatsResponse` | server → app | `data: DashboardStatsData` (counts per table) |

## Dynamic Retrofit Instance

Because the backup URL is user-configurable, `BackupRepository` builds a new `Retrofit` instance on each call rather than keeping a singleton:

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
            chain.proceed(
                chain.request().newBuilder()
                    .addHeader("x-api-key", apiKey)
                    .build()
            )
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

Key points:
- A trailing slash is appended to the base URL if missing (Retrofit requires it).
- A custom `Gson TypeAdapter` (≈ a class that teaches Gson how to serialize/deserialize a type it cannot handle by default) serializes `LocalDate` as an ISO-8601 string (`"2024-05-15"`).
- An `OkHttpClient` interceptor injects the `x-api-key` header on every request.

## Backup Flow

```mermaid
sequenceDiagram
    participant VM as SettingsViewModel
    participant Repo as BackupRepository
    participant Agent as Backup Agent

    VM->>Repo: ping(url, apiKey)
    Repo->>Agent: GET /ping
    Agent-->>Repo: PingResponse
    Repo-->>VM: Result.success
    VM->>Repo: backup(url, apiKey)
    Repo->>Agent: POST /backup/vehicles  {version, data}
    Agent-->>Repo: BackupResponse {upsertedCount}
    Repo->>Agent: POST /backup/vehicle_refuels
    Repo->>Agent: POST /backup/vehicle_services
    Repo->>Agent: POST /backup/vehicle_service_types
    Repo->>Agent: POST /backup/vehicle_service_reminders
    Repo-->>VM: Result.success(totalUpserted)
```

## Restore Flow

```mermaid
sequenceDiagram
    participant VM as SettingsViewModel
    participant Repo as BackupRepository
    participant Agent as Backup Agent
    participant DB as Room DB

    VM->>Repo: restore(url, apiKey)
    Repo->>Agent: GET /backup/vehicle_service_types?version=…
    Repo->>Agent: GET /backup/vehicles?version=…
    Repo->>Agent: GET /backup/vehicle_refuels?version=…
    Repo->>Agent: GET /backup/vehicle_services?version=…
    Repo->>Agent: GET /backup/vehicle_service_reminders?version=…
    Repo->>DB: withTransaction: deleteAll + insertAll (dependency order)
    DB-->>Repo: committed
    Repo-->>VM: Result.success(totalCount)
```

The restore import order respects dependencies:
1. Delete all (reverse dependency order): reminders → `VEHICLE_SERVICE` attachment rows → services → refuels → `VEHICLE` attachment rows → vehicles → service types.
2. Insert all (forward dependency order): service types → vehicles → refuels → services → reminders.

This ensures no orphan records exist at any point during the transaction.

**Important:** attachment *files* (the binaries stored in `filesDir/attachments/`) are **not** part of the backup payload. Only the five entity tables are uploaded to / downloaded from the agent. After a restore, the `attachments` DB rows for the affected owner type are cleared, but any physical files that happened to exist locally are left in place as orphans (they will simply never be referenced again). A future backup extension could include file upload/download, but it is not implemented in the current version.

## Version Negotiation

Every request includes the app's `BuildConfig.VERSION_NAME` (≈ the human-readable version string such as `"1.4.0"`, generated at build time by the Android Gradle plugin and accessible at runtime via `BuildConfig`) as the `version` field in the request body or query parameter.

If the server cannot handle the version, it responds with HTTP **409 Conflict**. `BackupRepository` detects code 409 and throws an `Exception` with a descriptive message, which propagates as a `Result.failure` back to `SettingsViewModel`.

## API Key Authentication

The user stores an API key in Settings. It is sent as the `x-api-key` HTTP header on every request via the `OkHttpClient` interceptor. If the server returns 401 Unauthorized, the error propagates as a normal exception.
