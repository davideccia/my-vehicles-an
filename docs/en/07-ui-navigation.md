# 07 — UI & Navigation

> See also: [06 — Data Flow](06-data-flow.md), [08 — ViewModels](08-viewmodels.md), [10 — Configuration & Settings](10-configuration-env.md).

The UI is **100% Jetpack Compose** (≈ a declarative UI toolkit, similar to React or SwiftUI:
functions called *Composables* describe what to draw given the current state). There is no XML
layout file in `res/layout/` — only the splash, drawables, and themes.

## Single Activity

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

`installSplashScreen()` honours the system splash API (Android 12+); `enableEdgeToEdge()` lets the
content draw under system bars; `setContent { … }` mounts the Compose tree. That's the entirety
of the platform-side code.

## ViewModel ownership

All ViewModels are **created once at the Activity level** as default parameters of the root
Composable, and passed down by reference:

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

`viewModel()` is the Compose helper that returns (or creates) an `AndroidViewModel` scoped to the
nearest `ViewModelStoreOwner` — here, the Activity. Since the Activity is the only owner, the
ViewModels survive screen swaps and configuration changes (rotation, locale change) for free.

## Navigation: `NavigationSuiteScaffold`

There is **no `NavController`**. Navigation is a single `var currentDestination` plus a `when`:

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

`NavigationSuiteScaffold` (Material 3 *adaptive* component) automatically picks the right
container for the device:

| Form factor | Renders as |
|-------------|-----------|
| Phone (compact) | Bottom navigation bar |
| Tablet (medium) | Side rail |
| Large screen | Permanent navigation drawer |

`rememberSaveable` (≈ React's `useState` but persisted across configuration changes through
`Bundle`) keeps the selected tab across rotation.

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

`@StringRes` and `@DrawableRes` are *AndroidX lint annotations* that constrain `Int` values to
resource IDs at compile time.

## Screens

Each tab maps to one top-level screen file under `ui/screen/`. They are pure Composables and
take their inputs as parameters — never reading singletons or `LocalContext`.

| Tab | Screen |
|-----|--------|
| `VEHICLES` | `VehiclesScreen.kt` |
| `REFUELS` | `VehicleRefuelsScreen.kt` |
| `SERVICES` | `VehicleServicesScreen.kt` (hosts sub-screens for *service types*, *service list*, *reminders*) |
| `REPORTS` | `ReportsScreen.kt` |
| `SETTINGS` | `SettingsScreen.kt` |

The `SERVICES` screen is the only one that fans out into multiple sibling sub-screens
(`VehicleServiceListScreen`, `VehicleServiceTypesScreen`, `VehicleServiceReminderListScreen`),
selected through tab/segmented controls inside the screen itself.

## Dialogs

All add/edit and confirm flows live in `ui/dialog/`:

| Purpose | Files |
|---------|-------|
| Form dialogs (add/edit) | `VehicleFormDialog`, `VehicleRefuelFormDialog`, `VehicleServiceFormDialog`, `VehicleServiceTypeFormDialog`, `VehicleServiceReminderFormDialog` |
| Confirmation dialogs | `DeleteConfirmationDialog`, `RestoreConfirmDialog`, `SeedConfirmDialog` |
| Progress | `StepProgressDialog` (used by backup/restore) |
| Helpers | `IconRegistry` (icons exposed in service-type form) |

A form dialog is a stateful Composable (it `remember`s its draft fields) that calls back with a
fully-formed entity on save, and is dismissed by the parent. The parent decides which dialog is
visible by holding a `var dialog: Dialog? by remember { … }` flag.

## Components, sections, theme

- `ui/component/` — small reusable Composables. Notable: `TankStatusBar` (renders the 0–100%
  fuel-level indicator), `ReportCard`, `LabeledDropdown`, `StatusStepRow`.
- `ui/section/` — sub-blocks of `SettingsScreen` extracted for readability:
  `BackupSection`, `ColorSeedSection`.
- `ui/theme/` — Material 3 theme. `MyVehiclesTheme(colorSeed)` (`Theme.kt`) feeds the seed into
  the **material-kolor** library to derive a full Material 3 palette from a single `Int`.
  `PredefinedColors.kt` lists the user-pickable seeds.

## Locale handling

Locale is a *user setting*, not a system one — switching language inside the app is supported via:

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

`LocaleManager` is the API 33+ way to set per-app locales — Android then re-creates the Activity
with the chosen locale, picking the appropriate `res/values-it/strings.xml` etc.

`LaunchedEffect(key)` (≈ React's `useEffect` keyed on `key`) re-runs the block whenever `key`
changes — and only then.
