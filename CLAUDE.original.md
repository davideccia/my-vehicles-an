# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview
Vehicle maintenance tracker — single-module Android Kotlin app with Jetpack Compose.
- **Min SDK**: 35 | **Target/Compile SDK**: 36
- **Package**: `com.davideccia.myvehicles`
- **Toolchain**: JDK 11, Android Studio Meerkat (2024.1) or newer
- **Origin**: hosted on Codeberg (`codeberg.org/davideccia/my-vehicles-an`), not GitHub — avoid GitHub-specific tooling suggestions

## Commands
```bash
# Build
./gradlew assembleDebug
./gradlew assembleRelease

# Tests
./gradlew test                    # unit tests
./gradlew connectedAndroidTest    # instrumented (requires device/emulator)

# Run a single test class
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"

# Build, test, and install on connected device in one step
./scripts/build_and_install.sh

# Build and install without running tests
./scripts/no_test_build_and_install.sh

# Release (bump version, tag, build release APK)
./scripts/release.sh

# Clean
./gradlew clean

# Check for dependency updates
./gradlew dependencyUpdates
```

## Architecture

**MVVM + Repository**, no DI framework — dependencies are wired manually.

```
app/src/main/java/com/davideccia/myvehicles/
├── MainActivity.kt                 # single Activity, AppDestinations enum, MyVehiclesApp Composable
├── data/
│   ├── Vehicle.kt, VehicleRefuel.kt, VehicleService.kt,
│   ├── VehicleServiceType.kt, VehicleServiceReminder.kt, Attachment.kt   # @Entity classes (live at data/ root)
│   ├── AttachmentOwnerType.kt, AttachmentCollection.kt    # attachment ownership model
│   ├── FuelType.kt, FuelUnit.kt, AppSettings.kt           # enums + settings snapshot data class
│   ├── VehicleMaxOdometer.kt, ServiceTypeLast*.kt         # DAO projections
│   ├── DatabaseSeeder.kt                                  # demo data
│   ├── local/
│   │   ├── AppDatabase.kt          # Room DB (v5), singleton, migrations 1→5 inline
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/                    # one DAO per entity
│   ├── remote/                     # Retrofit interface + DTOs (BackupApiService, BackupRequest, ...)
│   ├── reports/                    # data classes returned by report SQL queries
│   ├── repository/                 # one repository per concern (9 files, including BackupRepository, AttachmentRepository)
│   └── preferences/
│       └── AppSettingsDataStore.kt # DataStore-based settings (locale, color seed, backup URL, ...)
└── ui/
    ├── screen/                     # top-level Compose screens
    ├── dialog/                     # add/edit/delete modal dialogs
    ├── component/                  # reusable Composables (TankStatusBar, ReportCard, ...)
    ├── section/                    # sub-blocks of SettingsScreen (BackupSection, ColorSeedSection)
    ├── report/                     # report-specific Composables
    ├── viewmodel/                  # AndroidViewModels; instantiated at app level in MainActivity
    └── theme/                      # Material 3 theme, PredefinedColors, material-kolor dynamic theming
```

### Navigation
`MainActivity.kt` owns all navigation. `AppDestinations` enum drives a `NavigationSuiteScaffold` (adaptive bottom/rail nav) with four tabs: VEHICLES, REFUELS, SERVICES, SETTINGS. All ViewModels are created once at the Activity level and passed down as parameters.

### Data Layer
- **Room** database with 6 entities: `Vehicle`, `VehicleRefuel`, `VehicleService`, `VehicleServiceType`, `VehicleServiceReminder`, `Attachment`. Full schema in `DB.md`.
- Paginated queries return `PagingSource<Int, T>`; repositories wrap them with `Pager(PagingConfig(pageSize = 20))`.
- Filtering (e.g. refuels by vehicle) is done via `flatMapLatest` on a `StateFlow<String?>` filter in the ViewModel.
- `VehicleTypeConverters.kt` handles `FuelType`, `FuelUnit`, and `LocalDate` ↔ epoch-day Long conversions.
- Database is currently at **schema version 6**; add new migrations in `AppDatabase.kt` alongside the existing five.
- **No CASCADE DELETE** and no FK constraints at DB level — deletion safety is enforced in the app (a vehicle cannot be deleted while it has linked refuels, services, or reminders).
- `Attachment` uses a generic owner model (`owner_type`, `owner_id`, `collection`) — `AttachmentOwnerType` enum lists which entity types support attachments and their collections.

### Backup / Restore
`SettingsViewModel` orchestrates a multi-step backup and restore flow:
1. Ping the configured remote URL (`BackupApiService.ping()`).
2. For backup: POST each table's data. For restore: GET each table then clear-and-reimport in dependency order (types → vehicles → refuels → services → reminders).
- `BackupRepository` builds a Retrofit instance dynamically from the URL stored in DataStore.
- Version negotiation uses `BuildConfig.VERSION_NAME`; HTTP 409 signals a version mismatch.
- `LocalDate` is serialized over the wire by a Gson `TypeAdapter` registered inline in `BackupRepository.kt`.
- Reference server implementation: `codeberg.org/davideccia/my-vehicles-an-backup-agent` — defines the API contract that `BackupApiService` expects.

### State Management Patterns
- `StateFlow` for screen state (settings, filter selection, derived data).
- `SharedFlow` for one-shot events (e.g. `deleteError` in `VehicleViewModel`).
- Sealed classes (`DeleteVehicleError`, `PingState`, `BackupState`, `RestoreState`) for typed multi-step states.
- Screens receive callbacks (`onAdd`, `onEdit`, `onDelete`) rather than calling ViewModels directly.

### Settings
`AppSettingsDataStore` persists: locale, `colorSeed` (Material 3 dynamic color), date format, currency symbol, and `backupAgentUrl`. Locale switching uses `LocaleManager` (API 34+).

## Key Files
- `app/build.gradle.kts` — module config; BuildConfig is enabled (used for `VERSION_NAME` in backup).
- `gradle/libs.versions.toml` — version catalog; add new dependencies here.
- `data/local/AppDatabase.kt` — Room DB setup, all migrations, entity list.
- `data/preferences/AppSettingsDataStore.kt` — DataStore wrapper for user settings.
- `ui/MainActivity.kt` — single Activity; navigation, ViewModel wiring, locale handling.
- `DB.md` — full DB schema reference (entities, relationships, query projections, constraints).
- `docs/en/00-index.md` — entry point to the in-depth technical documentation (data flow, UI/navigation, ViewModels, patterns); Italian translation under `docs/it/`.

## Tech Stack
- Kotlin 2.2.10, KSP for Room annotation processing
- Jetpack Compose BOM 2025.12.00, Material 3, `NavigationSuiteScaffold`
- Room 2.7.1, Paging 3, DataStore Preferences 1.1.1
- Retrofit 2.11.0 + Gson for remote backup API
- material-kolor 2.0.0 for seed-based dynamic theming
- Coroutines 1.9.0