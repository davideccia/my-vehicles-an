# MyVehicles — Documentazione tecnica

Una visita guidata al codice di `my-vehicles-an` pensata per uno sviluppatore che non ha mai
lavorato con Kotlin, Android o Jetpack Compose. Ogni termine specifico di Kotlin/Android viene
spiegato al primo utilizzo e raccolto nel [Glossario](13-glossary.md).

L'applicazione è un'app Android single-Activity scritta in Kotlin che permette all'utente di
tenere traccia di veicoli, rifornimenti, interventi di manutenzione e relativi promemoria, con la
possibilità opzionale di effettuare backup e ripristino tramite un agente HTTP self-hosted.

## Indice

| #  | Capitolo | Contenuti |
|----|----------|-----------|
| 00 | [Indice](00-index.md) | Questo file |
| 01 | [Panoramica](01-overview.md) | Cosa fa l'app, target di runtime, architettura ad alto livello |
| 02 | [Build, esecuzione, test](02-build-run-test.md) | Comandi Gradle, script, firma, flusso di rilascio |
| 03 | [Struttura del modulo](03-module-structure.md) | Mappa di cartelle e package di `app/src/main` |
| 04 | [Modelli di dominio](04-domain-models.md) | Entità Room, enum, projection |
| 05 | [Persistenza e Repository](05-persistence-repository.md) | DB Room, DAO, Paging, wrapper repository |
| 06 | [Flusso dei dati](06-data-flow.md) | DAO → Repository → ViewModel → Compose, con diagrammi |
| 07 | [UI e navigazione](07-ui-navigation.md) | `MainActivity`, `NavigationSuiteScaffold`, schermate, dialog |
| 08 | [ViewModel](08-viewmodels.md) | Ogni ViewModel: stato, eventi, sealed class |
| 09 | [Integrazioni esterne](09-external-integrations.md) | Retrofit `BackupApiService`, protocollo ping/backup/restore |
| 10 | [Configurazione e impostazioni](10-configuration-env.md) | `AppSettingsDataStore`, locale, color seed, URL di backup |
| 11 | [Dipendenze](11-dependencies.md) | Contenuto del version catalog e ruolo di ogni libreria |
| 12 | [Pattern notevoli](12-notable-patterns.md) | StateFlow/SharedFlow, sealed state, DI manuale, sicurezza nelle cancellazioni |
| 13 | [Glossario](13-glossary.md) | Significato in linguaggio semplice dei termini Kotlin/Compose/Room/Coroutines |

### Capitoli non inclusi

- *Ciclo di vita di una richiesta* — in questo progetto non c'è server-side rendering né alcun
  server HTTP. L'analogo più vicino (il client HTTP per il backup) è descritto in
  [09 — Integrazioni esterne](09-external-integrations.md).

## Come leggere questo libro

- I capitoli si possono leggere in ordine; ognuno include riferimenti incrociati.
- Tutti i path sono relativi alla radice del repository.
- I termini specifici del linguaggio sono spiegati al primo utilizzo e raccolti nel
  [13 — Glossario](13-glossary.md).
- Le note già presenti in [`README.md`](../../README.md), [`CLAUDE.md`](../../CLAUDE.md) e
  [`DB.md`](../../DB.md) vengono linkate anziché duplicate.

## Convenzioni di notazione

- `Code` → identificatori, nomi di file, comandi.
- *corsivo* → concetti di dominio.
- → / ⇆ → direzione del flusso di dati (unidirezionale / bidirezionale).
- Gli snippet riportano nella prima riga, come commento, il path del file e l'intervallo di righe.