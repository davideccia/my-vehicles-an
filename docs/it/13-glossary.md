# 13 — Glossario

> Vedi anche: tutti i capitoli.

Termini specifici di Kotlin, Android, Jetpack Compose, Room, Coroutines e del resto dello stack
— spiegati per uno sviluppatore proveniente da un'altra famiglia di linguaggi/framework.

## Linguaggio Kotlin

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| `data class` | Classe il cui scopo principale è contenere valori; il compilatore sintetizza `equals`, `hashCode`, `copy`, `toString`. ≈ record Java, record C#, case class Scala. |
| `sealed class` / `sealed interface` | Tipo con un set chiuso di sottotipi noto a compile-time. Permette al compilatore di verificare l'esaustività dei `when`. ≈ discriminated union, `enum` Rust. |
| `object` (dichiarazione) | Singleton — esattamente un'istanza. Usato per servizi stateless e come case-object di sealed hierarchy. |
| `companion object` | Contesto "statico" della classe. Ospita factory, costanti, l'accesso al singleton (`AppDatabase.getInstance`). |
| `suspend fun` | Funzione che può sospendere la coroutine chiamante; non bloccante. ≈ `async` in C#/JS. |
| `Flow<T>` | Stream asincrono freddo. Il producer parte solo quando un collector si abbona. ≈ `Observable` RxJava, `IObservable<T>`. |
| `StateFlow<T>` | `Flow` caldo che ha sempre un valore corrente e lo replaya ai nuovi subscriber. ≈ `BehaviorSubject`. |
| `SharedFlow<T>` | `Flow` caldo per eventi una tantum; nessun replay di default. ≈ `PublishSubject`. |
| `MutableStateFlow` / `MutableSharedFlow` | Varianti scrivibili tenute `private`; esposte pubblicamente come tipo base read-only. |
| `runCatching { … }` | Try-block che restituisce `Result<T>` invece di lanciare. ≈ `try`/`catch` ridotti a un valore. |
| `by lazy { … }` | Property delegate che computa il valore al primo accesso e lo cacha. |
| `by` (delegate) | Sintassi di delegation generica — il lato destro gestisce get/set. Usata da `preferencesDataStore`, `rememberSaveable`, … |
| `::method` | *Function reference* — method handle passabile come valore `() -> Unit`. |
| `?` dopo un tipo | Marca il tipo come nullable (es. `String?` può contenere `null`). |
| `when (x) { … }` | Switch con pattern matching. Esaustivo se usato come espressione su tipi sealed. |
| `value?.let { it }` | "Se non null, esegui questo blocco con `it` legato al valore." Combina null-check e binding scoped. |

## Coroutine

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| Coroutine | Computazione sospendibile, molto più leggera di un thread. Tante coroutine condividono un singolo thread. |
| `viewModelScope` | `CoroutineScope` legato al ciclo di vita del ViewModel; cancella le sue coroutine quando il VM viene distrutto. |
| `Dispatchers.IO` | Pool di thread adatto a I/O bloccante (rete, disco). Le coroutine non bloccano il main. |
| `flatMapLatest` | Quando la sorgente emette un nuovo valore, cancella il `Flow` downstream precedente e si abbona al nuovo. |
| `combine` | Combina i valori più recenti di più `Flow` in uno. |
| `stateIn(scope, started, initial)` | Converte un `Flow` freddo in `StateFlow` caldo condiviso fra collector. |

## Android & lifecycle

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| `Activity` | Punto d'ingresso gestito dall'OS; più o meno "una finestra". `MainActivity` è l'unica qui. |
| `Application` | Oggetto a livello di processo passato al costruttore di `AndroidViewModel`; sopravvive a qualsiasi Activity. |
| `Context` | Handle all'ambiente di app/Activity per accedere ai servizi di sistema e alle risorse. |
| `AndroidViewModel` | ViewModel che ha accesso al `Application` context. |
| `LocaleManager` | API Android 13+ per impostare locale per-app senza riavviare l'OS. |
| `LocaleList` | Lista ordinata delle lingue preferite supportate. |
| `BuildConfig` | Classe auto-generata a build-time; espone `VERSION_NAME`, `DEBUG`, … |
| `R.string.foo` / `R.drawable.bar` | Riferimenti tipo-safe alle risorse in `app/src/main/res/`. |
| `@StringRes` / `@DrawableRes` | Annotation lint che vincolano un `Int` a essere un ID di risorsa. |

## Jetpack Compose

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| Composable | `@Composable fun` che emette UI quando chiamata da un altro Composable. ≈ component funzionale React. |
| `setContent { … }` | Monta l'albero Compose come content dell'Activity. |
| `remember { … }` | Cache di un valore fra ricomposizioni. ≈ `useMemo`. |
| `rememberSaveable { … }` | Come `remember`, ma persistito attraverso i cambi di configurazione via `Bundle`. |
| `mutableStateOf(x)` | Holder reattivo; leggerlo in un Composable lo abbona ai cambi. |
| `LaunchedEffect(key) { … }` | Esegue una coroutine quando `key` cambia (e una volta alla prima composizione). ≈ `useEffect([key])`. |
| `collectAsState()` | Si abbona a uno `StateFlow`/`Flow` da un Composable, restituendo `State<T>`. |
| `collectAsLazyPagingItems()` | Stessa idea ma per `Flow<PagingData<T>>`; restituisce `LazyPagingItems<T>` consumabile da `LazyColumn`. |
| `LazyColumn` / `LazyRow` | Lista in stile Recycler. ≈ lista virtualizzata React. |
| `NavigationSuiteScaffold` | Scaffold Material 3 che sceglie automaticamente bottom bar / nav rail / drawer in base alla dimensione. |
| `viewModel()` | Helper Composable che restituisce il ViewModel scoped al più vicino `ViewModelStoreOwner`. |
| `Modifier` | Catena immutabile di istruzioni di layout/visual applicate a un Composable. |

## Room (persistenza)

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| `@Entity` | Dichiara una classe come riga di una tabella SQLite. |
| `@Dao` | Marca un'interfaccia che Room implementa con binding SQL generati. |
| `@Query("…")` | SQL scritta a mano con validazione a compile-time. |
| `@TypeConverter` | Metodo che converte fra un tipo Kotlin non nativo Room e un tipo SQL primitivo. |
| `PagingSource<Int, T>` | Sorgente per Paging 3; carica le pagine on-demand. |
| `withTransaction { … }` | Esegue un blocco di coroutine dentro una transazione SQLite. |
| Migration `(N, N+1)` | Blocco di `db.execSQL(...)` che descrive come aggiornare lo schema dalla versione N a N+1. |
| KSP | Kotlin Symbol Processing — plugin del compilatore che esegue l'annotation processor di Room a build-time. |

## Paging 3

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| `Pager` | Builder che incarta una factory di `PagingSource` ed espone un `Flow<PagingData<T>>`. |
| `PagingConfig(pageSize, …)` | Parametri di prefetch e dimensione pagina. |
| `PagingData<T>` | Sequenza di pagine caricate lazy. Non è una lista — va collezionata in `LazyPagingItems`. |
| `cachedIn(scope)` | Mantiene vive le pagine caricate fra le ri-collezioni dentro `scope`. |

## Networking

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| Retrofit | Client HTTP tipato — dichiari gli endpoint come `interface`, ti viene generata l'implementazione. |
| OkHttp | Trasporto HTTP sotto a Retrofit; supporta interceptor. |
| Interceptor | Funzione che vede e può riscrivere ogni request/response (qui per iniettare `x-api-key`). |
| Gson | Mapper JSON ⇆ oggetti Java/Kotlin. Customizzato qui con un adapter per `LocalDate`. |
| `Response<T>` | Wrapper Retrofit che espone status HTTP + body parsato, senza lanciare su non-2xx. |

## DataStore

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| DataStore Preferences | Storage moderno key-value basato su Protocol Buffers; transazionale, osservabile come `Flow`. |
| `preferencesDataStore(name)` | Property delegate che crea un `DataStore<Preferences>` per `Context`. |
| `intPreferencesKey(name)` ecc. | Chiavi tipate per leggere/scrivere valori. |

## Theming

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| Material 3 | Ultimo sistema Material Design (Material You). |
| `colorSeed` | Singolo colore da cui si deriva una palette Material 3 completa. |
| material-kolor | Libreria di terze parti che fa la derivazione seed → palette. |

## Build

| Termine | Significato in linguaggio piano |
|---------|--------------------------------|
| Gradle | Build tool del mondo JVM usato dai progetti Android. |
| Catalogo versioni (`libs.versions.toml`) | Dichiarazioni centralizzate, nominate, di coordinate e versioni di dipendenze. |
| AGP (Android Gradle Plugin) | Plugin che insegna a Gradle a buildare app Android. |
| BOM (Bill of Materials) | Pseudo-artifact che pinata un set coerente di versioni per librerie correlate (usato per Compose). |
