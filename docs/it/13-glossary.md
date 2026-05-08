# 13 — Glossario

> Vedi anche: tutti i capitoli.

Termini specifici di Kotlin, Android, Jetpack Compose, Room, coroutine e del resto dello stack —
spiegati per uno sviluppatore che proviene da un'altra famiglia di linguaggi/framework.

## Linguaggio Kotlin

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| `data class` | Classe pensata per trasportare valori; il compilatore genera `equals`, `hashCode`, `copy`, `toString`. Equivale ai record di Java/C# o alle case class di Scala. |
| `sealed class` / `sealed interface` | Tipo con un insieme chiuso di sottotipi noti già a compile time. Permette al compilatore di verificare che un `when` copra tutti i casi. Concetto vicino alle discriminated union o agli `enum` di Rust. |
| `object` (dichiarazione) | Singleton: esiste una sola istanza. Usato per servizi senza stato e come case-object delle gerarchie sealed. |
| `companion object` | Contesto "quasi statico" di una classe. Ospita factory, costanti e l'accessor del singleton (`AppDatabase.getInstance`). |
| `suspend fun` | Funzione che può sospendere la coroutine chiamante finché non ha un risultato; non bloccante. Concettualmente come l'`async` di C#/JS. |
| `Flow<T>` | Stream asincrono "freddo" di valori. I producer restano sospesi finché un collector non si iscrive. Affine a `Observable` di RxJava o `IObservable<T>`. |
| `StateFlow<T>` | `Flow` "caldo" che mantiene sempre l'ultimo valore e lo replica ai nuovi subscriber. Affine al `BehaviorSubject` di RxJava. |
| `SharedFlow<T>` | `Flow` "caldo" per eventi one-shot; per default senza replay. Affine a `PublishSubject`. |
| `MutableStateFlow` / `MutableSharedFlow` | Varianti scrivibili: tenute `private` ed esposte all'esterno solo come base type in sola lettura. |
| `runCatching { … }` | Blocco che restituisce un `Result<T>` invece di lanciare. Una specie di `try`/`catch` ridotto a un valore. |
| `by lazy { … }` | Property delegate che calcola il valore al primo accesso e poi lo memorizza. |
| `by` (delegate) | Sintassi generale di delega: l'oggetto a destra gestisce get/set. Usata da `preferencesDataStore`, `rememberSaveable`, ecc. |
| `::method` | *Function reference*: un riferimento a metodo che si può passare in giro come valore `() -> Unit`. |
| `?` dopo un tipo | Marca il tipo come nullable (es. `String?` può contenere `null`). |
| `when (x) { … }` | Costrutto di pattern matching. Quando lo si usa come espressione su tipi sealed, deve coprire tutti i casi. |
| `value?.let { it }` | "Se non è null, esegui questo blocco con `it` legato al valore". Combina null check e binding locale. |

## Coroutine

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| Coroutine | Computazione sospendibile, molto più leggera di un thread. Tante coroutine possono condividere lo stesso thread. |
| `viewModelScope` | `CoroutineScope` legato al ciclo di vita del ViewModel: cancella le sue coroutine quando il VM viene scartato. |
| `Dispatchers.IO` | Pool di thread adatto a I/O bloccante (rete, disco). Le coroutine eseguite qui non bloccano il main thread. |
| `flatMapLatest` | Quando la sorgente emette un nuovo valore, annulla il `Flow` a valle precedente e passa al nuovo. |
| `combine` | Combina i valori più recenti di più `Flow` in uno solo. |
| `stateIn(scope, started, initial)` | Trasforma un `Flow` "freddo" in uno `StateFlow` "caldo" condiviso fra collector. |

## Android e ciclo di vita

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| `Activity` | Punto d'ingresso dell'app gestito dall'OS; in pratica "una finestra". Qui c'è solo `MainActivity`. |
| `Application` | Oggetto a livello di processo passato ai costruttori `AndroidViewModel`; sopravvive a qualunque Activity. |
| `Context` | Maniglia all'ambiente dell'app/Activity, usata per accedere a servizi di sistema e risorse. |
| `AndroidViewModel` | ViewModel che ha accesso al `Context` dell'`Application`. |
| `LocaleManager` | API Android 13+ per impostare le lingue per singola app senza riavviare il sistema. |
| `LocaleList` | Lista ordinata di preferenza delle lingue supportate dall'app. |
| `BuildConfig` | Classe generata a build-time; espone `VERSION_NAME`, `DEBUG`, ecc. |
| `R.string.foo` / `R.drawable.bar` | Riferimenti type-safe alle risorse in `app/src/main/res/`. |
| `@StringRes` / `@DrawableRes` | Annotazioni di lint che vincolano un `Int` a essere l'ID di una risorsa string/drawable. |

## Jetpack Compose

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| Composable | Una `@Composable fun` che, chiamata da un'altra Composable, emette UI. Affine a un function component di React. |
| `setContent { … }` | Monta un albero Compose come contenuto dell'Activity. |
| `remember { … }` | Memorizza un valore attraverso le ricomposizioni. Affine a `useMemo`. |
| `rememberSaveable { … }` | Come `remember`, ma persistente anche attraverso i configuration change tramite `Bundle`. |
| `mutableStateOf(x)` | Contenitore reattivo: leggerlo dentro una Composable iscrive quella Composable ai suoi cambiamenti. |
| `LaunchedEffect(key) { … }` | Esegue una coroutine al cambio della key (e una prima volta alla prima composizione). Affine a `useEffect([key])`. |
| `collectAsState()` | Da una Composable iscrive a uno `StateFlow` / `Flow` restituendo uno `State<T>`. |
| `collectAsLazyPagingItems()` | Stesso concetto, ma per `Flow<PagingData<T>>`; restituisce un `LazyPagingItems<T>` consumabile da `LazyColumn`. |
| `LazyColumn` / `LazyRow` | Lista in stile recycler per Compose. Affine a una virtualised list di React. |
| `NavigationSuiteScaffold` | Scaffold Material 3 che sceglie automaticamente bottom bar, nav rail o drawer in base alla dimensione dello schermo. |
| `viewModel()` | Helper Composable che restituisce il ViewModel associato al `ViewModelStoreOwner` più vicino. |
| `Modifier` | Catena immutabile di istruzioni di layout/visuali applicate a una Composable. |

## Room (persistenza)

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| `@Entity` | Dichiara che una classe rappresenta una riga di una tabella SQLite. |
| `@Dao` | Marca un'interfaccia le cui funzioni vengono implementate da Room con bind SQL generati. |
| `@Query("…")` | SQL scritto a mano con validazione a compile time. |
| `@TypeConverter` | Metodo che converte fra un tipo Kotlin non gestito nativamente da Room e un tipo SQL primitivo. |
| `PagingSource<Int, T>` | Fonte di verità per Paging 3; carica le pagine on demand. |
| `withTransaction { … }` | Esegue un blocco di coroutine all'interno di una singola transazione SQLite. |
| Migration `(N, N+1)` | Un blocco di `db.execSQL(...)` che descrive come passare dallo schema versione N a N+1. |
| KSP | Kotlin Symbol Processing: plugin del compilatore che esegue a build-time l'annotation processor di Room. |

## Paging 3

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| `Pager` | Builder che incapsula una factory di `PagingSource` ed espone un `Flow<PagingData<T>>`. |
| `PagingConfig(pageSize, …)` | Parametri che regolano prefetch e dimensione della pagina. |
| `PagingData<T>` | Sequenza di pagine caricate in modo lazy. Non è una lista: va raccolta in un `LazyPagingItems`. |
| `cachedIn(scope)` | Mantiene in vita le pagine già caricate attraverso più collezioni nello stesso `scope`. |

## Networking

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| Retrofit | Client HTTP tipizzato: si dichiarano gli endpoint come `interface` e si ottiene un'implementazione generata. |
| OkHttp | Trasporto HTTP sottostante usato da Retrofit; supporta gli interceptor. |
| Interceptor | Funzione che vede e può riscrivere ogni request/response (qui per iniettare l'`x-api-key`). |
| Gson | Mapper JSON ⇆ oggetti Java/Kotlin. Personalizzato qui con un adapter per `LocalDate`. |
| `Response<T>` | Wrapper di Retrofit che espone status HTTP e body parsato, invece di lanciare un'eccezione sul non-2xx. |

## DataStore

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| DataStore Preferences | Storage moderno chiave-valore basato su Protocol Buffers; transazionale e osservabile come `Flow`. |
| `preferencesDataStore(name)` | Property delegate che crea un `DataStore<Preferences>` per ciascun `Context`. |
| `intPreferencesKey(name)` ecc. | Chiavi tipizzate usate per leggere e scrivere i valori. |

## Theming

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| Material 3 | Versione più recente del design system Material (alias Material You). |
| `colorSeed` | Singolo colore da cui viene derivata l'intera palette Material 3. |
| material-kolor | Libreria di terze parti che esegue la derivazione seed → palette. |

## Build

| Termine | Significato in parole semplici |
|---------|-------------------------------|
| Gradle | Tool di build del mondo JVM, usato dai progetti Android. |
| Version catalogue (`libs.versions.toml`) | Dichiarazione centralizzata e nominata di coordinate e versioni delle dipendenze. |
| AGP (Android Gradle Plugin) | Plugin che insegna a Gradle come compilare app Android. |
| BOM (Bill of Materials) | Pseudo-artefatto che fissa un set coerente di versioni per librerie collegate (qui usato per Compose). |
