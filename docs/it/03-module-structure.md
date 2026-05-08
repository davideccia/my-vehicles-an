# 03 — Struttura del modulo

> Vedi anche: [04 — Modelli di dominio](04-domain-models.md), [05 — Persistenza e Repository](05-persistence-repository.md), [07 — UI e navigazione](07-ui-navigation.md).

Il progetto è un **singolo modulo Gradle** chiamato `app`. Tutto ciò che sta fuori da `app/` è
configurazione di build. L'albero dei sorgenti Kotlin sotto
`app/src/main/java/com/davideccia/myvehicles/` segue una suddivisione `data/` ↔ `ui/`.

## Repository di primo livello

| Path | Scopo |
|------|-------|
| `app/` | L'unico modulo Android — codice, risorse, manifest, script di build. |
| `gradle/libs.versions.toml` | Version catalog (un manifesto centralizzato delle dipendenze, simile a un `requirements.txt` con gruppi nominati). Vedi [11 — Dipendenze](11-dependencies.md). |
| `build.gradle.kts`, `settings.gradle.kts` | Configurazione Gradle a livello root. |
| `keystore.properties`, `release.jks` | Dati di firma per le build di release. |
| `scripts/` | Helper bash (`build_and_install.sh`, `release.sh`, …). Vedi [02 — Build, esecuzione, test](02-build-run-test.md). |
| `assets/`, `screenshots/` | Materiale per marketing/store. Non utilizzati a runtime. |
| `docs/` | Questa documentazione (inglese + italiano). |
| `DB.md` | Riferimento autoritativo dello schema in formato DBML. |
| `CLAUDE.md` | Note per l'agente Claude Code — mantenuto allineato a questa documentazione. |

## Layout di `app/`

```
app/
├── build.gradle.kts              # configurazione del modulo (livelli SDK, dipendenze, firma)
├── proguard-rules.pro            # attualmente inutilizzato (minify disattivato)
└── src/
    ├── main/
    │   ├── AndroidManifest.xml   # dichiara MainActivity, permessi, tema dell'app
    │   ├── java/.../myvehicles/  # tutti i sorgenti Kotlin (vedi sotto)
    │   └── res/                  # stringhe (en/it), drawable, tema XML, icone
    ├── test/                     # unit test sulla JVM (un esempio)
    └── androidTest/              # test strumentati su dispositivo (un esempio)
```

## Albero dei sorgenti Kotlin

Package radice: `com.davideccia.myvehicles`. I 72 file `.kt` sono organizzati così:

```
com/davideccia/myvehicles/
├── MainActivity.kt              # singola Activity + enum AppDestinations + Composable MyVehiclesApp
│
├── data/                        # entità, enum, projection, sub-package per lo storage
│   ├── Vehicle.kt               # @Entity (tabella "vehicles")
│   ├── VehicleRefuel.kt         # @Entity (tabella "vehicle_refuels")
│   ├── VehicleService.kt        # @Entity (tabella "vehicle_services")
│   ├── VehicleServiceType.kt    # @Entity (tabella "vehicle_service_types")
│   ├── VehicleServiceReminder.kt# @Entity (tabella "vehicle_service_reminders")
│   ├── FuelType.kt              # enum: PETROL, DIESEL
│   ├── FuelUnit.kt              # enum: LITERS (con helper physicalUnit())
│   ├── AppSettings.kt           # data class — snapshot delle impostazioni + helper di formattazione
│   ├── VehicleMaxOdometer.kt    # projection di DAO (sola lettura)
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
│   ├── reports/                 # data class restituite dalle query SQL dei report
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
├── ui/                          # tutto ciò che è Composable
│   ├── viewmodel/               # 7 AndroidViewModel (vedi capitolo 08)
│   ├── screen/                  # 8 schermate principali, una per tab + sotto-schermate
│   ├── dialog/                  # modali di add/edit/delete/confirm (10 file)
│   ├── component/               # Composable riutilizzabili (TankStatusBar, ReportCard, …)
│   ├── section/                 # sotto-blocchi di SettingsScreen (BackupSection, ColorSeedSection)
│   └── theme/                   # tema Material 3 + wiring del seed material-kolor
│
└── util/
    └── UrlUtil.kt               # piccoli helper (normalizzazione URL, …)
```

## Da dove iniziare

| Se vuoi capire… | Parti da |
|-----------------|----------|
| La forma dei dati | [04 — Modelli di dominio](04-domain-models.md) → entità sotto `data/` |
| Come i dati vengono persistiti e interrogati | [05 — Persistenza e Repository](05-persistence-repository.md) → `data/local/` e `data/repository/` |
| Come è cablata una schermata | [07 — UI e navigazione](07-ui-navigation.md) → `MainActivity.kt` poi `ui/screen/<X>Screen.kt` |
| Gestione dello stato ed eventi | [08 — ViewModel](08-viewmodels.md) → `ui/viewmodel/` |
| Il protocollo di backup remoto | [09 — Integrazioni esterne](09-external-integrations.md) → `data/remote/` e `BackupRepository.kt` |
