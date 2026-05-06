# 05 — ViewModel

> Vedi
>
anche: [03 — Flusso dati](03-flusso-dati.md), [06 — Repository](06-repository-datasource.md), [04 — UI](04-ui-navigation.md).

Tutti i ViewModel del progetto vivono in `app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/`
ed estendono **`AndroidViewModel`** (richiedono `Application` per ottenere
`AppDatabase.getInstance(...)`). Le dipendenze sono **istanziate manualmente** all'interno del
costruttore — niente DI framework.

Sono sei ViewModel + un file di tipi di supporto:

| ViewModel                         | File                                 | Dominio                                                        |
|-----------------------------------|--------------------------------------|----------------------------------------------------------------|
| `VehicleViewModel`                | `VehicleViewModel.kt`                | Anagrafica veicoli + integrità referenziale alla cancellazione |
| `VehicleRefuelViewModel`          | `VehicleRefuelViewModel.kt`          | Rifornimenti + validazione contachilometri                     |
| `VehicleServiceViewModel`         | `VehicleServiceViewModel.kt`         | Servizi + validazione contachilometri                          |
| `VehicleServiceTypeViewModel`     | `VehicleServiceTypeViewModel.kt`     | Tipologie di servizio                                          |
| `VehicleServiceReminderViewModel` | `VehicleServiceReminderViewModel.kt` | Promemoria + aggregazioni reattive                             |
| `SettingsViewModel`               | `SettingsViewModel.kt`               | Impostazioni + backup/restore HTTP + seed                      |
| —                                 | `SaveRecordResult.kt`                | sealed class condivisa per risultato salvataggio               |

---

## `VehicleViewModel`

**Percorso**: `ui/viewmodel/VehicleViewModel.kt`

### Dipendenze interne

```kotlin
private val repository = VehicleRepository(db.vehicleDao())
private val refuelRepository = VehicleRefuelRepository(db.vehicleRefuelDao())
private val serviceRepository = VehicleServiceRepository(db.vehicleServiceDao())
private val serviceReminderRepository =
    VehicleServiceReminderRepository(db.vehicleServiceReminderDao())
```

### Stato esposto

| Property      | Tipo                             | Note                                         |
|---------------|----------------------------------|----------------------------------------------|
| `vehicles`    | `Flow<PagingData<Vehicle>>`      | `cachedIn(viewModelScope)`                   |
| `allVehicles` | `StateFlow<List<Vehicle>>`       | `WhileSubscribed(5000)` — usato dai dropdown |
| `deleteError` | `SharedFlow<DeleteVehicleError>` | eventi una-tantum                            |

### Metodi chiave

- `addVehicle(v)` / `editVehicle(v)` — pass-through al repository.
- `deleteVehicle(v)` — verifica presenza di rifornimenti / servizi / promemoria associati e in quel
  caso emette `DeleteVehicleError.HasRefuels | HasServices | HasServiceReminders`; altrimenti
  elimina.

### `sealed class DeleteVehicleError`

```kotlin
sealed class DeleteVehicleError {
    object HasRefuels : DeleteVehicleError()
    object HasServices : DeleteVehicleError()
    object HasServiceReminders : DeleteVehicleError()
}
```

---

## `VehicleRefuelViewModel`

**Percorso**: `ui/viewmodel/VehicleRefuelViewModel.kt`

### Caratteristiche

- Annotato `@OptIn(ExperimentalCoroutinesApi::class)` per `flatMapLatest`.
- Espone un secondo costruttore `internal` annotato `@VisibleForTesting` che permette di iniettare
  repository fake. Usato in `VehicleRefuelViewModelOdometerTest`.

### Stato esposto

| Property          | Tipo                                                                                 |
|-------------------|--------------------------------------------------------------------------------------|
| `vehicleFilter`   | `StateFlow<String?>` (id veicolo selezionato o `null`)                               |
| `refuels`         | `Flow<PagingData<VehicleRefuel>>` derivato via `flatMapLatest(_vehicleFilter) { … }` |
| `addRefuelResult` | `SharedFlow<SaveRecordResult>`                                                       |

### Metodi chiave

| Metodo                                 | Descrizione                                                                                        |
|----------------------------------------|----------------------------------------------------------------------------------------------------|
| `setVehicleFilter(vid)`                | aggiorna `_vehicleFilter`, ricalcola `refuels`                                                     |
| `addRefuel(refuel)`                    | valida `odometer` ≥ max storico, poi `repository.insert`; emette `Success` o `OdometerTooLow(max)` |
| `editRefuel(refuel)`                   | `repository.update`                                                                                |
| `deleteRefuel(refuel)`                 | `repository.delete`                                                                                |
| `maxOdometerForVehicle(vid)` *private* | `max(vehicle.purchaseOdometer, MAX(refuel.odo), MAX(service.odo))`                                 |

---

## `VehicleServiceViewModel`

**Percorso**: `ui/viewmodel/VehicleServiceViewModel.kt`

Strutturalmente identico a `VehicleRefuelViewModel`:

- filtro per veicolo via `flatMapLatest`;
- `addService` con la stessa validazione su `odometer` (`SaveRecordResult.OdometerTooLow`);
- costruttore `@VisibleForTesting` per i fake.

| Property           | Tipo                               |
|--------------------|------------------------------------|
| `vehicleFilter`    | `StateFlow<String?>`               |
| `services`         | `Flow<PagingData<VehicleService>>` |
| `addServiceResult` | `SharedFlow<SaveRecordResult>`     |

Metodi: `setVehicleFilter`, `addService`, `editService`, `deleteService`.

---

## `VehicleServiceTypeViewModel`

**Percorso**: `ui/viewmodel/VehicleServiceTypeViewModel.kt`

Il più piccolo: un singolo repository, un solo `StateFlow`, tre operazioni.

```kotlin
val serviceTypes: StateFlow<List<VehicleServiceType>> =
    repository.getAll().stateIn(viewModelScope, WhileSubscribed(5000), emptyList())

fun add(t: VehicleServiceType)
fun edit(t: VehicleServiceType)
fun delete(t: VehicleServiceType)
```

I tipi sono esposti come lista completa perché il dominio è ridotto (in genere < 20 elementi) e
popolano sia la `VehicleServiceTypesScreen` sia i dropdown nei dialog.

---

## `VehicleServiceReminderViewModel`

**Percorso**: `ui/viewmodel/VehicleServiceReminderViewModel.kt`

ViewModel più "reattivo" del progetto: oltre alla CRUD dei promemoria, espone tre stream aggregati
che alimentano l'UI di avanzamento.

| Property                      | Origine                                              | Tipo                                       |
|-------------------------------|------------------------------------------------------|--------------------------------------------|
| `vehicleFilter`               | locale                                               | `StateFlow<String?>`                       |
| `reminders`                   | `flatMapLatest(_vehicleFilter)`                      | `Flow<PagingData<VehicleServiceReminder>>` |
| `maxRefuelOdometerByVehicle`  | `VehicleRefuelDao.getMaxOdometerByVehicle()`         | `StateFlow<List<VehicleMaxOdometer>>`      |
| `maxServiceOdometerByVehicle` | `VehicleServiceDao.getMaxOdometerByVehicle()`        | `StateFlow<List<VehicleMaxOdometer>>`      |
| `lastServiceByVehicleAndType` | `VehicleServiceDao.getLastServiceByVehicleAndType()` | `StateFlow<List<ServiceTypeLastService>>`  |

Metodi: `setVehicleFilter`, `addReminder`, `editReminder`, `deleteReminder`.

Tutti gli stream usano `SharingStarted.WhileSubscribed(5000)` per ottimizzare consumo di risorse.

---

## `SettingsViewModel`

**Percorso**: `ui/viewmodel/SettingsViewModel.kt` (238 righe — il più grande)

Orchestra preferenze utente, ping/backup/restore HTTP e l'azione di seed.

### Dipendenze

```kotlin
private val dataStore = AppSettingsDataStore(application)
private val db = AppDatabase.getInstance(application)
private val backupRepository = BackupRepository(db, dao1, dao2, dao3, dao4, dao5)
```

### Stato esposto

| Property       | Tipo                                                                 |
|----------------|----------------------------------------------------------------------|
| `settings`     | `StateFlow<AppSettings>`                                             |
| `pingState`    | `StateFlow<PingState>` (sealed: `Idle/Loading/Success/Error`)        |
| `backupState`  | `StateFlow<BackupState>` (sealed: `Idle/Progress(steps,isFinished)`) |
| `restoreState` | `StateFlow<RestoreState>` (idem)                                     |

### Stati multi-step

```kotlin
enum class BackupStepKey { PING, UPLOAD }
enum class RestoreStepKey { PING, IMPORT }

sealed interface BackupStepStatus { Running; Success; Error(message) }

data class BackupStep(key: BackupStepKey, status, detail)
data class RestoreStep(key: RestoreStepKey, status, detail)  // status riusa BackupStepStatus

sealed interface BackupState { Idle; Progress(steps, isFinished) }
sealed interface RestoreState { Idle; Progress(steps, isFinished) }
```

### Metodi chiave

| Metodo                                              | Effetto                                                                     |
|-----------------------------------------------------|-----------------------------------------------------------------------------|
| `setLocale(tag)`                                    | scrive in DataStore; `MainActivity` reagirà via `LocaleManager`             |
| `setColorSeed(seed?)`                               | aggiorna seme cromatico                                                     |
| `setDateFormat(fmt)`, `setCurrency(code)`           | preferenze di formato                                                       |
| `setBackupAgentUrl(url)`                            | aggiorna URL e resetta `pingState` / `backupState`                          |
| `resetPingState/resetBackupState/resetRestoreState` | ripristina lo stato a `Idle` (chiusura dialog)                              |
| `pingBackupAgent()`                                 | `Dispatchers.IO`; aggiorna `pingState` con `Result.fold`                    |
| `performBackup()`                                   | esegue ping → upload sequenziale, aggiornando `backupState` step per step   |
| `performRestore()`                                  | esegue ping → import (transazione Room atomica), aggiornando `restoreState` |
| `seedDatabase()`                                    | invoca `seedDatabase(db)` da `data/DatabaseSeeder.kt` (debug)               |

### Init: lingua iniziale

```kotlin
init {
    viewModelScope.launch {
        if (dataStore.settings.first().locale.isEmpty()) {
            val lang = Locale.getDefault().language
            dataStore.setLocale(if (lang == "it") "it" else "en")
        }
    }
}
```

Al primo avvio mappa la lingua di sistema su `it` / `en`, evitando di lasciare il valore vuoto.

---

## `SaveRecordResult`

**Percorso**: `ui/viewmodel/SaveRecordResult.kt`

```kotlin
sealed class SaveRecordResult {
    object Success : SaveRecordResult()
    data class OdometerTooLow(val max: Long) : SaveRecordResult()
}
```

Condiviso tra `VehicleRefuelViewModel.addRefuelResult` e `VehicleServiceViewModel.addServiceResult`.
Permette agli Screen di mostrare un messaggio "valore minimo: XXXX km" senza accoppiare la UI alla
logica di calcolo.

---

## Tabella sinottica: pattern ricorrenti

| Pattern                                                                       | Dove                                                                                                                 |
|-------------------------------------------------------------------------------|----------------------------------------------------------------------------------------------------------------------|
| `AndroidViewModel(app)` + `AppDatabase.getInstance(app)`                      | tutti                                                                                                                |
| `StateFlow` per stato persistente                                             | tutti                                                                                                                |
| `SharedFlow` per eventi una-tantum                                            | `VehicleViewModel.deleteError`, `VehicleRefuelViewModel.addRefuelResult`, `VehicleServiceViewModel.addServiceResult` |
| `flatMapLatest(filter) { repo.getAllPaged(filter) }.cachedIn(viewModelScope)` | refuel, service, reminder                                                                                            |
| `stateIn(scope, WhileSubscribed(5000), default)`                              | `allVehicles`, `serviceTypes`, aggregazioni reminder                                                                 |
| `Dispatchers.IO` esplicito                                                    | solo nelle chiamate di rete (`SettingsViewModel`)                                                                    |
| Sealed class/interface per stato multi-step                                   | `SettingsViewModel`, `VehicleViewModel`, `SaveRecordResult`                                                          |
