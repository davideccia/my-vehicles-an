# 09 — Integrazioni Esterne

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md) | [08 — ViewModel](08-viewmodels.md) | [10 — Configurazione e Ambiente](10-configuration-env.md)

L'app comunica con **un solo** sistema esterno: un *agente di backup* self-hosted il cui URL è configurato dall'utente nelle Impostazioni. L'implementazione di riferimento del server si trova su `codeberg.org/davideccia/my-vehicles-an-backup-agent`.

## Interfaccia Retrofit

Retrofit (≈ un client HTTP type-safe per Android e Java che genera il codice di implementazione a partire da metodi di interfaccia annotati, così si descrivono gli endpoint API come firme di funzione) è la libreria HTTP. L'interfaccia è `BackupApiService`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/remote/BackupApiService.kt, lines 14-50
interface BackupApiService {
    @GET("ping")
    suspend fun ping(): PingResponse

    @POST("backup/vehicles")
    suspend fun backupVehicles(@Body request: TableBackupRequest): Response<BackupResponse>

    @GET("backup/vehicles")
    suspend fun restoreVehicles(@Query("version") version: String): Response<RestoreTableResponse<Vehicle>>
    // … un POST e un GET per tabella
}
```

L'interfaccia ha undici metodi: un ping, cinque endpoint POST (uno per tabella per il backup) e cinque endpoint GET (uno per tabella per il ripristino).

## DTO

| Classe | Direzione | Campi |
|--------|----------|-------|
| `PingResponse` | server → app | `status: String`, `timestamp: String` |
| `TableBackupRequest` | app → server | `version: String`, `data: List<Any>` |
| `BackupResponse` | server → app | `upsertedCount: Int` |
| `RestoreTableResponse<T>` | server → app | `data: List<T>` |
| `DashboardStatsResponse` | server → app | `data: DashboardStatsData` (conteggi per tabella) |

## Istanza Retrofit Dinamica

Poiché l'URL di backup è configurabile dall'utente, `BackupRepository` costruisce una nuova istanza `Retrofit` a ogni chiamata anziché mantenerne una singleton:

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

Punti chiave:
- Se manca, viene aggiunto uno slash finale all'URL base (Retrofit lo richiede).
- Un `Gson TypeAdapter` (≈ una classe che insegna a Gson come serializzare/deserializzare un tipo che non sa gestire nativamente) serializza `LocalDate` come stringa ISO-8601 (`"2024-05-15"`).
- Un interceptor `OkHttpClient` inietta l'header `x-api-key` in ogni richiesta.

## Flusso di Backup

```mermaid
sequenceDiagram
    participant VM as SettingsViewModel
    participant Repo as BackupRepository
    participant Agent as Agente Backup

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

## Flusso di Ripristino

```mermaid
sequenceDiagram
    participant VM as SettingsViewModel
    participant Repo as BackupRepository
    participant Agent as Agente Backup
    participant DB as Room DB

    VM->>Repo: restore(url, apiKey)
    Repo->>Agent: GET /backup/vehicle_service_types?version=…
    Repo->>Agent: GET /backup/vehicles?version=…
    Repo->>Agent: GET /backup/vehicle_refuels?version=…
    Repo->>Agent: GET /backup/vehicle_services?version=…
    Repo->>Agent: GET /backup/vehicle_service_reminders?version=…
    Repo->>DB: withTransaction: deleteAll + insertAll (ordine dipendenze)
    DB-->>Repo: committed
    Repo-->>VM: Result.success(totalCount)
```

L'ordine di import nel ripristino rispetta le dipendenze:
1. Elimina tutto (ordine inverso delle dipendenze): promemoria → righe allegati `VEHICLE_SERVICE` → servizi → rifornimenti → righe allegati `VEHICLE` → veicoli → tipi di servizio.
2. Inserisci tutto (ordine diretto delle dipendenze): tipi di servizio → veicoli → rifornimenti → servizi → promemoria.

Questo garantisce che non esistano record orfani in nessun momento durante la transazione.

**Importante:** i *file* degli allegati (i binari salvati in `filesDir/attachments/`) **non fanno parte** del payload di backup. Solo le cinque tabelle entity vengono caricate/scaricate dall'agente. Dopo un ripristino, le righe `attachments` del tipo owner interessato vengono azzerate, ma gli eventuali file fisici presenti in locale rimangono come orfani (non saranno più referenziati). Un'estensione futura del backup potrebbe includere l'upload/download dei file, ma non è implementata nella versione corrente.

## Negoziazione della Versione

Ogni richiesta include il `BuildConfig.VERSION_NAME` dell'app (≈ la stringa di versione leggibile come `"1.4.0"`, generata a tempo di build dal plugin Gradle Android e accessibile a runtime tramite `BuildConfig`) come campo `version` nel corpo della richiesta o nel parametro query.

Se il server non può gestire la versione, risponde con HTTP **409 Conflict**. `BackupRepository` rileva il codice 409 e lancia un'eccezione con un messaggio descrittivo, che si propaga come `Result.failure` al `SettingsViewModel`.

## Autenticazione con API Key

L'utente memorizza una API key nelle Impostazioni. Viene inviata come header HTTP `x-api-key` in ogni richiesta tramite l'interceptor `OkHttpClient`. Se il server risponde con 401 Unauthorized, l'errore si propaga come eccezione normale.
