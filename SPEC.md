# SPEC.md — MyVehicles

## §G — Goal
Android app manage user vehicles + refuels. Bottom nav: "Veicoli" + "Rifornimenti" tabs, full i18n via string resources.

## §C — Constraints
- Min SDK 35, Target SDK 36
- Kotlin 2.2.10, Compose BOM 2025.12.00
- Material3 `NavigationSuiteScaffold` (adaptive: bottom on phone, rail on tablet)
- All user-visible strings in `strings.xml`; no hardcoded string literals in Compose
- Single-module app (`app/`)
- Room 2.7.x + KSP plugin for local persistence (no kapt; Kotlin 2.x requires KSP); DB version bump requires `Migration` object — no destructive migration
- `java.time.LocalDate` for dates (min SDK 35 ≥ API 26, no ThreeTenBP needed)
- Preferences DataStore for settings persistence (no SharedPreferences)
- Per-app language via `LocaleManager.setApplicationLocales()` (API 33+, min SDK 35 → always available); locale stored as BCP-47 tag
- Custom theme seed: `dynamicColorScheme(context, seed)` from Material3 (API 31+, min SDK 35 → always available)

## §I — Interfaces
| id | surface | notes |
|----|---------|-------|
| I1 | `AppDestinations` enum | nav destinations; label via `@StringRes Int`, icon via `@DrawableRes Int` |
| I2 | `strings.xml` | i18n source of truth for all UI labels |
| I3 | `MainActivity` / `MyVehiclesApp` | entry composable; owns nav state |
| I4 | `Vehicle` @Entity data class | fields: `id:String`, `plateNumber:String`, `brand:String`, `model:String`, `year:Int`, `fuelType:FuelType`, `purchaseDate:LocalDate?`; table `vehicles`; `plateNumber` unique index |
| I5 | `FuelType` enum | values: PETROL, DIESEL, ELECTRIC, HYBRID, LPG, CNG; code-only, no DB enum type |
| I6 | `VehicleDao` | `insert`, `update`, `delete`, `getAll(): Flow<List<Vehicle>>` |
| I7 | `AppDatabase` | Room singleton; version 2 (after T30); includes `VehicleTypeConverters`; entities: Vehicle, VehicleRefuel |
| I8 | `VehicleRepository` | wraps `VehicleDao`; exposes suspend funs + Flow |
| I9 | `VehicleViewModel` | `StateFlow<List<Vehicle>>` or `LazyPagingItems`, `addVehicle`, `editVehicle`, `deleteVehicle`; provided via `viewModel()` in `MyVehiclesApp` |
| I10 | `VehicleFormDialog` | replaces `AddVehicleDialog`; accepts `vehicle: Vehicle?` (null=add, non-null=edit); pre-populates fields when editing |
| I11 | `VehicleDao.getAllPaged` | returns `PagingSource<Int, Vehicle>`; replaces `getAll():Flow` for list screen |
| I12 | `AppDestinations` REFUELS entry | label `nav_refuels`, icon `ic_local_gas_station`; added alongside VEHICLES |
| I13 | `VehicleRefuel` @Entity | fields: `id:String` (UUID), `vehicleId:String` (FK→Vehicle.id), `date:LocalDate`, `unitPrice:Double`, `liters:Double`, `totalPrice:Double`, `tankStatus:Int` (0–100), `place:String?`; table `vehicle_refuels` |
| I14 | `VehicleRefuelDao` | `insert`, `update`, `delete`, `getAllPaged(): PagingSource<Int,VehicleRefuel>` |
| I15 | `VehicleRefuelRepository` | wraps `VehicleRefuelDao`; builds `Pager(PagingConfig(20))`; exposes `Flow<PagingData<VehicleRefuel>>` + suspend funs |
| I16 | `VehicleRefuelViewModel` | `val refuels: Flow<PagingData<VehicleRefuel>>`; `addRefuel`, `editRefuel`, `deleteRefuel` |
| I17 | `VehicleRefuelsScreen` | `LazyColumn` list + `FloatingActionButton`; each item shows date, liters, totalPrice, `TankStatusBar` |
| I18 | `TankStatusBar` composable | renders 4 equal blocks (0–25%, 26–50%, 51–75%, 76–100%); filled blocks = `floor(tankStatus / 25)`; partial last block filled proportionally; width fills parent |
| I19 | `VehicleRefuelFormDialog` | `refuel: VehicleRefuel?` (null=add, non-null=edit); fields: vehicleId (dropdown from vehicle list), date, unitPrice, liters, totalPrice (auto-computed = unitPrice×liters, editable override), tankStatus (0–100 slider), place (optional) |
| I20 | `AppDestinations.SETTINGS` | new nav entry; label `nav_settings`, icon `ic_settings` |
| I21 | `AppSettingsDataStore` | Preferences DataStore wrapper; keys: `locale_key:String` (BCP-47, default ""), `color_seed_key:Int?` (null=device Material You); exposes `Flow<AppSettings>` + suspend setters |
| I22 | `AppSettings` data class | `locale: String` (BCP-47 tag, "" = system default), `colorSeed: Int?` (null = device dynamic) |
| I23 | `SettingsViewModel` | reads `AppSettingsDataStore`; exposes `val settings: StateFlow<AppSettings>`; `setLocale(tag:String)`, `setColorSeed(seed:Int?)` |
| I24 | `SettingsScreen` | composable; two sections: (1) Language — radio list of supported locales + system default; (2) Color — horizontal swatch row of predefined seed colors + "Material del dispositivo" chip; all labels from strings.xml |
| I25 | `locales_config.xml` | `res/xml/locales_config.xml`; lists supported BCP-47 tags: `it`, `en`; referenced by `android:localeConfig` in manifest `<application>` |

## §V — Invariants
| id | rule |
|----|------|
| V1 | Every `AppDestinations` entry label resolved via `stringResource()`; no hardcoded string in nav item |
| V2 | Only destinations declared in `AppDestinations` appear in nav bar |
| V3 | `strings.xml` contains entry for every label used in `AppDestinations` |
| V4 | `VehiclesScreen` composable rendered when `VEHICLES` destination selected |
| V5 | Build compiles clean (`assembleDebug` exit 0) |
| V6 | `Vehicle.id` always UUID string (`UUID.randomUUID().toString()`); never blank |
| V7 | `Vehicle.plateNumber` unique — Room `@Index(value=["plate_number"], unique=true)` on entity |
| V8 | `FuelType` stored as `String` in DB via `VehicleTypeConverters`; enum not a DB column type |
| V9 | `Vehicle.purchaseDate` nullable; stored as `Long?` epoch day via `VehicleTypeConverters` |
| V10 | `VehicleViewModel` exposes only `val vehicles: StateFlow<List<Vehicle>>`; no mutable state leaks to UI layer |
| V11 | All `FuelType` display labels resolved via `stringResource()`; no hardcoded strings in Compose |
| V12 | `VehicleFormDialog` pre-populates all fields when `vehicle != null`; save calls `editVehicle` not `addVehicle` |
| V13 | Required fields (`plateNumber`, `brand`, `model`, `year`, `fuelType`) show `isError=true` + non-empty `supportingText` on submit attempt when blank; dialog does NOT dismiss on validation failure |
| V14 | Vehicle list screen uses Paging3 `LazyPagingItems<Vehicle>`; `VehicleDao` exposes `getAllPaged(): PagingSource<Int, Vehicle>`; `VehicleRepository` builds `Pager`; ViewModel exposes `Flow<PagingData<Vehicle>>` |
| V15 | `AppDestinations` has exactly VEHICLES + REFUELS (+ SETTINGS added in T41); superseded by V24 after T41 |
| V16 | `VehicleRefuel.id` always UUID string; never blank |
| V17 | `VehicleRefuel.tankStatus` Int in 0..100 inclusive; stored as Int column in DB |
| V18 | `VehicleRefuel.totalPrice` default = `unitPrice * liters`; user may override in form; always stored explicitly |
| V19 | `TankStatusBar`: 4 blocks, each block width = 25% of bar; block N filled when `tankStatus >= N*25`; last filled block may be partially filled for sub-25% remainder |
| V20 | `VehicleRefuel.place` nullable String; omitted from form if blank — stored as null |
| V21 | `AppDatabase` version bumped to 2 when `vehicle_refuels` table added; `Migration(1,2)` creates table — no `fallbackToDestructiveMigration` |
| V22 | `VehicleRefuelFormDialog` required fields: `vehicleId`, `date`, `unitPrice`, `liters`, `tankStatus`; show `isError=true` + `supportingText` on blank submit; dialog does NOT dismiss on validation failure |
| V23 | `VehicleRefuelTypeConverters` handles `LocalDate↔Long` (reuse or share logic from `VehicleTypeConverters`) |
| V24 | `AppDestinations` has exactly VEHICLES + REFUELS + SETTINGS; all three appear in nav bar |
| V25 | All settings (locale, colorSeed) persisted via Preferences DataStore only; no SharedPreferences |
| V26 | `colorSeed == null` → `dynamicColorScheme` from device wallpaper; `colorSeed != null` → `dynamicColorScheme(context, Color(colorSeed))`; both paths call Material3 dynamic API (API 31+, always available at min SDK 35) |
| V27 | Locale change calls `LocaleManager.setApplicationLocales(LocaleList.forLanguageTags(tag))` on context; `tag=""` resets to system default; stored BCP-47 tag persisted in DataStore before system call |
| V28 | `MyVehiclesTheme` accepts `colorSeed: Int?` param; switches color scheme per V26 |
| V29 | `locales_config.xml` declares all supported locales; `android:localeConfig="@xml/locales_config"` set in manifest `<application>`; no hardcoded locale list in Kotlin |
| V30 | All Settings UI strings in `strings.xml` (IT default) + `values-en/strings.xml` (EN); no hardcoded strings in `SettingsScreen` |
| V31 | `SettingsViewModel` provided via `viewModel()` in `MyVehiclesApp`; settings StateFlow collected at app root so theme + locale changes propagate globally |

## §T — Tasks
| id | status | goal | cites |
|----|--------|------|-------|
| T1 | x | add `nav_vehicles` string to strings.xml | V1,V3,I2 |
| T2 | x | replace AppDestinations with VEHICLES-only enum using @StringRes label | V1,V2,I1 |
| T3 | x | add VehiclesScreen composable; wire into MyVehiclesApp content | V4,I3 |
| T4 | x | remove unused Greeting composable and stale imports | V5 |
| T5 | x | verify assembleDebug passes | V5 |
| T6 | x | add KSP plugin + Room 2.7.x deps to libs.versions.toml and build.gradle.kts | C |
| T7 | x | create `FuelType` enum (PETROL,DIESEL,ELECTRIC,HYBRID,LPG,CNG) | I5,V8 |
| T8 | x | create `Vehicle` @Entity data class with @Index(plateNumber, unique) | I4,V6,V7 |
| T9 | x | create `VehicleTypeConverters` (FuelType↔String, LocalDate↔Long) | V8,V9 |
| T10 | x | create `VehicleDao` with insert/update/delete/getAll:Flow | I6 |
| T11 | x | create `AppDatabase` Room singleton; register entity + converters | I7 |
| T12 | x | create `VehicleRepository` wrapping VehicleDao | I8 |
| T13 | x | create `VehicleViewModel` with StateFlow + addVehicle/deleteVehicle | I9,V10 |
| T14 | x | update `VehiclesScreen` to LazyColumn list + FloatingActionButton | V4,V10,I3 |
| T15 | x | create `AddVehicleDialog` form (all fields, FuelType dropdown, date picker) | I5,V11,I2 |
| T16 | x | wire `VehicleViewModel` into `MyVehiclesApp` via `viewModel()` | I3,I9 |
| T17 | x | verify assembleDebug passes | V5 |
| T18 | x | add Paging3 deps: `paging-runtime`, `paging-compose`, `room-paging` to libs.versions.toml + build.gradle.kts | V14,C |
| T19 | x | replace `VehicleDao.getAll():Flow` with `getAllPaged():PagingSource<Int,Vehicle>`; keep `update` | V14,I11 |
| T20 | x | update `VehicleRepository`: build `Pager(PagingConfig(20))` returning `Flow<PagingData<Vehicle>>` | V14,I8 |
| T21 | x | update `VehicleViewModel`: expose `val vehicles: Flow<PagingData<Vehicle>>`; add `editVehicle(v:Vehicle)` calling `repo.update` | V14,V10,I9 |
| T22 | x | rename `AddVehicleDialog` → `VehicleFormDialog(vehicle:Vehicle?, …)`; pre-populate fields when non-null | V12,I10 |
| T23 | x | add required-field validation in `VehicleFormDialog`: track `submitAttempted`; set `isError` + `supportingText` on blank required fields; block dismiss | V13,I10 |
| T24 | x | update `VehiclesScreen`: `collectAsLazyPagingItems()`, show loading/error states; add edit icon/action per item opening `VehicleFormDialog` prefilled | V12,V14,I3 |
| T25 | x | verify assembleDebug passes | V5 |
| T26 | x | add `nav_refuels` + all VehicleRefuel-related strings to strings.xml | V1,V3,I2 |
| T27 | x | add REFUELS to `AppDestinations` enum | V15,I12 |
| T28 | x | create `VehicleRefuel` @Entity data class | I13,V16,V17,V20 |
| T29 | x | create `VehicleRefuelDao` with insert/update/delete/getAllPaged | I14,V16 |
| T30 | x | update `AppDatabase`: add VehicleRefuel entity; bump version 1→2; add `Migration(1,2)` | I7,V21,I13 |
| T31 | x | create `VehicleRefuelRepository` wrapping VehicleRefuelDao + Pager | I15 |
| T32 | x | create `VehicleRefuelViewModel` with Flow<PagingData> + add/edit/delete | I16,V18 |
| T33 | x | create `TankStatusBar` composable (4 blocks, 25% each, partial fill) | I18,V19 |
| T34 | x | create `VehicleRefuelsScreen`: LazyColumn + FAB; items show date/liters/totalPrice/TankStatusBar | I17,V14,V19 |
| T35 | x | create `VehicleRefuelFormDialog`: all fields, vehicleId dropdown, slider for tankStatus, auto-compute totalPrice | I19,V18,V20,V22 |
| T36 | x | wire `VehicleRefuelViewModel` into `MyVehiclesApp`; route REFUELS destination to VehicleRefuelsScreen | I3,I16,V15 |
| T37 | x | verify assembleDebug passes | V5 |
| T38 | x | add `datastore-preferences` dep to libs.versions.toml + build.gradle.kts | C |
| T39 | x | create `AppSettings` data class + `AppSettingsDataStore` (Preferences DataStore, locale + colorSeed keys) | I21,I22,V25 |
| T40 | x | create `SettingsViewModel` (StateFlow<AppSettings>, setLocale, setColorSeed) | I23,V31 |
| T41 | x | add SETTINGS to `AppDestinations`; add `nav_settings` string; add `ic_settings` drawable | I20,V24,V30 |
| T42 | x | create `SettingsScreen`: language radio list + color swatch row; all strings from resources | I24,V29,V30 |
| T43 | x | update `MyVehiclesTheme` to accept `colorSeed:Int?` param; implement V26 color scheme logic | V26,V28 |
| T44 | x | wire `SettingsViewModel` into `MyVehiclesApp`; collect settings; pass colorSeed to MyVehiclesTheme; apply locale via LocaleManager in LaunchedEffect | V27,V28,V31 |
| T45 | x | create `res/xml/locales_config.xml` (it, en); add `android:localeConfig` to manifest | I25,V29 |
| T46 | x | add Settings strings to `values/strings.xml` + `values-en/strings.xml` | V30,I2 |
| T47 | x | verify assembleDebug passes | V5 |

## §B — Bugs
| id | date | cause | fix |
|----|------|-------|-----|
