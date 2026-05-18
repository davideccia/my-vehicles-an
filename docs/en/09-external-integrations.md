# 09 — External Integrations

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [08 — ViewModels](08-viewmodels.md) | [10 — Configuration & Env](10-configuration-env.md)

The app talks to **one** external system: a self-hosted *backup agent* whose URL the user configures in Settings. The reference server implementation is at `codeberg.org/davideccia/my-vehicles-an-backup-agent`.

## Retrofit Interface

Retrofit (≈ a type-safe HTTP client for Android and Java that generates implementation code from annotated interface methods, so you describe API endpoints as function signatures) is the HTTP library. The interface is `BackupApiService`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/remote/BackupApiService.kt
interface BackupApiService {
    @GET("ping")
    suspend fun ping(@Query("version") version: String): Response<PingResponse>

    @GET("dashboard/stats")
    suspend fun dashboardStats(@Query("version") version: String): Response<DashboardStatsResponse>

    @POST
    suspend fun backupTable(
        @Url path: String,
        @Body request: TableBackupRequest
    ): Response<BackupResponse>

    @GET
    suspend fun restoreTable(
        @Url path: String,
        @Query("version") version: String
    ): Response<RestoreTableResponse<JsonElement>>
}
```

The interface has four methods: `ping` and `dashboardStats` for server health/info, plus one generic `backupTable` (POST) and one generic `restoreTable` (GET). The table path — e.g. `"backup/vehicles"` — is passed dynamically via Retrofit's `@Url` annotation, so there is no separate method per table.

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
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, lines 135-152
private fun buildService(baseUrl: String, apiKey: String): BackupApiService {
    val normalizedUrl = if (baseUrl.endsWith("/")) baseUrl else "$baseUrl/"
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
        .addConverterFactory(GsonConverterFactory.create(buildGson()))
        .build()
        .create(BackupApiService::class.java)
}
```

Key points:
- A trailing slash is appended to the base URL if missing (Retrofit requires it).
- A custom `Gson TypeAdapter` (≈ a class that teaches Gson how to serialize/deserialize a type it cannot handle by default) serializes `LocalDate` as an ISO-8601 string (`"2024-05-15"`). The Gson instance is built by a separate `buildGson()` private function shared by both backup and restore paths.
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

Every request includes the app's `DB_SCHEMA_VERSION` (≈ the Room database schema version integer, currently `6`, defined as a top-level constant in `AppDatabase.kt` and used by `BackupRepository` as `DB_SCHEMA_VERSION.toString()`) as the `version` query parameter or request-body field.

Using the schema version — rather than the app's human-readable release string — means the backup agent can detect structural changes to the data format rather than arbitrary release increments.

If the server cannot handle the version, it responds with HTTP **409 Conflict**. `BackupRepository` detects code 409 and throws an `Exception` with a descriptive message, which propagates as a `Result.failure` back to `SettingsViewModel`.

## API Key Authentication

The user stores an API key in Settings. It is sent as the `x-api-key` HTTP header on every request via the `OkHttpClient` interceptor. If the server returns 401 Unauthorized, the error propagates as a normal exception.
