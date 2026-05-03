<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.webp" align="right" width="80" alt="My Vehicles icon" />

# My Vehicles AN (Android Native)

Co-engineered with AI, this is an app for tracking your vehicles, fuel costs, and maintenance history — all in one place.

> [!IMPORTANT]
> I made this project only for personal usage and to grow personal knowledge. Pull Requests will not be considered — but thanks for looking!

## Features

**Vehicles**
- Add, edit, and delete vehicles with full details: brand, model, plate number, year, fuel type, purchase date, initial odometer, and custom color
- Unique plate number enforcement — no duplicate registrations
- Safe deletion: vehicles linked to refuels, services, or reminders cannot be deleted

**Refueling**
- Log every fuel stop with date, liters, unit price, and location
- Total cost is computed automatically from unit price × liters (overridable)
- Visual 4-segment tank status bar shows fill level per entry

**Service & Maintenance**
- Record maintenance events (oil changes, tire rotations, etc.) with cost, odometer reading, and notes
- Define custom service types with labels and icons
- Set odometer-based reminders (e.g., "remind every 10,000 km") with overdue alerts

**Settings**
- Language: System default, Italian, or English
- Theme: Material You dynamic color or one of 7 predefined seed colors
- Date format: `dd/mm/yyyy` or `yyyy-mm-dd`
- Currency: EUR or USD
- Fuel units: Liters, Gallons, or kWh
- Backup / Restore: export and import all data via a configurable remote agent

**Performance**
- Lazy-loaded lists with pagination (20 items per page)
- Room database v5 with typed migrations — no destructive resets

## Screenshots

_Coming soon_

## Tech Stack

| Layer | Technology | Version |
|---|---|---|
| Language | Kotlin | 2.2.10 |
| UI | Jetpack Compose | BOM 2025.12.00 |
| Design system | Material Design 3 + Adaptive Navigation Suite | — |
| Architecture | MVVM + Repository | — |
| Database | Room (SQLite) | 2.7.1 |
| Async | Kotlin Coroutines + Flow | 1.9.0 |
| Pagination | Paging 3 | 3.3.4 |
| Preferences | DataStore Preferences | 1.1.1 |
| Dynamic theming | Material Kolor | 2.0.0 |
| HTTP client | Retrofit | 2.11.0 |
| Build tooling | Gradle / AGP / KSP | 9.2.0 / 2.3.2 |

## Architecture

```
UI (Compose screens & dialogs)
        ↕  StateFlow / PagingData
ViewModels  (AndroidViewModel + viewModelScope)
        ↕  suspend functions / Flow
Repositories
        ↕
DAOs  (Room)          AppSettingsDataStore (DataStore)
        ↕
AppDatabase  (SQLite, v5)
```

Navigation adapts automatically: bottom bar on phones, side rail on tablets, via `NavigationSuiteScaffold`.

## Requirements

- Android **API 35** or higher (Android 15+)
- Android Studio **Meerkat** (2024.1) or newer
- JDK **11**

> [!NOTE]
> The minimum SDK is API 35, so this app targets modern devices only. Adaptive locale switching requires API 33+, which is satisfied by the minimum.

## Build

```bash
# Debug APK
./gradlew assembleDebug

# Release APK
./gradlew assembleRelease

# Unit tests
./gradlew test

# Instrumented tests  (requires a connected emulator or device)
./gradlew connectedAndroidTest

# Clean
./gradlew clean
```

## Localization

The app ships in **Italian** (default) and **English**. Language selection is persisted in DataStore and applied at runtime via `LocaleManager` without requiring a restart.

## License

MIT