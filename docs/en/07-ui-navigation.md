# 07 — UI & Navigation

> See also: [06 — Data Flow](06-data-flow.md) | [08 — ViewModels](08-viewmodels.md) | [10 — Configuration & Env](10-configuration-env.md)

The UI is 100% Jetpack Compose. A `Composable` (≈ a Kotlin function annotated with `@Composable` that describes part of the UI declaratively; whenever its inputs change Compose re-runs the function and updates only what changed — similar to React components) function is the basic UI building block.

## Navigation

`NavigationSuiteScaffold` (≈ an adaptive layout component that renders a bottom navigation bar on compact-width screens such as phones, and a side navigation rail on medium/expanded screens such as tablets) is the root layout. It is instantiated once inside `MyVehiclesApp` in `MainActivity.kt`.

The current destination is tracked in a `rememberSaveable` (≈ a `remember` that survives configuration changes such as screen rotation, unlike plain `remember` which only survives recompositions) state variable:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 86-87
var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
```

### `AppDestinations` Enum

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 52-61
enum class AppDestinations(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    VEHICLES(R.string.nav_vehicles, R.drawable.ic_car),
    REFUELS(R.string.nav_refuels, R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services, R.drawable.ic_build),
    REPORTS(R.string.nav_reports, R.drawable.ic_assessment),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}
```

Each entry carries a string resource ID for the label and a drawable resource ID for the icon. There are five tabs (VEHICLES, REFUELS, SERVICES, REPORTS, SETTINGS).

### Navigation Flow

```mermaid
flowchart LR
    Nav["NavigationSuiteScaffold\nAppDestinations enum"]
    V["VehiclesScreen"]
    R["VehicleRefuelsScreen"]
    S["VehicleServicesScreen"]
    Rp["ReportsScreen"]
    St["SettingsScreen"]

    Nav -- "VEHICLES" --> V
    Nav -- "REFUELS" --> R
    Nav -- "SERVICES" --> S
    Nav -- "REPORTS" --> Rp
    Nav -- "SETTINGS" --> St
```

`MainActivity` owns all navigation state and passes pre-collected state and callbacks to each screen. There is no Jetpack Navigation component.

## Screens

| File | Tab | Displays |
|------|-----|---------|
| `VehiclesScreen.kt` | VEHICLES | Paged list of vehicles; FAB to add; edit/delete/attachments buttons per row |
| `VehicleRefuelsScreen.kt` | REFUELS | Paged list of refuels; vehicle filter dropdown; FAB to add |
| `VehicleServicesScreen.kt` | SERVICES | Tab host for services list, reminders list, and service types list |
| `VehicleServiceListScreen.kt` | (sub) | Paged list of service events; each row has an attachments action button |
| `VehicleServiceReminderListScreen.kt` | (sub) | Paged list of reminders with progress indicators |
| `VehicleServiceTypesScreen.kt` | (sub) | List of service type categories |
| `AttachmentsScreen.kt` | (nested in VEHICLES or SERVICES) | List of attachments for a single owner record; add, open, save, and delete controls |
| `ReportsScreen.kt` | REPORTS | Expandable clusters (Refuels, Services) with computed statistics |
| `SettingsScreen.kt` | SETTINGS | Locale, color seed, date format, currency, backup URL/API key |

Each screen `Composable` receives all data it needs as parameters — it does not access ViewModels directly. This keeps screens pure and testable.

### `AttachmentsScreen` and Nested Navigation

`AttachmentsScreen` is a *nested screen* used in both the VEHICLES tab and the SERVICES tab. It is shown when the user taps the attach icon on a vehicle row or a service row. Navigation is driven by a local state variable in each host screen. Both follow the same pattern:

**In `VehiclesScreen`** (VEHICLES tab):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 77-110
var vehicleForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }

BackHandler(enabled = vehicleForAttachmentsId != null) {
    vehicleForAttachmentsId = null
}

vehicleForAttachmentsId?.let { id ->
    AttachmentsScreen(
        ownerType = AttachmentOwnerType.VEHICLE,
        ownerId = id,
        title = stringResource(R.string.attachments_title, stringResource(R.string.nav_vehicles)),
        onBack = { vehicleForAttachmentsId = null },
        modifier = modifier
    )
    return
}
```

**In `VehicleServicesScreen`** (SERVICES tab):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehicleServicesScreen.kt, lines 104-128
var serviceForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }

BackHandler(enabled = serviceForAttachmentsId != null) {
    serviceForAttachmentsId = null
}

serviceForAttachmentsId?.let { id ->
    AttachmentsScreen(
        ownerType = AttachmentOwnerType.VEHICLE_SERVICE,
        ownerId = id,
        …
        onBack = { serviceForAttachmentsId = null }
    )
}
```

When the state variable is non-null, `AttachmentsScreen` is rendered over the host list. Pressing the system back button (intercepted by `BackHandler`) clears the state and returns to the list. There is no Jetpack Navigation component involved — state-driven overlay is consistent with the rest of the app.

`AttachmentsScreen` maintains a `pendingSave: Attachment?` state variable and a `CreateDocument("*/*")` ActivityResult launcher for the save flow. When the user chooses **Save** from the chip dropdown, the screen stores the target attachment in `pendingSave`, launches the "Save as" dialog, and on URI result calls `AttachmentViewModel.exportTo(att, uri)`.

### Example: `VehiclesScreen` Signature

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 66-72
@Composable
fun VehiclesScreen(
    vehicles: LazyPagingItems<Vehicle>,
    onAddVehicle: (Vehicle) -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (Vehicle) -> Unit,
    deleteError: SharedFlow<DeleteVehicleError>? = null,
```

## Dialogs

Dialogs are full-screen modal `Composable` functions displayed conditionally. Each is controlled by a nullable state variable (e.g. `var vehicleToEdit by remember { mutableStateOf<Vehicle?>(null) }`).

| File | Purpose |
|------|---------|
| `VehicleFormDialog.kt` | Add or edit a vehicle (same dialog, `vehicle = null` for add) |
| `VehicleRefuelFormDialog.kt` | Add or edit a *refuel* record |
| `VehicleServiceFormDialog.kt` | Add or edit a *service* record |
| `VehicleServiceTypeFormDialog.kt` | Add or edit a *service type* |
| `VehicleServiceReminderFormDialog.kt` | Add or edit a *service reminder* |
| `DeleteConfirmationDialog.kt` | Generic "are you sure?" confirmation |
| `RestoreConfirmDialog.kt` | Confirms that a restore will overwrite all local data |
| `SeedConfirmDialog.kt` | Confirms replacing the database with demo/seed data |
| `StepProgressDialog.kt` | Shows the PING → UPLOAD/IMPORT step progress during backup/restore |
| `IconRegistry.kt` | Maps icon name strings to `ImageVector` objects for service type icons |

## Components

Reusable `Composable` functions used across multiple screens:

| File | What it renders |
|------|----------------|
| `TankStatusBar.kt` | A horizontal progress bar showing the fuel tank fill level (0–100 %) |
| `ReportCard.kt` | A Material 3 `Card` with a title and a content slot, used for each report metric |
| `StatusStepRow.kt` | A row with an icon (running/success/error) and a label, used in `StepProgressDialog` |
| `LabeledDropdown.kt` | An `ExposedDropdownMenuBox` with a leading label, used for vehicle filter dropdowns |
| `AttachmentChip.kt` | A card representing one attachment: shows file name, size, and a thumbnail or file-type icon; a `MoreVert` dropdown offers **Open** (system viewer) and **Save** (export to a user-chosen location) actions; a separate close button triggers deletion |

## Sections

Sub-blocks embedded inside `SettingsScreen`:

| File | Content |
|------|---------|
| `BackupSection.kt` | Backup agent URL field, API key field, ping button, backup button, restore button, dashboard stats |
| `ColorSeedSection.kt` | Row of colour swatches; tapping one sets `colorSeed` in settings |

## Theme

`MyVehiclesTheme` is a thin wrapper around `MaterialTheme` that selects the color scheme:

- If `colorSeed != null`: uses `dynamicColorScheme(seedColor = Color(colorSeed), ...)` from material-kolor to generate a full Material 3 palette from a single *seed color* (≈ a single ARGB integer from which an entire harmonious color palette is derived using the Material Color System algorithm).
- If `colorSeed == null`: uses the system dynamic colors (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), which follow the wallpaper on Android 12+.

`PredefinedColors` supplies a fixed list of nine hex colors that the user can choose from in `ColorSeedSection`. Dark/light mode follows the system setting (`isSystemInDarkTheme()`).
