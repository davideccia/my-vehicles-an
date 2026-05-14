# 10 — Configuration & Env

> See also: [04 — Domain Models](04-domain-models.md) | [07 — UI & Navigation](07-ui-navigation.md) | [09 — External Integrations](09-external-integrations.md)

## AppSettingsDataStore

User preferences are stored in a `DataStore` (≈ an Android Jetpack library for persistent key-value storage that replaces `SharedPreferences`; it is coroutine-based, type-safe, and transactional — writes are atomic) file named `app_settings`.

The wrapper class is `AppSettingsDataStore`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/preferences/AppSettingsDataStore.kt, lines 14-35
val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsDataStore(private val context: Context) {
    private object Keys {
        val LOCALE        = stringPreferencesKey("locale_key")
        val COLOR_SEED    = intPreferencesKey("color_seed_key")
        val DATE_FORMAT   = stringPreferencesKey("date_format_key")
        val CURRENCY      = stringPreferencesKey("currency_key")
        val BACKUP_AGENT_URL = stringPreferencesKey("backup_agent_url_key")
        val BACKUP_API_KEY   = stringPreferencesKey("backup_api_key_key")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            locale = prefs[Keys.LOCALE] ?: "",
            colorSeed = prefs[Keys.COLOR_SEED],
            // …
        )
    }
}
```

Each setter is a `suspend` function that calls `context.settingsDataStore.edit { … }`. All reads go through the reactive `Flow<AppSettings>` property.

## Settings Reference

| Setting | DataStore key | Type | Default | Description |
|---------|--------------|------|---------|-------------|
| `locale` | `locale_key` | `String` | `""` | BCP-47 language tag (e.g. `"it"`, `"en"`). Empty means follow the system locale. |
| `colorSeed` | `color_seed_key` | `Int?` | `null` | ARGB integer used as Material 3 seed color. `null` means use system dynamic color. |
| `dateFormat` | `date_format_key` | `String` | `"d/m/Y"` | Either `"d/m/Y"` (DD/MM/YYYY) or `"Y-m-d"` (ISO 8601). |
| `currency` | `currency_key` | `String` | `"EUR"` | `"EUR"` → `€`; `"USD"` → `$`. |
| `backupAgentUrl` | `backup_agent_url_key` | `String` | `""` | Base URL of the backup agent (e.g. `https://backup.example.com/`). |
| `backupApiKey` | `backup_api_key_key` | `String` | `""` | API key sent as `x-api-key` header. |

## Locale Switching

On app startup, `SettingsViewModel` reads the saved locale. If none is set, it defaults to Italian if the system language is `"it"`, otherwise to English:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/SettingsViewModel.kt, lines 88-95
init {
    viewModelScope.launch {
        val saved = dataStore.settings.first()
        if (saved.locale.isEmpty()) {
            val lang = java.util.Locale.getDefault().language
            dataStore.setLocale(if (lang == "it") "it" else "en")
        }
    }
}
```

Locale changes are applied via `LocaleManager` (API 34+) inside a `LaunchedEffect` in `MyVehiclesApp`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 76-83
LaunchedEffect(settings.locale) {
    val localeManager = context.getSystemService(LocaleManager::class.java)
    localeManager.applicationLocales = if (settings.locale.isEmpty()) {
        LocaleList.getEmptyLocaleList()
    } else {
        LocaleList.forLanguageTags(settings.locale)
    }
}
```

This updates the app locale without restarting the `Activity` (supported since Android 13 / API 33).

## Color Seed

The *seed color* (≈ a single ARGB integer from which material-kolor generates an entire harmonious Material 3 color palette — primary, secondary, tertiary, surface tones, and all their variants) is an optional `Int?`. When non-null, it overrides the system dynamic color scheme.

`ColorSeedSection` in `SettingsScreen` shows a row of swatches sourced from `PredefinedColors.PREDEFINED_COLOR_INT_LIST`. Tapping a swatch calls `settingsViewModel.setColorSeed(seed)`. Tapping the current swatch again clears the seed (`null`).

`MyVehiclesTheme` receives the seed and applies it immediately (Compose recomposes the entire tree when `colorSeed` changes because `settings` is a `StateFlow` collected at the root).

## Date Format

Two formats are supported:

| Code | Example | Use case |
|------|---------|---------|
| `"d/m/Y"` | 15/05/2024 | European (default) |
| `"Y-m-d"` | 2024-05-15 | ISO 8601 |

`AppSettings.formatDate(date: LocalDate)` returns the correctly formatted string for display in list items and dialogs.

## Currency

`AppSettings.currencySymbol()` returns `"€"` for `"EUR"` and `"$"` for `"USD"`. This symbol is appended to cost values throughout the UI. Adding a new currency requires extending the `when` expression in `AppSettings.kt`.

## Backup Configuration

`backupAgentUrl` and `backupApiKey` are forwarded directly to `BackupRepository.buildService()` on each backup or restore operation. Changing either resets all ping/backup/restore state to `Idle` (see `SettingsViewModel.setBackupAgentUrl` and `setBackupApiKey`).

## FileProvider for Attachment Access

Attachment files live in `context.filesDir/attachments/`, a private directory not accessible to other apps via direct `file://` URIs. To open a file in an external viewer (e.g. a PDF reader), `AttachmentRepository.resolveContentUri()` uses `FileProvider` (declared in `AndroidManifest.xml`) to generate a temporary `content://` URI with read permission.

| Config item | Value |
|-------------|-------|
| Authority | `${applicationId}.fileprovider` |
| Paths config | `app/src/main/res/xml/file_paths.xml` |
| Exposed path | `files-path` → `filesDir/attachments/` |

No additional user-configurable setting is involved; this is a static AndroidManifest declaration.
