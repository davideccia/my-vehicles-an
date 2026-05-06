# 01 — Project Overview

> See also: [02 — Module Structure](02-module-structure.md), [08 — Dependencies](08-dependencies.md).

## What is MyVehicles

**MyVehicles** is a native Android application for managing the maintenance of personal vehicles.
It allows you to:

- register one or more vehicles (license plate, brand, model, year, fuel type, purchase odometer,
  identifying color);
- track **refuels** (date, unit price, liters, total, tank status, odometer, location);
- track **service operations** (oil change, tire replacement, etc.) linked to a user-configurable
  *service type*;
- set **periodic reminders** (`every` km) for each vehicle + service type pair;
- perform **backup and restore** to a configurable remote HTTP agent;
- customize language, date format, currency symbol, and Material 3 color seed.

## Build Configuration

| Parameter                  | Value                                |
|----------------------------|--------------------------------------|
| `applicationId`            | `com.davideccia.myvehicles_an`       |
| Package namespace          | `com.davideccia.myvehicles`          |
| `minSdk`                   | 35                                   |
| `targetSdk` / `compileSdk` | 36                                   |
| `versionCode`              | 110                                  |
| `versionName`              | `1.1.0` (`-debug` suffix in debug)   |
| Java target                | 11                                   |
| Kotlin                     | 2.2.10                               |

Reference: `app/build.gradle.kts`.

## High-Level Architecture

The project adopts **MVVM + Repository** in a single module (`app/`), with dependencies wired
manually — no Dependency Injection framework is used (no Hilt, no Koin).

```text
┌──────────────────────────────────────────────────────────────────┐
│  UI layer (Jetpack Compose)                                      │
│                                                                  │
│  MainActivity  ─┐                                                │
│                 ├─→ NavigationSuiteScaffold ─→ Screen Composable │
│                 │                                  │             │
│                 │                                  ▼             │
│                 │                          Dialog / Component    │
│                 │                                                │
│                 └─→ ViewModel (AndroidViewModel)                 │
│                          │                                       │
└──────────────────────────┼───────────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│  Data layer                                                      │
│                                                                  │
│   Repository  ──┬─→ DAO (Room)  ─→ AppDatabase (SQLite)          │
│                 ├─→ DataStore (preferences)                      │
│                 └─→ Retrofit (backup/restore HTTP)               │
└──────────────────────────────────────────────────────────────────┘
```

### Layer Roles

- **UI Compose**: declarative screens, receive callbacks from `MainActivity` and read state from
  ViewModels via `collectAsState` / `collectAsLazyPagingItems`.
- **ViewModel** (`AndroidViewModel`): exposes `StateFlow` for state and `SharedFlow` for one-shot
  events (errors, save confirmations); contains validation logic (e.g. non-decreasing odometer check).
- **Repository**: single access point per domain; wraps DAOs with `Pager` when pagination is needed.
- **DAO + Room**: local persistence, annotated SQL queries, `PagingSource` for long lists.
- **DataStore**: typed key-value preferences (locale, color seed, date format, currency, backup agent URL).
- **Retrofit + Gson**: HTTP client for backup/restore, dynamically built from the URL stored in DataStore.

## Main Patterns Adopted

1. **Unidirectional Data Flow (UDF)**: Screens are *stateless*; they receive state + callbacks from
   `MainActivity`.
2. **Manual singleton** for `AppDatabase` (`@Volatile` + `synchronized`).
3. **Sealed class / sealed interface** for multi-step states (`PingState`, `BackupState`,
   `RestoreState`, `DeleteVehicleError`, `SaveRecordResult`).
4. **Paging 3** for paginated lists of refuels, services, reminders, and vehicles.
5. **`flatMapLatest` on `StateFlow<String?>`** to filter paginated lists by selected vehicle.
6. **Room TypeConverters** for `LocalDate` (epoch day), `FuelType`, `FuelUnit`.
7. **Incremental Room migrations** defined in `AppDatabase.kt`.
8. **Composable preview** with `@PreviewScreenSizes` to validate layout.
9. **Splash screen** via `androidx-core-splashscreen`: `installSplashScreen()` is called at the start
   of `MainActivity.onCreate`; the activity uses `Theme.MyVehicles.SplashScreen` (parent
   `Theme.SplashScreen`) with animated icon and `postSplashScreenTheme = @style/Theme.MyVehicles`.

## Tech Stack (Summary)

| Area                  | Library                                                                       | Version    |
|-----------------------|-------------------------------------------------------------------------------|------------|
| Declarative UI        | Jetpack Compose BOM                                                           | 2025.12.00 |
| Material 3            | `material3`, `material3-adaptive-navigation-suite`, `material-icons-extended` | from BOM   |
| Dynamic theming       | `material-kolor`                                                              | 2.0.0      |
| Persistence           | Room (`runtime`, `ktx`, `paging`)                                             | 2.7.1      |
| Pagination            | Paging 3 (`paging-runtime`, `paging-compose`)                                 | 3.3.4      |
| Preferences           | DataStore Preferences                                                         | 1.1.1      |
| Networking            | Retrofit + Gson converter                                                     | 2.11.0     |
| Coroutines            | `kotlinx-coroutines-test` (test only)                                         | 1.9.0      |
| Annotation processing | KSP                                                                           | 2.3.2      |
| Language              | Kotlin                                                                        | 2.2.10     |
| Splash screen         | `androidx-core-splashscreen`                                                  | 1.0.1      |

See full details in [08 — Dependencies](08-dependencies.md).
