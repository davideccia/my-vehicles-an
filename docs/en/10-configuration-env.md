# 10 — Configuration & Settings

> See also: [04 — Domain Models](04-domain-models.md) (`AppSettings`), [07 — UI & Navigation](07-ui-navigation.md), [09 — External Integrations](09-external-integrations.md).

The app stores user preferences in a **DataStore Preferences** file (≈ a transactional
key-value store backed by Protocol Buffers, the modern replacement for `SharedPreferences`).
There are **no environment variables**, no `.env` files, and no remote-config service.

## The store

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

`by preferencesDataStore(name = "app_settings")` is a Kotlin *property delegate* (≈ a way to
delegate getter/setter to another object, similar to a C# property with backing logic) that gives
every `Context` lazy access to the same singleton DataStore.

## Settings inventory

| Key | Type | Default | Effect |
|-----|------|---------|--------|
| `locale_key` | `String` | `""` (= empty → fall back to system) | UI language (`""`, `"en"`, `"it"`) |
| `color_seed_key` | `Int?` | `null` (use default seed) | Material 3 palette seed colour |
| `date_format_key` | `String` | `"d/m/Y"` | Either `"d/m/Y"` or `"Y-m-d"` (`AppSettings.formatDate`) |
| `currency_key` | `String` | `"EUR"` | `"EUR"` or `"USD"` (`AppSettings.currencySymbol`) |
| `backup_agent_url_key` | `String` | `""` (disabled) | Base URL of the backup agent |
| `backup_api_key_key` | `String` | `""` | Sent as `x-api-key` on every backup request |

## Reads and writes

Reads happen via the `settings` `Flow`, exposed by `SettingsViewModel.settings` as a `StateFlow`
and consumed almost everywhere a screen renders a value:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, lines 84-85
val settings: StateFlow<AppSettings> = dataStore.settings
    .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())
```

Writes go through dedicated suspend functions on `AppSettingsDataStore` (`setLocale`,
`setColorSeed`, …) and are exposed by `SettingsViewModel` as plain functions, e.g.:

```kotlin
fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
```

Setting the backup URL or API key also resets transient backup states to `Idle` so a stale
"success" indicator from the previous server doesn't linger.

## First-launch locale

`SettingsViewModel.init { … }` (lines 87-95) seeds the locale on the very first launch:
- if a value is already saved, do nothing;
- otherwise pick `it` if the device locale is Italian, else `en`.

## Theme colour

`MyVehiclesTheme(colorSeed = settings.colorSeed)` (`MainActivity.kt:85`) feeds the seed into the
**material-kolor** library, which derives a complete Material 3 palette (light + dark) from a
single 24-bit `Int`. `PredefinedColors.kt` lists the seeds offered to the user in
`ColorSeedSection` (`ui/section/`).

## Build-time config

The only build-time configuration that influences runtime behaviour is `BuildConfig.VERSION_NAME`
(generated from `versionName = "1.3.0"` in `app/build.gradle.kts:27`). It is read by
`BackupRepository` (line 46) and sent on every backup/restore call so the agent can refuse
incompatible payloads with HTTP 409. See [09 — External Integrations](09-external-integrations.md).

There are no flavour-specific configs and no `BuildConfig` fields beyond what's auto-generated.
