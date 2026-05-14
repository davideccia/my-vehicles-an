# 13 — Glossario

> Vedi anche: tutti i capitoli.

Questa tabella raccoglie ogni termine di framework e di dominio spiegato alla prima occorrenza nei capitoli del libro.

| Termine | Significato in linguaggio semplice |
|---------|-----------------------------------|
| `ActivityResultContracts.CreateDocument` | Un contratto type-safe della libreria Jetpack Activity che apre il dialogo "Salva come" del sistema, permette all'utente di scegliere nome e destinazione, e restituisce un URI `content://` scrivibile. Usato da `AttachmentsScreen` per esportare un allegato nella posizione scelta dall'utente. |
| `ActivityResultContracts.GetContent` | Un contratto type-safe della libreria Jetpack Activity che avvia il selettore file di sistema e restituisce un URI `content://` per il file scelto. Fa parte dello *Storage Access Framework* — l'app non ha mai bisogno di accedere direttamente al filesystem per il file selezionato. |
| `@Dao` | Annotazione per un'interfaccia Kotlin che indica a Room di generare il codice di esecuzione SQL per i metodi dichiarati al suo interno. Si descrive cosa si vuole; Room scrive l'equivalente JDBC. |
| `@Entity` | Annotazione per una classe Kotlin che indica a Room di creare la tabella SQLite corrispondente, le cui colonne corrispondono alle proprietà della classe. |
| `AndroidViewModel` | Sottoclasse di `ViewModel` che riceve l'oggetto `Application` Android nel costruttore, consentendo l'accesso al singleton del database e ad altre risorse a livello di applicazione senza perdere un contesto `Activity`. |
| `BuildConfig` | Un oggetto Kotlin generato a tempo di build dal Plugin Gradle Android. Espone costanti a tempo di build come `VERSION_NAME` e `DEBUG` al codice a runtime. |
| `Composable` | Funzione Kotlin annotata con `@Composable` che descrive parte dell'interfaccia utente in modo dichiarativo. Quando i suoi input cambiano, Compose riesegue la funzione e aggiorna solo ciò che è cambiato — simile a un componente React. |
| `coroutine` | Un task concorrente leggero gestito dal runtime Kotlin. Può essere sospeso e ripreso senza bloccare un thread, rendendolo ideale per I/O asincrono come query al database e chiamate HTTP. |
| `DataStore` | Una libreria Android Jetpack per lo storage persistente chiave-valore che sostituisce `SharedPreferences`. È basata su coroutine, type-safe e transazionale — le scritture sono atomiche. |
| `FileProvider` | Componente Android dichiarato nell'`AndroidManifest.xml` che genera URI `content://` sicuri per file privati, concedendo accesso temporaneo in lettura ad altre app senza esporre percorsi di file grezzi. |
| `flatMapLatest` | Operatore Kotlin `Flow` che, all'arrivo di un nuovo valore dall'upstream, cancella qualsiasi raccolta downstream in corso e ne avvia immediatamente una nuova usando la funzione di trasformazione. Usato qui per riavviare le query paginate al cambio di filtro. |
| `Flow` | Primitivo coroutine Kotlin che rappresenta un flusso di valori emessi nel tempo. Come un canale che consegna nuovi dati ogni volta che la sorgente cambia — simile a RxJava `Observable` o a un async iterator JavaScript. |
| `Gson TypeAdapter` | Classe che insegna a Gson come serializzare e deserializzare un tipo che non sa gestire nativamente. In questa app serializza `LocalDate` come stringa ISO-8601 in rete. |
| `KSP` | Kotlin Symbol Processing — sostituto più veloce di `kapt` che processa le annotazioni a tempo di compilazione per generare codice. Usato qui da Room per generare le implementazioni DAO. |
| `LazyColumn` | Layout Compose che renderizza un elenco a scorrimento verticale e compone solo gli elementi attualmente visibili sullo schermo — analogo a `RecyclerView` nel sistema View tradizionale. |
| *colore seed* Material 3 | Un intero ARGB da cui viene derivata un'intera palette armoniosa Material 3 usando l'algoritmo del Material Color System. Tutti i colori (primario, secondario, tonalità superficie, ecc.) vengono derivati da questo unico valore. |
| `NavigationSuiteScaffold` | Componente di layout adattivo da `material3-adaptive-navigation-suite` che renderizza una barra di navigazione inferiore su schermi compatti (telefoni) e una barra laterale su schermi medi/grandi (tablet). |
| `Pager` | L'oggetto coordinatore di Paging 3 che richiede pagine da un `PagingSource` ed emette un `Flow<PagingData<T>>` consumato dall'interfaccia utente. |
| `PagingSource` | Oggetto (generato da Room per i metodi `@Query` che restituiscono `PagingSource<Int, T>`) che sa come caricare una pagina di dati alla volta dal database. |
| `remember` | Funzione Compose che memorizza un valore attraverso le ricomposizioni della stessa invocazione del composable. Il valore viene perso se il composable esce dalla composizione. |
| `Retrofit` | Client HTTP type-safe per Android e Java che genera il codice di implementazione da metodi di interfaccia annotati. Si descrivono gli endpoint API come firme di funzione; Retrofit gestisce i dettagli HTTP. |
| `sealed class` | Classe Kotlin le cui sottoclassi sono tutte note al momento della compilazione. Questo rende le espressioni `when` sui tipi sealed esaustive — il compilatore avverte se viene aggiunto un nuovo sottotipo senza gestirlo. |
| `SharedFlow` | Canale broadcast per eventi one-shot. A differenza di `StateFlow` non ha un "valore corrente" e non riproduce le emissioni precedenti ai nuovi collettori. Usato qui per le notifiche di errore che devono comparire una sola volta. |
| `State` | Oggetto Compose che, quando il suo valore cambia, causa la ricomposizione di tutti i composable che lo leggono. |
| `StateFlow` | Contenitore di valore live che mantiene sempre l'ultimo valore ed avvisa gli osservatori quando cambia. È un `Flow` che espone anche `.value` per letture sincrone. |
| `suspend` | Parola chiave Kotlin che contrassegna una funzione capace di sospendere la propria esecuzione senza bloccare il thread chiamante. Può essere chiamata solo da una coroutine o da un'altra funzione sospesa. |
| `viewModelScope` | Uno `CoroutineScope` legato al ciclo di vita del ViewModel. Le coroutine lanciate in questo scope vengono cancellate automaticamente quando il ViewModel viene eliminato (tipicamente quando la schermata scompare definitivamente). |
| URI `content://` | Schema URI Android che fa riferimento a un file tramite un `ContentProvider` anziché un percorso di filesystem diretto. Consente la condivisione controllata di file privati tra app con permessi temporanei e delimitati. |
| *odometro* | La lettura cumulativa km (o miglia) sul cruscotto di un veicolo. L'app registra valori opzionali dell'odometro su rifornimenti e servizi per calcolare consumi e costo per km nei rapporti. |
| *rifornimento* | Un singolo evento di rifornimento carburante: data, litri erogati, prezzo unitario, costo totale e opzionalmente la percentuale di riempimento del serbatoio e la lettura dell'odometro. |
| *seed database* | Dati demo inseriti da `DatabaseSeeder.kt` per popolare l'app a scopo di test o dimostrazione. |
| *promemoria di servizio* | Una regola definita dall'utente che specifica ogni quanti km un determinato tipo di servizio deve essere ripetuto per un veicolo. L'app mostra il progresso verso il prossimo servizio previsto. |
| *tipo di servizio* | Una categoria di manutenzione definita dall'utente, es. "Cambio olio" o "Rotazione pneumatici". Ogni evento di *servizio* di manutenzione è collegato a un *tipo di servizio*. |
