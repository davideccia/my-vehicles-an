<div align="center">
  <img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" alt="My Vehicles logo"/>
  <h1>My Vehicles AN</h1>
  <p>Track your vehicles, fuel costs, and maintenance history — all in one place.</p>

  [![Version](https://img.shields.io/badge/version-1.3.0-blue)](https://codeberg.org/davideccia/my-vehicles-an/releases)
  [![Android API](https://img.shields.io/badge/API-35%2B-brightgreen)](https://developer.android.com/about/versions/15)
  [![Kotlin](https://img.shields.io/badge/Kotlin-2.2.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
  [![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

  [Features](#features) • [Screenshots](#screenshots) • [Getting Started](#getting-started) • [Architecture](#architecture) • [Backup Agent](#backup-agent) • [Documentation](#documentation) • [Tech Stack](#tech-stack)
</div>

---

> [!IMPORTANT]
> Co-engineered with AI, this project is built for personal use and learning purposes.

## Features

**Vehicles**

- Add, edit, and delete vehicles with full details: brand, model, plate number, year, fuel type, purchase date, initial odometer, and custom color
- Unique plate number enforcement — no duplicate registrations
- Safe deletion: a vehicle linked to refuels, services, or reminders cannot be removed until those records are cleared first

**Refueling**

- Log every fuel stop with date, quantity, unit price, and location
- Total cost computed automatically from unit price × quantity (overridable)
- Visual 4-segment tank status bar shows fill level per entry
- Filter refuel history by vehicle

**Service & Maintenance**

- Record maintenance events (oil changes, tire rotations, etc.) with cost, odometer reading, and notes
- Define custom service types with labels and emoji icons
- Set odometer-based reminders (e.g. "remind every 10,000 km") — overdue reminders surface a warning banner

**Reports**

- Refuel analytics: total spend, average price, consumption, and per-vehicle breakdown
- Maintenance analytics: total spend, spend by service type, last service per type with odometer, and most expensive service
- All reports filterable by vehicle

**Settings**

- Language: system default, Italian, or English — applied at runtime without a restart
- Theme: Material You dynamic color seeded from the device wallpaper, or one of 7 predefined colors
- Date format and currency symbol configurable per user
- Backup and restore all data via a self-hosted agent over HTTP(S), authenticated with an API key, with a remote dashboard showing record counts

## Screenshots

<table>
  <tr>
    <td align="center"><img src="screenshots/vehicles_index.jpg" width="200" alt="Vehicles list"><br><sub>Vehicles</sub></td>
    <td align="center"><img src="screenshots/vehicle_refuel_index.jpg" width="200" alt="Refuels list"><br><sub>Refuels</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_reminders_index.jpg" width="200" alt="Service reminders"><br><sub>Service Reminders</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_types_index.jpg" width="200" alt="Service types"><br><sub>Service Types</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/vehicle_form.jpg" width="200" alt="Vehicle form"><br><sub>Vehicle form</sub></td>
    <td align="center"><img src="screenshots/vehicle_refuel_form.jpg" width="200" alt="Refuel form"><br><sub>Refuel form</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_form.jpg" width="200" alt="Service form"><br><sub>Service form</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_type_form.jpg" width="200" alt="Service type form"><br><sub>Service type form</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="screenshots/vehicle_refuel_filtered_index.jpg" width="200" alt="Refuels filtered"><br><sub>Refuels (filtered)</sub></td>
    <td align="center"><img src="screenshots/vehicle_services_filtered_index.jpg" width="200" alt="Services filtered"><br><sub>Services (filtered)</sub></td>
    <td align="center"><img src="screenshots/vehicle_service_reminders_filtered_index.jpg" width="200" alt="Reminders filtered"><br><sub>Reminders (filtered)</sub></td>
    <td></td>
  </tr>
</table>

## Getting Started

### Requirements

- Android **API 35** or higher (Android 15+)
- Android Studio **Meerkat** (2024.1) or newer
- JDK **11**

> [!NOTE]
> The minimum SDK is API 35, so this app targets modern devices only. Adaptive locale switching requires API 33+, satisfied by the minimum.

### Build & Install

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

# Build and install without tests
./scripts/no_test_build_and_install.sh
```

## Architecture

Single-module MVVM + Repository app. No DI framework — dependencies are wired manually via database singletons and ViewModel factories.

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

Lists are paginated with Paging 3 (page size 20). Filter state is held in a `StateFlow` and composed with `flatMapLatest` to re-emit a fresh `PagingData` stream on every change. Multi-step async flows (backup, restore) are modeled with sealed classes so the UI reacts to each step individually.

See [`docs/en/`](docs/en/00-index.md) for the full technical documentation.

## Backup Agent

The app supports backing up and restoring all data to a self-hosted HTTP server. Configure the agent URL and API key in **Settings → Backup**. The app will:

1. Ping the server to verify connectivity
2. POST each table's data to the agent (backup), or GET each table and reimport in dependency order (restore)
3. Return HTTP 409 on a version mismatch between the app and the agent
4. Display a dashboard with remote record counts (vehicles, refuels, services, service types, service reminders)

> [!NOTE]
> The reference backup agent implementation is available at
> [codeberg.org/davideccia/my-vehicles-an-backup-agent](https://codeberg.org/davideccia/my-vehicles-an-backup-agent).
> The app expects a REST API compatible with the `BackupApiService` Retrofit interface.

## Documentation

In-depth technical documentation is available in English and Italian:

| Chapter                    | English                                                            | Italiano                                                            |
|----------------------------|--------------------------------------------------------------------|---------------------------------------------------------------------|
| Index                      | [docs/en/](docs/en/00-index.md)                                    | [docs/it/](docs/it/00-indice.md)                                    |
| Project Overview           | [01-overview.md](docs/en/01-overview.md)                           | [01-panoramica.md](docs/it/01-panoramica.md)                        |
| Module & Package Structure | [02-module-structure.md](docs/en/02-module-structure.md)           | [02-struttura-moduli.md](docs/it/02-struttura-moduli.md)            |
| Data Flow                  | [03-data-flow.md](docs/en/03-data-flow.md)                         | [03-flusso-dati.md](docs/it/03-flusso-dati.md)                      |
| UI & Navigation            | [04-ui-navigation.md](docs/en/04-ui-navigation.md)                 | [04-ui-navigation.md](docs/it/04-ui-navigation.md)                  |
| ViewModels                 | [05-viewmodels.md](docs/en/05-viewmodels.md)                       | [05-viewmodels.md](docs/it/05-viewmodels.md)                        |
| Repository & Datasource    | [06-repository-datasource.md](docs/en/06-repository-datasource.md) | [06-repository-datasource.md](docs/it/06-repository-datasource.md)  |
| Domain Models              | [07-domain-models.md](docs/en/07-domain-models.md)                 | [07-modelli-dominio.md](docs/it/07-modelli-dominio.md)              |
| Dependencies & Build       | [08-dependencies.md](docs/en/08-dependencies.md)                   | [08-dipendenze.md](docs/it/08-dipendenze.md)                        |
| Notable Patterns           | [09-notable-patterns.md](docs/en/09-notable-patterns.md)           | [09-pattern-notevoli.md](docs/it/09-pattern-notevoli.md)            |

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
| Build tooling   | Gradle / AGP / KSP                            | 9.2.1 / 2.3.2  |

## License

MIT
