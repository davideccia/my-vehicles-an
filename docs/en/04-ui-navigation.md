# 04 — UI and Navigation

> See also: [05 — ViewModel](05-viewmodels.md), [03 — Data Flow](03-data-flow.md).

## UI Architecture Summary

The app is entirely **Jetpack Compose**, based on a **single Activity** (`MainActivity`) and no `Fragment`s. Navigation is internal to a `NavigationSuiteScaffold` that changes layout (bottom bar / navigation rail) based on screen size.

```text
ComponentActivity (MainActivity)
    └─ setContent { MyVehiclesApp() }
           └─ MyVehiclesTheme(colorSeed)
                 └─ NavigationSuiteScaffold
                       ├─ VEHICLES   → VehiclesScreen
                       ├─ REFUELS    → VehicleRefuelsScreen
                       ├─ SERVICES   → VehicleServicesScreen ─┬─ VehicleServiceListScreen
                       │                                       ├─ VehicleServiceTypesScreen
                       │                                       └─ VehicleServiceReminderListScreen
                       └─ SETTINGS   → SettingsScreen
```

## `MainActivity`

**File**: `app/src/main/java/com/davideccia/myvehicles/MainActivity.kt`

Responsibilities:

- call `installSplashScreen()` before `super.onCreate` (AndroidX SplashScreen API);
- extend `ComponentActivity`;
- enable `enableEdgeToEdge()`;
- instantiate with `viewModel()` **all** ViewModels at the Activity level (passed as parameters to `MyVehiclesApp`);
- handle **language switching** via `LocaleManager` by observing `settings.locale` with `LaunchedEffect`;
- wire up `MyVehiclesTheme(colorSeed = settings.colorSeed)`;
- host the `NavigationSuiteScaffold` and route each `AppDestinations` entry to the corresponding screen;
- pre-collect all relevant `Flow`s (`collectAsState`, `collectAsLazyPagingItems`) and pass them as parameters to Screens as part of the UDF pattern.

### Splash Screen

The activity is declared in `AndroidManifest.xml` with `android:theme="@style/Theme.MyVehicles.SplashScreen"`.
`Theme.MyVehicles.SplashScreen` (defined in `res/values/themes.xml`) is a child of `Theme.SplashScreen` with:

- `windowSplashScreenBackground = @color/black`
- `windowSplashScreenAnimatedIcon = @mipmap/ic_launcher_foreground`
- `windowSplashScreenIconBackgroundColor = @color/splash_icon_bg` (defined in `res/values/colors.xml`)
- `postSplashScreenTheme = @style/Theme.MyVehicles`

`installSplashScreen()` finalises the transition to the app theme before `setContent { … }` runs.

### `enum AppDestinations`

```kotlin
enum class AppDestinations(@StringRes val label: Int, @DrawableRes val icon: Int) {
    VEHICLES(R.string.nav_vehicles, R.drawable.ic_car),
    REFUELS(R.string.nav_refuels,   R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services, R.drawable.ic_build),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}
```

The `label` parameter is declared in the enum but is currently **disabled** in the navigation item
(`label = null` in `MainActivity.kt:106`): only the icon and `contentDescription` are shown in
the bottom bar / navigation rail.

The current destination state is stored with `rememberSaveable` to survive rotations:

```kotlin
var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
```

### ViewModel ↔ Screen Wiring

`MyVehiclesApp` does not delegate instantiation to individual Screens: ViewModels are **default parameters** of the main Composable, so:

- in production they are created with `viewModel()`;
- in tests and previews they can be replaced.

All `Flow`s are collected **exactly once** in `MyVehiclesApp` and the results are propagated by parameter. This reduces Screen complexity; Screens become stateless with respect to the ViewModel but "stateful" with respect to local UI state (form fields, snackbar host).

## Main Screens (`ui/screen/`)

### `VehiclesScreen.kt` (257 lines)

Shows the vehicle list in `LazyColumn` from `LazyPagingItems<Vehicle>`.

- Composable: `VehiclesScreen(vehicles, onAddVehicle, onEditVehicle, onDeleteVehicle, deleteError)`.
- Internal item composable: `VehicleItem(vehicle, onEdit, onDelete)`.
- Opens `VehicleFormDialog` for add/edit; `DeleteConfirmationDialog` for deletion.
- Reacts to `deleteError: SharedFlow<DeleteVehicleError>` by showing a snackbar depending on the cause (`HasRefuels` / `HasServices` / `HasServiceReminders`).
- Has a `@PreviewScreenSizes VehiclesScreenPreview()`.

### `VehicleRefuelsScreen.kt` (311 lines)

Paginated list of refuels with:

- vehicle filter (`ExposedDropdownMenuBox`);
- calls to `onAddRefuel` / `onEditRefuel` / `onDeleteRefuel`;
- observation of `addRefuelResult: SharedFlow<SaveRecordResult>` to show odometer errors or success;
- internal `RefuelItem` that uses `TankStatusBar` (see `ui/component/`).

Formatting depends on settings: `formatDate(date)` and `currencySymbol()` come from extensions in `data/AppSettings.kt`.

### `VehicleServicesScreen.kt` (424 lines)

Composite screen: hosts the paginated service list **and** opens, on request, two sub-pages:

- `VehicleServiceTypesScreen` (service type management);
- `VehicleServiceReminderListScreen` (reminder management with progress bars).

Navigation between the "main screen" and a sub-page uses a local Compose `var` and a `BackHandler { … }` to intercept the back button.

### `VehicleServiceListScreen.kt`, `VehicleServiceTypesScreen.kt`, `VehicleServiceReminderListScreen.kt`

Sub-screens accessible from `VehicleServicesScreen`. The latter wires internal navigation by passing `LazyPagingItems`, `serviceTypes`, `maxRefuelOdometerByVehicle` aggregations, etc.

`VehicleServiceReminderListScreen` (493 lines) calculates the **progress percentage** for each reminder by combining:

- `every` (km between services) from `VehicleServiceReminder`;
- `lastServiceByVehicleAndType.lastOdometer` as the starting point;
- `max(maxRefuel, maxService)` as the vehicle's current odometer.

Shows a `LinearProgressIndicator` (colored as a warning when it exceeds 100%).

### `SettingsScreen.kt` (665 lines)

The most feature-rich screen. Sections:

1. **Language** (it / en / system).
2. **Material 3 color seed**: chip list of predefined colors from `PREDEFINED_COLOR_INT_LIST`.
3. **Date format**: `d/m/Y` or `Y-m-d`.
4. **Currency**: `EUR` (€) or `USD` ($).
5. **Backup agent URL**: input with `Patterns.WEB_URL` validation, ping button that calls `pingBackupAgent()`.
6. **Backup / Restore**: launches `performBackup()` and `performRestore()`. Shows `BackupProgressDialog` / `RestoreProgressDialog` by observing `BackupState`/`RestoreState`.
7. **Seed database**: button that invokes `seedDatabase()` (no `BuildConfig.DEBUG` guard in the ViewModel; the UI always shows this section).

Also shows `BuildConfig.VERSION_NAME` as version info.

## Dialogs (`ui/dialog/`)

| Dialog | File | Function |
|--------|------|----------|
| `VehicleFormDialog` | `VehicleFormDialog.kt` | Add/edit vehicle. Exposes `labelRes` enum for field labels. |
| `VehicleRefuelFormDialog` | `VehicleRefuelFormDialog.kt` | Add/edit refuel. Includes preview `TankStatusBar`. |
| `VehicleServiceFormDialog` | `VehicleServiceFormDialog.kt` | Add/edit service (icon picker via `iconVectorForKey`). |
| `VehicleServiceTypeFormDialog` | `VehicleServiceTypeFormDialog.kt` | Add/edit service type with icon grid. |
| `VehicleServiceReminderFormDialog` | `VehicleServiceReminderFormDialog.kt` | Add/edit reminder (type + km frequency). |
| `DeleteConfirmationDialog` | `DeleteConfirmationDialog.kt` | Generic delete confirmation modal. |
| `IconRegistry` | `IconRegistry.kt` | Non-UI helper: maps string `key` → `ImageVector`, list `selectableIcons`. |

`IconRegistry.iconVectorForKey(key: String): ImageVector` returns the Material 3 icon corresponding
to the key stored in `VehicleServiceType.icon`. Keys are for example `mdi-car-wrench`, `mdi-oil`,
etc., chosen to be independent of the Compose class.

## Reusable Components (`ui/component/`)

### `TankStatusBar`

**File**: `ui/component/TankStatusBar.kt` — a horizontal bar that colors a `[0..100]` percentage as
a tank fill indicator. Used in `VehicleRefuelsScreen.RefuelItem` and in `VehicleRefuelFormDialog`.

## Theme (`ui/theme/`)

### `MyVehiclesTheme`

**File**: `ui/theme/Theme.kt`

```kotlin
@Composable
fun MyVehiclesTheme(darkTheme: Boolean = isSystemInDarkTheme(), colorSeed: Int? = null, content: …) {
    val colorScheme = if (colorSeed != null)
        dynamicColorScheme(seedColor = Color(colorSeed), isDark = darkTheme, isAmoled = false)  // material-kolor
    else if (darkTheme) dynamicDarkColorScheme(context)  // Material You system seed
    else dynamicLightColorScheme(context)
    MaterialTheme(colorScheme, Typography, content)
}
```

If the user has not chosen a seed, the app uses the **system dynamic color** (Material You). If they
have, `material-kolor` generates the full scheme from the seed persisted in DataStore.

### `PredefinedColors.kt`

Defines two lists:

- `PREDEFINED_COLOR_INT_LIST: List<Int>` — used by `SettingsScreen` for the chip grid;
- `PREDEFINED_COLOR_HEX_LIST: List<String>` — used by `DatabaseSeeder` to assign random colors to demo vehicles.

## Interaction Model

The adopted pattern is **full state hoisting**: no Screen holds direct references to ViewModels
(except `SettingsScreen`, which receives `settingsViewModel: SettingsViewModel` directly due to the
complexity of backup interactions). All other Screens receive:

- Compose collections (`LazyPagingItems`, `List<Vehicle>`, `List<VehicleServiceType>`, …);
- callbacks (`onAdd*`, `onEdit*`, `onDelete*`, `on*VehicleFilterChange`);
- `SharedFlow`s of errors/results for side-effects not representable as state (snackbar, toast).

This pattern makes Screens testable in isolation (see `androidTest/.../ui/screen/VehiclesScreenTest.kt`).
