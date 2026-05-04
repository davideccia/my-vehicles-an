# MyVehicles — Technical Documentation

This collection is a technical book, in English, dedicated to the **MyVehicles** Android application:
a vehicle maintenance tracker built in Kotlin with Jetpack Compose, Room, Paging 3 and
MVVM + Repository architecture.

The root package is `com.davideccia.myvehicles` and the main module is `app/`.

## Table of Contents

| #  | Chapter                                                          | Contents                                                                           |
|----|------------------------------------------------------------------|------------------------------------------------------------------------------------|
| 01 | [Project Overview](01-overview.md)                              | High-level architecture, adopted patterns, tech stack, build SDK.                 |
| 02 | [Module and Package Structure](02-module-structure.md)          | Folder tree, split between `data/` and `ui/`, key files.                          |
| 03 | [Data Flow](03-data-flow.md)                                    | How data travels through DAO → Repository → ViewModel → Screen Composable.        |
| 04 | [UI and Navigation](04-ui-navigation.md)                        | `MainActivity`, `NavigationSuiteScaffold`, screens, dialogs, and components.      |
| 05 | [ViewModel](05-viewmodels.md)                                   | All ViewModels: responsibilities, exposed state, one-shot events.                 |
| 06 | [Repository and Datasource](06-repository-datasource.md)        | Data layer: Room, DAO, repositories, DataStore, Retrofit for backup.              |
| 07 | [Domain Models](07-domain-models.md)                            | Room entities, projection classes, enums (`FuelType`, `FuelUnit`), `AppSettings`. |
| 08 | [Dependencies and Build](08-dependencies.md)                    | `libs.versions.toml`, `app/build.gradle.kts`, role of each library.               |
| 09 | [Notable Patterns](09-notable-patterns.md)                      | Recurring architectural conventions and choices in the code.                      |

## How to Read This Book

- Chapters can be read in order: each chapter builds on the previous ones, but includes
  cross-references.
- All paths mentioned are **relative to the repository root**.
- For each relevant class the following are provided: file path, responsibilities, key methods, and
  main collaborators.
- Diagrams are in ASCII or Mermaid and are designed to be readable on GitHub as well.

## Notation Conventions

- `Code` → Kotlin identifiers, class names, files, functions.
- *italics* → domain concept (vehicle, refuel, service, reminder).
- → / ⇆ → data flow direction (unidirectional / bidirectional).
