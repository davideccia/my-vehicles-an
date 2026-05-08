# MyVehicles — Documentazione Tecnica

Una guida al codice di `my-vehicles-an` per uno sviluppatore che non ha mai lavorato con Kotlin,
Android o Jetpack Compose. Ogni termine specifico di Kotlin/Android viene spiegato in linea al
primo uso e raccolto nel [Glossario](13-glossary.md).

L'app è un'applicazione Android *single-Activity* scritta in Kotlin che permette all'utente di
tenere traccia dei propri veicoli, rifornimenti, manutenzioni e promemoria, con backup/restore
opzionale verso un agente HTTP self-hosted.

## Indice

| #  | Capitolo | Contenuti |
|----|----------|-----------|
| 00 | [Indice](00-index.md) | Questo file |
| 01 | [Panoramica](01-overview.md) | Cosa fa l'app, target di runtime, architettura |
| 02 | [Build, Run, Test](02-build-run-test.md) | Comandi Gradle, script, firma, release |
| 03 | [Struttura del modulo](03-module-structure.md) | Mappa di cartelle e package di `app/src/main` |
| 04 | [Modelli di dominio](04-domain-models.md) | Entità Room, enum, proiezioni |
| 05 | [Persistenza & Repository](05-persistence-repository.md) | Database Room, DAO, Paging, repository |
| 06 | [Flusso dei dati](06-data-flow.md) | DAO → Repository → ViewModel → Compose, con diagrammi |
| 07 | [UI & Navigazione](07-ui-navigation.md) | `MainActivity`, `NavigationSuiteScaffold`, schermate, dialog |
| 08 | [ViewModel](08-viewmodels.md) | Per ciascun ViewModel: stato, eventi, sealed class |
| 09 | [Integrazioni esterne](09-external-integrations.md) | `BackupApiService` Retrofit, protocollo ping/backup/restore |
| 10 | [Configurazione & Settings](10-configuration-env.md) | `AppSettingsDataStore`, locale, color seed, URL backup |
| 11 | [Dipendenze](11-dependencies.md) | Catalogo versioni e ruolo di ogni libreria |
| 12 | [Pattern notevoli](12-notable-patterns.md) | StateFlow/SharedFlow, sealed state, DI manuale, sicurezza eliminazioni |
| 13 | [Glossario](13-glossary.md) | Significato in linguaggio piano dei termini Kotlin/Compose/Room/Coroutines |

### Capitoli non inclusi

- *Request Lifecycle* — non c'è server-side rendering né server HTTP in questo progetto.
  L'equivalente più vicino (il client HTTP di backup) è coperto in [09 — Integrazioni esterne](09-external-integrations.md).

## Come leggere il libro

- I capitoli si leggono in ordine; ognuno contiene rimandi.
- Tutti i percorsi sono relativi alla root del repository.
- I termini specifici del linguaggio sono spiegati in linea al primo uso e raccolti nel
  [13 — Glossario](13-glossary.md).
- Le note già presenti in [`README.md`](../../README.md), [`CLAUDE.md`](../../CLAUDE.md) e
  [`DB.md`](../../DB.md) sono linkate, non duplicate.

## Convenzioni

- `Code` → identificatori, file, comandi.
- *italics* → concetti di dominio.
- → / ⇆ → direzione del flusso (unidirezionale / bidirezionale).
- Negli snippet, la prima riga di commento indica file e intervallo di righe.
