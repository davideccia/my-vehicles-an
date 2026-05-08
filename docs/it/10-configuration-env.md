# 10 — Configurazione e impostazioni

> Vedi anche: [04 — Modelli di dominio](04-domain-models.md) (`AppSettings`), [07 — UI e navigazione](07-ui-navigation.md), [09 — Integrazioni esterne](09-external-integrations.md).

L'app conserva le preferenze utente in un file **DataStore Preferences** (in pratica un archivio
chiave-valore transazionale basato su Protocol Buffers, l'erede moderno di `SharedPreferences`).
Non esistono **variabili d'ambiente**, file `.env` né servizi di remote-config.

## Lo store

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/preferences/AppSettingsDataStore.kt, lines 14-35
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

`by preferencesDataStore(name = "app_settings")` è un *property delegate* di Kotlin (un meccanismo
che delega getter e setter a un altro oggetto, simile a una proprietà C# con logica di supporto):
fa sì che ogni `Context` acceda in modo lazy alla stessa istanza singleton di DataStore.

## Inventario delle impostazioni

| Chiave | Tipo | Default | Effetto |
|--------|------|---------|---------|
| `locale_key` | `String` | `""` (vuoto → fallback al sistema) | Lingua dell'interfaccia (`""`, `"en"`, `"it"`) |
| `color_seed_key` | `Int?` | `null` (usa il seed predefinito) | Colore seed della palette Material 3 |
| `date_format_key` | `String` | `"d/m/Y"` | `"d/m/Y"` oppure `"Y-m-d"` (`AppSettings.formatDate`) |
| `currency_key` | `String` | `"EUR"` | `"EUR"` o `"USD"` (`AppSettings.currencySymbol`) |
| `backup_agent_url_key` | `String` | `""` (disattivato) | URL base dell'agente di backup |
| `backup_api_key_key` | `String` | `""` | Inviata come `x-api-key` su ogni richiesta di backup |

## Letture e scritture

Le letture passano dal `Flow` `settings`, esposto da `SettingsViewModel.settings` come `StateFlow`
e consumato praticamente ovunque una schermata debba mostrare un valore:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, lines 84-85
val settings: StateFlow<AppSettings> = dataStore.settings
    .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
```

Le scritture passano da apposite funzioni `suspend` su `AppSettingsDataStore` (`setLocale`,
`setColorSeed`, …) e sono esposte da `SettingsViewModel` come funzioni ordinarie, ad esempio:

```kotlin
fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
```

Cambiando l'URL di backup o la API key vengono anche resettati a `Idle` gli stati transitori del
backup, in modo da non lasciare in giro un indicatore di "successo" relativo al server precedente.

## Locale al primo avvio

`SettingsViewModel.init { … }` (righe 87-95) inizializza la lingua al primissimo avvio:
- se è già stato salvato un valore, non fa nulla;
- altrimenti sceglie `it` se la lingua del dispositivo è italiana, altrimenti `en`.

## Colore del tema

`MyVehiclesTheme(colorSeed = settings.colorSeed)` (`MainActivity.kt:85`) passa il seed alla libreria
**material-kolor**, che da un singolo `Int` a 24 bit deriva una palette Material 3 completa (chiara
e scura). `PredefinedColors.kt` elenca i seed proposti all'utente in `ColorSeedSection`
(`ui/section/`).

## Configurazione di build

L'unico parametro definito a build-time che influenza il comportamento a runtime è
`BuildConfig.VERSION_NAME` (generato da `versionName = "1.3.0"` in `app/build.gradle.kts:27`). Viene
letto da `BackupRepository` (riga 46) e inviato in ogni chiamata di backup/ripristino, così che
l'agente possa rifiutare con HTTP 409 i payload incompatibili. Vedi
[09 — Integrazioni esterne](09-external-integrations.md).

Non ci sono configurazioni specifiche per flavour né campi `BuildConfig` oltre a quelli generati
automaticamente.