# MyVehicles — Technical Documentation

A guided tour of the `my-vehicles-an` codebase for a developer who has never worked with Kotlin,
Android, or Jetpack Compose. Every Kotlin/Android-specific term is explained inline on first use
and collected in the [Glossary](13-glossary.md).

The app is a single-Activity Android application written in Kotlin that lets a user track their
vehicles, refuels, services, and service reminders, with optional backup/restore against a
self-hosted HTTP agent.

## Table of Contents

| #  | Chapter | Contents |
|----|---------|----------|
| 00 | [Index](00-index.md) | This file |
| 01 | [Overview](01-overview.md) | What the app does, runtime targets, top-level architecture |
| 02 | [Build, Run, Test](02-build-run-test.md) | Gradle commands, scripts, signing, release flow |
| 03 | [Module Structure](03-module-structure.md) | Folder/package map of `app/src/main` |
| 04 | [Domain Models](04-domain-models.md) | Room entities, enums, projections |
| 05 | [Persistence & Repositories](05-persistence-repository.md) | Room DB, DAOs, Paging, repository wrappers |
| 06 | [Data Flow](06-data-flow.md) | DAO → Repository → ViewModel → Compose, with diagrams |
| 07 | [UI & Navigation](07-ui-navigation.md) | `MainActivity`, `NavigationSuiteScaffold`, screens, dialogs |
| 08 | [ViewModels](08-viewmodels.md) | Each ViewModel: state, events, sealed classes |
| 09 | [External Integrations](09-external-integrations.md) | Retrofit `BackupApiService`, ping/backup/restore protocol |
| 10 | [Configuration & Settings](10-configuration-env.md) | `AppSettingsDataStore`, locale, color seed, backup URL |
| 11 | [Dependencies](11-dependencies.md) | Version catalogue contents and the role of each library |
| 12 | [Notable Patterns](12-notable-patterns.md) | StateFlow/SharedFlow, sealed states, manual DI, deletion safety |
| 13 | [Glossary](13-glossary.md) | Plain-language meaning of Kotlin/Compose/Room/Coroutines terms |

### Chapters not included

- *Request Lifecycle* — there is no server-side rendering or HTTP server in this project. The
  closest equivalent (the backup HTTP client) is covered by [09 — External Integrations](09-external-integrations.md).

## How to Read This Book

- Chapters can be read in order; each includes cross-references.
- All paths are relative to the repository root.
- Language-specific terms are explained inline on first use and collected in [13 — Glossary](13-glossary.md).
- Project-level notes already in [`README.md`](../../README.md), [`CLAUDE.md`](../../CLAUDE.md),
  and [`DB.md`](../../DB.md) are linked rather than duplicated.

## Notation Conventions

- `Code` → identifiers, file names, commands.
- *italics* → domain concepts.
- → / ⇆ → data flow direction (unidirectional / bidirectional).
- Snippets show the file path and line range as a comment on the first line.
