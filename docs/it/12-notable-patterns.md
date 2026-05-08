# 12 — Pattern notevoli

> Vedi anche: [05 — Persistenza & Repository](05-persistence-repository.md), [06 — Flusso dei dati](06-data-flow.md), [08 — ViewModel](08-viewmodels.md).

Idiomi che chi entra nel codice dovrebbe riconoscere. Singolarmente piccoli ma portanti per
l'intero progetto.

## 1. Dependency injection manuale

**Niente framework DI**. I ViewModel costruiscono i propri repository da
`AppDatabase.getInstance(app)` nel costruttore:

```kotlin
class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    ...
}
```

Perché funziona qui: ci sono sette ViewModel e un solo database; il wiring entra in un
costruttore. Hilt o Koin aggiungerebbero boilerplate senza ritorno.

Trade-off: testare un ViewModel in isolamento richiede un fake `Application` e un Room
in-memory, non un fake repository — non c'è seam di constructor-injection.

## 2. Integrità referenziale applicata dall'app (no FK)

Gli schemi omettono completamente i `FOREIGN KEY` (vedi [`DB.md`](../../DB.md)). La sicurezza
delle eliminazioni è nel ViewModel:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, righe 44-51
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> repository.delete(vehicle)
    }
}
```

L'utente riceve un errore tipato che dice *quale* tabella blocca la cancellazione, invece di un
errore SQLite opaco. Lo stesso approccio permette al restore di droppare le tabelle in qualsiasi
ordine.

## 3. `StateFlow` per stato, `SharedFlow` per eventi

| Concetto | Tipo | Comportamento |
|----------|------|---------------|
| Stato continuo (settings, filtro, lista) | `StateFlow<T>` | Ha sempre un valore; i nuovi subscriber ricevono il più recente. |
| Evento una tantum (errore, esito salvataggio) | `SharedFlow<T>` | Nessun replay — emette una volta, droppa se non c'è subscriber. |

Convenzione universale nel codice. `MutableStateFlow` / `MutableSharedFlow` sono privati, esposti
in lettura come tipo base.

## 4. Gerarchie sealed per state machine tipate

Gli stati multi-step (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`,
`DeleteVehicleError`, `SaveRecordResult`) sono modellati come gerarchie `sealed interface` /
`sealed class`. Il compilatore Kotlin obbliga ogni `when` a coprire tutti i casi:

```kotlin
when (state) {
    is PingState.Idle    -> …
    is PingState.Loading -> …
    is PingState.Success -> "ok at ${state.timestamp}"
    is PingState.Error   -> state.message
    // Nessun `else` necessario — il compilatore sa che l'insieme è chiuso.
}
```

Cattura "ho aggiunto un nuovo stato ma ho dimenticato di renderizzarlo" a compile-time.

## 5. Filtro via `flatMapLatest` su uno `StateFlow`

Per far seguire reattivamente un dropdown a una lista paginata:

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

`flatMapLatest` cancella il `Flow` downstream precedente quando arriva un nuovo filtro. Paging
ricarica trasparentemente la pagina 0.

## 6. Paging via `Pager` + `cachedIn(viewModelScope)`

```kotlin
val refuels: Flow<PagingData<VehicleRefuel>> =
    vehicleFilter.flatMapLatest { id ->
        Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(id) }.flow
    }.cachedIn(viewModelScope)
```

`cachedIn` è *necessario* ogni volta che il ViewModel ri-emette dati paginati: senza, ogni
ricreazione dell'Activity (rotazione, cambio locale) perde le pagine già caricate.

## 7. Single Activity, single Compose tree, no `NavController`

Niente Jetpack Navigation, niente nav graph, niente deep link. Il tab corrente è solo un
`var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }` e un
banale `when` (`MainActivity.kt:86, 120-174`). Basta perché:

- ogni "destinazione" è una tab top-level — non ci sono dettagli con back-stack;
- gli add/edit sono *dialog*, non schermate, quindi nessuna gestione di back-stack.

## 8. Callback giù, stato su

Le schermate non vedono mai i ViewModel; ricevono callback `(...) -> Unit` e input `Flow<T>` /
`StateFlow<T>` dal parent (`MyVehiclesApp`). Le schermate diventano banalmente Previewable e il
wiring è auditabile in un singolo file.

## 9. Form dialog come Composable autosufficienti

Ogni dialog di form fa `remember` del proprio draft e emette l'entità completa solo via
`onConfirm(...)`. Il parent toggla un `var dialog: Dialog? by remember { … }` per mostrare/nascondere.
Niente "form ViewModel".

## 10. Backup/restore in un solo `withTransaction`

Il restore truncata e re-inserisce cinque tabelle in ordine di dipendenza, tutto incartato in
`db.withTransaction { … }` (`BackupRepository.kt:68-80`). Un fallimento ovunque rolla indietro
tutto, quindi lo stato a metà non può materializzarsi sul disco. Insieme al punto 2, permette
all'app di stare senza FK a livello DB rimanendo sicura.

## 11. Istanza Retrofit per chiamata

`BackupRepository.buildService(baseUrl, apiKey)` costruisce un nuovo `Retrofit` ad ogni chiamata.
URL e API key sono in user settings e possono cambiare in qualsiasi momento, mentre il `baseUrl`
di Retrofit è immutabile. Il costo (un build di Gson + OkHttp) è trascurabile per un'azione
manuale.

## 12. Cambio locale via `LocaleManager`

L'app non si riavvia da sola al cambio lingua; chiede alla piattaforma di switchare via
`localeManager.applicationLocales = LocaleList.forLanguageTags(tag)` (`MainActivity.kt:76-83`).
Android ricrea l'Activity con il nuovo locale e l'app prende `res/values-it/`, `res/values-en/`,
ecc. trasparentemente.
