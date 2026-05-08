# 11 — Dependencies

> See also: [02 — Build, Run, Test](02-build-run-test.md), [05 — Persistence & Repositories](05-persistence-repository.md), [09 — External Integrations](09-external-integrations.md).

All third-party libraries are declared in the **version catalogue** at
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) and referenced from
[`app/build.gradle.kts`](../../app/build.gradle.kts) via `libs.<alias>`. Bumping a version is a
single-line edit there.

## Build tooling

| Plugin | Version | Role |
|--------|---------|------|
| Android Gradle Plugin (AGP) | 9.2.1 | Drives the Android build pipeline. |
| Kotlin | 2.2.10 | Language compiler. |
| Kotlin Compose plugin | 2.2.10 | Compose compiler integration since Kotlin 2.0. |
| KSP | 2.3.2 | Kotlin Symbol Processing — generates Room's DAO implementations at build time. |

## Runtime libraries

### Compose & Material 3

| Alias | Coordinates | Role |
|-------|-------------|------|
| `androidx-compose-bom` | `androidx.compose:compose-bom:2025.12.00` | BOM (≈ pinned multi-artifact version) so all Compose libraries align. |
| `androidx-compose-ui` | `androidx.compose.ui:ui` | Core Compose runtime. |
| `androidx-compose-material3` | `androidx.compose.material3:material3` | Material 3 components. |
| `androidx-compose-material3-adaptive-navigation-suite` | same group | `NavigationSuiteScaffold` (form-factor-adaptive nav, see [07 — UI & Navigation](07-ui-navigation.md)). |
| `androidx-compose-material-icons-extended` | `androidx.compose.material:material-icons-extended` | Vector icon set used by the service-type picker. |
| `androidx-compose-ui-tooling` / `…-tooling-preview` | same group | Compose previews and inspector (debug only). |
| `androidx-activity-compose` | `androidx.activity:activity-compose:1.8.0` | `setContent { … }`, `viewModel()` integration. |
| `androidx-lifecycle-viewmodel-compose` | `androidx.lifecycle:lifecycle-viewmodel-compose` | `viewModel()` Composable helper. |
| `androidx-lifecycle-runtime-ktx` | `androidx.lifecycle:lifecycle-runtime-ktx:2.6.1` | `viewModelScope`, lifecycle-aware coroutines. |
| `androidx-core-ktx` | `androidx.core:core-ktx:1.10.1` | Kotlin extensions over the core platform APIs. |
| `androidx-core-splashscreen` | `androidx.core:core-splashscreen:1.0.1` | Backwards-compatible splash screen (Android 12+ API). |

### Persistence

| Alias | Coordinates | Role |
|-------|-------------|------|
| `androidx-room-runtime` | `androidx.room:room-runtime:2.7.1` | Room SQLite ORM. |
| `androidx-room-ktx` | same group | Coroutines + Flow integration (`suspend`, `Flow<T>`). |
| `androidx-room-paging` | same group | `PagingSource` factory in DAOs. |
| `androidx-room-compiler` | same group (KSP) | Generates DAO implementations. |
| `androidx-paging-runtime` | `androidx.paging:paging-runtime:3.3.4` | The Paging 3 core. |
| `androidx-paging-compose` | same group | `LazyPagingItems`, `collectAsLazyPagingItems()`. |
| `androidx-datastore-preferences` | `androidx.datastore:datastore-preferences:1.1.1` | The settings store ([10 — Configuration & Settings](10-configuration-env.md)). |

### Networking

| Alias | Coordinates | Role |
|-------|-------------|------|
| `retrofit` | `com.squareup.retrofit2:retrofit:2.11.0` | Typed HTTP client. |
| `retrofit-gson` | `com.squareup.retrofit2:converter-gson:2.11.0` | JSON ⇆ Kotlin via Gson. |

OkHttp comes in transitively as Retrofit's transport — used for the `x-api-key` interceptor in
`BackupRepository`.

### Theming

| Alias | Coordinates | Role |
|-------|-------------|------|
| `material-kolor` | `com.materialkolor:material-kolor:2.0.0` | Derives a full Material 3 palette from a single seed colour. |

## Test libraries

| Alias | Coordinates | Role |
|-------|-------------|------|
| `junit` | `junit:junit:4.13.2` | JVM test runner. |
| `kotlinx-coroutines-test` | `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0` | `runTest`, virtual time for coroutines. |
| `androidx-junit` | `androidx.test.ext:junit:1.1.5` | AndroidX integration of JUnit. |
| `androidx-espresso-core` | `androidx.test.espresso:espresso-core:3.5.1` | UI instrumentation. |
| `androidx-compose-ui-test-junit4` / `…-test-manifest` | Compose BOM | Compose UI testing harness. |
| `androidx-room-testing` | `androidx.room:room-testing:2.7.1` | Room migration test helpers. |

## What's *not* used

- No DI framework (Hilt, Koin, Dagger).
- No network client other than Retrofit/OkHttp (no Ktor).
- No image loader (no Coil/Glide).
- No analytics or crash reporting (no Firebase, no Sentry).
- No serialization library other than Gson (no kotlinx.serialization, no Moshi).
- No CI configuration in the repo.
