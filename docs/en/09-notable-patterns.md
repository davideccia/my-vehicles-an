# 09 — Notable Patterns, Conventions, and Architectural Choices

> See also: [01 — Overview](01-overview.md), [05 — ViewModel](05-viewmodels.md), [06 — Repository](06-repository-datasource.md).

This chapter collects the **recurring choices** and patterns visible in the code. They are presented
not as "abstract best practices", but as decisions actually applied in `MyVehicles`.

## 1. MVVM Without a DI Framework

The project adopts MVVM but deliberately forgoes Hilt/Koin/Dagger. The cost is a small amount of
duplication (`AppDatabase.getInstance(app).vehicleDao()` repeated in multiple ViewModels); the gain
is build time, simplicity, and no additional dependencies.

**Example**: `VehicleViewModel.kt:29-32`

```kotlin
private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
private val refuelRepository =
    VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
private val serviceRepository =
    VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
private val serviceReminderRepository =
    VehicleServiceReminderRepository(AppDatabase.getInstance(app).vehicleServiceReminderDao())
```

## 2. Manual Singleton for the Database

`AppDatabase` is a singleton with **double-checked locking**:

```kotlin
@Volatile private var instance: AppDatabase? = null
fun getInstance(context: Context): AppDatabase =
    instance ?: synchronized(this) { instance ?: build().also { instance = it } }
```

Classic pattern to avoid having multiple Room instances under concurrent load.

## 3. ViewModels Created **Once** in `MyVehiclesApp`

In `MainActivity.kt`, the root Composable receives all ViewModels as default parameters
(`= viewModel()`), so Screens do not need to obtain them independently. This has three effects:

- the Composable tree remains **stateless** with respect to the ViewModel (easier to preview and test);
- Screens are reusable in different contexts (e.g. tests, previews with fake `flowOf`);
- there is a single synchronization point between UI and data: `MyVehiclesApp`.

## 4. Integral Unidirectional Data Flow

Every `Screen*` receives **data + callbacks** and never calls ViewModels directly (exception:
`SettingsScreen`, due to the complexity of the backup/restore flow).

Canonical example: `MainActivity.kt:114-120`:

```kotlin
AppDestinations.VEHICLES -> VehiclesScreen(
    vehicles        = vehicles,
    onAddVehicle    = vehicleViewModel::addVehicle,
    onEditVehicle   = vehicleViewModel::editVehicle,
    onDeleteVehicle = vehicleViewModel::deleteVehicle,
    deleteError     = vehicleViewModel.deleteError
)
```

## 5. Sealed Class / Sealed Interface for Multi-step States

Complex UIs (backup, restore, odometer validation, vehicle deletion) model state as `sealed`:

| Type | File | Domain |
|------|------|--------|
| `DeleteVehicleError` | `VehicleViewModel.kt` | inability to delete a vehicle |
| `SaveRecordResult` | `SaveRecordResult.kt` | result of `addRefuel`/`addService` |
| `PingState` | `SettingsViewModel.kt` | HTTP ping outcome |
| `BackupState`, `BackupStep`, `BackupStepStatus` | `SettingsViewModel.kt` | multi-step backup progress |
| `RestoreState`, `RestoreStep` | `SettingsViewModel.kt` | multi-step restore progress |

The pattern guarantees exhaustiveness with `when` and deterministic UI mapping.

## 6. `StateFlow` vs `SharedFlow`

Convention applied consistently:

- **`StateFlow`** — persistent state readable at any time (list, settings, filter, operation phase).
- **`SharedFlow`** — one-shot events the UI must consume (snackbar, dialog, conditional navigation):
  `deleteError`, `addRefuelResult`, `addServiceResult`.

`SharedFlow`s are private as `MutableSharedFlow` and exposed read-only. Screens consume them with
`LaunchedEffect(flow) { flow.collect { … } }`.

## 7. `flatMapLatest` for Dynamic Filtering of Paginated Lists

Pattern repeated in `VehicleRefuelViewModel`, `VehicleServiceViewModel`,
`VehicleServiceReminderViewModel`:

```kotlin
val items: Flow<PagingData<T>> = _vehicleFilter
    .flatMapLatest { vid -> repository.getAllPaged(vid) }
    .cachedIn(viewModelScope)
```

When the user changes the vehicle in the dropdown, the `Pager` is recreated and the list restarts.
`cachedIn(viewModelScope)` prevents unnecessary recompositions across configuration changes.

## 8. `WhileSubscribed(5000)` to Save Resources

For non-paginated streams (`allVehicles`, `serviceTypes`, reminder aggregations):

```kotlin
.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultValue)
```

The 5-second grace period keeps the subscription alive during a rotation, avoiding a new round-trip
to Room.

`SettingsViewModel.settings` instead uses `SharingStarted.Eagerly` because it is needed immediately
in `MainActivity` for `MyVehiclesTheme(colorSeed)` and `LocaleManager`.

## 9. String ID = App-side Generated UUID

All entities have `@PrimaryKey val id: String`. Generation happens at the UI level (see Form Dialogs)
or in seeds via `UUID.randomUUID().toString()`. Consequences:

- `id`s are **stable** even if the entry is exported and re-imported;
- there is no dependency on SQLite auto-increment, so cross-device synchronization on HTTP backup
  does not generate collisions;
- the cost is a primary key that is more expensive to index than `INTEGER`.

## 10. `LocalDate` as a Domain Type

All dates (vehicle purchase, refuel date, service date) are `java.time.LocalDate`, **not** `Long` or
`Date`. Conversion is delegated to:

- **Room**: `VehicleTypeConverters` (epoch day);
- **Gson**: `JsonSerializer/JsonDeserializer` registered in `BackupRepository.buildService`.

Advantage: application logic (e.g. `formatDate(date)`) handles dates without worrying about the
transport format.

## 11. "Pure Kotlin Style" Extensions for Format i18n

`AppSettings.formatDate(date)` and `AppSettings.currencySymbol()` are top-level extension functions
on `AppSettings`. They are imported in the Screens that use them
(`import com.davideccia.myvehicles.data.formatDate`). Zero-overhead solution, no `Formatter`
injection.

## 12. "Domain-Aware" Odometer Validation

`VehicleRefuelViewModel.maxOdometerForVehicle` and `VehicleServiceViewModel.maxOdometerForVehicle`
find the historical maximum **considering all three sources**:

```kotlin
listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
```

If a user registers a service at 50,000 km, they cannot subsequently insert a refuel at 49,000 km,
and vice versa. Without this intersection, the rule could be circumvented by alternating refuels
and services.

## 13. Vehicle Deletion: Integrity Rule Without Foreign Keys

No Room `@ForeignKey` — consistency is enforced at the app level. `VehicleViewModel.deleteVehicle`
queries the three related repositories (`countByVehicleId`) before allowing `delete`. The UI receives
a `SharedFlow<DeleteVehicleError>` with three cases, each mapped to a localized string.

## 14. HTTP Backup: Retrofit Client Recreated on Every Operation

`BackupRepository.buildService(baseUrl)` is called **inside** `ping`, `backup`, `restore`. Pro: the
user can change the URL in Settings and the effect is immediate. Con: small construction overhead
(negligible compared to the network round-trip).

## 15. Restore: Deletion + Import in **`db.withTransaction`**

`BackupRepository.restore`:

```kotlin
db.withTransaction {
    deleteAll(reminders → services → refuels → vehicles → types)
    insertAll(types → vehicles → refuels → services → reminders)
}
```

Atomicity guaranteed: either everything is replaced or nothing changes. The deletion/insertion order
respects logical references (a *reminder* depends on *vehicle* + *service_type*, etc.).

## 16. Payload Versioning via `BuildConfig.VERSION_NAME`

The client sends `version = BuildConfig.VERSION_NAME` (`"1.1.0"`). If the server responds with 409,
`BackupRepository` translates the error into
`Exception("Versione payload non compatibile con il server")` (the string is in Italian in the code)
which the UI shows as an error step. The mechanism allows the backend to reject clients that are too
old/new without ambiguity.

## 17. Optional Dynamic Theming

`MyVehiclesTheme(colorSeed)`:

- if `colorSeed != null`, uses `material-kolor` `dynamicColorScheme(seedColor, isDark, isAmoled = false)` — consistent cross-API and fully Material You-compliant;
- otherwise uses `dynamicLight/DarkColorScheme(context)` (system Material You, available on API ≥ 31).

## 18. Language Switching via `LocaleManager`

`MainActivity.kt:72-79` launches a `LaunchedEffect(settings.locale)` that sets
`LocaleManager.applicationLocales` directly. With `minSdk = 35` this API is always available —
no AppCompat-delegate, no `locales_config` file needed (though it may still be present in the
manifest/resources).

## 19. `IconRegistry` as a "Stable Key → ImageVector" Catalog

Service types store `icon: String` as a key independent of the Compose class (`mdi-car-wrench`,
`mdi-oil`, …). `iconVectorForKey(key)` (in `ui/dialog/IconRegistry.kt`) translates the string into
an `ImageVector`. Advantages:

- users can add icons without involving Compose-specific strings;
- the backup payload is readable (the key doesn't change between builds);
- Material Icons updates don't break existing data.

## 20. `@VisibleForTesting` Constructors for Injecting Fakes

`VehicleRefuelViewModel` and `VehicleServiceViewModel` expose an `internal` constructor annotated
with `@VisibleForTesting` that allows instrumented tests (`androidTest`) to replace repositories
with fake DAOs. The primary constructor remains "production-only" (`AppDatabase.getInstance(app)`).

## 21. Tests at Three Levels

| Type | Folder | Tools |
|------|--------|-------|
| JVM unit | `src/test/.../data/repository/` | JUnit 4, `kotlinx-coroutines-test`, fake DAOs |
| Instrumented DAO | `src/androidTest/.../data/local/dao/` | `Room.inMemoryDatabaseBuilder` |
| Instrumented UI | `src/androidTest/.../ui/{dialog,screen}/` | `compose.ui.test`, `createComposeRule` |
| Instrumented ViewModel | `src/androidTest/.../ui/viewmodel/` | fake DAOs + `@VisibleForTesting` constructor |

## 22. Naming Conventions

- **Room tables**: plural name, snake_case (`vehicles`, `vehicle_refuels`, `vehicle_service_types`, …).
- **Columns**: `@ColumnInfo(name = "snake_case")` when they differ from the Kotlin camelCase name.
- **DAO**: one `interface` per entity, `Dao` suffix.
- **Repository**: one `class` per domain, `Repository` suffix. Same suffix but for cross-table function: `BackupRepository`.
- **ViewModel**: `<Domain>ViewModel` extending `AndroidViewModel`.
- **Screen Composables**: plural name for lists (`VehiclesScreen`, `VehicleRefuelsScreen`).

## 23. Self-contained and Reusable Dialogs

Each form (`VehicleFormDialog`, `VehicleRefuelFormDialog`, `VehicleServiceFormDialog`, …) accepts a
**nullable entity** (`null` ⇒ creation, non-null ⇒ editing). Form state management is internal to
the Composable (`rememberSaveable`) — the caller receives an `onSubmit(updatedEntity)` and an
`onDismiss()`.

## 25. Splash Screen via AndroidX `Theme.SplashScreen`

The app uses the AndroidX SplashScreen API (`androidx-core-splashscreen 1.0.1`) rather than a
custom `Activity` or `Drawable` launch screen:

```kotlin
// MainActivity.onCreate (before super)
installSplashScreen()
```

The activity theme (`AndroidManifest.xml`) is set to `Theme.MyVehicles.SplashScreen`, which:

1. inherits `Theme.SplashScreen` (provides the splash window attributes);
2. sets `windowSplashScreenAnimatedIcon` (the foreground icon), `windowSplashScreenIconBackgroundColor`;
3. declares `postSplashScreenTheme = @style/Theme.MyVehicles`, which is applied when `installSplashScreen()` removes the splash window.

This pattern keeps startup logic inside `MainActivity` and avoids a separate `SplashActivity`.

## 24. `BuildConfig` Deliberately Enabled

`buildFeatures.buildConfig = true` is not the default in Android Gradle Plugin 8+. The project
enables it because:

- `BackupRepository` uses `BuildConfig.VERSION_NAME`;
- `SettingsScreen` shows the app version to the user.

---

## Summary: What Makes the Codebase Coherent

1. A single source of truth (`AppDatabase`) — manual singleton.
2. ViewModels "just thick enough" for domain logic (validation, referential integrity).
3. Compose UI stateless with respect to ViewModels.
4. Multi-step states modeled as `sealed`.
5. Dynamic filters with `flatMapLatest`.
6. No DI framework, no generated code except what is strictly necessary (Room).
7. Tests at three levels, with explicit fakes where needed.

The result is a small, readable, and *package-modular* app, ready to evolve without needing to
immediately introduce dependency injection frameworks, navigation libraries, or multiple Gradle
modules.
