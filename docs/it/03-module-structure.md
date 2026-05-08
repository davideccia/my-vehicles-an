# 03 — Struttura del modulo

> Vedi anche: [04 — Modelli di dominio](04-domain-models.md), [05 — Persistenza & Repository](05-persistence-repository.md), [07 — UI & Navigazione](07-ui-navigation.md).

Il progetto è un **singolo modulo Gradle** chiamato `app`. Tutto fuori da `app/` è
configurazione di build. L'albero Kotlin in `app/src/main/java/com/davideccia/myvehicles/` segue
una separazione `data/` ↔ `ui/`.

## Repository top-level

| Percorso | Scopo |
|----------|-------|
| `app/` | L'unico modulo Android — codice, risorse, manifest, script di build. |
| `gradle/libs.versions.toml` | Catalogo versioni (≈ manifesto centralizzato di dipendenze, simile a un `requirements.txt` con gruppi nominati). Vedi [11 — Dipendenze](11-dependencies.md). |
| `build.gradle.kts`, `settings.gradle.kts` | Configurazione Gradle top-level. |
| `keystore.properties`, `release.jks` | Dati di firma per le build di release. |
| `scripts/` | Script Bash di supporto (`build_and_install.sh`, `release.sh`, …). Vedi [02 — Build, Run, Test](02-build-run-test.md). |
| `assets/`, `screenshots/` | Asset per store/marketing. Non utilizzati a runtime. |
| `docs/` | Questa documentazione (inglese + italiano). |
| `DB.md` | Schema DBML autoritativo del database. |
| `CLAUDE.md` | Note per l'agente Claude Code — in parte obsolete; dare fiducia al codice. |

## Layout di `app/`

```
app/
├── build.gradle.kts              # config del modulo (livelli SDK, dipendenze, firma)
├── proguard-rules.pro            # attualmente non usato (minify disattivato)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml   # dichiara MainActivity, permessi, tema
    │   ├── java/.../myvehicles/  # tutto il sorgente Kotlin (vedi sotto)
    │   └── res/                  # stringhe (en/it), drawable, tema XML, icone
    ├── test/                     # unit test JVM (un esempio)
    └── androidTest/              # test strumentati (un esempio)
```

## Albero del sorgente Kotlin

Package root: `com.davideccia.myvehicles`. I 72 file `.kt` sono organizzati così:

```
com/davideccia/myvehicles/
├── MainActivity.kt              # Activity unica + enum AppDestinations + Composable MyVehiclesApp
│
├── data/                        # entità, enum, proiezioni e sotto-package per lo storage
│   ├── Vehicle.kt               # @Entity (tabella "vehicles")
│   ├── VehicleRefuel.kt         # @Entity (tabella "vehicle_refuels")
│   ├── VehicleService.kt        # @Entity (tabella "vehicle_services")
│   ├── VehicleServiceType.kt    # @Entity (tabella "vehicle_service_types")
│   ├── VehicleServiceReminder.kt# @Entity (tabella "vehicle_service_reminders")
│   ├── FuelType.kt              # enum: PETROL, DIESEL
│   ├── FuelUnit.kt              # enum: LITERS (con helper physicalUnit())
│   ├── AppSettings.kt           # data class — snapshot impostazioni + helper di formattazione
│   ├── VehicleMaxOdometer.kt    # proiezione DAO (read-only)
│   ├── ServiceTypeLastOdometer.kt
│   ├── ServiceTypeLastService.kt
│   ├── DatabaseSeeder.kt        # genera dati di esempio
│   │
│   ├── local/                   # livello Room (SQLite)
│   │   ├── AppDatabase.kt       # @Database, singleton, migrazioni 1→5
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/                 # un DAO per entità (5 file)
│   │
│   ├── remote/                  # DTO Retrofit e interfaccia BackupApiService
│   │   ├── BackupApiService.kt
│   │   ├── BackupRequest.kt     # TableBackupRequest, BackupResponse, RestoreTableResponse
│   │   ├── PingResponse.kt
│   │   └── DashboardStatsResponse.kt
│   │
│   ├── reports/                 # data class restituite dalle query report
│   │   ├── RefuelReportsModels.kt
│   │   └── ServiceReportsModels.kt
│   │
│   ├── repository/              # un repository per concern (8 file)
│   │   ├── VehicleRepository.kt
│   │   ├── VehicleRefuelRepository.kt
│   │   ├── VehicleServiceRepository.kt
│   │   ├── VehicleServiceTypeRepository.kt
│   │   ├── VehicleServiceReminderRepository.kt
│   │   ├── RefuelReportsRepository.kt
│   │   ├── ServiceReportsRepository.kt
│   │   └── BackupRepository.kt
│   │
│   └── preferences/
│       └── AppSettingsDataStore.kt  # wrapper su DataStore Preferences
│
├── ui/                          # tutto il Composable
│   ├── viewmodel/               # 7 AndroidViewModel (vedi capitolo 08)
│   ├── screen/                  # 8 schermate top-level, una per tab + sotto-schermate
│   ├── dialog/                  # modal di add/edit/delete/conferma (10 file)
│   ├── component/               # Composable riusabili (TankStatusBar, ReportCard, …)
│   ├── section/                 # sotto-blocchi di SettingsScreen (BackupSection, ColorSeedSection)
│   └── theme/                   # tema Material 3 + integrazione material-kolor
│
└── util/
    └── UrlUtil.kt               # piccoli helper (normalizzazione URL, …)
```

## Da dove iniziare

| Per capire… | Vai a |
|-------------|-------|
| La forma dei dati | [04 — Modelli di dominio](04-domain-models.md) → entità in `data/` |
| Come i dati sono memorizzati e interrogati | [05 — Persistenza & Repository](05-persistence-repository.md) → `data/local/` e `data/repository/` |
| Come è cablata una schermata | [07 — UI & Navigazione](07-ui-navigation.md) → `MainActivity.kt` poi `ui/screen/<X>Screen.kt` |
| Gestione di stato ed eventi | [08 — ViewModel](08-viewmodels.md) → `ui/viewmodel/` |
| Il protocollo di backup remoto | [09 — Integrazioni esterne](09-external-integrations.md) → `data/remote/` e `BackupRepository.kt` |
