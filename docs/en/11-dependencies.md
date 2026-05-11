# 11 — Dependencies

> See also: [02 — Build, Run & Test](02-build-run-test.md) | [05 — Persistence & Repository](05-persistence-repository.md) | [09 — External Integrations](09-external-integrations.md)

All third-party libraries are declared in the **version catalogue** at `gradle/libs.versions.toml`. This file is the single source of truth for all versions; `app/build.gradle.kts` references everything by alias (e.g. `libs.androidx.room.runtime`) so no version string appears in the build script itself.

## Version Catalogue Structure

The file has three sections:

| Section | Purpose |
|---------|---------|
| `[versions]` | Named version strings referenced by libraries and plugins |
| `[libraries]` | Dependency coordinates (group:artifact:version) |
| `[plugins]` | Gradle plugin IDs with version references |

## Library Reference

| Alias | Artifact | Version | Role |
|-------|---------|---------|------|
| `androidx-core-ktx` | `androidx.core:core-ktx` | 1.10.1 | Kotlin extension functions for Android core APIs |
| `androidx-lifecycle-runtime-ktx` | `androidx.lifecycle:lifecycle-runtime-ktx` | 2.6.1 | Lifecycle-aware coroutine scopes |
| `androidx-activity-compose` | `androidx.activity:activity-compose` | 1.8.0 | `setContent { }` and `ComponentActivity` Compose integration |
| `androidx-compose-bom` | `androidx.compose:compose-bom` | 2025.12.00 | Bill of Materials — fixes versions for all Compose artifacts |
| `androidx-compose-ui` | `androidx.compose.ui:ui` | (BOM) | Core Compose runtime and layout primitives |
| `androidx-compose-material3` | `androidx.compose.material3:material3` | (BOM) | Material Design 3 component library |
| `androidx-compose-material3-adaptive-navigation-suite` | `material3-adaptive-navigation-suite` | (BOM) | `NavigationSuiteScaffold` for adaptive bottom/rail nav |
| `androidx-compose-material-icons-extended` | `material-icons-extended` | (BOM) | Full set of Material Design icons |
| `androidx-lifecycle-viewmodel-compose` | `lifecycle-viewmodel-compose` | (BOM) | `viewModel()` factory function in Composables |
| `androidx-room-runtime` | `androidx.room:room-runtime` | 2.7.1 | Room persistence library runtime |
| `androidx-room-ktx` | `androidx.room:room-ktx` | 2.7.1 | Kotlin coroutine extensions for Room (suspend queries) |
| `androidx-room-compiler` | `androidx.room:room-compiler` | 2.7.1 | KSP annotation processor that generates DAO implementations |
| `androidx-room-paging` | `androidx.room:room-paging` | 2.7.1 | Room integration with Paging 3 (`PagingSource` from queries) |
| `androidx-paging-runtime` | `androidx.paging:paging-runtime` | 3.3.4 | Paging 3 core runtime |
| `androidx-paging-compose` | `androidx.paging:paging-compose` | 3.3.4 | `collectAsLazyPagingItems()` for Compose |
| `androidx-datastore-preferences` | `androidx.datastore:datastore-preferences` | 1.1.1 | Key-value persistent storage replacing SharedPreferences |
| `material-kolor` | `com.materialkolor:material-kolor` | 2.0.0 | Generates Material 3 color schemes from a single seed color |
| `retrofit` | `com.squareup.retrofit2:retrofit` | 2.11.0 | Type-safe HTTP client |
| `retrofit-gson` | `com.squareup.retrofit2:converter-gson` | 2.11.0 | Gson serialization/deserialization for Retrofit bodies |
| `androidx-core-splashscreen` | `androidx.core:core-splashscreen` | 1.0.1 | Splash screen API for Android 12 and below compatibility |
| `kotlinx-coroutines-test` | `kotlinx-coroutines-test` | 1.9.0 | Test utilities for coroutines (test dispatchers) |
| `junit` | `junit:junit` | 4.13.2 | JVM unit test framework |
| `androidx-junit` | `androidx.test.ext:junit` | 1.1.5 | JUnit 4 runner for Android instrumented tests |
| `androidx-espresso-core` | `espresso-core` | 3.5.1 | UI test framework for instrumented tests |
| `androidx-room-testing` | `androidx.room:room-testing` | 2.7.1 | In-memory database helper for Room DAO tests |

## Plugin Reference

| Alias | Plugin ID | Version | Role |
|-------|----------|---------|------|
| `android-application` | `com.android.application` | 9.2.1 | Android Gradle Plugin (AGP) — compiles, packages the APK |
| `kotlin-compose` | `org.jetbrains.kotlin.plugin.compose` | 2.2.10 | Enables Compose compiler support for Kotlin 2.x |
| `ksp` | `com.google.devtools.ksp` | 2.3.2 | KSP (≈ Kotlin Symbol Processing — a faster replacement for `kapt` that processes annotations at compile time to generate code, used here by Room to generate DAO implementations) |

## KSP vs kapt

Room uses `KSP` (Kotlin Symbol Processing) instead of the older `kapt` (Kotlin Annotation Processing Tool). KSP is significantly faster because it parses Kotlin directly rather than going through a Java compilation round. The dependency is declared as `ksp(libs.androidx.room.compiler)` in `build.gradle.kts`, not `kapt(…)`.

## Compose BOM

The `androidx-compose-bom` entry is a *Bill of Materials*: a special dependency that does not add code but fixes the versions of all `androidx.compose.*` artifacts to a tested, compatible set. This means you only need to update one version (`composeBom`) to upgrade the entire Compose ecosystem.

## Dependency Scope Summary

| Scope | Used for |
|-------|---------|
| `implementation` | All runtime dependencies |
| `ksp` | Room annotation processor (compile-time code generation) |
| `testImplementation` | JVM unit test dependencies |
| `androidTestImplementation` | Instrumented test dependencies |
| `debugImplementation` | Compose UI tooling (layout inspector, previews) |
