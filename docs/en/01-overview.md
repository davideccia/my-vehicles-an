# 01 — Overview

> See also: [00 — Index](00-index.md) | [03 — Module Structure](03-module-structure.md) | [11 — Dependencies](11-dependencies.md)

## What the App Does

*My Vehicles* is a personal vehicle-maintenance tracker for Android. A user registers one or more *vehicles* (car, motorcycle, etc.) and then records:

- *Refuels* — date, litres, unit price, total cost, optional *odometer* reading and tank fill level.
- *Services* — maintenance events (oil change, tyre rotation, etc.) linked to a *service type*.
- *Service reminders* — rules that tell the user when to repeat a service based on a km interval.
- *Reports* — computed statistics: cost per km, average fuel consumption, spend by service type, and more.

Data is stored locally in a SQLite database managed by Room. Optionally, the user can configure a URL pointing to a self-hosted backup agent and push or pull all data over HTTP.

## Architecture at a Glance

The project follows **MVVM + Repository** with no dependency-injection framework — all dependencies are wired manually in `MainActivity.kt`.

```mermaid
flowchart LR
    UI["UI Layer\nComposable screens / dialogs\n(Jetpack Compose)"]
    VM["ViewModel Layer\n7 AndroidViewModels\n(business logic + state)"]
    Repo["Repository Layer\n8 repositories\n(data access abstraction)"]
    Room["Room DB\n(local SQLite)"]
    Retrofit["Retrofit\n(remote backup)"]

    UI -- "state (StateFlow/SharedFlow)" --> VM
    VM -- "callbacks (lambdas)" --> UI
    VM -- "suspend calls" --> Repo
    Repo --> Room
    Repo --> Retrofit
```

## Runtime Targets

| Property | Value |
|----------|-------|
| Min SDK | 35 (Android 15) |
| Target / Compile SDK | 36 (Android 16) |
| JDK | 11 |
| Package name | `com.davideccia.myvehicles` |
| Current version | 1.4.0 (versionCode 140) |

## Tech Stack Summary

| Layer | Library / Tool | Version |
|-------|---------------|---------|
| Language | Kotlin | 2.2.10 |
| UI toolkit | Jetpack Compose BOM | 2025.12.00 |
| Design system | Material 3 | (from BOM) |
| Navigation | `NavigationSuiteScaffold` | (from BOM) |
| Local database | Room | 2.7.1 |
| Annotation processor | KSP | 2.3.2 |
| Paged lists | Paging 3 | 3.3.4 |
| Settings persistence | DataStore Preferences | 1.1.1 |
| HTTP client | Retrofit + Gson converter | 2.11.0 |
| Dynamic theming | material-kolor | 2.0.0 |
| Async runtime | Kotlin Coroutines | 1.9.0 |

## Source Repository

The project is hosted on Codeberg: `codeberg.org/davideccia/my-vehicles-an`. The reference backup-agent server is at `codeberg.org/davideccia/my-vehicles-an-backup-agent`.

## Key Design Decisions

- **Single Activity**: `MainActivity` is the only Android `Activity`. All screens are Jetpack Compose `Composable` (≈ a UI function that describes part of the screen and is re-executed whenever its inputs change) functions rendered inside it.
- **Manual dependency wiring**: ViewModels receive their repositories and DAOs directly from `AppDatabase.getInstance(app)` — there is no Hilt, Koin, or other dependency-injection container.
- **No FK constraints in SQLite**: deletion safety (a *vehicle* cannot be deleted while it has *refuels*, *services*, or *reminders*) is enforced in the ViewModel, not in the database schema. See [12 — Notable Patterns](12-notable-patterns.md).
- **`LocalDate` stored as epoch-day `Long`**: Room cannot natively store `java.time.LocalDate`, so `VehicleTypeConverters` converts it to/from a `Long` (days since 1970-01-01). See [04 — Domain Models](04-domain-models.md).
- **Adaptive navigation**: `NavigationSuiteScaffold` (≈ a layout component that automatically switches between a bottom navigation bar on phones and a side navigation rail on tablets) renders a bottom bar on phones and a side rail on larger screens.
