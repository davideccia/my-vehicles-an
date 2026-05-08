# 01 — Panoramica

> Vedi anche: [02 — Build, esecuzione, test](02-build-run-test.md), [03 — Struttura del modulo](03-module-structure.md), [06 — Flusso dei dati](06-data-flow.md).

Questo capitolo descrive cosa fa l'app, su cosa gira e come si incastrano i pezzi principali a
volo d'uccello.

## Cosa fa l'app

*MyVehicles* è un registro personale per i propri veicoli. L'utente può:

- registrare uno o più *veicoli* (targa, marca, modello, anno, tipo di carburante, dati di
  acquisto, colore);
- annotare i *rifornimenti* (data, prezzo unitario, litri, totale, percentuale del serbatoio
  facoltativa, luogo, contachilometri);
- annotare gli *interventi di manutenzione* (data, tipo, importo, luogo, note, contachilometri) e
  definire i propri *tipi di intervento*;
- creare *promemoria di manutenzione* (ricorrenti ogni N km o N giorni);
- visualizzare *report* aggregati per veicolo, anno o mese;
- eseguire il *backup* del database locale verso un agente HTTP self-hosted ed effettuare il
  *ripristino* da quest'ultimo.

Non esiste un account cloud né alcuno stato lato server gestito dall'app: l'agente di backup è
opzionale e fornito dall'utente.

## Target di runtime

| Impostazione | Valore | Origine |
|--------------|--------|---------|
| `applicationId` | `com.davideccia.myvehicles_an` | `app/build.gradle.kts:23` |
| `namespace` | `com.davideccia.myvehicles` | `app/build.gradle.kts:15` |
| `minSdk` | 35 (Android 15) | `app/build.gradle.kts:24` |
| `targetSdk` / `compileSdk` | 36 / 36.1 | `app/build.gradle.kts:17-25` |
| `versionName` / `versionCode` | `1.3.0` / `130` | `app/build.gradle.kts:26-27` |
| Java source/target | 11 | `app/build.gradle.kts:65-66` |

Kotlin 2.2.10 con il plugin Compose Compiler e KSP (un annotation processor nativo per Kotlin,
concettualmente simile alla pipeline `apt`/Lombok del mondo Java). Per l'elenco completo delle
librerie vedi [11 — Dipendenze](11-dependencies.md).

## Architettura ad alto livello

L'app segue il pattern **MVVM** (*Model–View–ViewModel*: la View renderizza lo stato esposto dal
ViewModel e gli inoltra le intenzioni dell'utente come chiamate a metodo; il ViewModel non
referenzia mai classi della View) con in più un livello di **Repository** che nasconde le
sorgenti dati ai ViewModel.

**Non** è presente alcun framework di dependency injection (niente Hilt, niente Koin). Il wiring
è manuale: ogni ViewModel costruisce nel proprio costruttore i repository di cui ha bisogno
partendo da `AppDatabase.getInstance(app)`. Le motivazioni sono in
[12 — Pattern notevoli](12-notable-patterns.md).

```mermaid
flowchart LR
    UI["Composable screens<br/>(ui/screen/, ui/dialog/)"] -->|state| VM["AndroidViewModels<br/>(ui/viewmodel/)"]
    VM -->|read/write| Repo["Repositories<br/>(data/repository/)"]
    Repo -->|SQL| Room[("Room DB<br/>myvehicles.db")]
    Repo -->|HTTP| Agent[(Backup Agent<br/>self-hosted)]
    Settings["AppSettingsDataStore<br/>(data/preferences/)"] -->|Flow&lt;AppSettings&gt;| VM
```

### Una sola Activity

L'intera UI vive dentro un'unica `Activity` (il punto di ingresso gestito dal sistema operativo
per un'app Android — concettualmente l'equivalente di una pagina web di primo livello).
`MainActivity` (`app/src/main/java/com/davideccia/myvehicles/MainActivity.kt:41-50`) chiama
`setContent { MyVehiclesApp() }` e non possiede nessun'altra UI. Tutta la navigazione è
implementata in puro Compose tramite un `NavigationSuiteScaffold`. Vedi
[07 — UI e navigazione](07-ui-navigation.md).

### Un solo database

`AppDatabase` (`app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt`) è un
singleton Room (un ORM per SQLite, simile a Hibernate ma generato a tempo di compilazione)
chiamato `myvehicles.db` che contiene cinque entità. **Non sono presenti vincoli di foreign key
a livello di database**: l'integrità referenziale (per esempio "non puoi cancellare un veicolo
che ha ancora rifornimenti") è applicata nel layer ViewModel. Vedi
[05 — Persistenza e Repository](05-persistence-repository.md).

### Backup remoto opzionale

`BackupRepository` costruisce al volo un client Retrofit (un client HTTP tipizzato, simile a
Refit in .NET o a OpenFeign sulla JVM) a partire dall'URL inserito dall'utente in *Impostazioni*.
Il protocollo è documentato in [09 — Integrazioni esterne](09-external-integrations.md).
