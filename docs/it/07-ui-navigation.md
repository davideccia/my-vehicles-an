# 07 — UI e Navigazione

> Vedi anche: [06 — Flusso dei Dati](06-data-flow.md) | [08 — ViewModel](08-viewmodels.md) | [10 — Configurazione e Ambiente](10-configuration-env.md)

L'interfaccia utente è costruita interamente con Jetpack Compose. Un `Composable` (≈ una funzione Kotlin annotata con `@Composable` che descrive parte dell'interfaccia in modo dichiarativo; ogni volta che i suoi input cambiano, Compose riesegue la funzione e aggiorna solo ciò che è cambiato — simile a un componente React) è il mattone fondamentale dell'interfaccia.

## Navigazione

`NavigationSuiteScaffold` (≈ un componente di layout adattivo che mostra una barra di navigazione inferiore su schermi compatti come i telefoni, e una barra laterale su schermi di medie/grandi dimensioni come i tablet) è il layout radice. Viene istanziato una sola volta dentro `MyVehiclesApp` in `MainActivity.kt`.

La destinazione corrente è tracciata in una variabile di stato `rememberSaveable` (≈ un `remember` che sopravvive ai cambiamenti di configurazione come la rotazione dello schermo, a differenza del `remember` semplice che sopravvive solo alle ricomposizioni):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 86-87
var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
```

### Enum `AppDestinations`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/MainActivity.kt, lines 52-61
enum class AppDestinations(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    VEHICLES(R.string.nav_vehicles, R.drawable.ic_car),
    REFUELS(R.string.nav_refuels, R.drawable.ic_local_gas_station),
    SERVICES(R.string.nav_services, R.drawable.ic_build),
    REPORTS(R.string.nav_reports, R.drawable.ic_assessment),
    SETTINGS(R.string.nav_settings, R.drawable.ic_settings),
}
```

Ogni voce porta l'ID della risorsa stringa per l'etichetta e l'ID della risorsa drawable per l'icona. Ci sono cinque tab (VEHICLES, REFUELS, SERVICES, REPORTS, SETTINGS).

### Flusso di Navigazione

```mermaid
flowchart LR
    Nav["NavigationSuiteScaffold\nenum AppDestinations"]
    V["VehiclesScreen"]
    R["VehicleRefuelsScreen"]
    S["VehicleServicesScreen"]
    Rp["ReportsScreen"]
    St["SettingsScreen"]

    Nav -- "VEHICLES" --> V
    Nav -- "REFUELS" --> R
    Nav -- "SERVICES" --> S
    Nav -- "REPORTS" --> Rp
    Nav -- "SETTINGS" --> St
```

`MainActivity` gestisce tutto lo stato di navigazione e passa stato pre-raccolto e callback a ogni schermata. Non viene usato il componente Jetpack Navigation.

## Schermate

| File | Tab | Contenuto |
|------|-----|-----------|
| `VehiclesScreen.kt` | VEHICLES | Lista paginata di veicoli; FAB per aggiungere; pulsanti modifica/elimina/allegati per riga |
| `VehicleRefuelsScreen.kt` | REFUELS | Lista paginata di rifornimenti; menu a tendina filtro veicolo; FAB per aggiungere |
| `VehicleServicesScreen.kt` | SERVICES | Host tab per lista servizi, lista promemoria e lista tipi di servizio |
| `VehicleServiceListScreen.kt` | (sotto) | Lista paginata degli eventi di servizio; ogni riga ha un pulsante per gli allegati |
| `VehicleServiceReminderListScreen.kt` | (sotto) | Lista paginata dei promemoria con indicatori di progresso |
| `VehicleServiceTypesScreen.kt` | (sotto) | Lista delle categorie di tipi di servizio |
| `AttachmentsScreen.kt` | (annidato in VEHICLES o SERVICES) | Lista allegati per un singolo record owner; controlli per aggiungere, aprire, salvare e cancellare |
| `ReportsScreen.kt` | REPORTS | Cluster espandibili (Rifornimenti, Servizi) con statistiche calcolate |
| `SettingsScreen.kt` | SETTINGS | Lingua, seed colore, formato data, valuta, URL e API key backup |

Ogni schermata `Composable` riceve tutti i dati necessari come parametri — non accede direttamente ai ViewModel. Questo mantiene le schermate pure e testabili.

### `AttachmentsScreen` e Navigazione Annidata

`AttachmentsScreen` è una *schermata annidata* usata sia nel tab VEHICLES che nel tab SERVICES. Viene mostrata quando l'utente tocca l'icona di allegato su una riga veicolo o su una riga servizio. La navigazione è gestita da una variabile di stato locale in ciascuna schermata host. Entrambe seguono lo stesso schema:

**In `VehiclesScreen`** (tab VEHICLES):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 77-110
var vehicleForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }

BackHandler(enabled = vehicleForAttachmentsId != null) {
    vehicleForAttachmentsId = null
}

vehicleForAttachmentsId?.let { id ->
    AttachmentsScreen(
        ownerType = AttachmentOwnerType.VEHICLE,
        ownerId = id,
        title = stringResource(R.string.attachments_title, stringResource(R.string.nav_vehicles)),
        onBack = { vehicleForAttachmentsId = null },
        modifier = modifier
    )
    return
}
```

**In `VehicleServicesScreen`** (tab SERVICES):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehicleServicesScreen.kt, lines 104-128
var serviceForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }

BackHandler(enabled = serviceForAttachmentsId != null) {
    serviceForAttachmentsId = null
}

serviceForAttachmentsId?.let { id ->
    AttachmentsScreen(
        ownerType = AttachmentOwnerType.VEHICLE_SERVICE,
        ownerId = id,
        …
        onBack = { serviceForAttachmentsId = null }
    )
}
```

Quando la variabile di stato è non-null, `AttachmentsScreen` viene sovrapposta alla lista host. La pressione del tasto Indietro (intercettata da `BackHandler`) azzera lo stato e ritorna alla lista. Non è coinvolto il componente Jetpack Navigation — la sovrapposizione guidata dallo stato è coerente con il resto dell'app.

`AttachmentsScreen` mantiene una variabile di stato `pendingSave: Attachment?` e un launcher `ActivityResultContracts.CreateDocument("*/*")` per il flusso di salvataggio. Quando l'utente sceglie **Salva** dal menu del chip, la schermata salva l'allegato target in `pendingSave`, avvia il dialogo "Salva come" e all'arrivo dell'URI chiama `AttachmentViewModel.exportTo(att, uri)`.

### Esempio: Firma di `VehiclesScreen`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 66-72
@Composable
fun VehiclesScreen(
    vehicles: LazyPagingItems<Vehicle>,
    onAddVehicle: (Vehicle) -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (Vehicle) -> Unit,
    deleteError: SharedFlow<DeleteVehicleError>? = null,
```

## Dialog

I dialog sono funzioni `Composable` modali a schermo intero, mostrati condizionalmente. Ciascuno è controllato da una variabile di stato nullable (es. `var vehicleToEdit by remember { mutableStateOf<Vehicle?>(null) }`).

| File | Scopo |
|------|-------|
| `VehicleFormDialog.kt` | Aggiunge o modifica un veicolo (stesso dialog, `vehicle = null` per aggiunta) |
| `VehicleRefuelFormDialog.kt` | Aggiunge o modifica un *rifornimento* |
| `VehicleServiceFormDialog.kt` | Aggiunge o modifica un *servizio* |
| `VehicleServiceTypeFormDialog.kt` | Aggiunge o modifica un *tipo di servizio* |
| `VehicleServiceReminderFormDialog.kt` | Aggiunge o modifica un *promemoria di servizio* |
| `DeleteConfirmationDialog.kt` | Conferma generica "sei sicuro?" |
| `RestoreConfirmDialog.kt` | Conferma che un ripristino sovrascriverà tutti i dati locali |
| `SeedConfirmDialog.kt` | Conferma la sostituzione del database con dati demo |
| `StepProgressDialog.kt` | Mostra il progresso dei passi PING → UPLOAD/IMPORT durante backup/ripristino |
| `IconRegistry.kt` | Mappa i nomi delle icone stringa agli oggetti `ImageVector` per i tipi di servizio |

## Componenti

Funzioni `Composable` riutilizzabili usate in più schermate:

| File | Cosa renderizza |
|------|----------------|
| `TankStatusBar.kt` | Una barra di progresso orizzontale che mostra il livello di riempimento del serbatoio (0–100 %) |
| `ReportCard.kt` | Una `Card` Material 3 con titolo e slot per il contenuto, usata per ogni metrica di rapporto |
| `StatusStepRow.kt` | Una riga con icona (in esecuzione/successo/errore) e etichetta, usata in `StepProgressDialog` |
| `LabeledDropdown.kt` | Un `ExposedDropdownMenuBox` con etichetta iniziale, usato per i filtri veicolo |
| `AttachmentChip.kt` | Una card che rappresenta un allegato: mostra nome, dimensione e anteprima o icona del tipo di file; un menu `MoreVert` offre le azioni **Apri** (visualizzatore di sistema) e **Salva** (esporta nella posizione scelta); un pulsante di chiusura separato avvia la cancellazione |

## Sezioni

Sotto-blocchi incorporati dentro `SettingsScreen`:

| File | Contenuto |
|------|-----------|
| `BackupSection.kt` | Campo URL agente backup, campo API key, pulsante ping, pulsante backup, pulsante ripristino, statistiche dashboard |
| `ColorSeedSection.kt` | Riga di campioni colore; toccandone uno si imposta `colorSeed` nelle impostazioni |

## Tema

`MyVehiclesTheme` è un wrapper sottile attorno a `MaterialTheme` che seleziona lo schema colori:

- Se `colorSeed != null`: usa `dynamicColorScheme(seedColor = Color(colorSeed), ...)` da material-kolor per generare una palette Material 3 completa da un unico *colore seed* (≈ un intero ARGB da cui viene derivata un'intera palette armoniosa usando l'algoritmo del Material Color System).
- Se `colorSeed == null`: usa i colori dinamici di sistema (`dynamicDarkColorScheme` / `dynamicLightColorScheme`), che seguono lo sfondo su Android 12+.

`PredefinedColors` fornisce una lista fissa di nove colori esadecimali selezionabili dall'utente in `ColorSeedSection`. La modalità chiaro/scuro segue l'impostazione di sistema (`isSystemInDarkTheme()`).
