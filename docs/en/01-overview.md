# 01 — Overview

> See also: [02 — Build, Run, Test](02-build-run-test.md), [03 — Module Structure](03-module-structure.md), [06 — Data Flow](06-data-flow.md).

This chapter describes what the app does, what it runs on, and how the major pieces fit together
at a bird's-eye level.

## What the app does

*MyVehicles* is a personal vehicle ledger. The user can:

- register one or more *vehicles* (plate, brand, model, year, fuel type, purchase data, color);
- log *refuels* (date, unit price, litres, total, optional tank-status %, place, odometer);
- log *services* (date, type, amount, place, notes, odometer) and define their own *service types*;
- create *service reminders* (recur every N km or N days);
- visualize *reports* aggregated by vehicle, year, month;
- *backup* the local database to a self-hosted HTTP agent and *restore* from it.

There is no cloud account and no server-side state owned by the app — the backup agent is
optional and provided by the user.

## Runtime targets

| Setting | Value | Source |
|---------|-------|--------|
| `applicationId` | `com.davideccia.myvehicles_an` | `app/build.gradle.kts:23` |
| `namespace` | `com.davideccia.myvehicles` | `app/build.gradle.kts:15` |
| `minSdk` | 35 (Android 15) | `app/build.gradle.kts:24` |
| `targetSdk` / `compileSdk` | 36 / 36.1 | `app/build.gradle.kts:17-25` |
| `versionName` / `versionCode` | `1.3.0` / `130` | `app/build.gradle.kts:26-27` |
| Source/target Java | 11 | `app/build.gradle.kts:65-66` |

Kotlin 2.2.10 with the Compose compiler plugin and KSP (≈ a Kotlin-native annotation processor,
similar to Java's `apt`/Lombok pipeline). See [11 — Dependencies](11-dependencies.md) for the full
library list.

## Top-level architecture

The app follows the **MVVM** pattern (≈ Model–View–ViewModel: the View renders state from the
ViewModel, and forwards user intent back as method calls; the ViewModel never references View
classes) plus a **Repository** layer that hides the data sources from the ViewModels.

There is **no dependency-injection framework** (no Hilt, no Koin). Wiring is manual: each
ViewModel constructs the repositories it needs from `AppDatabase.getInstance(app)` in its
constructor. See [12 — Notable Patterns](12-notable-patterns.md) for why.

```mermaid
flowchart LR
    UI["Composable screens<br/>(ui/screen/, ui/dialog/)"] -->|state| VM["AndroidViewModels<br/>(ui/viewmodel/)"]
    VM -->|read/write| Repo["Repositories<br/>(data/repository/)"]
    Repo -->|SQL| Room[("Room DB<br/>myvehicles.db")]
    Repo -->|HTTP| Agent[(Backup Agent<br/>self-hosted)]
    Settings["AppSettingsDataStore<br/>(data/preferences/)"] -->|Flow&lt;AppSettings&gt;| VM
```

### Single Activity

The entire UI lives inside one `Activity` (≈ the OS-managed entry point of an Android app —
roughly the equivalent of a top-level web page). `MainActivity` (`app/src/main/java/com/davideccia/myvehicles/MainActivity.kt:41-50`)
calls `setContent { MyVehiclesApp() }` and never owns any other UI. All navigation is implemented
in pure Compose with a `NavigationSuiteScaffold`. See [07 — UI & Navigation](07-ui-navigation.md).

### Single database

`AppDatabase` (`app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt`) is a Room
(≈ a SQLite ORM, similar to Hibernate but generated at compile time) singleton named
`myvehicles.db` containing five entities. There are **no foreign-key constraints at the database
level** — referential integrity (e.g. "you cannot delete a vehicle that still has refuels") is
enforced in the ViewModel layer. See [05 — Persistence & Repositories](05-persistence-repository.md).

### Optional remote backup

`BackupRepository` builds a Retrofit client (≈ a typed HTTP client, similar to Refit on .NET or
the OpenFeign client on the JVM) on-the-fly from the URL the user typed in *Settings*. The
protocol is documented in [09 — External Integrations](09-external-integrations.md).
