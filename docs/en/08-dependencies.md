# 08 — Dependencies and Build

> See also: [01 — Overview](01-overview.md), [02 — Module Structure](02-module-structure.md).

## Build Files

| File                        | Contents                                       |
|-----------------------------|------------------------------------------------|
| `build.gradle.kts` (root)   | Plugins available via version catalog.         |
| `settings.gradle.kts`       | Inclusion of the `:app` module.                |
| `gradle/libs.versions.toml` | Version catalog: versions, libraries, plugins. |
| `app/build.gradle.kts`      | Application module configuration.             |

The project **does not use any Dependency Injection framework** (no Hilt, no Dagger, no Koin).
Dependencies are wired manually in ViewModel constructors — see [05](05-viewmodels.md).

## Version Catalog (`gradle/libs.versions.toml`)

### `[versions]` section

| Key                                | Version    |
|------------------------------------|------------|
| `agp`                              | 9.2.0      |
| `kotlin`                           | 2.2.10     |
| `ksp`                              | 2.3.2      |
| `coreKtx`                          | 1.10.1     |
| `lifecycleRuntimeKtx`              | 2.6.1      |
| `activityCompose`                  | 1.8.0      |
| `composeBom`                       | 2025.12.00 |
| `room`                             | 2.7.1      |
| `paging`                           | 3.3.4      |
| `datastore`                        | 1.1.1      |
| `materialKolor`                    | 2.0.0      |
| `retrofit`                         | 2.11.0     |
| `coroutines`                       | 1.9.0      |
| `coreSplashscreen`                 | 1.0.1      |
| `junit`                            | 4.13.2     |
| `junitVersion` (androidx.test.ext) | 1.1.5      |
| `espressoCore`                     | 3.5.1      |

### `[plugins]` section

| Plugin                | ID                                    |
|-----------------------|---------------------------------------|
| `android-application` | `com.android.application`             |
| `kotlin-android`      | `org.jetbrains.kotlin.android`        |
| `kotlin-compose`      | `org.jetbrains.kotlin.plugin.compose` |
| `ksp`                 | `com.google.devtools.ksp`             |

## `app/build.gradle.kts`

### Applied Plugins

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}
```

> Note: the `kotlin-android` plugin is included indirectly by `kotlin-compose`.

### Android Configuration

```kotlin
namespace = "com.davideccia.myvehicles"
compileSdk { version = release(36) { minorApiLevel = 1 } }
defaultConfig {
    applicationId = "com.davideccia.myvehicles_an"
    minSdk = 35
    targetSdk = 36
    versionCode = 110
    versionName = "1.1.0"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
}
buildFeatures { compose = true; buildConfig = true }
compileOptions { sourceCompatibility = JavaVersion.VERSION_11; targetCompatibility = … }
```

`buildConfig = true` is required because `BackupRepository` uses `BuildConfig.VERSION_NAME` to
send the payload version to the backup server.

### Release Signing

The script reads an optional `keystore.properties` file in the root:

```kotlin
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply { if (file.exists()) load(...) }
```

Only if the file exists **and** `storeFile`, `storePassword`, `keyAlias`, `keyPassword` are present,
`signingConfigs.release` is created and applied to `buildTypes.release`. Convenient for CI: if the
file is missing, the unsigned release is still generated.

### `buildTypes`

| Type      | Characteristics                                                                                       |
|-----------|-------------------------------------------------------------------------------------------------------|
| `debug`   | `versionNameSuffix = "-debug"`                                                                        |
| `release` | `isMinifyEnabled = false`, `proguard-android-optimize.txt + proguard-rules.pro`, signing if available |

## Application Dependencies — Role per Library

| Group               | Library                                                        | Coordinates                                                    | Role in the project                                            |
|---------------------|----------------------------------------------------------------|----------------------------------------------------------------|----------------------------------------------------------------|
| Core                | `androidx-core-ktx`                                            | androidx.core:core-ktx                                         | Kotlin extensions for Android (e.g. `getSystemService<…>()`)  |
| Lifecycle           | `androidx-lifecycle-runtime-ktx`                               | androidx.lifecycle:lifecycle-runtime-ktx                       | `LifecycleScope`, coroutines support                           |
| Lifecycle           | `androidx-lifecycle-viewmodel-compose`                         | androidx.lifecycle:lifecycle-viewmodel-compose                 | `viewModel()` Composable to obtain ViewModels                  |
| Activity            | `androidx-activity-compose`                                    | androidx.activity:activity-compose                             | `ComponentActivity.setContent { … }`, `enableEdgeToEdge()`     |
| Compose BOM         | `androidx-compose-bom`                                         | androidx.compose:compose-bom                                   | Aligns versions of all Compose libraries                       |
| Compose UI          | `androidx-compose-ui`, `…-ui-graphics`, `…-ui-tooling-preview` | androidx.compose.ui:*                                          | Declarative UI, previews                                       |
| Material 3          | `androidx-compose-material3`                                   | androidx.compose.material3:material3                           | M3 components (Card, Scaffold, Dialog, …)                      |
| Material 3 adaptive | `androidx-compose-material3-adaptive-navigation-suite`         | androidx.compose.material3:material3-adaptive-navigation-suite | `NavigationSuiteScaffold` for adaptive layout                  |
| Material Icons      | `androidx-compose-material-icons-extended`                     | androidx.compose.material:material-icons-extended              | Extended icon set (60+ used in `IconRegistry`)                 |
| Room                | `androidx-room-runtime`, `…-room-ktx`, `…-room-paging`         | androidx.room:*                                                | Room database with coroutines and `PagingSource`               |
| Room compiler       | `androidx-room-compiler` (KSP)                                 | androidx.room:room-compiler                                    | DAO code generation via KSP                                    |
| Paging              | `androidx-paging-runtime`, `…-paging-compose`                  | androidx.paging:*                                              | Paging 3 + Compose integration (`collectAsLazyPagingItems`)    |
| DataStore           | `androidx-datastore-preferences`                               | androidx.datastore:datastore-preferences                       | Typed preference persistence                                   |
| Theming             | `material-kolor`                                               | com.materialkolor:material-kolor                               | Material 3 scheme generation from a color seed                 |
| Networking          | `retrofit`                                                     | com.squareup.retrofit2:retrofit                                | HTTP client for backup/restore                                 |
| Networking          | `retrofit-gson`                                                | com.squareup.retrofit2:converter-gson                          | JSON (de)serialization                                         |
| Splash screen       | `androidx-core-splashscreen`                                   | androidx.core:core-splashscreen                                | AndroidX SplashScreen API — `installSplashScreen()` in `MainActivity` |

### Test Dependencies

| Scope                       | Library                                             | Use                             |
|-----------------------------|-----------------------------------------------------|---------------------------------|
| `testImplementation`        | `junit` 4.13.2                                      | JUnit runner                    |
| `testImplementation`        | `kotlinx-coroutines-test`                           | `runTest`, `MainDispatcherRule` |
| `androidTestImplementation` | `androidx-junit`, `androidx-espresso-core`          | Base instrumented tests         |
| `androidTestImplementation` | `androidx-compose-bom`, `…-ui-test-junit4`          | Compose UI tests                |
| `androidTestImplementation` | `androidx-room-testing`                             | `Room.inMemoryDatabaseBuilder`  |
| `androidTestImplementation` | `kotlinx-coroutines-test`                           | Coroutines in instrumented test |
| `debugImplementation`       | `androidx-compose-ui-tooling`, `…-ui-test-manifest` | Previews, test manifest         |

## Manual "DI": Who Creates What

The project's pattern is:

1. **`AppDatabase.getInstance(context)`** is the double-checked locking singleton.
2. Each **ViewModel** (in `ui/viewmodel/`) directly constructs its own `Repository`s, obtaining
   DAOs from `AppDatabase.getInstance(application)`.
3. **No container** (no custom `Application`): `MainActivity` is a standard `ComponentActivity`.
   `AndroidManifest.xml` does not declare `android:name` for the Application class.
4. **Tests**: ViewModels provide a secondary `@VisibleForTesting` constructor
   (`VehicleRefuelViewModel`, `VehicleServiceViewModel`) to inject fake repositories; DAO tests use
   `Room.inMemoryDatabaseBuilder`.

```mermaid
flowchart LR
    Ctx[Application] --> Db[AppDatabase.getInstance]
    Db --> Daos
    Daos --> Repos[Repository*]
    Repos --> VMs[ViewModel*]
    DS[Context.preferencesDataStore] --> SDS[AppSettingsDataStore]
    SDS --> SettingsVM
    Db --> BR[BackupRepository]
    BR --> SettingsVM
```

## Build Commands (summary)

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test                       # JVM unit tests
./gradlew connectedAndroidTest       # instrumented (requires emulator/device)
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"
./scripts/build_and_install.sh
./gradlew clean
./gradlew dependencyUpdates
```

## Adding a Dependency

Recommended pattern:

1. Add the version to `[versions]` in `gradle/libs.versions.toml`.
2. Declare the library in `[libraries]` with `version.ref`.
3. Reference it in `app/build.gradle.kts` via `libs.<alias>`.

This keeps versions centralized and makes code review readable.
