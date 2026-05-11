# 06 — Flusso dei Dati

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md) | [07 — UI e Navigazione](07-ui-navigation.md) | [08 — ViewModel](08-viewmodels.md)

Questo capitolo segue i valori attraverso tutto lo stack — sia in lettura (database → schermata) che in scrittura (azione utente → database).

## Primitivi Reattivi di Base

Prima di tracciare i dati, ecco i tre tipi reattivi usati in tutta l'app:

- `Flow` (≈ un flusso di valori emessi nel tempo; come un canale che consegna nuovi dati ogni volta che la sorgente cambia — simile a RxJava Observable o a un async iterator JavaScript).
- `StateFlow` (≈ un contenitore di valore live che mantiene sempre l'ultimo valore ed avvisa gli osservatori quando cambia; come un `Flow` che espone anche `.value` per letture sincrone).
- `SharedFlow` (≈ un canale broadcast per eventi one-shot; a differenza di `StateFlow` non ha un "valore corrente" e viene usato per eventi da consumare una sola volta, come le notifiche di errore).

Una `coroutine` (≈ un task concorrente leggero gestito dal runtime Kotlin; può essere sospesa e ripresa senza bloccare un thread) esegue operazioni `suspend` (≈ una funzione che può mettere in pausa la propria esecuzione senza bloccare il thread chiamante) come le query Room.

## Percorso di Lettura: Database → Schermata

```mermaid
sequenceDiagram
    participant DB as DAO Room
    participant Repo as Repository
    participant VM as ViewModel
    participant UI as Schermata Composable

    DB->>Repo: Flow<PagingData<T>> (via PagingSource)
    Repo->>VM: Flow<PagingData<T>> (Pager.flow)
    VM->>VM: .cachedIn(viewModelScope)
    VM->>UI: LazyPagingItems<T> (collectAsLazyPagingItems)
    UI->>UI: LazyColumn renderizza gli elementi visibili
```

1. Il DAO restituisce un `PagingSource` da un metodo annotato con `@Query`.
2. Il repository lo avvolge in un `Pager` ed espone `Pager.flow`.
3. Il ViewModel chiama `.cachedIn(viewModelScope)` per mantenere i dati tra le ricomposizioni.
4. Il Composable chiama `collectAsLazyPagingItems()` per ottenere un oggetto `LazyPagingItems`.
5. Una `LazyColumn` renderizza solo gli elementi visibili.

Per le liste non paginate (es. il menu a tendina dei veicoli), il DAO restituisce `Flow<List<T>>` e il ViewModel lo converte in `StateFlow` tramite `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())`.

## Lista Paginata con Filtro tramite `flatMapLatest`

Rifornimenti, servizi e promemoria possono essere filtrati per veicolo. Il filtro è un `StateFlow<String?>` nel ViewModel. Ogni volta che il filtro cambia, `flatMapLatest` (≈ un operatore Flow che, all'arrivo di un nuovo valore, cancella la raccolta downstream in corso e ne avvia una nuova — così solo l'ultimo valore del filtro produce risultati) riavvia la query di paginazione:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 45-47
val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

Quando `_vehicleFilter` emette `null`, il repository passa `null` al DAO e la clausola SQL `WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)` corrisponde a tutte le righe.

```mermaid
flowchart LR
    Filter["_vehicleFilter\nStateFlow<String?>"] -- "flatMapLatest" --> Pager["repository.getAllPaged(vehicleId)"]
    Pager -- "Flow<PagingData>" --> Cache[".cachedIn(viewModelScope)"]
    Cache --> UI["LazyColumn"]
```

## Percorso di Scrittura: Azione Utente → Database

```mermaid
sequenceDiagram
    participant U as Utente
    participant Screen as Schermata Composable
    participant VM as ViewModel
    participant Repo as Repository
    participant DB as DAO Room

    U->>Screen: tocca "Salva" nel dialog
    Screen->>VM: chiama onAddRefuel(refuel)
    VM->>VM: valida l'odometro
    alt odometro troppo basso
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.OdometerTooLow)
    else valido
        VM->>Repo: repository.insert(refuel) [suspend]
        Repo->>DB: dao.insert(refuel) [suspend]
        DB-->>Repo: (completato)
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.Success)
    end
```

Le schermate non chiamano mai i repository direttamente. Ricevono callback (`onAdd`, `onEdit`, `onDelete`) come parametri lambda, che chiamano funzioni del ViewModel. Il ViewModel lancia una `coroutine` in `viewModelScope` (≈ uno scope coroutine legato al ciclo di vita del ViewModel — le coroutine vengono cancellate automaticamente quando il ViewModel viene eliminato) per ogni operazione di scrittura.

## Eventi One-Shot con `SharedFlow`

Quando una scrittura produce un esito significativo (errore di validazione, errore di eliminazione), il ViewModel emette un evento su un `MutableSharedFlow`. La schermata lo raccoglie in un `LaunchedEffect` (≈ un blocco side-effect di Compose che esegue una coroutine quando una chiave cambia):

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/screen/VehiclesScreen.kt, lines 82-91
LaunchedEffect(deleteError) {
    deleteError?.collect { error ->
        val message = when (error) {
            DeleteVehicleError.HasRefuels -> errorHasRefuels
            DeleteVehicleError.HasServices -> errorHasServices
            DeleteVehicleError.HasServiceReminders -> errorHasServiceReminders
        }
        snackbarHostState.showSnackbar(message)
    }
}
```

Lo `SharedFlow` non replica nulla (default `replay = 0`), quindi il messaggio di snackbar appare una sola volta e non viene riproposto dopo un cambio di configurazione.

## Flusso dei Dati delle Impostazioni

Le impostazioni seguono un percorso più semplice perché non sono paginate e cambiano raramente:

```
AppSettingsDataStore.settings (Flow<AppSettings>)
    → SettingsViewModel.settings (StateFlow<AppSettings>)
        → MyVehiclesApp (collectAsState)
            → passato come parametro a ogni schermata che ne ha bisogno
```

L'oggetto `AppSettings` viene raccolto nel composable radice `MyVehiclesApp` e passato verso il basso come parametro semplice, così le schermate non dipendono direttamente da `SettingsViewModel`.

## Query Live vs Snapshot

| Pattern | Tipo restituito | Quando usato |
|---------|----------------|--------------|
| Query live paginata | `Flow<PagingData<T>>` | Elenchi principali (veicoli, rifornimenti, servizi, promemoria) |
| Query lista live | `Flow<List<T>>` | Lista completa veicoli per menu a tendina, lista tipi di servizio |
| Query snapshot | `suspend fun → List<T>` | Calcoli di rapporto (one-shot, non live) |
| Aggregato live | `Flow<List<VehicleMaxOdometer>>` | Odometro massimo per veicolo per il progresso dei promemoria |
