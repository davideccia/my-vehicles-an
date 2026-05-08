# 11 — Dipendenze

> Vedi anche: [02 — Build, Run, Test](02-build-run-test.md), [05 — Persistenza & Repository](05-persistence-repository.md), [09 — Integrazioni esterne](09-external-integrations.md).

Tutte le librerie di terze parti sono dichiarate nel **catalogo versioni** in
[`gradle/libs.versions.toml`](../../gradle/libs.versions.toml) e referenziate da
[`app/build.gradle.kts`](../../app/build.gradle.kts) via `libs.<alias>`. Bumpare una versione è
una singola riga.

## Build tooling

| Plugin | Versione | Ruolo |
|--------|----------|-------|
| Android Gradle Plugin (AGP) | 9.2.1 | Pilota la pipeline Android. |
| Kotlin | 2.2.10 | Compilatore. |
| Plugin Kotlin Compose | 2.2.10 | Integrazione del compilatore Compose dal Kotlin 2.0. |
| KSP | 2.3.2 | Kotlin Symbol Processing — genera l'implementazione dei DAO Room a build-time. |

## Librerie a runtime

### Compose & Material 3

| Alias | Coordinate | Ruolo |
|-------|-----------|-------|
| `androidx-compose-bom` | `androidx.compose:compose-bom:2025.12.00` | BOM (≈ versione multi-artifact pinata) per allineare tutto Compose. |
| `androidx-compose-ui` | `androidx.compose.ui:ui` | Runtime Compose. |
| `androidx-compose-material3` | `androidx.compose.material3:material3` | Componenti Material 3. |
| `androidx-compose-material3-adaptive-navigation-suite` | stesso group | `NavigationSuiteScaffold` (vedi [07 — UI & Navigazione](07-ui-navigation.md)). |
| `androidx-compose-material-icons-extended` | `androidx.compose.material:material-icons-extended` | Set di icone vettoriali per il picker dei tipi di intervento. |
| `androidx-compose-ui-tooling` / `…-tooling-preview` | stesso group | Preview e inspector (solo debug). |
| `androidx-activity-compose` | `androidx.activity:activity-compose:1.8.0` | `setContent { … }`, integrazione `viewModel()`. |
| `androidx-lifecycle-viewmodel-compose` | `androidx.lifecycle:lifecycle-viewmodel-compose` | Helper Composable `viewModel()`. |
| `androidx-lifecycle-runtime-ktx` | `androidx.lifecycle:lifecycle-runtime-ktx:2.6.1` | `viewModelScope`, coroutine lifecycle-aware. |
| `androidx-core-ktx` | `androidx.core:core-ktx:1.10.1` | Estensioni Kotlin per il core platform. |
| `androidx-core-splashscreen` | `androidx.core:core-splashscreen:1.0.1` | API splash retrocompatibile (Android 12+). |

### Persistenza

| Alias | Coordinate | Ruolo |
|-------|-----------|-------|
| `androidx-room-runtime` | `androidx.room:room-runtime:2.7.1` | ORM SQLite Room. |
| `androidx-room-ktx` | stesso group | Integrazione coroutine + Flow (`suspend`, `Flow<T>`). |
| `androidx-room-paging` | stesso group | Factory `PagingSource` nei DAO. |
| `androidx-room-compiler` | stesso group (KSP) | Genera l'implementazione dei DAO. |
| `androidx-paging-runtime` | `androidx.paging:paging-runtime:3.3.4` | Core di Paging 3. |
| `androidx-paging-compose` | stesso group | `LazyPagingItems`, `collectAsLazyPagingItems()`. |
| `androidx-datastore-preferences` | `androidx.datastore:datastore-preferences:1.1.1` | Lo store impostazioni ([10 — Configurazione & Settings](10-configuration-env.md)). |

### Networking

| Alias | Coordinate | Ruolo |
|-------|-----------|-------|
| `retrofit` | `com.squareup.retrofit2:retrofit:2.11.0` | Client HTTP tipato. |
| `retrofit-gson` | `com.squareup.retrofit2:converter-gson:2.11.0` | JSON ⇆ Kotlin via Gson. |

OkHttp arriva transitivamente come trasporto di Retrofit — usato per l'interceptor `x-api-key` in
`BackupRepository`.

### Theming

| Alias | Coordinate | Ruolo |
|-------|-----------|-------|
| `material-kolor` | `com.materialkolor:material-kolor:2.0.0` | Deriva una palette Material 3 completa da un singolo seed colore. |

## Librerie di test

| Alias | Coordinate | Ruolo |
|-------|-----------|-------|
| `junit` | `junit:junit:4.13.2` | Runner di test JVM. |
| `kotlinx-coroutines-test` | `org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0` | `runTest`, virtual time per coroutine. |
| `androidx-junit` | `androidx.test.ext:junit:1.1.5` | Integrazione AndroidX di JUnit. |
| `androidx-espresso-core` | `androidx.test.espresso:espresso-core:3.5.1` | Strumentazione UI. |
| `androidx-compose-ui-test-junit4` / `…-test-manifest` | Compose BOM | Harness di test Compose. |
| `androidx-room-testing` | `androidx.room:room-testing:2.7.1` | Helper per testare migrazioni Room. |

## Cosa *non* viene usato*

- Nessun framework DI (Hilt, Koin, Dagger).
- Nessun client HTTP oltre Retrofit/OkHttp (no Ktor).
- Nessun image loader (no Coil/Glide).
- Niente analytics o crash reporting (no Firebase, no Sentry).
- Nessuna libreria di serializzazione oltre Gson (no kotlinx.serialization, no Moshi).
- Nessuna configurazione CI nel repo.
