# 11 — Dipendenze

> Vedi anche: [02 — Build, esecuzione e test](02-build-run-test.md), [05 — Persistenza e repository](05-persistence-repository.md), [09 — Integrazioni esterne](09-external-integrations.md).

Tutte le librerie di terze parti sono dichiarate nel **version catalogue** in
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) e referenziate da
[`app/build.gradle.kts`](../../app/build.gradle.kts) tramite `libs.<alias>`. Aggiornare una versione
si riduce a modificare una sola riga in quel file.

## Toolchain di build

| Plugin | Versione | Ruolo |
|--------|----------|-------|
| Android Gradle Plugin (AGP) | 9.2.1 | Pilota la pipeline di build Android. |
| Kotlin | 2.2.10 | Compilatore del linguaggio. |
| Plugin Kotlin Compose | 2.2.10 | Integrazione del compilatore Compose, da Kotlin 2.0 in poi. |
| KSP | 2.3.2 | Kotlin Symbol Processing — genera a build-time le implementazioni dei DAO di Room. |

## Librerie di runtime

### Compose e Material 3

| Alias | Coordinate | Ruolo |
|-------|------------|-------|
| `androidx-compose-bom` | `androidx.compose:compose-bom:2025.12.00` | BOM (insieme di versioni allineate) per tenere coerenti le librerie Compose. |
| `androidx-compose-ui` | `androidx.compose.ui:ui` | Runtime base di Compose. |
| `androidx-compose-material3` | `androidx.compose.material3:material3` | Componenti Material 3. |
| `androidx-compose-material3-adaptive-navigation-suite` | stesso gruppo | `NavigationSuiteScaffold` (navigazione adattiva al form factor, vedi [07 — UI e navigazione](07-ui-navigation.md)). |
| `androidx-compose-material-icons-extended` | `androidx.compose.material:material-icons-extended` | Set di icone vettoriali usato dal selettore dei tipi di servizio. |
| `androidx-compose-ui-tooling` / `…-tooling-preview` | stesso gruppo | Anteprime e ispettore di Compose (solo debug). |
| `androidx-activity-compose` | `androidx.activity:activity-compose:1.8.0` | `setContent { … }`, integrazione di `viewModel()`. |
| `androidx-lifecycle-viewmodel-compose` | `androidx.lifecycle:lifecycle-viewmodel-compose` | Helper Composable `viewModel()`. |
| `androidx-lifecycle-runtime-ktx` | `androidx.lifecycle:lifecycle-runtime-ktx:2.6.1` | `viewModelScope`, coroutine consapevoli del lifecycle. |
| `androidx-core-ktx` | `androidx.core:core-ktx:1.10.1` | Estensioni Kotlin sopra le API di base della piattaforma. |
| `androidx-core-splashscreen` | `androidx.core:core-splashscreen:1.0.1` | Splash screen retrocompatibile (API Android 12+). |

### Persistenza

| Alias | Coordinate | Ruolo |
|-------|------------|-------|
| `androidx-room-runtime` | `androidx.room:room-runtime:2.7.1` | ORM SQLite Room. |
| `androidx-room-ktx` | stesso gruppo | Integrazione coroutine + Flow (`suspend`, `Flow<T>`). |
| `androidx-room-paging` | stesso gruppo | Factory di `PagingSource` nei DAO. |
| `androidx-room-compiler` | stesso gruppo (KSP) | Genera le implementazioni dei DAO. |
| `androidx-paging-runtime` | `androidx.paging:paging-runtime:3.3.4` | Cuore di Paging 3. |
| `androidx-paging-compose` | stesso gruppo | `LazyPagingItems`, `collectAsLazyPagingItems()`. |
| `androidx-datastore-preferences` | `androidx.datastore:datastore-preferences:1.1.1` | Lo store delle impostazioni ([10 — Configurazione e impostazioni](10-configuration-env.md)). |

### Networking

| Alias | Coordinate | Ruolo |
|-------|------------|-------|
| `retrofit` | `com.squareup.retrofit2:retrofit:2.11.0` | Client HTTP tipizzato. |
| `retrofit-gson` | `com.squareup.retrofit2:converter-gson:2.11.0` | Conversione JSON ⇆ Kotlin via Gson. |

OkHttp arriva come dipendenza transitiva, in quanto trasporto di Retrofit, ed è usato per
l'interceptor `x-api-key` in `BackupRepository`.

### Theming

| Alias | Coordinate | Ruolo |
|-------|------------|-------|
| `material-kolor` | `com.materialkolor:material-kolor:2.0.0` | Deriva una palette Material 3 completa da un singolo colore seed. |

## Librerie di test

| Alias | Coordinate | Ruolo |
|-------|------------|-------|
| `junit` | `junit:junit:4.13.2` | Test runner JVM. |
| `kotlinx-coroutines-test` | `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0` | `runTest`, tempo virtuale per le coroutine. |
| `androidx-junit` | `androidx.test.ext:junit:1.1.5` | Integrazione AndroidX di JUnit. |
| `androidx-espresso-core` | `androidx.test.espresso:espresso-core:3.5.1` | Strumentazione UI. |
| `androidx-compose-ui-test-junit4` / `…-test-manifest` | Compose BOM | Harness di test per la UI Compose. |
| `androidx-room-testing` | `androidx.room:room-testing:2.7.1` | Helper per testare le migrazioni di Room. |

## Cosa *non* si usa

- Nessun framework di DI (Hilt, Koin, Dagger).
- Nessun client di rete oltre a Retrofit/OkHttp (niente Ktor).
- Nessun image loader (niente Coil né Glide).
- Nessuna analytics né crash reporting (niente Firebase, niente Sentry).
- Nessuna libreria di serializzazione oltre a Gson (niente kotlinx.serialization, niente Moshi).
- Nessuna configurazione di CI nel repository.
