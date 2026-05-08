# 03 — Module Structure

> See also: [04 — Domain Models](04-domain-models.md), [05 — Persistence & Repositories](05-persistence-repository.md), [07 — UI & Navigation](07-ui-navigation.md).

The project is a **single Gradle module** named `app`. Everything outside `app/` is build
configuration. The Kotlin source tree under `app/src/main/java/com/davideccia/myvehicles/`
follows a `data/` ↔ `ui/` split.

## Top-level repository

| Path | Purpose |
|------|---------|
| `app/` | The single Android module — code, resources, manifest, build script. |
| `gradle/libs.versions.toml` | Version catalogue (≈ a centralised dependency manifest, similar to a `requirements.txt` with named groups). See [11 — Dependencies](11-dependencies.md). |
| `build.gradle.kts`, `settings.gradle.kts` | Top-level Gradle config. |
| `keystore.properties`, `release.jks` | Signing data for release builds. |
| `scripts/` | Bash helpers (`build_and_install.sh`, `release.sh`, …). See [02 — Build, Run, Test](02-build-run-test.md). |
| `assets/`, `screenshots/` | Marketing/store assets. Not consumed at runtime. |
| `docs/` | This documentation (English + Italian). |
| `DB.md` | Authoritative DBML schema reference. |
| `CLAUDE.md` | Notes for the Claude Code agent — kept in sync with this documentation. |

## `app/` layout

```
app/
├── build.gradle.kts              # module config (SDK levels, dependencies, signing)
├── proguard-rules.pro            # currently unused (minify is off)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml   # declares MainActivity, permissions, app theme
    │   ├── java/.../myvehicles/  # all Kotlin source (see below)
    │   └── res/                  # strings (en/it), drawables, theme XML, icons
    ├── test/                     # JVM unit tests (one example)
    └── androidTest/              # instrumented tests on device (one example)
```

## Kotlin source tree

Root package: `com.davideccia.myvehicles`. The 72 `.kt` files are organised as:

```
com/davideccia/myvehicles/
├── MainActivity.kt              # single Activity + AppDestinations enum + MyVehiclesApp Composable
│
├── data/                        # entities, enums, projections, sub-packages for storage
│   ├── Vehicle.kt               # @Entity (table "vehicles")
│   ├── VehicleRefuel.kt         # @Entity (table "vehicle_refuels")
│   ├── VehicleService.kt        # @Entity (table "vehicle_services")
│   ├── VehicleServiceType.kt    # @Entity (table "vehicle_service_types")
│   ├── VehicleServiceReminder.kt# @Entity (table "vehicle_service_reminders")
│   ├── FuelType.kt              # enum: PETROL, DIESEL
│   ├── FuelUnit.kt              # enum: LITERS (with physicalUnit() helper)
│   ├── AppSettings.kt           # data class — settings snapshot + format helpers
│   ├── VehicleMaxOdometer.kt    # DAO projection (read-only)
│   ├── ServiceTypeLastOdometer.kt
│   ├── ServiceTypeLastService.kt
│   ├── DatabaseSeeder.kt        # generates demo data
│   │
│   ├── local/                   # Room (SQLite) layer
│   │   ├── AppDatabase.kt       # @Database, singleton, migrations 1→5
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/                 # one DAO per entity (5 files)
│   │
│   ├── remote/                  # Retrofit DTOs and the BackupApiService interface
│   │   ├── BackupApiService.kt
│   │   ├── BackupRequest.kt     # TableBackupRequest, BackupResponse, RestoreTableResponse
│   │   ├── PingResponse.kt
│   │   └── DashboardStatsResponse.kt
│   │
│   ├── reports/                 # data classes returned by reports SQL queries
│   │   ├── RefuelReportsModels.kt
│   │   └── ServiceReportsModels.kt
│   │
│   ├── repository/              # one repository per concern (8 files)
│   │   ├── VehicleRepository.kt
│   │   ├── VehicleRefuelRepository.kt
│   │   ├── VehicleServiceRepository.kt
│   │   ├── VehicleServiceTypeRepository.kt
│   │   ├── VehicleServiceReminderRepository.kt
│   │   ├── RefuelReportsRepository.kt
│   │   ├── ServiceReportsRepository.kt
│   │   └── BackupRepository.kt
│   │
│   └── preferences/
│       └── AppSettingsDataStore.kt  # DataStore Preferences wrapper
│
├── ui/                          # everything Composable
│   ├── viewmodel/               # 7 AndroidViewModels (see chapter 08)
│   ├── screen/                  # 8 top-level screens, one per tab + sub-screens
│   ├── dialog/                  # add/edit/delete/confirm modals (10 files)
│   ├── component/               # reusable Composables (TankStatusBar, ReportCard, …)
│   ├── section/                 # sub-blocks of SettingsScreen (BackupSection, ColorSeedSection)
│   └── theme/                   # Material 3 theme + material-kolor seed wiring
│
└── util/
    └── UrlUtil.kt               # tiny helpers (URL normalisation, …)
```

## Where to look first

| If you want to understand… | Start at |
|----------------------------|----------|
| The shape of the data | [04 — Domain Models](04-domain-models.md) → entities under `data/` |
| How data is stored and queried | [05 — Persistence & Repositories](05-persistence-repository.md) → `data/local/` and `data/repository/` |
| How a screen is wired | [07 — UI & Navigation](07-ui-navigation.md) → `MainActivity.kt` then `ui/screen/<X>Screen.kt` |
| State management and events | [08 — ViewModels](08-viewmodels.md) → `ui/viewmodel/` |
| The remote backup protocol | [09 — External Integrations](09-external-integrations.md) → `data/remote/` and `BackupRepository.kt` |
