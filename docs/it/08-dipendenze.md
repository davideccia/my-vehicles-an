# 08 — Dipendenze e build

> Vedi anche: [01 — Panoramica](01-panoramica.md), [02 — Struttura moduli](02-struttura-moduli.md).

## File di build

| File                        | Contenuto                                     |
|-----------------------------|-----------------------------------------------|
| `build.gradle.kts` (root)   | Plugin disponibili tramite version catalog.   |
| `settings.gradle.kts`       | Inclusione del modulo `:app`.                 |
| `gradle/libs.versions.toml` | Version catalog: versioni, librerie e plugin. |
| `app/build.gradle.kts`      | Configurazione del modulo applicativo.        |

Il progetto **non utilizza alcun framework di Dependency Injection** (no Hilt, no Dagger, no Koin).
Le dipendenze sono cablate manualmente nei costruttori dei ViewModel — vedi [05](05-viewmodels.md).

## Version catalog (`gradle/libs.versions.toml`)

### Sezione `[versions]`

| Chiave                             | Versione   |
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

### Sezione `[plugins]`

| Plugin                | ID                                    |
|-----------------------|---------------------------------------|
| `android-application` | `com.android.application`             |
| `kotlin-android`      | `org.jetbrains.kotlin.android`        |
| `kotlin-compose`      | `org.jetbrains.kotlin.plugin.compose` |
| `ksp`                 | `com.google.devtools.ksp`             |

## `app/build.gradle.kts`

### Plugin applicati

```kotlin
plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}
```

> Nota: il plugin `kotlin-android` è incluso indirettamente da `kotlin-compose`.

### Configurazione Android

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

`buildConfig = true` è necessario perché `BackupRepository` usa `BuildConfig.VERSION_NAME` per
inviare la versione del payload al server di backup.

### Firma release

Lo script legge un file opzionale `keystore.properties` nella root:

```kotlin
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply { if (file.exists()) load(...) }
```

Solo se il file esiste **e** sono presenti `storeFile`, `storePassword`, `keyAlias`, `keyPassword`,
viene creata `signingConfigs.release` e applicata al `buildTypes.release`. Comodo per CI: se il file
manca, la release non firmata viene comunque generata.

### `buildTypes`

| Tipo      | Caratteristiche                                                                                       |
|-----------|-------------------------------------------------------------------------------------------------------|
| `debug`   | `versionNameSuffix = "-debug"`                                                                        |
| `release` | `isMinifyEnabled = false`, `proguard-android-optimize.txt + proguard-rules.pro`, firma se disponibile |

## Dipendenze applicative — ruolo per libreria

| Gruppo              | Libreria                                                       | Coordinate                                                     | Ruolo nel progetto                                           |
|---------------------|----------------------------------------------------------------|----------------------------------------------------------------|--------------------------------------------------------------|
| Core                | `androidx-core-ktx`                                            | androidx.core:core-ktx                                         | Estensioni Kotlin per Android (es. `getSystemService<…>()`)  |
| Lifecycle           | `androidx-lifecycle-runtime-ktx`                               | androidx.lifecycle:lifecycle-runtime-ktx                       | `LifecycleScope`, supporto coroutines                        |
| Lifecycle           | `androidx-lifecycle-viewmodel-compose`                         | androidx.lifecycle:lifecycle-viewmodel-compose                 | `viewModel()` Composable per ottenere ViewModel              |
| Activity            | `androidx-activity-compose`                                    | androidx.activity:activity-compose                             | `ComponentActivity.setContent { … }`, `enableEdgeToEdge()`   |
| Compose BOM         | `androidx-compose-bom`                                         | androidx.compose:compose-bom                                   | Allinea le versioni di tutte le librerie Compose             |
| Compose UI          | `androidx-compose-ui`, `…-ui-graphics`, `…-ui-tooling-preview` | androidx.compose.ui:*                                          | UI dichiarativa, anteprime                                   |
| Material 3          | `androidx-compose-material3`                                   | androidx.compose.material3:material3                           | Componenti M3 (Card, Scaffold, Dialog, …)                    |
| Material 3 adattivo | `androidx-compose-material3-adaptive-navigation-suite`         | androidx.compose.material3:material3-adaptive-navigation-suite | `NavigationSuiteScaffold` per layout adattivo                |
| Material Icons      | `androidx-compose-material-icons-extended`                     | androidx.compose.material:material-icons-extended              | Set esteso di icone (60+ usate in `IconRegistry`)            |
| Room                | `androidx-room-runtime`, `…-room-ktx`, `…-room-paging`         | androidx.room:*                                                | Database Room con coroutine e `PagingSource`                 |
| Room compiler       | `androidx-room-compiler` (KSP)                                 | androidx.room:room-compiler                                    | Generazione del codice DAO via KSP                           |
| Paging              | `androidx-paging-runtime`, `…-paging-compose`                  | androidx.paging:*                                              | Paging 3 + integrazione Compose (`collectAsLazyPagingItems`) |
| DataStore           | `androidx-datastore-preferences`                               | androidx.datastore:datastore-preferences                       | Persistenza preferenze tipizzata                             |
| Theming             | `material-kolor`                                               | com.materialkolor:material-kolor                               | Generazione schema Material 3 da seme cromatico              |
| Networking          | `retrofit`                                                     | com.squareup.retrofit2:retrofit                                | Client HTTP per backup/restore                               |
| Networking          | `retrofit-gson`                                                | com.squareup.retrofit2:converter-gson                          | (De)serializzazione JSON                                     |
| Splash screen       | `androidx-core-splashscreen`                                   | androidx.core:core-splashscreen                                | AndroidX SplashScreen API — `installSplashScreen()` in `MainActivity` |

### Test

| Scope                       | Libreria                                            | Uso                             |
|-----------------------------|-----------------------------------------------------|---------------------------------|
| `testImplementation`        | `junit` 4.13.2                                      | Runner JUnit                    |
| `testImplementation`        | `kotlinx-coroutines-test`                           | `runTest`, `MainDispatcherRule` |
| `androidTestImplementation` | `androidx-junit`, `androidx-espresso-core`          | Test instrumented base          |
| `androidTestImplementation` | `androidx-compose-bom`, `…-ui-test-junit4`          | Test UI Compose                 |
| `androidTestImplementation` | `androidx-room-testing`                             | `Room.inMemoryDatabaseBuilder`  |
| `androidTestImplementation` | `kotlinx-coroutines-test`                           | Coroutine in instrumented test  |
| `debugImplementation`       | `androidx-compose-ui-tooling`, `…-ui-test-manifest` | Anteprime, manifest di test     |

## "DI" manuale: chi crea cosa

Il pattern del progetto è:

1. **`AppDatabase.getInstance(context)`** è il singleton con doppia verifica.
2. Ogni **ViewModel** (in `ui/viewmodel/`) costruisce direttamente i propri `Repository`, ottenendo
   i DAO da `AppDatabase.getInstance(application)`.
3. **Nessun container** (no `Application` custom): `MainActivity` è una `ComponentActivity`
   standard. La `AndroidManifest.xml` non dichiara `android:name` per la classe Application.
4. **Test**: i ViewModel forniscono un costruttore secondario `@VisibleForTesting` (
   `VehicleRefuelViewModel`, `VehicleServiceViewModel`) per iniettare repository fake; per i test su
   DAO si usa `Room.inMemoryDatabaseBuilder`.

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

## Comandi di build (riepilogo)

```bash
./gradlew assembleDebug
./gradlew assembleRelease
./gradlew test                       # JVM unit test
./gradlew connectedAndroidTest       # instrumented (richiede emulator/device)
./gradlew test --tests "com.davideccia.myvehicles.ExampleUnitTest"
./scripts/build_and_install.sh
./gradlew clean
./gradlew dependencyUpdates
```

## Aggiungere una dipendenza

Pattern consigliato:

1. Aggiungere la versione in `[versions]` di `gradle/libs.versions.toml`.
2. Dichiarare la libreria in `[libraries]` con `version.ref`.
3. Referenziarla in `app/build.gradle.kts` via `libs.<alias>`.

In questo modo le versioni restano centralizzate e il code review rimane leggibile.
