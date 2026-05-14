# 12 — Pattern Notevoli

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md) | [06 — Flusso dei Dati](06-data-flow.md) | [08 — ViewModel](08-viewmodels.md)

Questo capitolo raccoglie gli idiomi chiave che chi è nuovo al codice dovrebbe riconoscere. Ognuno è piccolo singolarmente ma compare in più punti.

## Dependency Injection Manuale

Non c'è nessun framework DI (né Hilt, né Koin, né Dagger). Le dipendenze vengono collegate direttamente all'interno di ogni costruttore ViewModel usando `AppDatabase.getInstance(app)`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 28-33
class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val refuelRepository = VehicleRefuelRepository(
        AppDatabase.getInstance(app).vehicleRefuelDao()
    )
    // …
```

`AppDatabase.getInstance(app)` può essere chiamato più volte in sicurezza grazie al singleton con double-checked locking e `@Volatile`. La conseguenza del collegamento manuale è che l'injection del costruttore per i test richiede un costruttore secondario interno annotato con `@VisibleForTesting` (come si vede in `VehicleRefuelViewModel` e `VehicleServiceViewModel`).

## Sealed Class per Stati Tipizzati

Tutti gli stati multi-esito usano `sealed class` (≈ una classe Kotlin le cui sottoclassi sono tutte note al momento della compilazione, rendendo le espressioni `when` esaustive senza ramo `else`) o `sealed interface`:

| Tipo sealed | Sottotipi | Usato in |
|-------------|---------|---------|
| `DeleteVehicleError` | `HasRefuels`, `HasServices`, `HasServiceReminders` | `VehicleViewModel` → `VehiclesScreen` |
| `SaveRecordResult` | `Success`, `OdometerTooLow(maxOdometer)` | `VehicleRefuelViewModel`, `VehicleServiceViewModel` |
| `PingState` | `Idle`, `Loading`, `Success(timestamp)`, `Error(message)` | `SettingsViewModel` |
| `BackupState` | `Idle`, `Progress(steps, isFinished)` | `SettingsViewModel` |
| `RestoreState` | `Idle`, `Progress(steps, isFinished)` | `SettingsViewModel` |
| `DashboardStatsState` | `Idle`, `Loading`, `Success(data)`, `Error(message)` | `SettingsViewModel` |
| `ReportSection<T>` | `Idle`, `Loading`, `Ready(value)`, `Empty`, `Error(messageRes)` | `ReportsViewModel` |

L'uso dei tipi sealed fa sì che il compilatore avverta se viene aggiunto un nuovo sottotipo senza aggiornare un ramo `when`.

## `flatMapLatest` per Liste Paginate con Filtro

Tre ViewModel (rifornimenti, servizi, promemoria) espongono un `_vehicleFilter: MutableStateFlow<String?>`. La lista paginata è derivata da questo filtro usando `flatMapLatest`:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleServiceViewModel.kt, lines 45-47
val services: Flow<PagingData<VehicleService>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

Quando l'utente seleziona un veicolo diverso nel menu a tendina del filtro, `_vehicleFilter` emette un nuovo valore. `flatMapLatest` (≈ un operatore Flow che cancella la raccolta downstream corrente e avvia immediatamente una nuova usando la funzione di trasformazione) cancella il flusso di paginazione precedente e ne avvia uno fresco. Questo fa sì che la lista mostri sempre solo i dati corrispondenti al filtro corrente senza pagine obsolete.

## Sicurezza nell'Eliminazione Senza FK

I vincoli di chiave esterna SQLite non sono abilitati. Invece, `VehicleViewModel` controlla la presenza di record collegati prima di eliminare un veicolo:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 47-57
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 ->
            _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> {
            attachmentRepository.removeAllForOwner(AttachmentOwnerType.VEHICLE.name, vehicle.id)
            repository.delete(vehicle)
        }
    }
}
```

Il controllo usa tre query `countByVehicleId` separate (una per tabella dipendente), ognuna un economico `SELECT COUNT(*)`. Se uno qualsiasi dei conteggi è positivo, l'eliminazione viene rifiutata e viene emesso un errore su `_deleteError: MutableSharedFlow`. La schermata mostra questo errore come messaggio `Snackbar`.

## Monotonia dell'Odometro

Quando si aggiunge un nuovo *rifornimento* o *servizio*, il ViewModel valida che la lettura dell'odometro fornita non sia inferiore al massimo esistente. Il massimo viene calcolato come il più alto tra: `purchaseOdometer` del veicolo, l'odometro massimo di tutti i rifornimenti e l'odometro massimo di tutti i servizi:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 70-74
private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
    val vehicle = vehicleRepository.getById(vehicleId)
    val maxRefuel = repository.getMaxOdometerForVehicle(vehicleId)
    val maxService = serviceRepository.getMaxOdometerForVehicle(vehicleId)
    return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
}
```

Se la validazione fallisce, viene emesso `SaveRecordResult.OdometerTooLow(maxOdometer)` e il dialog mostra un messaggio di errore con il massimo corrente.

## Ripristino Transazionale

L'operazione di ripristino è avvolta in una transazione Room per garantire l'atomicità. Se qualsiasi passo fallisce, il database rimane invariato:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/repository/BackupRepository.kt, lines 71-85
db.withTransaction {
    vehicleServiceReminderDao.deleteAll()
    attachmentDao.deleteByType(AttachmentOwnerType.VEHICLE_SERVICE.name)
    vehicleServiceDao.deleteAll()
    vehicleRefuelDao.deleteAll()
    attachmentDao.deleteByType(AttachmentOwnerType.VEHICLE.name)
    vehicleDao.deleteAll()
    vehicleServiceTypeDao.deleteAll()

    vehicleServiceTypeDao.insertAll(types)
    vehicleDao.insertAll(vehicles)
    vehicleRefuelDao.insertAll(refuels)
    vehicleServiceDao.insertAll(services)
    vehicleServiceReminderDao.insertAll(reminders)
}
```

L'ordine di eliminazione è inverso alle dipendenze (promemoria → allegati servizi → servizi → rifornimenti → allegati veicoli → veicoli → tipi). L'ordine di inserimento è diretto alle dipendenze (tipi → veicoli → rifornimenti → servizi → promemoria). La strategia `REPLACE` in `insertAll` gestisce correttamente gli ID duplicati.

## Ownership Polimorfica Senza Chiavi Esterne

La tabella `attachments` è progettata per servire più tipi di entity senza chiavi esterne a livello di schema. Invece di una tabella allegati separata per ogni entity, un'unica tabella usa la coppia `(owner_type, owner_id)`:

| Colonna | Valore esempio | Significato |
|---------|---------------|-------------|
| `owner_type` | `"VEHICLE_SERVICE"` | Il `name()` del valore dell'enum `AttachmentOwnerType` |
| `owner_id` | `"3fa85f64-…"` | UUID del record owner |

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AttachmentOwnerType.kt, lines 3-6
enum class AttachmentOwnerType(val collections: List<AttachmentCollection>) {
    VEHICLE(Vehicle.attachmentCollections),
    VEHICLE_SERVICE(VehicleService.attachmentCollections)
}
```

Questo è un esempio concreto del pattern: sia `VEHICLE` che `VEHICLE_SERVICE` sono ora registrati, ciascuno punta alla lista `attachmentCollections` del companion object della propria entity. Non sono state necessarie modifiche allo schema per aggiungere il supporto a `VEHICLE` — solo il nuovo valore dell'enum e la lista companion in `Vehicle.kt`.

La politica "no CASCADE DELETE" si applica anche qui: quando un `Vehicle` viene eliminato, `VehicleViewModel.deleteVehicle` chiama `attachmentRepository.removeAllForOwner(VEHICLE.name, id)` prima di cancellare il record. Quando un `VehicleService` viene eliminato, `VehicleServiceViewModel` fa l'equivalente per `VEHICLE_SERVICE`.

## Interfaccia delle Schermate Basata su Callback

Le schermate sono composable puri: ricevono dati e callback, mai riferimenti ai ViewModel. Questo semplifica i test (puoi chiamare il composable direttamente con dati mock e lambda) e impone una separazione netta tra presentazione e logica:

```
VehiclesScreen(
    vehicles = ...,          // dati
    onAddVehicle = ...,      // callback
    onEditVehicle = ...,     // callback
    onDeleteVehicle = ...,   // callback
    deleteError = ...        // flusso eventi one-shot
)
```
