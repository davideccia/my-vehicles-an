# 10 — Configurazione e Ambiente

> Vedi anche: [04 — Modelli di Dominio](04-domain-models.md) | [07 — UI e Navigazione](07-ui-navigation.md) | [09 — Integrazioni Esterne](09-external-integrations.md)

## AppSettingsDataStore

Le preferenze utente sono memorizzate in un file `DataStore` (≈ una libreria Android Jetpack per la memorizzazione persistente chiave-valore che sostituisce `SharedPreferences`; è basata su coroutine, type-safe e transazionale — le scritture sono atomiche) denominato `app_settings`.

La classe wrapper è `AppSettingsDataStore`:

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

Ogni setter è una funzione `suspend` che chiama `context.settingsDataStore.edit { … }`. Tutte le letture passano attraverso la proprietà reattiva `Flow<AppSettings>`.

## Riferimento alle Impostazioni

| Impostazione | Chiave DataStore | Tipo | Default | Descrizione |
|-------------|-----------------|------|---------|-------------|
| `locale` | `locale_key` | `String` | `""` | Tag BCP-47 (es. `"it"`, `"en"`). Vuoto significa seguire la lingua di sistema. |
| `colorSeed` | `color_seed_key` | `Int?` | `null` | Intero ARGB usato come colore seed Material 3. `null` significa usare il colore dinamico di sistema. |
| `dateFormat` | `date_format_key` | `String` | `"d/m/Y"` | `"d/m/Y"` (GG/MM/AAAA) oppure `"Y-m-d"` (ISO 8601). |
| `currency` | `currency_key` | `String` | `"EUR"` | `"EUR"` → `€`; `"USD"` → `$`. |
| `backupAgentUrl` | `backup_agent_url_key` | `String` | `""` | URL base dell'agente di backup (es. `https://backup.example.com/`). |
| `backupApiKey` | `backup_api_key_key` | `String` | `""` | API key inviata come header `x-api-key`. |

## Cambio di Lingua

All'avvio dell'app, `SettingsViewModel` legge la lingua salvata. Se non è impostata, usa l'italiano se la lingua di sistema è `"it"`, altrimenti l'inglese:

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

I cambiamenti di lingua vengono applicati tramite `LocaleManager` (API 34+) all'interno di un `LaunchedEffect` in `MyVehiclesApp`:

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

Questo aggiorna la lingua dell'app senza riavviare l'`Activity` (supportato da Android 13 / API 33 in poi).

## Colore Seed

Il *colore seed* (≈ un intero ARGB da cui material-kolor genera un'intera palette armoniosa Material 3 — primario, secondario, terziario, tonalità superficie e tutte le loro varianti) è un `Int?` opzionale. Se non null, sovrascrive lo schema colori dinamico di sistema.

`ColorSeedSection` in `SettingsScreen` mostra una riga di campioni colore presi da `PredefinedColors.PREDEFINED_COLOR_INT_LIST`. Toccando un campione si chiama `settingsViewModel.setColorSeed(seed)`. Toccando di nuovo il campione corrente si annulla il seed (`null`).

`MyVehiclesTheme` riceve il seed e lo applica immediatamente (Compose ricompone l'intero albero quando `colorSeed` cambia perché `settings` è uno `StateFlow` raccolto alla radice).

## Formato Data

Sono supportati due formati:

| Codice | Esempio | Caso d'uso |
|--------|---------|-----------|
| `"d/m/Y"` | 15/05/2024 | Europeo (predefinito) |
| `"Y-m-d"` | 2024-05-15 | ISO 8601 |

`AppSettings.formatDate(date: LocalDate)` restituisce la stringa correttamente formattata per la visualizzazione nelle liste e nei dialog.

## Valuta

`AppSettings.currencySymbol()` restituisce `"€"` per `"EUR"` e `"$"` per `"USD"`. Questo simbolo viene aggiunto ai valori di costo in tutta l'interfaccia. Per aggiungere una nuova valuta è necessario estendere l'espressione `when` in `AppSettings.kt`.

## Configurazione Backup

`backupAgentUrl` e `backupApiKey` vengono passati direttamente a `BackupRepository.buildService()` a ogni operazione di backup o ripristino. Modificare uno dei due resetta tutti gli stati ping/backup/ripristino a `Idle` (vedi `SettingsViewModel.setBackupAgentUrl` e `setBackupApiKey`).

## FileProvider per l'Accesso agli Allegati

I file allegati risiedono in `context.filesDir/attachments/`, una directory privata non accessibile ad altre app tramite URI `file://` diretti. Per aprire un file in un visualizzatore esterno (es. un lettore PDF), `AttachmentRepository.resolveContentUri()` usa `FileProvider` (dichiarato nell'`AndroidManifest.xml`) per generare un URI `content://` temporaneo con permesso di lettura.

| Elemento di configurazione | Valore |
|---------------------------|--------|
| Authority | `${applicationId}.fileprovider` |
| Configurazione percorsi | `app/src/main/res/xml/file_paths.xml` |
| Percorso esposto | `files-path` → `filesDir/attachments/` |

Non è necessaria alcuna impostazione configurabile dall'utente; si tratta di una dichiarazione statica nell'AndroidManifest.
