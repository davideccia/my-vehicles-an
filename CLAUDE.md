# CLAUDE.md

Guidance for Claude Code (claude.ai/code) in this repo.

## Project Overview
Vehicle maintenance tracker — single-module Android Kotlin app with Jetpack Compose.
- **Min SDK**: 35 | **Target SDK**: 36 | **Compile SDK**: 37
- **Package**: `com.davideccia.myvehicles`
- **Toolchain**: JDK 11, Android Studio Meerkat (2024.1) or newer
- **Origin**: Codeberg (`codeberg.org/davideccia/my-vehicles-an`), not GitHub — avoid GitHub-specific tooling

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

# Makefile wrappers (see `make help` for all targets)
make build-install                # test → debug APK → instrumented tests → install
make quick-install                # debug APK → install (no tests)
make release                      # interactive: bump version, tests, signed APK, git tag
                                  #   SKIP_TESTS=1 skips tests, NO_TAG=1 skips the git tag

# Clean
./gradlew clean

# Check for dependency updates
./gradlew dependencyUpdates
```

## Architecture

**MVVM + Repository**, no DI — deps wired manually.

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
│   │   ├── AppDatabase.kt          # Room DB (v6), singleton, migrations 1→6 inline
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/                    # one DAO per entity
│   ├── remote/                     # Retrofit interface + DTOs (BackupApiService, BackupRequest, ...)
│   ├── reports/                    # data classes returned by report SQL queries
│   ├── repository/                 # one repository per concern (9 files, including BackupRepository, AttachmentRepository)
│   └── preferences/
│       └── AppSettingsDataStore.kt # DataStore-based settings (locale, theme mode, backup URL, ...)
└── ui/
    ├── screen/                     # top-level Compose screens
    ├── dialog/                     # add/edit/delete modal dialogs
    ├── component/                  # reusable Composables: Morphe vocabulary (SurfaceCard, SectionCard, SettingsItem, AppDialog, AppDialogActions, AppBottomSheet, Notice, StatusBadge, SegmentedTabs, ActionPillButton, EmptyState, InfoStatBox, ColorDot) + TankStatusBar, ReportCard, ...
    ├── section/                    # sub-blocks of SettingsScreen (BackupSection)
    ├── report/                     # report-specific Composables
    ├── viewmodel/                  # AndroidViewModels; instantiated at app level in MainActivity
    └── theme/                      # Material 3 theme + Morphe tokens (Defaults, ThemeTraits, SemanticTone, GlassButtonDefaults, CardBorder, LocalAccent, pressScale), PredefinedColors, material-kolor
```

### Navigation
`MainActivity.kt` owns nav. `AppDestinations` enum → `NavigationSuiteScaffold` (adaptive bottom/rail nav), 4 tabs: VEHICLES, REFUELS, SERVICES, SETTINGS. ViewModels created once @ Activity level, passed down as params.

### Data Layer
- **Room** DB, 6 entities: `Vehicle`, `VehicleRefuel`, `VehicleService`, `VehicleServiceType`, `VehicleServiceReminder`, `Attachment`. Schema in `DB.md`.
- Paginated queries return `PagingSource<Int, T>`; repositories wrap with `Pager(PagingConfig(pageSize = 20))`.
- Filtering (e.g. refuels by vehicle) via `flatMapLatest` on `StateFlow<String?>` filter in ViewModel.
- `VehicleTypeConverters.kt` handles `FuelType`, `FuelUnit`, & `LocalDate` ↔ epoch-day Long conversions.
- DB at **schema v6**; add migrations in `AppDatabase.kt` alongside existing five.
- **No CASCADE DELETE**, no FK constraints at DB level — deletion safety enforced in app (vehicle ⊥ deleted while linked refuels/services/reminders exist).
- `Attachment` uses generic owner model (`owner_type`, `owner_id`, `collection`) — `AttachmentOwnerType` enum lists entity types supporting attachments & their collections.

### Backup / Restore
`SettingsViewModel` orchestrates backup/restore flow:
1. Ping configured remote URL (`BackupApiService.ping()`).
2. Backup: POST each table. Restore: GET each table → clear-and-reimport in dep order (types → vehicles → refuels → services → reminders).
- `BackupRepository` builds Retrofit instance dynamically from URL in DataStore.
- Version negotiation via `BuildConfig.VERSION_NAME`; HTTP 409 → version mismatch.
- `LocalDate` serialized via Gson `TypeAdapter` registered inline in `BackupRepository.kt`.
- Reference server: `codeberg.org/davideccia/my-vehicles-an-backup-agent` — defines API contract `BackupApiService` expects.

### State Management Patterns
- `StateFlow` for screen state (settings, filter selection, derived data).
- `SharedFlow` for one-shot events (e.g. `deleteError` in `VehicleViewModel`).
- Sealed classes (`DeleteVehicleError`, `PingState`, `BackupState`, `RestoreState`) for typed multi-step states.
- Screens receive callbacks (`onAdd`, `onEdit`, `onDelete`); ⊥ call ViewModels directly.

### Settings
`AppSettingsDataStore` persists: locale, `themeMode` (system/light/dark; palette comes from fixed `BrandSeed`), `backupAgentUrl`; currency (always €) and date format (always `d/m/Y`) are fixed in `util/Formatters.kt`. Locale switching via `LocaleManager` (API 34+).

## Key Files
- `app/build.gradle.kts` — module config; BuildConfig enabled (used for `VERSION_NAME` in backup).
- `gradle/libs.versions.toml` — version catalog; add new deps here.
- `data/local/AppDatabase.kt` — Room DB setup, all migrations, entity list.
- `data/preferences/AppSettingsDataStore.kt` — DataStore wrapper for user settings.
- `ui/MainActivity.kt` — single Activity; navigation, ViewModel wiring, locale handling.
- `DB.md` — full DB schema (entities, relationships, query projections, constraints).

## Tech Stack
- Kotlin 2.2.10, KSP for Room annotation processing
- Jetpack Compose BOM 2025.12.00, Material 3, `NavigationSuiteScaffold`
- Room 2.7.1, Paging 3, DataStore Preferences 1.1.1
- Retrofit 2.11.0 + Gson for remote backup API
- material-kolor 5.0.1 for seed-based theming (fixed `BrandSeed`)
- Coroutines 1.9.0
## Design system
Morphe-based (see `.claude/skills/morphe-design-system/SKILL.md`). Rules: no raw `.dp`/`Color(0x`/`tween(` literals outside `ui/theme/` — add a token to `Defaults` instead; new dialogs use `AppDialog` + `AppDialogActions`; colors via `MaterialTheme.colorScheme`/`SemanticTone`; reuse the components in `ui/component/` before creating new ones.
