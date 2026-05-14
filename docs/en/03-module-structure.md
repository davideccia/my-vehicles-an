# 03 — Module Structure

> See also: [04 — Domain Models](04-domain-models.md) | [05 — Persistence & Repository](05-persistence-repository.md) | [07 — UI & Navigation](07-ui-navigation.md)

The project is a **single Gradle module** named `app`. Everything outside `app/` is build infrastructure (Gradle wrapper, version catalogue, settings file). This chapter maps the source tree under `app/src/main/java/com/davideccia/myvehicles/`.

## Top-Level Layout

```
app/
├── build.gradle.kts          # module build config
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   └── java/com/davideccia/myvehicles/
    │       ├── MainActivity.kt       # entry point, navigation, ViewModel wiring
    │       ├── data/                 # all domain and persistence code
    │       └── ui/                   # all presentation code
    ├── test/                         # JVM unit tests
    └── androidTest/                  # instrumented tests
gradle/
└── libs.versions.toml                # version catalogue
```

## `data/` Directory

```
data/
├── Vehicle.kt                  # @Entity: the core vehicle record
├── VehicleRefuel.kt            # @Entity: a single refuel event
├── VehicleService.kt           # @Entity: a single maintenance service
├── VehicleServiceType.kt       # @Entity: category of service (e.g. "Oil change")
├── VehicleServiceReminder.kt   # @Entity: recurring-service rule
├── FuelType.kt                 # enum: PETROL | DIESEL
├── FuelUnit.kt                 # enum: LITERS
├── AppSettings.kt              # data class snapshot of all user settings
├── Attachment.kt               # @Entity: a file attached to an owner record
├── AttachmentOwnerType.kt      # enum: maps owner types to their collections
├── AttachmentCollection.kt     # data class: label + key + singleFile flag
├── VehicleMaxOdometer.kt       # DAO projection: max odometer per vehicle
├── ServiceTypeLastOdometer.kt  # DAO projection: last odometer per type per vehicle
├── ServiceTypeLastService.kt   # DAO projection: last service record per type per vehicle
├── DatabaseSeeder.kt           # inserts demo data for testing
├── local/
│   ├── AppDatabase.kt          # Room database class, singleton, migrations 1→6
│   ├── VehicleTypeConverters.kt # converts FuelType, FuelUnit, LocalDate ↔ DB types
│   └── dao/
│       ├── VehicleDao.kt
│       ├── VehicleRefuelDao.kt
│       ├── VehicleServiceDao.kt
│       ├── VehicleServiceTypeDao.kt
│       ├── VehicleServiceReminderDao.kt
│       └── AttachmentDao.kt
├── remote/
│   ├── BackupApiService.kt     # Retrofit interface for backup agent
│   ├── BackupRequest.kt        # request/response DTOs
│   ├── PingResponse.kt
│   └── DashboardStatsResponse.kt
├── reports/
│   ├── RefuelReportsModels.kt  # data classes for refuel report queries
│   └── ServiceReportsModels.kt # data classes for service report queries
├── repository/
│   ├── VehicleRepository.kt
│   ├── VehicleRefuelRepository.kt
│   ├── VehicleServiceRepository.kt
│   ├── VehicleServiceTypeRepository.kt
│   ├── VehicleServiceReminderRepository.kt
│   ├── RefuelReportsRepository.kt
│   ├── ServiceReportsRepository.kt
│   ├── AttachmentRepository.kt
│   └── BackupRepository.kt
└── preferences/
    └── AppSettingsDataStore.kt # DataStore wrapper for user preferences
```

## `ui/` Directory

```
ui/
├── screen/
│   ├── VehiclesScreen.kt
│   ├── VehicleRefuelsScreen.kt
│   ├── VehicleServicesScreen.kt
│   ├── VehicleServiceListScreen.kt
│   ├── VehicleServiceReminderListScreen.kt
│   ├── VehicleServiceTypesScreen.kt
│   ├── AttachmentsScreen.kt
│   ├── ReportsScreen.kt
│   └── SettingsScreen.kt
├── dialog/
│   ├── VehicleFormDialog.kt
│   ├── VehicleRefuelFormDialog.kt
│   ├── VehicleServiceFormDialog.kt
│   ├── VehicleServiceTypeFormDialog.kt
│   ├── VehicleServiceReminderFormDialog.kt
│   ├── DeleteConfirmationDialog.kt
│   ├── RestoreConfirmDialog.kt
│   ├── SeedConfirmDialog.kt
│   ├── StepProgressDialog.kt
│   └── IconRegistry.kt
├── component/
│   ├── TankStatusBar.kt        # visual fuel-level progress bar
│   ├── ReportCard.kt           # generic card for a report metric
│   ├── StatusStepRow.kt        # step row used in backup/restore progress dialog
│   ├── LabeledDropdown.kt      # reusable labeled dropdown menu
│   └── AttachmentChip.kt       # chip for displaying and managing a single attachment
├── section/
│   ├── BackupSection.kt        # backup/restore UI block inside SettingsScreen
│   └── ColorSeedSection.kt     # color seed picker inside SettingsScreen
├── viewmodel/
│   ├── VehicleViewModel.kt
│   ├── VehicleRefuelViewModel.kt
│   ├── VehicleServiceViewModel.kt
│   ├── VehicleServiceTypeViewModel.kt
│   ├── VehicleServiceReminderViewModel.kt
│   ├── AttachmentViewModel.kt
│   ├── SettingsViewModel.kt
│   ├── ReportsViewModel.kt
│   └── SaveRecordResult.kt     # sealed class for add/edit outcomes
└── theme/
    ├── Theme.kt                # MyVehiclesTheme composable, color scheme wiring
    ├── Color.kt                # static color definitions
    ├── PredefinedColors.kt     # list of selectable seed colors
    └── Type.kt                 # typography scale
```

## File-to-Responsibility Map

| File / Directory | Responsibility |
|-----------------|----------------|
| `MainActivity.kt` | Single Activity: installs splash screen, creates `MyVehiclesApp` composable, wires all ViewModels |
| `data/local/AppDatabase.kt` | Room `@Database` singleton; holds all migration scripts |
| `data/preferences/AppSettingsDataStore.kt` | Reads and writes user settings via DataStore |
| `data/repository/BackupRepository.kt` | Builds Retrofit dynamically, executes backup and restore against the remote agent |
| `ui/viewmodel/SettingsViewModel.kt` | Orchestrates ping, backup, and restore multi-step flows |
| `ui/theme/Theme.kt` | Applies Material 3 color scheme — uses system dynamic color or a user-chosen seed color |
