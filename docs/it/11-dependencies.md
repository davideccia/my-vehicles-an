# 11 — Dipendenze

> Vedi anche: [02 — Build, Esecuzione e Test](02-build-run-test.md) | [05 — Persistenza e Repository](05-persistence-repository.md) | [09 — Integrazioni Esterne](09-external-integrations.md)

Tutte le librerie di terze parti sono dichiarate nel **catalogo versioni** in `gradle/libs.versions.toml`. Questo file è la fonte unica di verità per tutte le versioni; `app/build.gradle.kts` referenzia tutto tramite alias (es. `libs.androidx.room.runtime`) così nessuna stringa di versione compare direttamente nel build script.

## Struttura del Catalogo Versioni

Il file ha tre sezioni:

| Sezione | Scopo |
|---------|-------|
| `[versions]` | Stringhe di versione nominate, referenziate da librerie e plugin |
| `[libraries]` | Coordinate delle dipendenze (group:artifact:version) |
| `[plugins]` | ID dei plugin Gradle con riferimenti alle versioni |

## Riferimento alle Librerie

| Alias | Artefatto | Versione | Ruolo |
|-------|---------|---------|-------|
| `androidx-core-ktx` | `androidx.core:core-ktx` | 1.10.1 | Funzioni di estensione Kotlin per le API Android core |
| `androidx-lifecycle-runtime-ktx` | `lifecycle-runtime-ktx` | 2.6.1 | Scope coroutine lifecycle-aware |
| `androidx-activity-compose` | `activity-compose` | 1.8.0 | `setContent { }` e integrazione `ComponentActivity` con Compose |
| `androidx-compose-bom` | `compose-bom` | 2025.12.00 | Bill of Materials — fissa le versioni di tutti gli artefatti Compose |
| `androidx-compose-ui` | `androidx.compose.ui:ui` | (BOM) | Runtime Compose core e primitive di layout |
| `androidx-compose-material3` | `material3` | (BOM) | Libreria di componenti Material Design 3 |
| `androidx-compose-material3-adaptive-navigation-suite` | `material3-adaptive-navigation-suite` | (BOM) | `NavigationSuiteScaffold` per navigazione adattiva inferiore/laterale |
| `androidx-compose-material-icons-extended` | `material-icons-extended` | (BOM) | Set completo di icone Material Design |
| `androidx-lifecycle-viewmodel-compose` | `lifecycle-viewmodel-compose` | (BOM) | Funzione factory `viewModel()` nei Composable |
| `androidx-room-runtime` | `androidx.room:room-runtime` | 2.7.1 | Runtime della libreria di persistenza Room |
| `androidx-room-ktx` | `androidx.room:room-ktx` | 2.7.1 | Estensioni coroutine Kotlin per Room (query suspend) |
| `androidx-room-compiler` | `androidx.room:room-compiler` | 2.7.1 | Processore annotazioni KSP che genera le implementazioni DAO |
| `androidx-room-paging` | `androidx.room:room-paging` | 2.7.1 | Integrazione Room con Paging 3 (`PagingSource` dalle query) |
| `androidx-paging-runtime` | `paging-runtime` | 3.3.4 | Runtime core Paging 3 |
| `androidx-paging-compose` | `paging-compose` | 3.3.4 | `collectAsLazyPagingItems()` per Compose |
| `androidx-datastore-preferences` | `datastore-preferences` | 1.1.1 | Storage persistente chiave-valore in sostituzione di SharedPreferences |
| `material-kolor` | `com.materialkolor:material-kolor` | 2.0.0 | Genera schemi colori Material 3 da un unico colore seed |
| `retrofit` | `com.squareup.retrofit2:retrofit` | 2.11.0 | Client HTTP type-safe |
| `retrofit-gson` | `converter-gson` | 2.11.0 | Serializzazione/deserializzazione Gson per i body Retrofit |
| `androidx-core-splashscreen` | `core-splashscreen` | 1.0.1 | API splash screen per la compatibilità con Android 12 e precedenti |
| `kotlinx-coroutines-test` | `kotlinx-coroutines-test` | 1.9.0 | Utilità di test per le coroutine (dispatcher di test) |
| `junit` | `junit:junit` | 4.13.2 | Framework di test unitari JVM |
| `androidx-junit` | `androidx.test.ext:junit` | 1.1.5 | Runner JUnit 4 per i test strumentali Android |
| `androidx-espresso-core` | `espresso-core` | 3.5.1 | Framework di test UI per i test strumentali |
| `androidx-room-testing` | `room-testing` | 2.7.1 | Helper database in memoria per i test DAO Room |

## Riferimento ai Plugin

| Alias | ID Plugin | Versione | Ruolo |
|-------|----------|---------|-------|
| `android-application` | `com.android.application` | 9.2.1 | Android Gradle Plugin (AGP) — compila e pacchettizza l'APK |
| `kotlin-compose` | `org.jetbrains.kotlin.plugin.compose` | 2.2.10 | Abilita il supporto del compiler Compose per Kotlin 2.x |
| `ksp` | `com.google.devtools.ksp` | 2.3.2 | KSP (≈ Kotlin Symbol Processing — un sostituto più veloce di `kapt` che processa le annotazioni a tempo di compilazione per generare codice, usato qui da Room per generare le implementazioni DAO) |

## KSP vs kapt

Room usa `KSP` (Kotlin Symbol Processing) invece del più vecchio `kapt` (Kotlin Annotation Processing Tool). KSP è significativamente più veloce perché analizza direttamente il Kotlin invece di passare attraverso un round di compilazione Java. La dipendenza viene dichiarata come `ksp(libs.androidx.room.compiler)` in `build.gradle.kts`, non `kapt(…)`.

## Compose BOM

La voce `androidx-compose-bom` è una *Bill of Materials*: una dipendenza speciale che non aggiunge codice ma fissa le versioni di tutti gli artefatti `androidx.compose.*` a un set testato e compatibile. Basta aggiornare una sola versione (`composeBom`) per aggiornare l'intero ecosistema Compose.

## Riepilogo degli Scope di Dipendenza

| Scope | Usato per |
|-------|-----------|
| `implementation` | Tutte le dipendenze a runtime |
| `ksp` | Processore annotazioni Room (generazione codice a compile-time) |
| `testImplementation` | Dipendenze per i test unitari JVM |
| `androidTestImplementation` | Dipendenze per i test strumentali |
| `debugImplementation` | Tooling UI Compose (layout inspector, anteprime) |
