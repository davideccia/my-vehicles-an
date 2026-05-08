# 01 — Panoramica

> Vedi anche: [02 — Build, Run, Test](02-build-run-test.md), [03 — Struttura del modulo](03-module-structure.md), [06 — Flusso dei dati](06-data-flow.md).

Questo capitolo descrive cosa fa l'app, su cosa gira e come si incastrano i pezzi a livello macro.

## Cosa fa l'app

*MyVehicles* è un registro personale dei propri veicoli. L'utente può:

- registrare uno o più *veicoli* (targa, marca, modello, anno, alimentazione, dati di acquisto, colore);
- annotare *rifornimenti* (data, prezzo unitario, litri, totale, % livello serbatoio opzionale, luogo, contachilometri);
- annotare *manutenzioni* (data, tipo, importo, luogo, note, contachilometri) e definire i propri *tipi di intervento*;
- creare *promemoria* di manutenzione (ricorrenti ogni N km o N giorni);
- visualizzare *report* aggregati per veicolo, anno, mese;
- fare *backup* del database locale verso un agente HTTP self-hosted e ripristinarlo.

Non c'è alcun account cloud né stato server-side gestito dall'app — l'agente di backup è
opzionale e fornito dall'utente.

## Target di runtime

| Impostazione | Valore | Sorgente |
|--------------|--------|----------|
| `applicationId` | `com.davideccia.myvehicles_an` | `app/build.gradle.kts:23` |
| `namespace` | `com.davideccia.myvehicles` | `app/build.gradle.kts:15` |
| `minSdk` | 35 (Android 15) | `app/build.gradle.kts:24` |
| `targetSdk` / `compileSdk` | 36 / 36.1 | `app/build.gradle.kts:17-25` |
| `versionName` / `versionCode` | `1.3.0` / `130` | `app/build.gradle.kts:26-27` |
| Java source/target | 11 | `app/build.gradle.kts:65-66` |

Kotlin 2.2.10 con il plugin Compose Compiler e KSP (≈ un *annotation processor* nativo per
Kotlin, equivalente moderno di `apt`/Lombok). Vedi [11 — Dipendenze](11-dependencies.md) per
l'elenco completo.

## Architettura di alto livello

L'app segue il pattern **MVVM** (≈ Model–View–ViewModel: la View renderizza lo stato esposto dal
ViewModel e ne richiama i metodi per inoltrare le intenzioni dell'utente; il ViewModel non
referenzia mai la View) con un livello **Repository** che nasconde le sorgenti di dati al
ViewModel.

**Non è presente alcun framework di Dependency Injection** (niente Hilt, niente Koin). Il
*wiring* è manuale: ogni ViewModel costruisce nei propri costruttori i repository di cui ha
bisogno usando `AppDatabase.getInstance(app)`. Vedi [12 — Pattern notevoli](12-notable-patterns.md).

```mermaid
flowchart LR
    UI["Composable<br/>(ui/screen/, ui/dialog/)"] -->|stato| VM["AndroidViewModel<br/>(ui/viewmodel/)"]
    VM -->|read/write| Repo["Repository<br/>(data/repository/)"]
    Repo -->|SQL| Room[("Database Room<br/>myvehicles.db")]
    Repo -->|HTTP| Agent[(Agente di Backup<br/>self-hosted)]
    Settings["AppSettingsDataStore<br/>(data/preferences/)"] -->|Flow&lt;AppSettings&gt;| VM
```

### Single Activity

L'intera UI vive dentro una sola `Activity` (≈ il punto d'ingresso gestito dall'OS — più o meno
una "pagina principale" sul web). `MainActivity` (`app/src/main/java/com/davideccia/myvehicles/MainActivity.kt:41-50`)
chiama `setContent { MyVehiclesApp() }` e non possiede altra UI. Tutta la navigazione è in puro
Compose con un `NavigationSuiteScaffold`. Vedi [07 — UI & Navigazione](07-ui-navigation.md).

### Database singolo

`AppDatabase` (`app/src/main/java/com/davideccia/myvehicles/data/local/AppDatabase.kt`) è un
singleton Room (≈ ORM su SQLite, simile a Hibernate ma generato a compile-time) chiamato
`myvehicles.db` con cinque entità. **Non ci sono vincoli di foreign key a livello DB** — l'integrità
referenziale (es. "non puoi eliminare un veicolo che ha ancora rifornimenti") è applicata nel
ViewModel. Vedi [05 — Persistenza & Repository](05-persistence-repository.md).

### Backup remoto opzionale

`BackupRepository` costruisce al volo un client Retrofit (≈ client HTTP tipato, simile a Refit
su .NET o OpenFeign sulla JVM) a partire dall'URL configurato in *Impostazioni*. Il protocollo è
documentato in [09 — Integrazioni esterne](09-external-integrations.md).
