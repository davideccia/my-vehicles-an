# MyVehicles AN (Android Native)

Android app for tracking personal vehicles and their refueling history.

## Features

- **Vehicles** — add, edit, delete vehicles (brand, model, plate, year, fuel type, purchase date)
- **Refuels** — log fuel purchases with date, liters, unit price, total cost, tank status (0–100%), and location
- **Auto-calculation** — total cost computed from unit price × liters
- **Tank status bar** — visual 4-segment progress indicator per refuel record
- **Settings** — language selection (system / Italian / English) and Material 3 theme colors (dynamic or 7 seed colors)
- **Data integrity** — unique plate constraint; vehicles with refuels cannot be deleted
- **Pagination** — lazy-loading lists (20 items/page)

## Screenshots

_Coming soon_

## Tech Stack

| Layer | Technology |
|---|---|
| Language | Kotlin 2.2.10 |
| UI | Jetpack Compose (BOM 2025.12.00) |
| Design system | Material 3 + Adaptive Navigation Suite |
| Architecture | MVVM + Repository pattern |
| Database | Room 2.7.1 (SQLite) |
| Async | Kotlin Coroutines + Flow |
| Pagination | Paging 3 (3.3.4) |
| Preferences | DataStore Preferences 1.1.1 |
| Build | Gradle 9.2.0, KSP 2.3.2 |

## Requirements

- Android **API 35+** (Android 15 minimum)
- Android Studio **Meerkat** or newer (Gradle 9 / AGP 9)
- JDK **11**

## Build

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease

# Unit tests
./gradlew test

# Instrumented tests (emulator or device required)
./gradlew connectedAndroidTest
```

## Architecture

```
UI (Compose screens + dialogs)
    ↕ StateFlow / PagingData
ViewModels (AndroidViewModel + viewModelScope)
    ↕ Repository
DAOs (Room)
    ↕
AppDatabase (Room, singleton)

AppSettingsDataStore (DataStore Preferences)
```

## License

MIT
