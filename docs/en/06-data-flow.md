# 06 — Data Flow

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [07 — UI & Navigation](07-ui-navigation.md) | [08 — ViewModels](08-viewmodels.md)

This chapter traces values across the whole stack — both for reads (database → screen) and writes (user action → database).

## Core Reactive Primitives

Before tracing data, here are the three reactive types used throughout the app:

- `Flow` (≈ a stream of values emitted over time; like a pipe that delivers new data whenever the source changes — similar to RxJava Observable or a JavaScript async iterator).
- `StateFlow` (≈ a live-value container that always holds the latest value and notifies observers when it changes; like a `Flow` that also exposes `.value` for synchronous reads).
- `SharedFlow` (≈ a broadcast channel for one-shot events; unlike `StateFlow` it has no "current value" and is used for events that should be consumed once, such as error notifications).

A `coroutine` (≈ a lightweight concurrent task managed by the Kotlin runtime; it can be paused and resumed without blocking a thread) executes `suspend` (≈ a function that can pause without blocking its thread) operations such as Room queries.

## Read Path: Database → Screen

```mermaid
sequenceDiagram
    participant DB as Room DAO
    participant Repo as Repository
    participant VM as ViewModel
    participant UI as Composable Screen

    DB->>Repo: Flow<PagingData<T>> (via PagingSource)
    Repo->>VM: Flow<PagingData<T>> (Pager.flow)
    VM->>VM: .cachedIn(viewModelScope)
    VM->>UI: LazyPagingItems<T> (collectAsLazyPagingItems)
    UI->>UI: LazyColumn renders visible items
```

1. The DAO returns a `PagingSource` from a `@Query`-annotated method.
2. The repository wraps it in a `Pager` and exposes `Pager.flow`.
3. The ViewModel calls `.cachedIn(viewModelScope)` to cache the `PagingData` across recompositions.
4. The Composable calls `collectAsLazyPagingItems()` to get a `LazyPagingItems` object.
5. A `LazyColumn` renders only visible items.

For non-paged lists (e.g. the vehicle dropdown), the DAO returns `Flow<List<T>>` and the ViewModel converts it to `StateFlow` via `.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())`.

## Filtered Paged List with `flatMapLatest`

Refuels, services, and reminders can be filtered by vehicle. The filter is a `StateFlow<String?>` in the ViewModel. Whenever the filter changes, `flatMapLatest` (≈ a Flow operator that, when a new value arrives, cancels any ongoing downstream collection and starts a new one — so only the latest filter value ever produces results) restarts the paging query:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/ui/viewmodel/VehicleRefuelViewModel.kt, lines 45-47
val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
    .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
    .cachedIn(viewModelScope)
```

When `_vehicleFilter` emits `null`, the repository passes `null` to the DAO and the SQL `WHERE (:vehicleId IS NULL OR vehicle_id = :vehicleId)` clause matches all rows.

```mermaid
flowchart LR
    Filter["_vehicleFilter\nStateFlow<String?>"] -- "flatMapLatest" --> Pager["repository.getAllPaged(vehicleId)"]
    Pager -- "Flow<PagingData>" --> Cache[".cachedIn(viewModelScope)"]
    Cache --> UI["LazyColumn"]
```

## Write Path: User Action → Database

```mermaid
sequenceDiagram
    participant U as User
    participant Screen as Composable Screen
    participant VM as ViewModel
    participant Repo as Repository
    participant DB as Room DAO

    U->>Screen: taps "Save" in dialog
    Screen->>VM: calls onAddRefuel(refuel)
    VM->>VM: validates odometer
    alt odometer too low
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.OdometerTooLow)
    else valid
        VM->>Repo: repository.insert(refuel)  [suspend]
        Repo->>DB: dao.insert(refuel)  [suspend]
        DB-->>Repo: (completes)
        VM->>Screen: _addRefuelResult.emit(SaveRecordResult.Success)
    end
```

Screens never call repositories directly. They receive callbacks (`onAdd`, `onEdit`, `onDelete`) as lambda parameters, which call ViewModel functions. The ViewModel launches a `coroutine` in `viewModelScope` (≈ a coroutine scope tied to the ViewModel's lifecycle — coroutines are cancelled automatically when the ViewModel is cleared) for every write operation.

## One-Shot Events with `SharedFlow`

When a write produces a meaningful outcome (validation failure, delete error), the ViewModel emits an event on a `MutableSharedFlow`. The screen collects it in a `LaunchedEffect` (≈ a Compose side-effect block that runs a coroutine when a key changes):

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

The `SharedFlow` replays nothing (default `replay = 0`), so the snackbar message appears once and is not re-shown after a configuration change.

## Settings Data Flow

Settings follow a simpler path because they are not paged and rarely change:

```
AppSettingsDataStore.settings (Flow<AppSettings>)
    → SettingsViewModel.settings (StateFlow<AppSettings>)
        → MyVehiclesApp (collectAsState)
            → passed as parameter to every screen that needs it
```

The `AppSettings` object is collected at the root `MyVehiclesApp` composable and passed down to screens as a plain parameter, so screens do not depend on `SettingsViewModel` directly.

## Attachments Flow

Attachments follow a different path from the rest of the data because they involve binary file I/O alongside the database. The attachment system applies to both `Vehicle` records and `VehicleService` records.

### Adding an attachment

```mermaid
flowchart LR
    SAF["Storage Access Frame-\nwork picker (GetContent)"]
    VM["AttachmentViewModel\n.add(type, ownerId, collection, uri)"]
    Repo["AttachmentRepository\n(copy file + dao.insert)"]
    FS["filesDir/attachments/\n<uuid>.<ext>"]
    DB["AttachmentDao\nobserveByOwner()"]
    UI["AttachmentsScreen\nFlow<List<Attachment>>"]

    SAF -- "content:// URI" --> VM
    VM -- "Dispatchers.IO" --> Repo
    Repo -- "inputStream → file" --> FS
    Repo -- "dao.insert()" --> DB
    DB -- "Flow<List<Attachment>>" --> UI
```

1. The user taps an "add" button in `AttachmentsScreen`, which launches the system file picker via `ActivityResultContracts.GetContent` (≈ a type-safe contract that starts an Android intent to let the user pick a file and returns its `content://` URI).
2. The URI is passed to `AttachmentViewModel.add`, which launches a coroutine on `Dispatchers.IO` (≈ a coroutine dispatcher optimised for blocking I/O, preventing file operations from blocking the main/UI thread).
3. `AttachmentRepository` copies the file bytes into `filesDir/attachments/` and inserts a row into `AttachmentDao`.
4. `AttachmentsScreen` observes `AttachmentViewModel.observe(type, id)`, which calls `dao.observeByOwner()` returning a live `Flow<List<Attachment>>`. The screen recomposes automatically when the list changes.

### Exporting (saving) an attachment

```mermaid
flowchart LR
    Chip["AttachmentChip\nMoreVert → Save"]
    Screen["AttachmentsScreen\nCreateDocument launcher"]
    VM2["AttachmentViewModel\n.exportTo(att, destUri)"]
    Repo2["AttachmentRepository\n.exportTo(att, dest)"]
    Dest["User-chosen destination\n(Downloads, Drive, …)"]

    Chip -- "onSave(att)" --> Screen
    Screen -- "launch(att.fileName)" --> Screen
    Screen -- "destUri" --> VM2
    VM2 -- "Dispatchers.IO" --> Repo2
    Repo2 -- "outputStream → bytes" --> Dest
```

1. The user taps the `MoreVert` icon on an attachment chip and selects **Save**.
2. `AttachmentsScreen` stores the chosen `Attachment` in `pendingSave` and launches `ActivityResultContracts.CreateDocument("*/*")` (≈ a type-safe contract that opens the system "Save as" dialog and returns a writable `content://` URI for the chosen destination).
3. On URI result, `AttachmentViewModel.exportTo(att, dest)` is called, running on `Dispatchers.IO`.
4. `AttachmentRepository.exportTo` opens an output stream on the destination URI via `ContentResolver.openOutputStream` and copies the stored file bytes into it.

Errors (e.g. I/O failure) are emitted on `AttachmentViewModel.error: SharedFlow<Throwable>` and shown as a snackbar.

## Live vs Snapshot Queries

| Pattern | Return type | When used |
|---------|------------|-----------|
| Paged live query | `Flow<PagingData<T>>` | Main entity lists (vehicles, refuels, services, reminders) |
| Live list query | `Flow<List<T>>` | Full vehicle list for dropdowns, service type list |
| Live attachment list | `Flow<List<Attachment>>` | Attachment list for a single owner record |
| Snapshot query | `suspend fun → List<T>` | Report computations (one-shot, not live) |
| Live aggregate | `Flow<List<VehicleMaxOdometer>>` | Max-odometer per vehicle for reminder progress |
