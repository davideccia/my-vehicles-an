# 12 — Pattern ricorrenti

> Vedi anche: [05 — Persistenza e repository](05-persistence-repository.md), [06 — Flusso dei dati](06-data-flow.md), [08 — ViewModel](08-viewmodels.md).

Idiomi che chi si avvicina al codice per la prima volta dovrebbe riconoscere. Presi singolarmente
sono piccoli, ma reggono buona parte del progetto.

## 1. Dependency injection manuale

**Non c'è alcun framework di DI**. Ogni ViewModel costruisce i propri repository nel costruttore a
partire da `AppDatabase.getInstance(app)`:

```kotlin
class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    ...
}
```

Perché funziona qui: ci sono sette ViewModel e un solo database; il cablaggio entra comodamente nel
costruttore. Hilt o Koin aggiungerebbero boilerplate senza un vero ritorno.

Compromesso: testare un ViewModel in isolamento richiede una `Application` fittizia e un Room
in-memory invece di un repository fake — non c'è una giuntura di constructor injection.

## 2. Integrità referenziale gestita dall'app (niente FK)

Gli schemi non dichiarano alcun `FOREIGN KEY` (vedi [`DB.md`](../../DB.md)). La sicurezza nelle
cancellazioni è quindi responsabilità del ViewModel:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleViewModel.kt, lines 44-51
fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
    when {
        refuelRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasRefuels)
        serviceRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServices)
        serviceReminderRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServiceReminders)
        else -> repository.delete(vehicle)
    }
}
```

L'utente riceve un errore tipizzato che indica *quale* tabella sta bloccando la cancellazione,
invece di un opaco constraint error di SQLite. Lo stesso approccio permette al flusso di restore di
svuotare le tabelle in qualunque ordine senza dover combattere contro le regole di cascade.

## 3. `StateFlow` per lo stato, `SharedFlow` per gli eventi

| Concetto | Tipo | Comportamento |
|----------|------|----------------|
| Stato continuo (impostazioni, filtro, lista) | `StateFlow<T>` | Ha sempre un valore; i nuovi subscriber ricevono l'ultimo. |
| Evento one-shot (errore di delete, esito di salvataggio) | `SharedFlow<T>` | Nessun replay — emette una volta sola, scarta se non c'è subscriber. |

La convenzione è applicata ovunque nel codice. `MutableStateFlow` / `MutableSharedFlow` restano
privati, mentre la versione pubblica è la base type a sola lettura.

## 4. Gerarchie sealed per macchine a stati tipizzate

Gli stati a più passi (`PingState`, `BackupState`, `RestoreState`, `DashboardStatsState`,
`DeleteVehicleError`, `SaveRecordResult`) sono modellati come gerarchie `sealed interface` /
`sealed class`. Il compilatore Kotlin obbliga così ogni `when` a coprire tutti i casi:

```kotlin
when (state) {
    is PingState.Idle    -> …
    is PingState.Loading -> …
    is PingState.Success -> "ok at ${state.timestamp}"
    is PingState.Error   -> state.message
    // Nessun `else` necessario — il compilatore sa che l'insieme è chiuso.
}
```

Così "ho aggiunto un nuovo stato ma ho dimenticato di renderizzarlo" diventa un errore di
compilazione.

## 5. Filtraggio con `flatMapLatest` su uno `StateFlow`

Per far reagire una lista paginata a un dropdown di filtro:

```text
StateFlow<String?> filter ──flatMapLatest──▶ Repository.getAllPaged(filter) ──▶ Flow<PagingData>
```

`flatMapLatest` annulla il `Flow` a valle precedente ogni volta che arriva un nuovo filtro.
L'infrastruttura di Paging si occupa in modo trasparente di richiedere di nuovo la pagina 0.

## 6. Paginazione con `Pager` + `cachedIn(viewModelScope)`

```kotlin
val refuels: Flow<PagingData<VehicleRefuel>> =
    vehicleFilter.flatMapLatest { id ->
        Pager(PagingConfig(pageSize = …)) { dao.getAllPaged(id) }.flow
    }.cachedIn(viewModelScope)
```

`cachedIn` è *necessario* ogni volta che il ViewModel ri-emette dati paginati: senza di esso ogni
ricreazione dell'Activity (rotazione, cambio lingua) farebbe perdere tutte le pagine già caricate.

## 7. Singola Activity, singolo albero Compose, niente `NavController`

Niente Jetpack Navigation, niente nav graph, niente deep link. La tab corrente è un singolo
`var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }` con un
semplice `when` (`MainActivity.kt:86, 120-174`). Basta perché:

- Ogni "destinazione" è una tab di primo livello — non ci sono schermate di dettaglio con un proprio
  back stack.
- I flussi di aggiunta/modifica sono *dialog*, non schermate: non serve gestire un back stack.

## 8. Callback verso il basso, stato verso l'alto

Le schermate non vedono mai i ViewModel: ricevono callback `(...) -> Unit` e input `Flow<T>` /
`StateFlow<T>` dal proprio parent (`MyVehiclesApp`). In questo modo le schermate sono banalmente
previewabili e il cablaggio resta verificabile in un singolo file.

## 9. Dialog di form come Composable autosufficienti

Ogni dialog di form gestisce il proprio stato di bozza con `remember` ed emette l'entità completata
solo tramite `onConfirm(...)`. La schermata parent si limita a togglare un flag
`var dialog: Dialog? by remember { … }` per mostrare/nascondere il dialog. Non c'è alcun pattern di
"ViewModel del form".

## 10. Backup e restore in un unico blocco `withTransaction`

Il flusso di restore svuota e reinserisce cinque tabelle nell'ordine corretto di dipendenza, il
tutto dentro `db.withTransaction { … }` (`BackupRepository.kt:68-80`). Un fallimento in qualsiasi
punto fa rollback di tutto, quindi su disco non può esistere uno stato semi-importato. Insieme al
punto 2, è ciò che permette all'app di funzionare bene anche senza FK a livello di database.

## 11. Istanza di Retrofit per chiamata

`BackupRepository.buildService(baseUrl, apiKey)` costruisce un nuovo `Retrofit` per ogni chiamata.
URL e API key risiedono nelle preferenze utente e possono cambiare in qualsiasi momento, mentre il
`baseUrl` di Retrofit è immutabile. Il costo (creare un Gson e un OkHttp) è trascurabile per
un'azione che l'utente innesca manualmente.

## 12. Cambio lingua tramite `LocaleManager`

L'app non si riavvia da sola quando l'utente cambia lingua: chiede invece alla piattaforma di
cambiare con `localeManager.applicationLocales = LocaleList.forLanguageTags(tag)`
(`MainActivity.kt:76-83`). Android ricrea l'Activity con la nuova lingua e l'app preleva
trasparentemente da `res/values-it/`, `res/values-en/`, ecc.
