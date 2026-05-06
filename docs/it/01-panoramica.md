# 01 — Panoramica del progetto

> Vedi
> anche: [02 — Struttura dei moduli](02-struttura-moduli.md), [08 — Dipendenze](08-dipendenze.md).

## Cos'è MyVehicles

**MyVehicles** è un'applicazione Android nativa per la gestione della manutenzione di veicoli
personali. Permette di:

- registrare uno o più veicoli (targa, marca, modello, anno, alimentazione, contachilometri di
  acquisto, colore identificativo);
- tracciare i **rifornimenti** (data, prezzo unitario, litri, totale, stato del serbatoio,
  contachilometri, luogo);
- tracciare gli **interventi di servizio** (tagliando, cambio gomme, ecc.) collegati a un *tipo di
  servizio* configurabile dall'utente;
- impostare **promemoria periodici** (`every` km) per ogni coppia veicolo + tipo di servizio;
- effettuare **backup e restore** verso un agente HTTP remoto configurabile;
- personalizzare lingua, formato data, simbolo valuta e seme cromatico Material 3.

## Configurazione di build

| Parametro                  | Valore                               |
|----------------------------|--------------------------------------|
| `applicationId`            | `com.davideccia.myvehicles_an`       |
| Package namespace          | `com.davideccia.myvehicles`          |
| `minSdk`                   | 35                                   |
| `targetSdk` / `compileSdk` | 36                                   |
| `versionCode`              | 110                                  |
| `versionName`              | `1.1.0` (suffisso `-debug` in debug) |
| Java target                | 11                                   |
| Kotlin                     | 2.2.10                               |

Riferimento: `app/build.gradle.kts`.

## Architettura ad alto livello

Il progetto adotta **MVVM + Repository** in modulo singolo (`app/`), con dipendenze cablate
manualmente — non viene utilizzato alcun framework di Dependency Injection (no Hilt, no Koin).

```text
┌──────────────────────────────────────────────────────────────────┐
│  UI layer (Jetpack Compose)                                      │
│                                                                  │
│  MainActivity  ─┐                                                │
│                 ├─→ NavigationSuiteScaffold ─→ Screen Composable │
│                 │                                  │             │
│                 │                                  ▼             │
│                 │                          Dialog / Component    │
│                 │                                                │
│                 └─→ ViewModel (AndroidViewModel)                 │
│                          │                                       │
└──────────────────────────┼───────────────────────────────────────┘
                           │
                           ▼
┌──────────────────────────────────────────────────────────────────┐
│  Data layer                                                      │
│                                                                  │
│   Repository  ──┬─→ DAO (Room)  ─→ AppDatabase (SQLite)          │
│                 ├─→ DataStore (preferenze)                       │
│                 └─→ Retrofit (backup/restore HTTP)               │
└──────────────────────────────────────────────────────────────────┘
```

### Ruoli dei layer

- **UI Compose**: schermate dichiarative, riceve callbacks dal `MainActivity` e legge stato dai
  ViewModel via `collectAsState` / `collectAsLazyPagingItems`.
- **ViewModel** (`AndroidViewModel`): espone `StateFlow` per lo stato e `SharedFlow` per gli eventi
  una-tantum (errori, conferme di salvataggio); contiene la logica di validazione (es. controllo
  contachilometri non decrescente).
- **Repository**: singolo punto di accesso per dominio; avvolge i DAO con `Pager` quando serve la
  paginazione.
- **DAO + Room**: persistenza locale, query SQL annotate, `PagingSource` per liste lunghe.
- **DataStore**: preferenze chiave-valore tipizzate (locale, seed colore, formato data, valuta, URL
  agente di backup).
- **Retrofit + Gson**: client HTTP per backup/restore, costruito dinamicamente dall'URL salvato in
  DataStore.

## Pattern principali adottati

1. **Unidirectional Data Flow (UDF)**: gli Screen sono *stateless*; ricevono stato + callback da
   `MainActivity`.
2. **Singleton manuale** per `AppDatabase` (`@Volatile` + `synchronized`).
3. **Sealed class / sealed interface** per stati multi-step (`PingState`, `BackupState`,
   `RestoreState`, `DeleteVehicleError`, `SaveRecordResult`).
4. **Paging 3** per liste paginate dei rifornimenti, servizi, promemoria e veicoli.
5. **`flatMapLatest` su `StateFlow<String?>`** per filtrare le liste paginate per veicolo
   selezionato.
6. **TypeConverters** Room per `LocalDate` (epoch day), `FuelType`, `FuelUnit`.
7. **Migrazioni Room incrementali** definite in `AppDatabase.kt`.
8. **Composable preview** con `@PreviewScreenSizes` per validare il layout.
9. **Splash screen** via `androidx-core-splashscreen`: `installSplashScreen()` è chiamato all'inizio
   di `MainActivity.onCreate`; l'activity usa `Theme.MyVehicles.SplashScreen` (parent
   `Theme.SplashScreen`) con icona animata e `postSplashScreenTheme = @style/Theme.MyVehicles`.

## Stack tecnologico (sintesi)

| Area                  | Libreria                                                                      | Versione   |
|-----------------------|-------------------------------------------------------------------------------|------------|
| UI dichiarativa       | Jetpack Compose BOM                                                           | 2025.12.00 |
| Material 3            | `material3`, `material3-adaptive-navigation-suite`, `material-icons-extended` | da BOM     |
| Theming dinamico      | `material-kolor`                                                              | 2.0.0      |
| Persistenza           | Room (`runtime`, `ktx`, `paging`)                                             | 2.7.1      |
| Paginazione           | Paging 3 (`paging-runtime`, `paging-compose`)                                 | 3.3.4      |
| Preferenze            | DataStore Preferences                                                         | 1.1.1      |
| Networking            | Retrofit + Gson converter                                                     | 2.11.0     |
| Coroutine             | `kotlinx-coroutines-test` (test only)                                         | 1.9.0      |
| Annotation processing | KSP                                                                           | 2.3.2      |
| Linguaggio            | Kotlin                                                                        | 2.2.10     |
| Splash screen         | `androidx-core-splashscreen`                                                  | 1.0.1      |

Vedi il dettaglio completo in [08 — Dipendenze](08-dipendenze.md).
