<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" align="right" width="80" alt="My Vehicles icon" />

# My Vehicles

Track your vehicles, fuel costs, and maintenance history — all in one place.

> [!IMPORTANT]
> This project is built for personal use and learning purposes. Pull requests are not accepted.

## Features

**Vehicles**

- Add, edit, and delete vehicles with full details: brand, model, plate number, year, fuel type,
  purchase date, initial odometer, and custom color
- Unique plate number enforcement — no duplicate registrations
- Safe deletion: a vehicle linked to refuels, services, or reminders cannot be removed until those
  records are cleared first

**Refueling**

- Log every fuel stop with date, quantity, unit price, and location
- Total cost computed automatically from unit price × quantity (overridable)
- Visual 4-segment tank status bar shows fill level per entry

**Service & Maintenance**

- Record maintenance events (oil changes, tire rotations, etc.) with cost, odometer reading, and
  notes
- Define custom service types with labels and emoji icons
- Set odometer-based reminders (e.g. "remind every 10,000 km") — overdue reminders surface a warning
  banner

**Settings**

- Language: system default, Italian, or English — applied at runtime without a restart
- Theme: Material You dynamic color seeded from the device wallpaper, or one of 7 predefined colors
- Date format and currency symbol configurable per user
- Backup and restore data via a self-hosted agent over HTTP(S)

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/vehicles_index.jpg" width="200" alt="Vehicles list" /><br /><sub>Vehicles</sub></td>
    <td align="center"><img src="screenshots/vehicle_refuel_index.jpg" width="200" alt="Refuels list" /><br /><sub>Refuels</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_reminders_index.jpg" width="200" alt="Service reminders list" /><br /><sub>Service Reminders</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_types_index.jpg" width="200" alt="Service types list" /><br /><sub>Service Types</sub></td>
  </tr>
  <tr>
    <td></td>
    <td align="center"><img src="screenshots/vehicle_refuel_filtered_index.jpg" width="200" alt="Refuels filtered by vehicle" /><br /><sub>Refuels — filtered</sub></td>
    <td align="center"><img src="screenshots/vehicle_services_filtered_index.jpg" width="200" alt="Services filtered by vehicle" /><br /><sub>Services — filtered</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_reminders_filtered_index.jpg" width="200" alt="Service reminders filtered by vehicle" /><br /><sub>Reminders — filtered</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/vehicle_form.jpg" width="200" alt="Vehicle form" /><br /><sub>Vehicle form</sub></td>
    <td align="center"><img src="screenshots/vehicle_refuel_form.jpg" width="200" alt="Refuel form" /><br /><sub>Refuel form</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_form.jpg" width="200" alt="Service form" /><br /><sub>Service form</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_type_form.jpg" width="200" alt="Service type form" /><br /><sub>Service type form</sub></td>
  </tr>
</table>

## Requirements

- Android **API 35** or higher (Android 15+)
- Android Studio **Meerkat** (2024.1) or newer
- JDK **11**

> [!NOTE]
> The minimum SDK is API 35, so this app targets modern devices only. Adaptive locale switching
> requires API 33+, satisfied by the minimum.

## Build & Install

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease

# Unit tests
./gradlew test

# Instrumented tests (requires a connected emulator or device)
./gradlew connectedAndroidTest

# Build, test, and install on connected device in one step
./scripts/build_and_install.sh
```

## Architecture

Single-module MVVM + Repository app. No DI framework — dependencies are wired manually via database
singletons and ViewModel factories.

```
Compose Screens & Dialogs
         ↕  StateFlow / PagingData<T>
    ViewModels  (AndroidViewModel + viewModelScope)
         ↕  suspend functions / Flow
    Repositories
         ↕                              ↕
  Room DAOs                   BackupApiService (Retrofit)
         ↕
  AppDatabase (SQLite v8)     AppSettingsDataStore (DataStore)
```

Lists are paginated with Paging 3 (page size 20). Filter state (e.g. active vehicle) is held in a
`StateFlow` and composed with `flatMapLatest` to re-emit a fresh `PagingData` stream on every
change. Multi-step async flows (backup, restore) are modeled with sealed classes (`BackupState`,
`RestoreState`) so the UI reacts to each step individually.

## Backup Agent

The app supports backing up and restoring all data to a self-hosted HTTP server. Configure the agent
URL in **Settings → Backup**. The app will:

1. Ping the server to verify connectivity
2. POST each table's data to the agent
3. On restore, clear local data and re-import in dependency order

> [!NOTE]
> The reference backup agent implementation is available at
> [codeberg.org/davideccia/my-vehicles-an-backup-agent](https://codeberg.org/davideccia/my-vehicles-an-backup-agent).
> The app expects a REST API compatible with the `BackupApiService` Retrofit interface. Version
> negotiation uses the app's `VERSION_NAME`; the server returns HTTP 409 on a version mismatch.

## Tech Stack

| Layer           | Technology                                    | Version        |
|-----------------|-----------------------------------------------|----------------|
| Language        | Kotlin                                        | 2.2.10         |
| UI              | Jetpack Compose                               | BOM 2025.12.00 |
| Design system   | Material Design 3 + Adaptive Navigation Suite | —              |
| Architecture    | MVVM + Repository                             | —              |
| Database        | Room (SQLite)                                 | 2.7.1          |
| Async           | Kotlin Coroutines + Flow                      | 1.9.0          |
| Pagination      | Paging 3                                      | 3.3.4          |
| Preferences     | DataStore Preferences                         | 1.1.1          |
| Remote backup   | Retrofit + Gson                               | 2.11.0         |
| Dynamic theming | Material Kolor                                | 2.0.0          |
| Build tooling   | Gradle / AGP / KSP                            | 9.2.0 / 2.3.2  |

## License

MIT