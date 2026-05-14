# 03 — Struttura del Modulo

> Vedi anche: [04 — Modelli di Dominio](04-domain-models.md) | [05 — Persistenza e Repository](05-persistence-repository.md) | [07 — UI e Navigazione](07-ui-navigation.md)

Il progetto è un **singolo modulo Gradle** chiamato `app`. Tutto ciò che si trova fuori da `app/` è infrastruttura di build (wrapper Gradle, catalogo versioni, file settings). Questo capitolo mappa il codice sorgente sotto `app/src/main/java/com/davideccia/myvehicles/`.

## Layout di Primo Livello

```
app/
├── build.gradle.kts          # configurazione build del modulo
└── src/
    ├── main/
    │   ├── AndroidManifest.xml
    │   └── java/com/davideccia/myvehicles/
    │       ├── MainActivity.kt       # punto di ingresso, navigazione, collegamento ViewModel
    │       ├── data/                 # tutto il codice di dominio e persistenza
    │       └── ui/                   # tutto il codice di presentazione
    ├── test/                         # test unitari JVM
    └── androidTest/                  # test strumentali
gradle/
└── libs.versions.toml                # catalogo versioni
```

## Directory `data/`

```
data/
├── Vehicle.kt                  # @Entity: il record principale del veicolo
├── VehicleRefuel.kt            # @Entity: un singolo evento di rifornimento
├── VehicleService.kt           # @Entity: un singolo servizio di manutenzione
├── VehicleServiceType.kt       # @Entity: categoria di servizio (es. "Cambio olio")
├── VehicleServiceReminder.kt   # @Entity: regola di servizio ricorrente
├── FuelType.kt                 # enum: PETROL | DIESEL
├── FuelUnit.kt                 # enum: LITERS
├── AppSettings.kt              # data class snapshot di tutte le impostazioni utente
├── Attachment.kt               # @Entity: un file allegato a un record owner
├── AttachmentOwnerType.kt      # enum: associa i tipi owner alle proprie collection
├── AttachmentCollection.kt     # data class: etichetta + chiave + flag singleFile
├── VehicleMaxOdometer.kt       # proiezione DAO: odometro massimo per veicolo
├── ServiceTypeLastOdometer.kt  # proiezione DAO: ultimo odometro per tipo per veicolo
├── ServiceTypeLastService.kt   # proiezione DAO: ultimo record di servizio per tipo per veicolo
├── DatabaseSeeder.kt           # inserisce dati demo per i test
├── local/
│   ├── AppDatabase.kt          # classe database Room, singleton, migrazioni 1→6
│   ├── VehicleTypeConverters.kt # converte FuelType, FuelUnit, LocalDate ↔ tipi DB
│   └── dao/
│       ├── VehicleDao.kt
│       ├── VehicleRefuelDao.kt
│       ├── VehicleServiceDao.kt
│       ├── VehicleServiceTypeDao.kt
│       ├── VehicleServiceReminderDao.kt
│       └── AttachmentDao.kt
├── remote/
│   ├── BackupApiService.kt     # interfaccia Retrofit per l'agente di backup
│   ├── BackupRequest.kt        # DTO di richiesta/risposta
│   ├── PingResponse.kt
│   └── DashboardStatsResponse.kt
├── reports/
│   ├── RefuelReportsModels.kt  # data class per le query dei rapporti sui rifornimenti
│   └── ServiceReportsModels.kt # data class per le query dei rapporti sui servizi
├── repository/
│   ├── VehicleRepository.kt
│   ├── VehicleRefuelRepository.kt
│   ├── VehicleServiceRepository.kt
│   ├── VehicleServiceTypeRepository.kt
│   ├── VehicleServiceReminderRepository.kt
│   ├── RefuelReportsRepository.kt
│   ├── ServiceReportsRepository.kt
│   ├── AttachmentRepository.kt
│   └── BackupRepository.kt
└── preferences/
    └── AppSettingsDataStore.kt # wrapper DataStore per le preferenze utente
```

## Directory `ui/`

```
ui/
├── screen/
│   ├── VehiclesScreen.kt
│   ├── VehicleRefuelsScreen.kt
│   ├── VehicleServicesScreen.kt
│   ├── VehicleServiceListScreen.kt
│   ├── VehicleServiceReminderListScreen.kt
│   ├── VehicleServiceTypesScreen.kt
│   ├── AttachmentsScreen.kt
│   ├── ReportsScreen.kt
│   └── SettingsScreen.kt
├── dialog/
│   ├── VehicleFormDialog.kt
│   ├── VehicleRefuelFormDialog.kt
│   ├── VehicleServiceFormDialog.kt
│   ├── VehicleServiceTypeFormDialog.kt
│   ├── VehicleServiceReminderFormDialog.kt
│   ├── DeleteConfirmationDialog.kt
│   ├── RestoreConfirmDialog.kt
│   ├── SeedConfirmDialog.kt
│   ├── StepProgressDialog.kt
│   └── IconRegistry.kt
├── component/
│   ├── TankStatusBar.kt        # barra di progresso visuale del livello carburante
│   ├── ReportCard.kt           # card generica per una metrica di rapporto
│   ├── StatusStepRow.kt        # riga di stato usata nel dialog di progresso backup/ripristino
│   ├── LabeledDropdown.kt      # menu a tendina riutilizzabile con etichetta
│   └── AttachmentChip.kt       # chip per visualizzare e gestire un singolo allegato
├── section/
│   ├── BackupSection.kt        # blocco UI backup/ripristino dentro SettingsScreen
│   └── ColorSeedSection.kt     # selettore colore seed dentro SettingsScreen
├── viewmodel/
│   ├── VehicleViewModel.kt
│   ├── VehicleRefuelViewModel.kt
│   ├── VehicleServiceViewModel.kt
│   ├── VehicleServiceTypeViewModel.kt
│   ├── VehicleServiceReminderViewModel.kt
│   ├── AttachmentViewModel.kt
│   ├── SettingsViewModel.kt
│   ├── ReportsViewModel.kt
│   └── SaveRecordResult.kt     # sealed class per gli esiti di aggiunta/modifica
└── theme/
    ├── Theme.kt                # composable MyVehiclesTheme, collegamento schema colori
    ├── Color.kt                # definizioni di colori statici
    ├── PredefinedColors.kt     # lista di colori seed selezionabili
    └── Type.kt                 # scala tipografica
```

## Mappa File → Responsabilità

| File / Directory | Responsabilità |
|-----------------|----------------|
| `MainActivity.kt` | Unica Activity: installa splash screen, crea il composable `MyVehiclesApp`, collega tutti i ViewModel |
| `data/local/AppDatabase.kt` | Singleton Room `@Database`; contiene tutti gli script di migrazione |
| `data/preferences/AppSettingsDataStore.kt` | Legge e scrive le impostazioni utente tramite DataStore |
| `data/repository/BackupRepository.kt` | Costruisce Retrofit dinamicamente, esegue backup e ripristino contro l'agente remoto |
| `ui/viewmodel/SettingsViewModel.kt` | Orchestrazione dei flussi multi-step: ping, backup e ripristino |
| `ui/theme/Theme.kt` | Applica lo schema colori Material 3 — usa il colore dinamico di sistema o un colore seed scelto dall'utente |
