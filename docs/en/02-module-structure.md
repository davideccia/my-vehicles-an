# 02 — Module and Package Structure

> See also: [03 — Data Flow](03-data-flow.md), [06 — Repository](06-repository-datasource.md), [07 — Models](07-domain-models.md).

## Gradle Module

The project consists of a **single application module** called `app`. The repository root contains:

```
MyVehicles/
├── build.gradle.kts            # root configuration
├── settings.gradle.kts         # includes the app module
├── gradle/libs.versions.toml   # version catalog
├── scripts/build_and_install.sh
├── CLAUDE.md
├── README.md
└── app/                        # main module (com.android.application)
```

There are no separate `:domain` or `:data` modules: layer separation is achieved through **packages**
within the same module.

## Package Tree (Main Sources)

```
app/src/main/java/com/davideccia/myvehicles/
├── MainActivity.kt
├── data/
│   ├── AppSettings.kt
│   ├── DatabaseSeeder.kt
│   ├── FuelType.kt
│   ├── FuelUnit.kt
│   ├── ServiceTypeLastOdometer.kt
│   ├── ServiceTypeLastService.kt
│   ├── Vehicle.kt
│   ├── VehicleMaxOdometer.kt
│   ├── VehicleRefuel.kt
│   ├── VehicleService.kt
│   ├── VehicleServiceReminder.kt
│   ├── VehicleServiceType.kt
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/
│   │       ├── VehicleDao.kt
│   │       ├── VehicleRefuelDao.kt
│   │       ├── VehicleServiceDao.kt
│   │       ├── VehicleServiceReminderDao.kt
│   │       └── VehicleServiceTypeDao.kt
│   ├── preferences/
│   │   └── AppSettingsDataStore.kt
│   ├── remote/
│   │   ├── BackupApiService.kt
│   │   ├── BackupRequest.kt
│   │   └── PingResponse.kt
│   └── repository/
│       ├── BackupRepository.kt
│       ├── VehicleRefuelRepository.kt
│       ├── VehicleRepository.kt
│       ├── VehicleServiceReminderRepository.kt
│       ├── VehicleServiceRepository.kt
│       └── VehicleServiceTypeRepository.kt
└── ui/
    ├── component/
    │   └── TankStatusBar.kt
    ├── dialog/
    │   ├── DeleteConfirmationDialog.kt
    │   ├── IconRegistry.kt
    │   ├── VehicleFormDialog.kt
    │   ├── VehicleRefuelFormDialog.kt
    │   ├── VehicleServiceFormDialog.kt
    │   ├── VehicleServiceReminderFormDialog.kt
    │   └── VehicleServiceTypeFormDialog.kt
    ├── screen/
    │   ├── SettingsScreen.kt
    │   ├── VehicleRefuelsScreen.kt
    │   ├── VehicleServiceListScreen.kt
    │   ├── VehicleServiceReminderListScreen.kt
    │   ├── VehicleServiceTypesScreen.kt
    │   ├── VehicleServicesScreen.kt
    │   └── VehiclesScreen.kt
    ├── theme/
    │   ├── Color.kt
    │   ├── PredefinedColors.kt
    │   ├── Theme.kt
    │   └── Type.kt
    └── viewmodel/
        ├── SaveRecordResult.kt
        ├── SettingsViewModel.kt
        ├── VehicleRefuelViewModel.kt
        ├── VehicleServiceReminderViewModel.kt
        ├── VehicleServiceTypeViewModel.kt
        ├── VehicleServiceViewModel.kt
        └── VehicleViewModel.kt
```

## Purpose of Each Package

### `data/` — data layer root

Contains directly the **domain models / Room entities** and support types (enums, projection classes,
formatting helpers).

| File                         | Type                      | Purpose                                                              |
|------------------------------|---------------------------|----------------------------------------------------------------------|
| `Vehicle.kt`                 | `@Entity`                 | Owned vehicle.                                                       |
| `VehicleRefuel.kt`           | `@Entity`                 | Single refuel entry.                                                 |
| `VehicleService.kt`          | `@Entity`                 | Service operation (oil change, etc.).                                |
| `VehicleServiceType.kt`      | `@Entity`                 | User-configurable service type.                                      |
| `VehicleServiceReminder.kt`  | `@Entity`                 | Periodic reminder (km).                                              |
| `VehicleMaxOdometer.kt`      | projection                | Max odometer per vehicle.                                            |
| `ServiceTypeLastService.kt`  | projection                | Last service per (vehicle, type).                                    |
| `ServiceTypeLastOdometer.kt` | projection                | Last odometer per (vehicle, type).                                   |
| `FuelType.kt`                | `enum`                    | `PETROL`, `DIESEL`.                                                  |
| `FuelUnit.kt`                | `enum`                    | `LITERS` with `physicalUnit() = "L"`.                                |
| `AppSettings.kt`             | `data class` + extensions | User settings + `formatDate()` and `currencySymbol()`.               |
| `DatabaseSeeder.kt`          | `suspend fun`             | Populates the DB with sample data (Fiat Punto, Alfa Giulia).         |

### `data/local/` — Room

| File                       | Purpose                                                                                             |
|----------------------------|-----------------------------------------------------------------------------------------------------|
| `AppDatabase.kt`           | Abstract `@Database` with `getInstance(context)` singleton, entity list, migrations.               |
| `VehicleTypeConverters.kt` | `@TypeConverter` for `FuelType`, `FuelUnit`, `LocalDate` ↔ epoch day.                              |
| `dao/*Dao.kt`              | One `@Dao` per entity, exposing queries, `PagingSource`, `Flow<List<…>>`, backup/restore helpers.  |

### `data/remote/` — Backup API

| File                  | Purpose                                                                  |
|-----------------------|--------------------------------------------------------------------------|
| `BackupApiService.kt` | Retrofit interface: `ping`, `backup<table>`, `restore<table>`.           |
| `BackupRequest.kt`    | DTOs: `TableBackupRequest`, `BackupResponse`, `RestoreTableResponse<T>`. |
| `PingResponse.kt`     | DTO `{status, timestamp}`.                                               |

### `data/preferences/` — DataStore

| File                      | Purpose                                                                                   |
|---------------------------|-------------------------------------------------------------------------------------------|
| `AppSettingsDataStore.kt` | Wraps `DataStore<Preferences>` with typed keys; exposes `Flow<AppSettings>`.              |

### `data/repository/` — orchestration

Five domain repositories + a `BackupRepository` that coordinates multi-table backup and restore.
See [06 — Repository](06-repository-datasource.md).

### `ui/screen/` — screens

Page-level `@Composable` functions, one per navigation destination and one per "sub-page"
(reminder list, service list, service types).

### `ui/dialog/` — modals

Add/edit forms, delete confirmation dialog, centralized icon registry for Material service type
icons (`IconRegistry.kt` — 60+ icons).

### `ui/component/` — reusable

Currently contains only `TankStatusBar.kt`, a colored bar that displays the `tankStatus` percentage
of a refuel entry.

### `ui/viewmodel/` — ViewModels

Six `AndroidViewModel`s, one per domain (plus `SettingsViewModel`).
See [05 — ViewModel](05-viewmodels.md).

### `ui/theme/`

| File                  | Purpose                                                                            |
|-----------------------|------------------------------------------------------------------------------------|
| `Theme.kt`            | `MyVehiclesTheme` with `material-kolor` `dynamicColorScheme(seedColor, …)`.        |
| `Color.kt`            | Color constants.                                                                   |
| `PredefinedColors.kt` | `PREDEFINED_COLOR_INT_LIST` / `PREDEFINED_COLOR_HEX_LIST` for the seed picker.    |
| `Type.kt`             | Material 3 typography.                                                             |

## Test Sources

```
app/src/test/java/com/davideccia/myvehicles/
├── ExampleUnitTest.kt
├── util/MainDispatcherRule.kt
└── data/repository/*RepositoryTest.kt        # 5 files, one per repository

app/src/androidTest/java/com/davideccia/myvehicles/
├── ExampleInstrumentedTest.kt
├── data/local/dao/*DaoTest.kt                # 5 files
├── ui/dialog/*DialogTest.kt                  # 6 files
├── ui/screen/VehiclesScreenTest.kt
└── ui/viewmodel/Vehicle{Refuel,Service}ViewModelOdometerTest.kt
```

Unit tests for `repository` use in-memory fake DAOs; `androidTest` on `dao` use
`Room.inMemoryDatabaseBuilder`; dialog tests use `compose.ui.test`.
