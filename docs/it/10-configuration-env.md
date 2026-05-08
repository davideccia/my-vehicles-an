# 10 — Configurazione & Settings

> Vedi anche: [04 — Modelli di dominio](04-domain-models.md) (`AppSettings`), [07 — UI & Navigazione](07-ui-navigation.md), [09 — Integrazioni esterne](09-external-integrations.md).

L'app salva le preferenze utente in un file **DataStore Preferences** (≈ key-value store
transazionale basato su Protocol Buffers, sostituto moderno di `SharedPreferences`). **Non ci
sono variabili d'ambiente**, niente file `.env` e niente remote-config.

## Lo store

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/preferences/AppSettingsDataStore.kt, righe 14-35
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsDataStore(private val context: Context) {
    private object Keys {
        val LOCALE = stringPreferencesKey("locale_key")
        val COLOR_SEED = intPreferencesKey("color_seed_key")
        val DATE_FORMAT = stringPreferencesKey("date_format_key")
        val CURRENCY = stringPreferencesKey("currency_key")
        val BACKUP_AGENT_URL = stringPreferencesKey("backup_agent_url_key")
        val BACKUP_API_KEY = stringPreferencesKey("backup_api_key_key")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            locale = prefs[Keys.LOCALE] ?: "",
            colorSeed = prefs[Keys.COLOR_SEED],
            dateFormat = prefs[Keys.DATE_FORMAT] ?: "d/m/Y",
            currency = prefs[Keys.CURRENCY] ?: "EUR",
            backupAgentUrl = prefs[Keys.BACKUP_AGENT_URL] ?: "",
            backupApiKey = prefs[Keys.BACKUP_API_KEY] ?: ""
        )
    }
    ...
}
```

`by preferencesDataStore(name = "app_settings")` è un *property delegate* Kotlin (≈ delega
get/set a un altro oggetto, simile a una proprietà C# con backing logic) che dà a ogni `Context`
accesso lazy allo stesso DataStore singleton.

## Inventario impostazioni

| Chiave | Tipo | Default | Effetto |
|--------|------|---------|---------|
| `locale_key` | `String` | `""` (= vuoto → fallback su sistema) | Lingua UI (`""`, `"en"`, `"it"`) |
| `color_seed_key` | `Int?` | `null` (seed di default) | Seed della palette Material 3 |
| `date_format_key` | `String` | `"d/m/Y"` | `"d/m/Y"` o `"Y-m-d"` (`AppSettings.formatDate`) |
| `currency_key` | `String` | `"EUR"` | `"EUR"` o `"USD"` (`AppSettings.currencySymbol`) |
| `backup_agent_url_key` | `String` | `""` (disabilitato) | Base URL dell'agente di backup |
| `backup_api_key_key` | `String` | `""` | Inviato come `x-api-key` in ogni request di backup |

## Letture e scritture

Le letture passano per il `Flow` `settings`, esposto da `SettingsViewModel.settings` come
`StateFlow` e consumato quasi ovunque una schermata renderizza un valore:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, righe 84-85
val settings: StateFlow<AppSettings> = dataStore.settings
    .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
```

Le scritture passano per funzioni `suspend` dedicate su `AppSettingsDataStore` (`setLocale`,
`setColorSeed`, …) ed esposte da `SettingsViewModel` come funzioni semplici, es.:

```kotlin
fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
```

Settare l'URL o l'API key resetta anche gli stati transienti di backup a `Idle`, così un
indicatore "success" stantio dal server precedente non resta visibile.

## Locale al primo avvio

`SettingsViewModel.init { … }` (righe 87-95) imposta il locale al primissimo avvio:
- se è già salvato un valore, non fa nulla;
- altrimenti sceglie `it` se il device è in italiano, altrimenti `en`.

## Colore tema

`MyVehiclesTheme(colorSeed = settings.colorSeed)` (`MainActivity.kt:85`) passa il seed alla
libreria **material-kolor**, che deriva una palette Material 3 completa (light + dark) da un
singolo `Int` a 24-bit. `PredefinedColors.kt` elenca i seed offerti all'utente in
`ColorSeedSection` (`ui/section/`).

## Configurazione di build

L'unica configurazione di build che influenza il runtime è `BuildConfig.VERSION_NAME` (generata
da `versionName = "1.3.0"` in `app/build.gradle.kts:27`). Viene letta da `BackupRepository`
(riga 46) e inviata in ogni request di backup/restore così l'agente può rifiutare payload
incompatibili con HTTP 409. Vedi [09 — Integrazioni esterne](09-external-integrations.md).

Non ci sono flavour né campi `BuildConfig` aggiuntivi oltre quelli auto-generati.
