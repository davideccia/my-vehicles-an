# 01 — Panoramica

> Vedi anche: [00 — Indice](00-index.md) | [03 — Struttura del Modulo](03-module-structure.md) | [11 — Dipendenze](11-dependencies.md)

## Cosa Fa l'App

*My Vehicles* è un tracker personale per la manutenzione dei veicoli su Android. L'utente registra uno o più *veicoli* (auto, moto, ecc.) e poi annota:

- *Rifornimenti* — data, litri, prezzo unitario, costo totale, lettura dell'*odometro* opzionale e livello del serbatoio.
- *Servizi* — eventi di manutenzione (cambio olio, rotazione pneumatici, ecc.) collegati a un *tipo di servizio*.
- *Promemoria di servizio* — regole che indicano all'utente quando ripetere un servizio in base a un intervallo in km.
- *Rapporti* — statistiche calcolate: costo per km, consumo medio carburante, spesa per tipo di servizio e altro.

I dati sono memorizzati localmente in un database SQLite gestito da Room. Facoltativamente, l'utente può configurare un URL verso un agente di backup self-hosted e inviare o ricevere tutti i dati via HTTP.

## Architettura Generale

Il progetto segue il pattern **MVVM + Repository** senza framework di dependency injection — tutte le dipendenze vengono collegate manualmente in `MainActivity.kt`.

```mermaid
flowchart LR
    UI["Strato UI\nSchermate/dialog Composable\n(Jetpack Compose)"]
    VM["Strato ViewModel\n7 AndroidViewModel\n(logica di business + stato)"]
    Repo["Strato Repository\n8 repository\n(astrazione accesso dati)"]
    Room["Room DB\n(SQLite locale)"]
    Retrofit["Retrofit\n(backup remoto)"]

    UI -- "stato (StateFlow/SharedFlow)" --> VM
    VM -- "callback (lambda)" --> UI
    VM -- "chiamate suspend" --> Repo
    Repo --> Room
    Repo --> Retrofit
```

## Target di Esecuzione

| Proprietà | Valore |
|-----------|--------|
| Min SDK | 35 (Android 15) |
| Target / Compile SDK | 36 (Android 16) |
| JDK | 11 |
| Nome del package | `com.davideccia.myvehicles` |
| Versione corrente | 1.4.0 (versionCode 140) |

## Riepilogo dello Stack Tecnologico

| Strato | Libreria / Strumento | Versione |
|--------|---------------------|---------|
| Linguaggio | Kotlin | 2.2.10 |
| Toolkit UI | Jetpack Compose BOM | 2025.12.00 |
| Sistema di design | Material 3 | (dalla BOM) |
| Navigazione | `NavigationSuiteScaffold` | (dalla BOM) |
| Database locale | Room | 2.7.1 |
| Processore annotazioni | KSP | 2.3.2 |
| Liste paginate | Paging 3 | 3.3.4 |
| Persistenza impostazioni | DataStore Preferences | 1.1.1 |
| Client HTTP | Retrofit + convertitore Gson | 2.11.0 |
| Tematizzazione dinamica | material-kolor | 2.0.0 |
| Runtime asincrono | Kotlin Coroutines | 1.9.0 |

## Repository Sorgente

Il progetto è ospitato su Codeberg: `codeberg.org/davideccia/my-vehicles-an`. Il server di riferimento per il backup è disponibile su `codeberg.org/davideccia/my-vehicles-an-backup-agent`.

## Scelte di Design Principali

- **Singola Activity**: `MainActivity` è l'unica `Activity` Android. Tutte le schermate sono funzioni Kotlin `Composable` (≈ una funzione annotata con `@Composable` che descrive parte dell'interfaccia utente in modo dichiarativo; viene rieseguita ogni volta che i suoi input cambiano — simile a un componente React) rese al suo interno.
- **Collegamento manuale delle dipendenze**: i ViewModel ricevono i repository e i DAO direttamente da `AppDatabase.getInstance(app)` — non c'è Hilt, Koin o altro contenitore DI.
- **Nessun vincolo FK in SQLite**: la sicurezza nell'eliminazione (un *veicolo* non può essere eliminato se ha *rifornimenti*, *servizi* o *promemoria* collegati) è gestita nel ViewModel, non nello schema del database. Vedi [12 — Pattern Notevoli](12-notable-patterns.md).
- **`LocalDate` memorizzato come `Long` epoch-day**: Room non può memorizzare nativamente `java.time.LocalDate`, quindi `VehicleTypeConverters` lo converte da/verso un `Long` (giorni dal 1970-01-01). Vedi [04 — Modelli di Dominio](04-domain-models.md).
- **Navigazione adattiva**: `NavigationSuiteScaffold` (≈ un componente di layout che mostra automaticamente una barra di navigazione inferiore su telefoni e una barra laterale su tablet) si adatta alla dimensione dello schermo.
