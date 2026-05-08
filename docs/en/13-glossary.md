# 13 — Glossary

> See also: all chapters.

Terms specific to Kotlin, Android, Jetpack Compose, Room, Coroutines, and the rest of the stack —
explained for a developer who has worked with another language/framework family.

## Kotlin language

| Term | Plain-language meaning |
|------|------------------------|
| `data class` | A class whose primary role is to hold values; the compiler synthesises `equals`, `hashCode`, `copy`, `toString`. ≈ Java record, C# record, Scala case class. |
| `sealed class` / `sealed interface` | A type with a closed set of subtypes known at compile time. Lets the compiler verify exhaustive `when` branches. ≈ discriminated union, Rust `enum`. |
| `object` (declaration) | A singleton — there is exactly one instance. Used for stateless services and as case-objects of sealed hierarchies. |
| `companion object` | A class's static-like context. Holds factories, constants, the singleton accessor (`AppDatabase.getInstance`). |
| `suspend fun` | A function that may suspend the calling coroutine until it has work to return; non-blocking. ≈ `async` in C#/JS. |
| `Flow<T>` | Cold async stream of values. Producers are suspended until a collector subscribes. ≈ RxJava `Observable`, `IObservable<T>`. |
| `StateFlow<T>` | Hot `Flow` that always holds the latest value and replays it to new subscribers. ≈ RxJava `BehaviorSubject`. |
| `SharedFlow<T>` | Hot `Flow` for one-shot events; no replay by default. ≈ `PublishSubject`. |
| `MutableStateFlow` / `MutableSharedFlow` | Writable variants kept `private`; exposed publicly via the read-only base type. |
| `runCatching { … }` | Try-block that returns `Result<T>` instead of throwing. ≈ `try`/`catch` flattened into a value. |
| `by lazy { … }` | Property delegate that computes the value on first access and caches it. |
| `by` (delegate) | General delegation syntax — the right-hand side handles get/set. Used by `preferencesDataStore`, `rememberSaveable`, etc. |
| `::method` | A *function reference* — a method handle that can be passed as a `() -> Unit` value. |
| `?` after a type | Marks the type as nullable (e.g. `String?` may hold `null`). |
| `when (x) { … }` | Pattern-matching switch. Exhaustive when used as an expression with sealed types. |
| `value?.let { it }` | "If non-null, run this block with `it` bound to the value." Combines a null check and a scoped binding. |

## Coroutines

| Term | Plain-language meaning |
|------|------------------------|
| Coroutine | A suspendable computation, much lighter than a thread. Many coroutines can share a single thread. |
| `viewModelScope` | A `CoroutineScope` tied to the ViewModel's lifecycle; cancels its coroutines when the VM is cleared. |
| `Dispatchers.IO` | A pool of threads suitable for blocking I/O (network, disk). Coroutines launched on it don't block the main thread. |
| `flatMapLatest` | When the source emits a new value, cancel the previous downstream `Flow` and switch to the new one. |
| `combine` | Combine the latest values of multiple `Flow`s into one. |
| `stateIn(scope, started, initial)` | Convert a cold `Flow` into a hot `StateFlow` shared across collectors. |

## Android & lifecycle

| Term | Plain-language meaning |
|------|------------------------|
| `Activity` | The OS-managed entry point of the app; roughly "a window". `MainActivity` is the only one here. |
| `Application` | Process-scoped object passed to `AndroidViewModel` constructors; outlives any Activity. |
| `Context` | Handle to the app/Activity environment used to access system services and resources. |
| `AndroidViewModel` | A ViewModel that has access to the `Application` context. |
| `LocaleManager` | Android 13+ API to set per-app locales without restarting the OS. |
| `LocaleList` | An ordered preference list of locales the app supports. |
| `BuildConfig` | Class auto-generated at build time; exposes `VERSION_NAME`, `DEBUG`, etc. |
| `R.string.foo` / `R.drawable.bar` | Type-safe references to resources in `app/src/main/res/`. |
| `@StringRes` / `@DrawableRes` | Lint annotations that constrain an `Int` to be a string/drawable resource ID. |

## Jetpack Compose

| Term | Plain-language meaning |
|------|------------------------|
| Composable | A `@Composable fun` that emits UI when called from another Composable. ≈ a React function component. |
| `setContent { … }` | Mounts a Compose tree as the Activity's content. |
| `remember { … }` | Cache a value across recompositions. ≈ `useMemo`. |
| `rememberSaveable { … }` | Like `remember`, but also persisted across configuration changes via `Bundle`. |
| `mutableStateOf(x)` | A reactive holder; reading it inside a Composable subscribes to changes. |
| `LaunchedEffect(key) { … }` | Runs a coroutine when the key changes (and once on first composition). ≈ `useEffect([key])`. |
| `collectAsState()` | Subscribes to a `StateFlow` / `Flow` from a Composable, returning a `State<T>`. |
| `collectAsLazyPagingItems()` | Same idea but for `Flow<PagingData<T>>`; returns a `LazyPagingItems<T>` consumable by `LazyColumn`. |
| `LazyColumn` / `LazyRow` | Recycler-style Compose list. ≈ React virtualised list. |
| `NavigationSuiteScaffold` | Material 3 scaffold that auto-picks bottom bar / nav rail / drawer based on screen size. |
| `viewModel()` | Composable helper that returns the ViewModel scoped to the nearest `ViewModelStoreOwner`. |
| `Modifier` | Immutable chain of layout/visual instructions applied to a Composable. |

## Room (persistence)

| Term | Plain-language meaning |
|------|------------------------|
| `@Entity` | Declares a class to be a row of a SQLite table. |
| `@Dao` | Marks an interface whose methods Room implements with generated SQL bindings. |
| `@Query("…")` | Hand-written SQL with compile-time validation. |
| `@TypeConverter` | A method that converts between a Kotlin type Room doesn't natively support and a primitive SQL type. |
| `PagingSource<Int, T>` | Source-of-truth for Paging 3; loads pages on demand. |
| `withTransaction { … }` | Runs a coroutine block inside a single SQLite transaction. |
| Migration `(N, N+1)` | A blob of `db.execSQL(...)` describing how to upgrade the schema from version N to N+1. |
| KSP | Kotlin Symbol Processing — compiler plugin that runs Room's annotation processor at build time. |

## Paging 3

| Term | Plain-language meaning |
|------|------------------------|
| `Pager` | Builder that wraps a `PagingSource` factory and exposes a `Flow<PagingData<T>>`. |
| `PagingConfig(pageSize, …)` | Knobs that control prefetch and page size. |
| `PagingData<T>` | A sequence of pages, lazily loaded. Not a list — must be collected into a `LazyPagingItems`. |
| `cachedIn(scope)` | Keeps loaded pages alive across re-collection within `scope`. |

## Networking

| Term | Plain-language meaning |
|------|------------------------|
| Retrofit | Typed HTTP client — declare endpoints as a `interface`, get a generated implementation. |
| OkHttp | Underlying HTTP transport used by Retrofit; supports interceptors. |
| Interceptor | A function that sees and may rewrite every request/response (here, to inject `x-api-key`). |
| Gson | JSON ⇆ Java/Kotlin object mapper. Customised here with a `LocalDate` adapter. |
| `Response<T>` | Retrofit wrapper exposing HTTP status + parsed body, instead of throwing on non-2xx. |

## DataStore

| Term | Plain-language meaning |
|------|------------------------|
| DataStore Preferences | Modern key-value preferences storage backed by Protocol Buffers; transactional, observable as a `Flow`. |
| `preferencesDataStore(name)` | Property delegate that creates a `DataStore<Preferences>` per `Context`. |
| `intPreferencesKey(name)` etc. | Typed keys used to read/write values. |

## Theming

| Term | Plain-language meaning |
|------|------------------------|
| Material 3 | Latest Material Design system (a.k.a. Material You). |
| `colorSeed` | A single colour from which a full Material 3 palette is derived. |
| material-kolor | Third-party library that performs the seed → palette derivation. |

## Build

| Term | Plain-language meaning |
|------|------------------------|
| Gradle | JVM-world build tool used by Android projects. |
| Version catalogue (`libs.versions.toml`) | Centralised, named declarations of dependency coordinates and versions. |
| AGP (Android Gradle Plugin) | The plugin that teaches Gradle how to build Android apps. |
| BOM (Bill of Materials) | A pseudo-artifact pinning a coherent set of versions for related libraries (used for Compose). |
