# 07 — UI e Navigazione

> Vedi anche: [06 — Flusso dei Dati](06-data-flow.md), [08 — ViewModel](08-viewmodels.md), [10 — Configurazione e Impostazioni](10-configuration-env.md).

La UI è **al 100% Jetpack Compose** (un toolkit dichiarativo per UI, simile a React o SwiftUI:
funzioni chiamate *Composable* descrivono cosa disegnare a partire dallo stato corrente). Non c'è
alcun file di layout XML in `res/layout/` — solo splash, drawable e temi.

## Activity unica

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 41-50
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyVehiclesApp()
        }
    }
}
```

`installSplashScreen()` rispetta l'API di splash di sistema (Android 12+); `enableEdgeToEdge()`
permette ai contenuti di disegnarsi sotto le barre di sistema; `setContent { … }` monta l'albero
Compose. Questo è tutto il codice lato piattaforma.

## Possesso dei ViewModel

Tutti i ViewModel sono **creati una sola volta a livello di Activity** come parametri di default
del Composable radice, e passati per riferimento:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 63-72
@Composable
fun MyVehiclesApp(
    vehicleViewModel: VehicleViewModel = viewModel(),
    refuelViewModel: VehicleRefuelViewModel = viewModel(),
    serviceTypeViewModel: VehicleServiceTypeViewModel = viewModel(),
    serviceViewModel: VehicleServiceViewModel = viewModel(),
    reminderViewModel: VehicleServiceReminderViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    reportsViewModel: ReportsViewModel = viewModel(),
)
```

`viewModel()` è l'helper Compose che restituisce (o crea) un `AndroidViewModel` agganciato al più
vicino `ViewModelStoreOwner` — qui l'Activity. Dato che l'Activity è l'unico owner, i ViewModel
sopravvivono gratuitamente ai cambi di schermata e di configurazione (rotazione, cambio di
locale).

## Navigazione: `NavigationSuiteScaffold`

**Non c'è alcun `NavController`.** La navigazione è una singola `var currentDestination` più un
`when`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 86, 103-119
var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
…
NavigationSuiteScaffold(
    navigationSuiteItems = {
        AppDestinations.entries.forEach { dest ->
            item(
                icon = { Icon(painterResource(dest.icon), contentDescription = stringResource(dest.label)) },
                label = null,
                selected = dest == currentDestination,
                onClick = { currentDestination = dest }
            )
        }
    }
) {
    when (currentDestination) {
        AppDestinations.VEHICLES -> VehiclesScreen(...)
        ...
    }
}
```

`NavigationSuiteScaffold` (componente *adattivo* di Material 3) sceglie automaticamente il
contenitore giusto in base al dispositivo:

| Form factor | Si presenta come |
|-------------|-----------|
| Telefono (compact) | Bottom navigation bar |
| Tablet (medium) | Side rail laterale |
| Schermo grande | Navigation drawer permanente |

`rememberSaveable` (concettualmente lo `useState` di React, ma persistito attraverso i cambi di
configurazione tramite `Bundle`) conserva la tab selezionata anche durante la rotazione.

### `AppDestinations`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 52-61
enum class AppDestinations(@StringRes val label: Int, @DrawableRes val icon: Int) {
    VEHICLES(R.string.nav_vehicles,  R.drawable.ic_car),
    REFUELS(R.string.nav_refuels,    R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services,  R.drawable.ic_build),
    REPORTS(R.string.nav_reports,    R.drawable.ic_assessment),
    SETTINGS(R.string.nav_settings,  R.drawable.ic_settings),
}
```

`@StringRes` e `@DrawableRes` sono *annotazioni di lint AndroidX* che vincolano i valori `Int` ad
essere ID di risorsa già a tempo di compilazione.

## Schermate

Ogni tab è mappata a un singolo file di schermata top-level sotto `ui/screen/`. Sono Composable
puri e ricevono i propri input come parametri — non leggono mai singleton né `LocalContext`.

| Tab | Schermata |
|-----|--------|
| `VEHICLES` | `VehiclesScreen.kt` |
| `REFUELS` | `VehicleRefuelsScreen.kt` |
| `SERVICES` | `VehicleServicesScreen.kt` (ospita le sotto-schermate per *tipi di intervento*, *lista interventi*, *reminder*) |
| `REPORTS` | `ReportsScreen.kt` |
| `SETTINGS` | `SettingsScreen.kt` |

La schermata `SERVICES` è l'unica che si dirama in più sotto-schermate fratelle
(`VehicleServiceListScreen`, `VehicleServiceTypesScreen`, `VehicleServiceReminderListScreen`),
selezionate tramite controlli a tab/segmented all'interno della schermata stessa.

## Dialog

Tutti i flussi di add/edit e di conferma vivono in `ui/dialog/`:

| Scopo | File |
|---------|-------|
| Form dialog (add/edit) | `VehicleFormDialog`, `VehicleRefuelFormDialog`, `VehicleServiceFormDialog`, `VehicleServiceTypeFormDialog`, `VehicleServiceReminderFormDialog` |
| Dialog di conferma | `DeleteConfirmationDialog`, `RestoreConfirmDialog`, `SeedConfirmDialog` |
| Progress | `StepProgressDialog` (usato da backup/restore) |
| Helper | `IconRegistry` (icone esposte nel form dei tipi di intervento) |

Un form dialog è un Composable stateful (utilizza `remember` per i propri campi di bozza) che, al
salvataggio, richiama il padre con un'entità completamente formata; viene chiuso dal padre
stesso. Il padre decide quale dialog è visibile mantenendo un flag `var dialog: Dialog? by
remember { … }`.

## Componenti, sezioni, tema

- `ui/component/` — piccoli Composable riutilizzabili. Notevoli: `TankStatusBar` (renderizza
  l'indicatore di livello carburante 0-100%), `ReportCard`, `LabeledDropdown`, `StatusStepRow`.
- `ui/section/` — sotto-blocchi di `SettingsScreen` estratti per leggibilità: `BackupSection`,
  `ColorSeedSection`.
- `ui/theme/` — tema Material 3. `MyVehiclesTheme(colorSeed)` (`Theme.kt`) passa il seed alla
  libreria **material-kolor** per derivare un'intera palette Material 3 a partire da un singolo
  `Int`. `PredefinedColors.kt` elenca i seed selezionabili dall'utente.

## Gestione del locale

Il locale è una *impostazione utente*, non una di sistema: il cambio di lingua all'interno
dell'app è supportato così:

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

`LocaleManager` è il modo previsto da API 33+ per impostare locale per-app: Android ricrea poi
l'Activity con il locale scelto, prelevando il file `res/values-it/strings.xml` appropriato e così
via.

`LaunchedEffect(key)` (concettualmente lo `useEffect` di React con dipendenza `key`) riesegue il
blocco ogni volta che `key` cambia — e solo allora.
