# 04 — UI e navigazione

> Vedi anche: [05 — ViewModel](05-viewmodels.md), [03 — Flusso dati](03-flusso-dati.md).

## Architettura UI in sintesi

L'app è completamente **Jetpack Compose**, basata su una **singola Activity** (`MainActivity`) e nessun `Fragment`. La navigazione è interna a un `NavigationSuiteScaffold` che cambia layout (bottom bar / navigation rail) in base alle dimensioni dello schermo.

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

Responsabilità:

- chiamare `installSplashScreen()` prima di `super.onCreate` (AndroidX SplashScreen API);
- estendere `ComponentActivity`;
- abilitare `enableEdgeToEdge()`;
- istanziare con `viewModel()` **tutti** i ViewModel a livello di Activity (vengono passati come parametro a `MyVehiclesApp`);
- gestire il **cambio lingua** via `LocaleManager` ascoltando `settings.locale` con `LaunchedEffect`;
- collegare `MyVehiclesTheme(colorSeed = settings.colorSeed)`;
- ospitare il `NavigationSuiteScaffold` e instradare ogni voce di `AppDestinations` allo schermo corrispondente;
- pre-collezionare tutti i `Flow` rilevanti (`collectAsState`, `collectAsLazyPagingItems`) e passarli come parametri agli Screen come parte del pattern UDF.

### Splash screen

L'activity è dichiarata in `AndroidManifest.xml` con `android:theme="@style/Theme.MyVehicles.SplashScreen"`.
`Theme.MyVehicles.SplashScreen` (definito in `res/values/themes.xml`) è figlio di `Theme.SplashScreen` con:

- `windowSplashScreenBackground = @color/black`
- `windowSplashScreenAnimatedIcon = @mipmap/ic_launcher_foreground`
- `windowSplashScreenIconBackgroundColor = @color/splash_icon_bg` (definito in `res/values/colors.xml`)
- `postSplashScreenTheme = @style/Theme.MyVehicles`

`installSplashScreen()` finalizza la transizione al tema applicativo prima che `setContent { … }` venga eseguito.

### `enum AppDestinations`

```kotlin
enum class AppDestinations(@StringRes val label: Int, @DrawableRes val icon: Int) {
    VEHICLES(R.string.nav_vehicles, R.drawable.ic_car),
    REFUELS(R.string.nav_refuels,   R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services, R.drawable.ic_build),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}
```

Il parametro `label` è dichiarato nell'enum ma è attualmente **disabilitato** nell'item di navigazione
(`label = null` in `MainActivity.kt:106`): nella bottom bar / navigation rail sono visibili solo l'icona
e la `contentDescription`.

Lo stato della destinazione corrente è memorizzato con `rememberSaveable` per sopravvivere alle rotazioni:

```kotlin
var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
```

### Cablaggio ViewModel ↔ Screen

`MyVehiclesApp` non delega l'istanziazione ai singoli Screen: i ViewModel sono **default parameter** del Composable principale, quindi:

- in produzione vengono creati con `viewModel()`;
- nei test e nelle preview possono essere sostituiti.

Tutti i `Flow` sono raccolti **una sola volta** in `MyVehiclesApp` e i risultati sono propagati per parametro. Questo riduce la complessità degli Screen, che diventano stateless rispetto al ViewModel ma "stateful" rispetto agli stati locali UI (campi di form, snackbar host).

## Schermate principali (`ui/screen/`)

### `VehiclesScreen.kt` (257 righe)

Mostra la lista dei veicoli in `LazyColumn` partendo da `LazyPagingItems<Vehicle>`.

- Composable: `VehiclesScreen(vehicles, onAddVehicle, onEditVehicle, onDeleteVehicle, deleteError)`.
- Item composable interno: `VehicleItem(vehicle, onEdit, onDelete)`.
- Apre `VehicleFormDialog` per add/edit; `DeleteConfirmationDialog` per eliminazione.
- Reagisce a `deleteError: SharedFlow<DeleteVehicleError>` mostrando uno snackbar dipendente dalla causa (`HasRefuels` / `HasServices` / `HasServiceReminders`).
- Ha una `@PreviewScreenSizes VehiclesScreenPreview()`.

### `VehicleRefuelsScreen.kt` (311 righe)

Lista paginata dei rifornimenti con:

- filtro per veicolo (`ExposedDropdownMenuBox`);
- chiamata a `onAddRefuel` / `onEditRefuel` / `onDeleteRefuel`;
- ascolto di `addRefuelResult: SharedFlow<SaveRecordResult>` per mostrare errori contachilometri o successo;
- `RefuelItem` interno che usa `TankStatusBar` (vedi `ui/component/`).

Formattazione dipendente dai settings: `formatDate(date)` e `currencySymbol()` provengono dalle estensioni in `data/AppSettings.kt`.

### `VehicleServicesScreen.kt` (424 righe)

Schermata composita: ospita la lista dei servizi paginata **e** apre, su richiesta, due sotto-pagine:

- `VehicleServiceTypesScreen` (gestione anagrafica tipi);
- `VehicleServiceReminderListScreen` (gestione promemoria con barre di avanzamento).

La navigazione tra "schermo principale" e sotto-pagina avviene con un `var` Compose locale e un `BackHandler { … }` per intercettare il tasto indietro.

### `VehicleServiceListScreen.kt`, `VehicleServiceTypesScreen.kt`, `VehicleServiceReminderListScreen.kt`

Sotto-schermate accessibili da `VehicleServicesScreen`. Quest'ultima cablerà la navigazione interna passando le `LazyPagingItems`, i `serviceTypes`, le aggregazioni `maxRefuelOdometerByVehicle` ecc.

`VehicleServiceReminderListScreen` (493 righe) calcola la **percentuale di avanzamento** di ogni promemoria combinando:

- `every` (km tra interventi) del `VehicleServiceReminder`;
- `lastServiceByVehicleAndType.lastOdometer` per il punto di partenza;
- `max(maxRefuel, maxService)` per il km attuale del veicolo.

Mostra `LinearProgressIndicator` colorato (warning quando supera 100%).

### `SettingsScreen.kt` (665 righe)

La schermata più ricca. Sezioni:

1. **Lingua** (it / en / system).
2. **Seme cromatico Material 3**: lista chip di colori predefiniti da `PREDEFINED_COLOR_INT_LIST`.
3. **Formato data**: `d/m/Y` o `Y-m-d`.
4. **Valuta**: `EUR` (€) o `USD` ($).
5. **Backup agent URL**: input con validazione `Patterns.WEB_URL`, pulsante ping che chiama `pingBackupAgent()`.
6. **Backup / Restore**: lanciano `performBackup()` e `performRestore()`. Mostrano `BackupProgressDialog` / `RestoreProgressDialog` osservando `BackupState`/`RestoreState`.
7. **Seed database**: bottone che invoca `seedDatabase()` (il ViewModel non ha guardia `BuildConfig.DEBUG`; la sezione viene mostrata in ogni build).

Mostra anche `BuildConfig.VERSION_NAME` come informativa di versione.

## Dialoghi (`ui/dialog/`)

| Dialog | File | Funzione |
|--------|------|----------|
| `VehicleFormDialog` | `VehicleFormDialog.kt` | Add/edit veicolo. Espone enum `labelRes` per le label dei campi. |
| `VehicleRefuelFormDialog` | `VehicleRefuelFormDialog.kt` | Add/edit rifornimento. Include `TankStatusBar` di anteprima. |
| `VehicleServiceFormDialog` | `VehicleServiceFormDialog.kt` | Add/edit servizio (selettore icona via `iconVectorForKey`). |
| `VehicleServiceTypeFormDialog` | `VehicleServiceTypeFormDialog.kt` | Add/edit tipo di servizio con grid di icone. |
| `VehicleServiceReminderFormDialog` | `VehicleServiceReminderFormDialog.kt` | Add/edit promemoria (tipo + frequenza km). |
| `DeleteConfirmationDialog` | `DeleteConfirmationDialog.kt` | Modale generico di conferma eliminazione. |
| `IconRegistry` | `IconRegistry.kt` | Helper non-UI: mappa stringa `key` → `ImageVector`, lista `selectableIcons`. |

`IconRegistry.iconVectorForKey(key: String): ImageVector` restituisce l'icona Material 3 corrispondente alla chiave salvata in `VehicleServiceType.icon`. Le chiavi sono ad esempio `mdi-car-wrench`, `mdi-oil`, ecc., scelte per essere indipendenti dalla classe Compose.

## Componenti riutilizzabili (`ui/component/`)

### `TankStatusBar`

**File**: `ui/component/TankStatusBar.kt` — barra orizzontale che colora una percentuale `[0..100]` come riempimento del serbatoio. Usata in `VehicleRefuelsScreen.RefuelItem` e in `VehicleRefuelFormDialog`.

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

Se l'utente non ha scelto un seme, l'app usa il **dynamic color** del sistema (Material You). Se l'ha scelto, `material-kolor` genera lo schema completo a partire dal seme persistito in DataStore.

### `PredefinedColors.kt`

Definisce due liste:

- `PREDEFINED_COLOR_INT_LIST: List<Int>` — usata dalla `SettingsScreen` per la griglia di chip;
- `PREDEFINED_COLOR_HEX_LIST: List<String>` — usata da `DatabaseSeeder` per assegnare colori casuali ai veicoli demo.

## Modello di interazione

Il pattern adottato è **state hoisting completo**: nessuno Screen detiene riferimenti diretti ai ViewModel (eccetto `SettingsScreen` che riceve direttamente `settingsViewModel: SettingsViewModel` per la complessità delle interazioni di backup). Tutti gli altri Screen ricevono:

- collezioni Compose (`LazyPagingItems`, `List<Vehicle>`, `List<VehicleServiceType>`, …);
- callbacks (`onAdd*`, `onEdit*`, `onDelete*`, `on*VehicleFilterChange`);
- `SharedFlow` di errori/risultati per side-effect non rappresentabili come stato (snackbar, toast).

Questo schema rende gli Screen testabili in isolamento (vedi `androidTest/.../ui/screen/VehiclesScreenTest.kt`).
