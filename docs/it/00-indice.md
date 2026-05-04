# MyVehicles — Documentazione Tecnica

Questa raccolta è un libro tecnico, in italiano, dedicato all'applicazione Android **MyVehicles**:
un tracker di manutenzione veicoli realizzato in Kotlin con Jetpack Compose, Room, Paging 3 e
architettura MVVM + Repository.

Il package radice è `com.davideccia.myvehicles` e il modulo principale è `app/`.

## Indice generale

| #  | Capitolo                                                     | Contenuto                                                                     |
|----|--------------------------------------------------------------|-------------------------------------------------------------------------------|
| 01 | [Panoramica del progetto](01-panoramica.md)                  | Architettura ad alto livello, pattern adottati, stack tecnologico, build SDK. |
| 02 | [Struttura dei moduli e dei package](02-struttura-moduli.md) | Albero delle cartelle, suddivisione tra `data/` e `ui/`, file chiave.         |
| 03 | [Flusso dei dati](03-flusso-dati.md)                         | Come i dati attraversano DAO → Repository → ViewModel → Screen Composable.    |
| 04 | [UI e navigazione](04-ui-navigation.md)                      | `MainActivity`, `NavigationSuiteScaffold`, schermate, dialoghi e componenti.  |
| 05 | [ViewModel](05-viewmodels.md)                                | Tutti i ViewModel: responsabilità, stato esposto, eventi una-tantum.          |
| 06 | [Repository e datasource](06-repository-datasource.md)       | Layer dati: Room, DAO, repository, DataStore, Retrofit per backup.            |
| 07 | [Modelli di dominio](07-modelli-dominio.md)                  | Entity Room, projection class, enum (`FuelType`, `FuelUnit`), `AppSettings`.  |
| 08 | [Dipendenze e build](08-dipendenze.md)                       | `libs.versions.toml`, `app/build.gradle.kts`, ruolo di ogni libreria.         |
| 09 | [Pattern notevoli](09-pattern-notevoli.md)                   | Convenzioni e scelte architetturali ricorrenti nel codice.                    |

## Come leggere il libro

- I capitoli possono essere letti in ordine: ogni capitolo presuppone i precedenti, ma include
  riferimenti incrociati.
- Tutti i percorsi citati sono **relativi alla radice del repository**.
- Per ogni classe rilevante è indicato: percorso del file, responsabilità, metodi chiave e
  interlocutori principali.
- I diagrammi sono in ASCII o Mermaid e sono pensati per essere leggibili anche su GitHub.

## Convenzioni grafiche

- `Codice` → identificatori Kotlin, nomi di classi, file, funzioni.
- *italico* → concetto di dominio (veicolo, rifornimento, tagliando, promemoria).
- → / ⇆ → direzione di flusso dati (unidirezionale / bidirezionale).