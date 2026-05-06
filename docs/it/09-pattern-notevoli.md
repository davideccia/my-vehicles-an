# 09 — Pattern notevoli, convenzioni e scelte architetturali

> Vedi anche: [01 — Panoramica](01-panoramica.md), [05 — ViewModel](05-viewmodels.md), [06 — Repository](06-repository-datasource.md).

Questo capitolo raccoglie le **scelte ricorrenti** e i pattern visibili nel codice. Sono presentate non come "best practice in astratto", ma come decisioni effettivamente applicate in `MyVehicles`.

## 1. MVVM senza DI framework

Il progetto adotta MVVM ma rinuncia volontariamente a Hilt/Koin/Dagger. Il prezzo è una piccola duplicazione (`AppDatabase.getInstance(app).vehicleDao()` ripetuto in più ViewModel); il guadagno è build time, semplicità e nessuna dipendenza aggiuntiva.

**Esempio**: `VehicleViewModel.kt:29-32`

```kotlin
private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
private val refuelRepository =
    VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
private val serviceRepository =
    VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
private val serviceReminderRepository =
    VehicleServiceReminderRepository(AppDatabase.getInstance(app).vehicleServiceReminderDao())
```

## 2. Singleton manuale per il database

`AppDatabase` è un singleton con **double-checked locking**:

```kotlin
@Volatile private var instance: AppDatabase? = null
fun getInstance(context: Context): AppDatabase =
    instance ?: synchronized(this) { instance ?: build().also { instance = it } }
```

Pattern classico per evitare di avere più istanze di Room sotto carico concorrente.

## 3. ViewModel costruiti **una sola volta** in `MyVehiclesApp`

In `MainActivity.kt`, il Composable radice riceve tutti i ViewModel come parametri default (`= viewModel()`), quindi gli Screen non devono ricavarli autonomamente. Questo ha tre effetti:

- l'albero dei Composable resta **stateless** rispetto al ViewModel (più facile da preview e testare);
- gli Screen sono riutilizzabili in contesti diversi (es. test, anteprime con `flowOf` finte);
- esiste un solo punto di sincronizzazione tra UI e dati: `MyVehiclesApp`.

## 4. Unidirectional Data Flow integrale

Ogni `Screen*` riceve **dati + callback** e non chiama mai i ViewModel direttamente (eccezione: `SettingsScreen`, per la complessità del flusso backup/restore).

Esempio canonico: `MainActivity.kt:114-120`:

```kotlin
AppDestinations.VEHICLES -> VehiclesScreen(
    vehicles      = vehicles,
    onAddVehicle  = vehicleViewModel::addVehicle,
    onEditVehicle = vehicleViewModel::editVehicle,
    onDeleteVehicle = vehicleViewModel::deleteVehicle,
    deleteError   = vehicleViewModel.deleteError
)
```

## 5. Sealed class / sealed interface per stati multi-step

Le UI complesse (backup, restore, validazione contachilometri, eliminazione veicolo) modellano lo stato come `sealed`:

| Tipo | File | Dominio |
|------|------|---------|
| `DeleteVehicleError` | `VehicleViewModel.kt` | impossibilità di cancellare un veicolo |
| `SaveRecordResult` | `SaveRecordResult.kt` | risultato di `addRefuel`/`addService` |
| `PingState` | `SettingsViewModel.kt` | esito ping HTTP |
| `BackupState`, `BackupStep`, `BackupStepStatus` | `SettingsViewModel.kt` | progresso multi-step backup |
| `RestoreState`, `RestoreStep` | `SettingsViewModel.kt` | progresso multi-step restore |

Il pattern garantisce esaustività con `when` e una mappatura UI deterministica.

## 6. `StateFlow` vs `SharedFlow`

Convenzione applicata uniformemente:

- **`StateFlow`** — stato persistente leggibile in qualunque momento (lista, settings, filtro, fase di un'operazione).
- **`SharedFlow`** — eventi una-tantum che la UI deve consumare (snackbar, dialog, navigazione condizionale): `deleteError`, `addRefuelResult`, `addServiceResult`.

I `SharedFlow` sono privati come `MutableSharedFlow` e esposti read-only. Gli Screen li consumano con `LaunchedEffect(flow) { flow.collect { … } }`.

## 7. `flatMapLatest` per filtraggio dinamico delle liste paginate

Pattern ripetuto in `VehicleRefuelViewModel`, `VehicleServiceViewModel`, `VehicleServiceReminderViewModel`:

```kotlin
val items: Flow<PagingData<T>> = _vehicleFilter
    .flatMapLatest { vid -> repository.getAllPaged(vid) }
    .cachedIn(viewModelScope)
```

Quando l'utente cambia veicolo nel dropdown, il `Pager` viene ricreato e la lista riparte. `cachedIn(viewModelScope)` evita ricomposizioni inutili tra cambi di configurazione.

## 8. `WhileSubscribed(5000)` per risparmiare risorse

Per gli stream non paginati (`allVehicles`, `serviceTypes`, le aggregazioni dei reminder) si usa:

```kotlin
.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), defaultValue)
```

I 5 secondi di tolleranza lasciano viva la sottoscrizione durante una rotazione, evitando un nuovo round-trip a Room.

`SettingsViewModel.settings` invece usa `SharingStarted.Eagerly` perché serve immediatamente in `MainActivity` per `MyVehiclesTheme(colorSeed)` e `LocaleManager`.

## 9. ID stringa = UUID generato lato app

Tutte le entity hanno `@PrimaryKey val id: String`. La generazione avviene a livello UI (vedi i Form Dialog) o nei seed via `UUID.randomUUID().toString()`. Conseguenze:

- gli `id` sono **stabili** anche se l'entry viene esportata e re-importata;
- non c'è dipendenza da auto-increment SQLite, quindi la sincronizzazione cross-device sul backup HTTP non genera collisioni;
- il prezzo è una chiave primaria più costosa da indicizzare rispetto a `INTEGER`.

## 10. `LocalDate` come tipo di dominio

Tutte le date (acquisto veicolo, data rifornimento, data servizio) sono `java.time.LocalDate`, **non** `Long` o `Date`. La conversione è demandata a:

- **Room**: `VehicleTypeConverters` (epoch day);
- **Gson**: `JsonSerializer/JsonDeserializer` registrati in `BackupRepository.buildService`.

Vantaggio: la logica applicativa (es. `formatDate(date)`) tratta date senza preoccuparsi del formato di trasporto.

## 11. Estensioni "puro stile Kotlin" per l'i18n di formato

`AppSettings.formatDate(date)` e `AppSettings.currencySymbol()` sono estensioni *top-level* su `AppSettings`. Vengono importate negli Screen che le usano (`import com.davideccia.myvehicles.data.formatDate`). Soluzione zero-overhead, niente `Formatter` injection.

## 12. Validazione "domain-aware" del contachilometri

`VehicleRefuelViewModel.maxOdometerForVehicle` e `VehicleServiceViewModel.maxOdometerForVehicle` cercano il massimo storico **considerando tutte e tre le fonti**:

```kotlin
listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
```

Se un utente registra un servizio a 50 000 km, non potrà successivamente inserire un rifornimento a 49 000 km, e viceversa. Senza questa intersezione la regola sarebbe falsificabile alternando refuel e service.

## 13. Cancellazione veicolo: regola di integrità senza FK

Niente `@ForeignKey` Room — la consistenza è enforced lato app. `VehicleViewModel.deleteVehicle` interroga i tre repository correlati (`countByVehicleId`) prima di permettere `delete`. La UI riceve un `SharedFlow<DeleteVehicleError>` con tre casi, ciascuno mappato a una stringa localizzata.

## 14. Backup HTTP: client Retrofit ricreato a ogni operazione

`BackupRepository.buildService(baseUrl)` è chiamato **dentro** `ping`, `backup`, `restore`. Pro: l'utente può cambiare l'URL nelle Settings e l'effetto è immediato. Contro: piccolo overhead di costruzione (trascurabile rispetto al round-trip di rete).

## 15. Restore: cancellazione + import in **`db.withTransaction`**

`BackupRepository.restore`:

```kotlin
db.withTransaction {
    deleteAll(reminders → services → refuels → vehicles → types)
    insertAll(types → vehicles → refuels → services → reminders)
}
```

Atomicità garantita: o tutto viene rimpiazzato o nulla cambia. L'ordine di cancellazione/inserimento rispetta i riferimenti logici (un *reminder* dipende da *vehicle* + *service_type*, ecc.).

## 16. Versioning del payload via `BuildConfig.VERSION_NAME`

Il client invia `version = BuildConfig.VERSION_NAME` (`"1.1.0"`). Se il server risponde 409, il `BackupRepository` traduce l'errore in `Exception("Versione payload non compatibile con il server")` che la UI mostra come step in errore. Il meccanismo permette al backend di rifiutare client troppo vecchi/nuovi senza ambiguità.

## 17. Theming dinamico opzionale

`MyVehiclesTheme(colorSeed)`:

- se `colorSeed != null`, usa `material-kolor` `dynamicColorScheme(seedColor, isDark, isAmoled = false)` — coerente cross-API e perfettamente Material You-compliant;
- altrimenti adotta `dynamicLight/DarkColorScheme(context)` (Material You del sistema, disponibile su API ≥ 31).

## 18. Cambio lingua via `LocaleManager`

`MainActivity.kt:72-79` lancia un `LaunchedEffect(settings.locale)` che imposta `LocaleManager.applicationLocales` direttamente. Con `minSdk = 35` questa API è sempre disponibile — niente AppCompat-delegate, niente file `locales_config` (anche se può comunque essere presente nel manifest/risorse).

## 19. `IconRegistry` come catalogo "stable key → ImageVector"

I tipi di servizio salvano `icon: String` come chiave indipendente dalla classe Compose (`mdi-car-wrench`, `mdi-oil`, …). `iconVectorForKey(key)` (in `ui/dialog/IconRegistry.kt`) traduce la stringa in `ImageVector`. Vantaggi:

- l'utente può aggiungere icone senza coinvolgere stringhe specifiche di Compose;
- il payload di backup è leggibile (la chiave non cambia tra build);
- aggiornamenti delle Material Icons non rompono i dati esistenti.

## 20. Costruttori `@VisibleForTesting` per iniettare fake

`VehicleRefuelViewModel` e `VehicleServiceViewModel` espongono un costruttore `internal` annotato `@VisibleForTesting` che permette ai test instrumented (`androidTest`) di rimpiazzare i repository con fake DAO. Il costruttore primario rimane "production-only" (`AppDatabase.getInstance(app)`).

## 21. Test in tre livelli

| Tipo | Cartella | Strumenti |
|------|----------|-----------|
| Unit JVM | `src/test/.../data/repository/` | JUnit 4, `kotlinx-coroutines-test`, fake DAO |
| Instrumented DAO | `src/androidTest/.../data/local/dao/` | `Room.inMemoryDatabaseBuilder` |
| Instrumented UI | `src/androidTest/.../ui/{dialog,screen}/` | `compose.ui.test`, `createComposeRule` |
| Instrumented ViewModel | `src/androidTest/.../ui/viewmodel/` | DAO fake + costruttore `@VisibleForTesting` |

## 22. Convenzioni di naming

- **Tabelle Room**: nome plurale, snake_case (`vehicles`, `vehicle_refuels`, `vehicle_service_types`, …).
- **Colonne**: `@ColumnInfo(name = "snake_case")` quando differiscono dal nome Kotlin camelCase.
- **DAO**: una `interface` per entity, suffisso `Dao`.
- **Repository**: una `class` per dominio, suffisso `Repository`. Stesso suffisso ma per funzione cross-tabella: `BackupRepository`.
- **ViewModel**: `<Dominio>ViewModel` ed estende `AndroidViewModel`.
- **Screen Composable**: nome al plurale per le liste (`VehiclesScreen`, `VehicleRefuelsScreen`).

## 23. Dialog autonomi e riusabili

Ogni form (`VehicleFormDialog`, `VehicleRefuelFormDialog`, `VehicleServiceFormDialog`, …) accetta un'**entity nullable** (`null` ⇒ creazione, non-null ⇒ modifica). La gestione dello stato del form è interna al Composable (`rememberSaveable`) — il chiamante riceve un `onSubmit(updatedEntity)` e un `onDismiss()`.

## 25. Splash screen via AndroidX `Theme.SplashScreen`

L'app usa l'AndroidX SplashScreen API (`androidx-core-splashscreen 1.0.1`) invece di una `Activity`
personalizzata o di una launch screen con `Drawable`:

```kotlin
// MainActivity.onCreate (prima di super)
installSplashScreen()
```

Il tema dell'activity (`AndroidManifest.xml`) è impostato a `Theme.MyVehicles.SplashScreen`, che:

1. eredita `Theme.SplashScreen` (fornisce gli attributi della finestra di splash);
2. imposta `windowSplashScreenAnimatedIcon` (icona in primo piano) e `windowSplashScreenIconBackgroundColor`;
3. dichiara `postSplashScreenTheme = @style/Theme.MyVehicles`, applicato quando `installSplashScreen()` rimuove la finestra di splash.

Questo pattern mantiene la logica di avvio dentro `MainActivity` ed evita una `SplashActivity` separata.

## 24. `BuildConfig` abilitato volutamente

`buildFeatures.buildConfig = true` non è il default in Android Gradle Plugin 8+. Il progetto lo abilita perché:

- `BackupRepository` usa `BuildConfig.VERSION_NAME`;
- `SettingsScreen` mostra la versione dell'app all'utente.

---

## Sintesi: cosa rende coerente la codebase

1. Una sola sorgente di verità (`AppDatabase`) — singleton manuale.
2. ViewModel "spessi quanto basta" per la logica di dominio (validazione, integrità referenziale).
3. UI Compose stateless rispetto ai ViewModel.
4. Stati a stadi modellati come `sealed`.
5. Filtri dinamici con `flatMapLatest`.
6. Niente DI framework, niente generated code se non quello strettamente necessario (Room).
7. Test su tre livelli, con fake espliciti dove servono.

Il risultato è un'app piccola, leggibile e modulare *via package*, pronta a evolvere senza dover introdurre subito framework di dependency injection, navigation o molteplici moduli Gradle.
