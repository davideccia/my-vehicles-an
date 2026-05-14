# My Vehicles — Documentazione Tecnica

> Fonte autorevole per le istruzioni al progetto: [CLAUDE.md](../../CLAUDE.md).

Questo libro spiega l'applicazione Android *My Vehicles* a uno sviluppatore che non conosce ancora Kotlin, Jetpack Compose, Room o il dominio della manutenzione veicoli. Ogni capitolo è autonomo ma rimanda agli altri con collegamenti incrociati. Ogni termine di framework viene spiegato alla prima occorrenza (vedi [13 — Glossario](13-glossary.md) per una raccolta consolidata).

L'app è un'applicazione Android a singola `Activity` che permette di tracciare *veicoli*, *rifornimenti*, *servizi di manutenzione* e *promemoria di servizio*, con backup e ripristino opzionali verso un agente HTTP self-hosted.

---

## Indice dei Capitoli

| # | Capitolo | Contenuto |
|---|----------|-----------|
| 00 | [Indice](00-index.md) | Questo file — indice e guida alla lettura |
| 01 | [Panoramica](01-overview.md) | Scopo del progetto, architettura generale, riepilogo dello stack tecnologico |
| 02 | [Build, Esecuzione e Test](02-build-run-test.md) | Comandi Gradle, script di supporto, firma, flusso di rilascio |
| 03 | [Struttura del Modulo](03-module-structure.md) | Layout dei package e delle cartelle, responsabilità di ciascuna directory |
| 04 | [Modelli di Dominio](04-domain-models.md) | Classi entity, enumerazioni, proiezioni DAO, snapshot delle impostazioni |
| 05 | [Persistenza e Repository](05-persistence-repository.md) | Room v6, migrazioni, 9 repository, Paging 3 |
| 06 | [Flusso dei Dati](06-data-flow.md) | StateFlow, SharedFlow, flatMapLatest, ViewModel → Compose |
| 07 | [UI e Navigazione](07-ui-navigation.md) | NavigationSuiteScaffold, 5 tab, schermate, dialog, componenti |
| 08 | [ViewModel](08-viewmodels.md) | Strato MVVM, 8 AndroidViewModel, collegamento manuale in MainActivity |
| 09 | [Integrazioni Esterne](09-external-integrations.md) | Retrofit BackupApiService, flusso backup/ripristino, negoziazione versione |
| 10 | [Configurazione e Ambiente](10-configuration-env.md) | AppSettingsDataStore, lingua, seed colore, formato data, valuta, URL backup |
| 11 | [Dipendenze](11-dependencies.md) | Catalogo versioni commentato, ruolo di ogni libreria |
| 12 | [Pattern Notevoli](12-notable-patterns.md) | DI manuale, stati sealed, filtro paginazione, sicurezza eliminazione senza FK |
| 13 | [Glossario](13-glossary.md) | Termini di framework e di dominio spiegati in linguaggio semplice |

---

## Capitoli Non Applicabili

- *request-lifecycle* — non esiste un ciclo di vita lato server in questa app. L'argomento equivalente (come i dati viaggiano dal database allo schermo) è trattato in [06 — Flusso dei Dati](06-data-flow.md).
- *controllers-viewmodels* — lo strato di gestione è suddiviso tra [07 — UI e Navigazione](07-ui-navigation.md) (struttura di schermate e componenti) e [08 — ViewModel](08-viewmodels.md) (logica di business e gestione dello stato).

---

## Come Leggere Questo Libro

**Se sei nuovo ad Android/Kotlin**: inizia con [01 — Panoramica](01-overview.md) per capire il quadro generale, poi leggi [04 — Modelli di Dominio](04-domain-models.md) per capire quali dati gestisce l'app, quindi segui l'ordine numerico.

**Se conosci già Android ma non questo codice**: vai direttamente a [03 — Struttura del Modulo](03-module-structure.md) per una mappa rapida del codice sorgente, poi leggi il capitolo relativo all'area che ti interessa.

**Se stai correggendo un bug specifico**: usa il Glossario ([13](13-glossary.md)) per i termini sconosciuti, poi segui i collegamenti incrociati in cima a ciascun capitolo.

---

## Convenzioni di Notazione

| Simbolo | Significato |
|---------|-------------|
| `Codice` | Identificatori Kotlin, nomi di file, comandi Gradle, nomi di colonne SQL |
| *Corsivo* | Concetti di dominio (es. *rifornimento*, *tipo di servizio*, *odometro*) |
| `→` | Flusso dati unidirezionale (produttore → consumatore) |
| `⇆` | Relazione bidirezionale |
| Prima occorrenza di un termine | Scritto come `Termine (≈ spiegazione in linguaggio semplice)` |

Tutti i percorsi di file negli snippet di codice sono relativi alla radice del repository. Gli snippet riportano nella prima riga un commento con il file sorgente e l'intervallo di righe.
