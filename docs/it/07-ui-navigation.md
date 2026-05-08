# 07 — UI & Navigazione

> Vedi anche: [06 — Flusso dei dati](06-data-flow.md), [08 — ViewModel](08-viewmodels.md), [10 — Configurazione & Settings](10-configuration-env.md).

La UI è **100% Jetpack Compose** (≈ toolkit UI dichiarativo, simile a React o SwiftUI: funzioni
chiamate *Composable* descrivono cosa disegnare dato lo stato corrente). Non c'è alcun layout XML
in `res/layout/` — solo splash, drawable e tema.

## Single Activity

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 41-50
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

`installSplashScreen()` rispetta l'API splash di sistema (Android 12+); `enableEdgeToEdge()`
disegna sotto le system bar; `setContent { … }` monta l'albero Compose. Tutto qui.

## Possesso dei ViewModel

Tutti i ViewModel sono **creati una sola volta a livello Activity** come parametri default del
Composable root, e passati per riferimento:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 63-72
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

`viewModel()` è l'helper Compose che restituisce (o crea) un `AndroidViewModel` legato al più
vicino `ViewModelStoreOwner` — qui, l'Activity. Essendo l'Activity l'unico owner, i ViewModel
sopravvivono ai cambi di schermata e di configurazione (rotazione, cambio locale) gratuitamente.

## Navigazione: `NavigationSuiteScaffold`

**Non c'è un `NavController`**. La navigazione è una sola `var currentDestination` più un `when`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 86, 103-119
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

`NavigationSuiteScaffold` (componente Material 3 *adaptive*) sceglie automaticamente il
container giusto:

| Form factor | Renderizza come |
|-------------|-----------------|
| Telefono (compact) | Bottom navigation |
| Tablet (medium) | Side rail |
| Schermo grande | Drawer permanente |

`rememberSaveable` (≈ `useState` di React ma persistito attraverso i cambi di configurazione via
`Bundle`) mantiene il tab selezionato attraverso la rotazione.

### `AppDestinations`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 52-61
enum class AppDestinations(@StringRes val label: Int, @DrawableRes val icon: Int) {
    VEHICLES(R.string.nav_vehicles,  R.drawable.ic_car),
    REFUELS(R.string.nav_refuels,    R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services,  R.drawable.ic_build),
    REPORTS(R.string.nav_reports,    R.drawable.ic_assessment),
    SETTINGS(R.string.nav_settings,  R.drawable.ic_settings),
}
```

`@StringRes` e `@DrawableRes` sono *annotation lint* di AndroidX che vincolano un `Int` a essere
un ID di risorsa al compile time.

## Schermate

Ogni tab corrisponde a un file in `ui/screen/`. Sono Composable puri e ricevono input via
parametri — non leggono singleton né `LocalContext`.

| Tab | Schermata |
|-----|-----------|
| `VEHICLES` | `VehiclesScreen.kt` |
| `REFUELS` | `VehicleRefuelsScreen.kt` |
| `SERVICES` | `VehicleServicesScreen.kt` (ospita sotto-schermate per *tipi*, *lista*, *promemoria*) |
| `REPORTS` | `ReportsScreen.kt` |
| `SETTINGS` | `SettingsScreen.kt` |

`SERVICES` è l'unica che si dirama in più sotto-schermate sorelle
(`VehicleServiceListScreen`, `VehicleServiceTypesScreen`, `VehicleServiceReminderListScreen`),
selezionate via tab/segmented control all'interno della schermata stessa.

## Dialog

Tutte le form di add/edit e i confirm vivono in `ui/dialog/`:

| Scopo | File |
|-------|------|
| Form (add/edit) | `VehicleFormDialog`, `VehicleRefuelFormDialog`, `VehicleServiceFormDialog`, `VehicleServiceTypeFormDialog`, `VehicleServiceReminderFormDialog` |
| Conferme | `DeleteConfirmationDialog`, `RestoreConfirmDialog`, `SeedConfirmDialog` |
| Progress | `StepProgressDialog` (usato dal backup/restore) |
| Helper | `IconRegistry` (icone esposte nel form dei tipi) |

Una form dialog è un Composable stateful (fa `remember` dei propri campi) che chiama indietro con
l'entità completa al salvataggio, ed è dismissato dal parent. Il parent decide quale dialog è
visibile tenendo un `var dialog: Dialog? by remember { … }`.

## Componenti, sezioni, tema

- `ui/component/` — piccoli Composable riusabili. Notabili: `TankStatusBar` (renderizza
  l'indicatore 0–100% del livello), `ReportCard`, `LabeledDropdown`, `StatusStepRow`.
- `ui/section/` — sotto-blocchi di `SettingsScreen` estratti per leggibilità:
  `BackupSection`, `ColorSeedSection`.
- `ui/theme/` — tema Material 3. `MyVehiclesTheme(colorSeed)` (`Theme.kt`) passa il seed alla
  libreria **material-kolor**, che deriva una palette Material 3 completa da un singolo `Int`.
  `PredefinedColors.kt` elenca i seed selezionabili dall'utente.

## Gestione del locale

Il locale è un'*impostazione utente*, non di sistema — il cambio lingua dentro l'app è gestito
da:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, righe 76-83
LaunchedEffect(settings.locale) {
    val localeManager = context.getSystemService(LocaleManager::class.java)
    localeManager.applicationLocales = if (settings.locale.isEmpty()) {
        LocaleList.getEmptyLocaleList()
    } else {
        LocaleList.forLanguageTags(settings.locale)
    }
}
```

`LocaleManager` è l'API API 33+ per impostare locale per-app — Android ricrea l'Activity con il
locale scelto, prendendo `res/values-it/strings.xml` ecc.

`LaunchedEffect(key)` (≈ `useEffect` di React keyed su `key`) rigira il blocco quando — e solo
quando — `key` cambia.
