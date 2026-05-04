# 02 — Struttura dei moduli e dei package

> Vedi
>
anche: [03 — Flusso dati](03-flusso-dati.md), [06 — Repository](06-repository-datasource.md), [07 — Modelli](07-modelli-dominio.md).

## Modulo Gradle

Il progetto è composto da un **singolo modulo applicativo** chiamato `app`. La radice del repository
contiene:

```
MyVehicles/
├── build.gradle.kts            # configurazione root
├── settings.gradle.kts         # include il modulo app
├── gradle/libs.versions.toml   # version catalog
├── scripts/build_and_install.sh
├── CLAUDE.md
├── README.md
└── app/                        # modulo principale (com.android.application)
```

Non sono presenti moduli `:domain`, `:data` separati: la separazione tra layer è ottenuta tramite *
*package** all'interno dello stesso modulo.

## Albero dei package (sorgenti principali)

```
app/src/main/java/com/davideccia/myvehicles/
├── MainActivity.kt
├── data/
│   ├── AppSettings.kt
│   ├── DatabaseSeeder.kt
│   ├── FuelType.kt
│   ├── FuelUnit.kt
│   ├── ServiceTypeLastOdometer.kt
│   ├── ServiceTypeLastService.kt
│   ├── Vehicle.kt
│   ├── VehicleMaxOdometer.kt
│   ├── VehicleRefuel.kt
│   ├── VehicleService.kt
│   ├── VehicleServiceReminder.kt
│   ├── VehicleServiceType.kt
│   ├── local/
│   │   ├── AppDatabase.kt
│   │   ├── VehicleTypeConverters.kt
│   │   └── dao/
│   │       ├── VehicleDao.kt
│   │       ├── VehicleRefuelDao.kt
│   │       ├── VehicleServiceDao.kt
│   │       ├── VehicleServiceReminderDao.kt
│   │       └── VehicleServiceTypeDao.kt
│   ├── preferences/
│   │   └── AppSettingsDataStore.kt
│   ├── remote/
│   │   ├── BackupApiService.kt
│   │   ├── BackupRequest.kt
│   │   └── PingResponse.kt
│   └── repository/
│       ├── BackupRepository.kt
│       ├── VehicleRefuelRepository.kt
│       ├── VehicleRepository.kt
│       ├── VehicleServiceReminderRepository.kt
│       ├── VehicleServiceRepository.kt
│       └── VehicleServiceTypeRepository.kt
└── ui/
    ├── component/
    │   └── TankStatusBar.kt
    ├── dialog/
    │   ├── DeleteConfirmationDialog.kt
    │   ├── IconRegistry.kt
    │   ├── VehicleFormDialog.kt
    │   ├── VehicleRefuelFormDialog.kt
    │   ├── VehicleServiceFormDialog.kt
    │   ├── VehicleServiceReminderFormDialog.kt
    │   └── VehicleServiceTypeFormDialog.kt
    ├── screen/
    │   ├── SettingsScreen.kt
    │   ├── VehicleRefuelsScreen.kt
    │   ├── VehicleServiceListScreen.kt
    │   ├── VehicleServiceReminderListScreen.kt
    │   ├── VehicleServiceTypesScreen.kt
    │   ├── VehicleServicesScreen.kt
    │   └── VehiclesScreen.kt
    ├── theme/
    │   ├── Color.kt
    │   ├── PredefinedColors.kt
    │   ├── Theme.kt
    │   └── Type.kt
    └── viewmodel/
        ├── SaveRecordResult.kt
        ├── SettingsViewModel.kt
        ├── VehicleRefuelViewModel.kt
        ├── VehicleServiceReminderViewModel.kt
        ├── VehicleServiceTypeViewModel.kt
        ├── VehicleServiceViewModel.kt
        └── VehicleViewModel.kt
```

## Significato di ogni package

### `data/` — radice del layer dati

Contiene direttamente i **modelli di dominio / entity Room** e i tipi di supporto (enum, projection
class, helper di formattazione).

| File                         | Tipo                      | Scopo                                                       |
|------------------------------|---------------------------|-------------------------------------------------------------|
| `Vehicle.kt`                 | `@Entity`                 | Veicolo posseduto.                                          |
| `VehicleRefuel.kt`           | `@Entity`                 | Singolo rifornimento.                                       |
| `VehicleService.kt`          | `@Entity`                 | Intervento di servizio (tagliando ecc.).                    |
| `VehicleServiceType.kt`      | `@Entity`                 | Tipologia di servizio configurabile.                        |
| `VehicleServiceReminder.kt`  | `@Entity`                 | Promemoria periodico (km).                                  |
| `VehicleMaxOdometer.kt`      | projection                | Massimo km per veicolo.                                     |
| `ServiceTypeLastService.kt`  | projection                | Ultimo servizio per (veicolo, tipo).                        |
| `ServiceTypeLastOdometer.kt` | projection                | Ultimo km per (veicolo, tipo).                              |
| `FuelType.kt`                | `enum`                    | `PETROL`, `DIESEL`.                                         |
| `FuelUnit.kt`                | `enum`                    | `LITERS` con `physicalUnit() = "L"`.                        |
| `AppSettings.kt`             | `data class` + estensioni | Settings utente + `formatDate()` e `currencySymbol()`.      |
| `DatabaseSeeder.kt`          | `suspend fun`             | Popola il DB con dati di esempio (Fiat Punto, Alfa Giulia). |

### `data/local/` — Room

| File                       | Scopo                                                                                              |
|----------------------------|----------------------------------------------------------------------------------------------------|
| `AppDatabase.kt`           | `@Database` astratto con singleton `getInstance(context)`, lista entity, migrazioni.               |
| `VehicleTypeConverters.kt` | `@TypeConverter` per `FuelType`, `FuelUnit`, `LocalDate` ↔ epoch day.                              |
| `dao/*Dao.kt`              | Una `@Dao` per entity, espongono query, `PagingSource`, `Flow<List<…>>`, helper di backup/restore. |

### `data/remote/` — API di backup

| File                  | Scopo                                                                  |
|-----------------------|------------------------------------------------------------------------|
| `BackupApiService.kt` | Interfaccia Retrofit: `ping`, `backup<table>`, `restore<table>`.       |
| `BackupRequest.kt`    | DTO `TableBackupRequest`, `BackupResponse`, `RestoreTableResponse<T>`. |
| `PingResponse.kt`     | DTO `{status, timestamp}`.                                             |

### `data/preferences/` — DataStore

| File                      | Scopo                                                                                  |
|---------------------------|----------------------------------------------------------------------------------------|
| `AppSettingsDataStore.kt` | Wrapping di `DataStore<Preferences>` con chiavi tipizzate; espone `Flow<AppSettings>`. |

### `data/repository/` — orchestrazione

Cinque repository di dominio + un `BackupRepository` che coordina backup e restore multi-tabella.
Vedi [06 — Repository](06-repository-datasource.md).

### `ui/screen/` — schermate

Composable `@Composable` di livello pagina, una per destinazione di navigazione e una per ogni "
sotto-pagina" (lista promemoria, lista servizi, tipi di servizio).

### `ui/dialog/` — modali

Form di add/edit, dialog di conferma cancellazione, registry centralizzato delle icone Material per
i tipi di servizio (`IconRegistry.kt` — 60+ icone).

### `ui/component/` — riutilizzabili

Per ora contiene solo `TankStatusBar.kt`, una barra colorata che visualizza la percentuale
`tankStatus` di un rifornimento.

### `ui/viewmodel/` — ViewModel

Sei `AndroidViewModel`, uno per dominio (più `SettingsViewModel`).
Vedi [05 — ViewModel](05-viewmodels.md).

### `ui/theme/`

| File                  | Scopo                                                                            |
|-----------------------|----------------------------------------------------------------------------------|
| `Theme.kt`            | `MyVehiclesTheme` con `material-kolor` `dynamicColorScheme(seedColor, …)`.       |
| `Color.kt`            | Costanti colore.                                                                 |
| `PredefinedColors.kt` | `PREDEFINED_COLOR_INT_LIST` / `PREDEFINED_COLOR_HEX_LIST` per il selettore seme. |
| `Type.kt`             | Tipografia Material 3.                                                           |

## Sorgenti di test

```
app/src/test/java/com/davideccia/myvehicles/
├── ExampleUnitTest.kt
├── util/MainDispatcherRule.kt
└── data/repository/*RepositoryTest.kt        # 5 file, uno per repository

app/src/androidTest/java/com/davideccia/myvehicles/
├── ExampleInstrumentedTest.kt
├── data/local/dao/*DaoTest.kt                # 5 file
├── ui/dialog/*DialogTest.kt                  # 6 file
├── ui/screen/VehiclesScreenTest.kt
└── ui/viewmodel/Vehicle{Refuel,Service}ViewModelOdometerTest.kt
```

I test unitari su `repository` usano DAO falsi in-memory; gli `androidTest` su `dao` usano
`Room.inMemoryDatabaseBuilder`; quelli sui dialog usano `compose.ui.test`.
