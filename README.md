<div align="center">

<img src="assets/logo.svg" alt="My Vehicles logo" width="128"/>

# My Vehicles AN

Track your vehicles, fuel costs, and maintenance history — all in one place, all on your device.

[![Version](https://img.shields.io/badge/version-3.0.0-blue)](https://github.com/davideccia/my-vehicles-an/releases)
[![Android API](https://img.shields.io/badge/API-35%2B-brightgreen?logo=android&logoColor=white)](https://developer.android.com/about/versions/15)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.10-7F52FF?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-Material%203-4285F4?logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)

[Features](#features) • [Getting started](#getting-started) • [Architecture](#architecture) • [Backup agent](#backup-agent) • [Tech stack](#tech-stack)

</div>

---

My Vehicles is a native Android app for people who want to keep a clean record of what their vehicles cost them. Log every refuel and service, set odometer-based reminders, keep documents and receipts attached to the right record, and get reports on your phone or on your car's display through Android Auto. Everything lives in a local database, with optional backups to a server you run yourself.

> [!IMPORTANT]
> This project was co-engineered with AI and is built for personal use and learning.

## Features

- **Vehicles**: brand, model, plate, year, fuel type and unit (L, gal, kWh), purchase date, initial odometer, and a color to tell them apart. Plates are unique, and a vehicle can't be deleted while refuels, services, or reminders still reference it.
- **Refuels**: date, quantity, unit price, and location, with the total computed automatically (and overridable). A tank status bar shows the fill level of each entry. History can be filtered by vehicle.
- **Services**: maintenance events with cost, odometer reading, and notes, grouped by custom service types with their own icon.
- **Reminders**: "every N km" reminders per vehicle and service type. Progress is computed from the latest known odometer, and overdue reminders raise a warning banner.
- **Reports**: total and average fuel spend, consumption (L/100 km and km/L), cost per km, average refuel interval, spend by service type, last service per type, and more. Filter by vehicle, year, and month.
- **Android Auto**: a read-only reports screen built for the car display, with a vehicle picker and *this month / this year / all time* periods.
- **Attachments**: photos, PDFs, and documents attached to vehicles and services, organized in collections and stored on the device.
- **Settings**: Italian or English (switched at runtime, no restart), system/light/dark theme on top of Material You dynamic color, and demo data you can load in one tap.

> [!NOTE]
> Prices are always shown in € and dates as `dd/MM/yyyy`.

## Getting started

### Requirements

- An Android device or emulator on **Android 15** (API 35) or newer
- [Android Studio](https://developer.android.com/studio) Meerkat (2024.1) or newer
- JDK 11

### Build and install

Clone the repository, open it in Android Studio, or use the command line:

```bash
git clone https://github.com/davideccia/my-vehicles-an.git
cd my-vehicles-an

# Build the debug APK and install it on a connected device
make quick-install
```

Other common tasks:

| Command                          | Description                                                    |
|----------------------------------|----------------------------------------------------------------|
| `./gradlew assembleDebug`        | Build the debug APK                                            |
| `./gradlew test`                 | Run unit tests                                                 |
| `./gradlew connectedAndroidTest` | Run instrumented tests (requires a device or emulator)         |
| `make build-install`             | Unit tests → debug APK → instrumented tests → install          |
| `make release`                   | Interactive release: version bump, tests, signed APK, git tag  |
| `./gradlew dependencyUpdates`    | Check for dependency updates                                   |

Run `make help` for the full list of targets.

> [!TIP]
> `make release` accepts `SKIP_TESTS=1` to skip the test suite and `NO_TAG=1` to skip the git tag.

> [!WARNING]
> Release builds are signed with a local keystore configured in `keystore.properties`. Never commit your keystore or its credentials.

## Architecture

A single-module **MVVM + Repository** app, with dependencies wired by hand and no DI framework.

```
Compose screens & dialogs
        ↕  StateFlow / PagingData
ViewModels (created once in MainActivity)
        ↕  suspend functions / Flow
Repositories
        ↕                         ↕
Room DAOs                BackupApiService (Retrofit)
        ↕
AppDatabase (schema v6)  AppSettingsDataStore (DataStore)
```

- **Navigation**: a single activity with an adaptive `NavigationSuiteScaffold` (bottom bar or rail) over five tabs: Vehicles, Refuels, Services, Reports, Settings.
- **Data**: Room holds six entities: vehicles, refuels, services, service types, reminders, and attachments. Lists are paginated with Paging 3, and filters are `StateFlow`s combined with `flatMapLatest`. The full schema is documented in [`DB.md`](DB.md).
- **Integrity**: there are no database-level foreign keys or cascades. Deletion rules are enforced in the app.
- **UI**: stock Material 3 with dynamic color, plus a small set of shared components for things like the tank status bar and report cards.

## Backup agent

All data can be backed up to, and restored from, a self-hosted HTTP server. Set the agent URL and API key in **Settings → Backup**, then:

1. **Test connection** pings the agent and checks that the app and agent versions are compatible.
2. **Run backup** uploads every table to the agent.
3. **Restore data** downloads every table and re-imports it in dependency order. This replaces all local data.

The same section shows a dashboard with the record counts stored on the server.

> [!CAUTION]
> A restore deletes all local data before importing from the server, and can't be undone.

The reference server lives at [davideccia/my-vehicles-an-backup-agent-v2](https://github.com/davideccia/my-vehicles-an-backup-agent-v2). Any server that implements the `BackupApiService` contract will work. A version mismatch is reported as HTTP `409`.

## Tech stack

| Layer         | Technology                                   |
|---------------|----------------------------------------------|
| Language      | Kotlin 2.4.10                                |
| UI            | Jetpack Compose (BOM 2026.08.00), Material 3 |
| Database      | Room 2.8.4, Paging 3.5.1                     |
| Preferences   | DataStore 1.2.1                              |
| Async         | Kotlin Coroutines 1.10.2 + Flow              |
| Networking    | Retrofit 3.0.0 + Gson                        |
| Images        | Coil 3.6.2                                   |
| Android Auto  | Car App Library 1.7.0                        |
| Build         | AGP 9.4.0, KSP 2.3.11                        |
