# My Vehicles — Technical Documentation

> Source of truth for machine-readable project instructions: [CLAUDE.md](../../CLAUDE.md).

This book explains the *My Vehicles* Android application to a developer who is not yet familiar with Kotlin, Jetpack Compose, Room, or the vehicle-maintenance domain. Each chapter is self-contained but links to related chapters where concepts overlap. Every framework term is explained inline on first use (see [13 — Glossary](13-glossary.md) for a consolidated reference).

The app is a single-Activity Android application that lets a user track *vehicles*, *refuels*, *maintenance services*, and *service reminders*, with optional backup and restore against a self-hosted HTTP agent.

---

## Table of Contents

| # | Chapter | Contents |
|---|---------|----------|
| 00 | [Index](00-index.md) | This file — table of contents and reading guide |
| 01 | [Overview](01-overview.md) | Project purpose, architecture at a glance, tech stack summary |
| 02 | [Build, Run & Test](02-build-run-test.md) | Gradle commands, helper scripts, signing, release flow |
| 03 | [Module Structure](03-module-structure.md) | Package and folder layout, responsibility of each directory |
| 04 | [Domain Models](04-domain-models.md) | Entity classes, enums, DAO projections, settings snapshot |
| 05 | [Persistence & Repository](05-persistence-repository.md) | Room v6, migrations, 9 repositories, Paging 3 |
| 06 | [Data Flow](06-data-flow.md) | StateFlow, SharedFlow, flatMapLatest, ViewModel → Compose |
| 07 | [UI & Navigation](07-ui-navigation.md) | NavigationSuiteScaffold, 5 tabs, screens, dialogs, components |
| 08 | [ViewModels](08-viewmodels.md) | MVVM layer, 8 AndroidViewModels, manual wiring in MainActivity |
| 09 | [External Integrations](09-external-integrations.md) | Retrofit BackupApiService, backup/restore flow, version negotiation |
| 10 | [Configuration & Env](10-configuration-env.md) | AppSettingsDataStore, locale, color seed, date format, currency, backup URL |
| 11 | [Dependencies](11-dependencies.md) | Version catalogue walkthrough, all libraries and their roles |
| 12 | [Notable Patterns](12-notable-patterns.md) | Manual DI, sealed states, paging filter, no-FK deletion safety |
| 13 | [Glossary](13-glossary.md) | Framework and domain terms explained in plain language |

---

## Chapters Not Applicable

- *request-lifecycle* — there is no server-side request lifecycle in this app. The equivalent topic (how data travels from the database to the screen) is covered in [06 — Data Flow](06-data-flow.md).
- *controllers-viewmodels* — the handler layer is split across [07 — UI & Navigation](07-ui-navigation.md) (screen and component structure) and [08 — ViewModels](08-viewmodels.md) (business logic and state management).

---

## How to Read This Book

**If you are brand new to Android/Kotlin**: start with [01 — Overview](01-overview.md) to understand the big picture, then read [04 — Domain Models](04-domain-models.md) to learn what data the app stores, then follow the numbered order.

**If you already know Android but not this codebase**: jump to [03 — Module Structure](03-module-structure.md) for a quick map of the source tree, then read whatever chapter covers the area you need.

**If you are debugging a specific problem**: use the Glossary ([13](13-glossary.md)) to look up unfamiliar terms, then follow the cross-reference links at the top of each chapter.

---

## Notation Conventions

| Symbol | Meaning |
|--------|---------|
| `Code` | Kotlin identifiers, file names, Gradle commands, SQL column names |
| *Italics* | Domain concepts (e.g. *refuel*, *service type*, *odometer*) |
| `→` | Unidirectional data flow (producer → consumer) |
| `⇆` | Bidirectional relationship |
| First use of a framework term | Written as `Term (≈ plain-language explanation)` |

All file paths in code snippets are relative to the repository root. Snippets carry a comment on the first line indicating the source file and line range.
