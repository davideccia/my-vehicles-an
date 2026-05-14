# 04 — Modelli di Dominio

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md) | [DB.md](../../DB.md) | [03 — Struttura del Modulo](03-module-structure.md)

Il modello dati è composto da sei classi `@Entity` (≈ una classe Kotlin annotata in modo che Room generi la tabella SQLite corrispondente), due enumerazioni, uno snapshot delle impostazioni e tre proiezioni DAO in sola lettura.

## Entity

### `Vehicle`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/Vehicle.kt, lines 9-25
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["plate_number"], unique = true)]
)
data class Vehicle(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "plate_number") val plateNumber: String,
    val brand: String,
    val model: String,
    val year: Int,
    @ColumnInfo(name = "fuel_type") val fuelType: FuelType,
    @ColumnInfo(name = "fuel_unit") val fuelUnit: FuelUnit,
    @ColumnInfo(name = "purchase_date") val purchaseDate: LocalDate? = null,
    @ColumnInfo(name = "purchase_odometer") val purchaseOdometer: Long? = null,
    val color: String = "#4CAF50"
)
```

- `id` è una stringa UUID generata nell'interfaccia utente prima di chiamare `insert`.
- `plateNumber` ha un indice univoco — il database rifiuta duplicati.
- `purchaseDate` e `purchaseOdometer` sono opzionali; vengono usati come limite inferiore nella validazione delle letture dell'*odometro* per i nuovi *rifornimenti* e *servizi*.
- `color` è una stringa esadecimale (es. `#FF0000`) usata per colorare le voci dell'elenco.

### `VehicleRefuel`

Tabella `vehicle_refuels`. Registra un singolo *rifornimento* per un veicolo.

| Colonna | Tipo | Note |
|---------|------|------|
| `id` | TEXT | UUID chiave primaria |
| `vehicle_id` | TEXT | FK app-enforced → `vehicles.id` |
| `date` | INTEGER | `LocalDate` come epoch-day `Long` |
| `unit_price` | REAL | prezzo per litro |
| `liters` | REAL | quantità erogata |
| `total_price` | REAL | costo totale |
| `tank_status` | INTEGER? | percentuale riempimento 0–100, nullable |
| `place` | TEXT? | luogo libero, nullable |
| `odometer` | INTEGER? | lettura km, nullable |

### `VehicleServiceType`

Tabella `vehicle_service_types`. Una categoria di manutenzione definita dall'utente (es. *Cambio olio*, *Rotazione pneumatici*).

| Colonna | Tipo | Note |
|---------|------|------|
| `id` | TEXT | UUID chiave primaria |
| `icon` | TEXT | nome dell'icona Material |
| `label` | TEXT | nome leggibile |

### `VehicleService`

Tabella `vehicle_services`. Un singolo evento di manutenzione.

| Colonna | Tipo | Note |
|---------|------|------|
| `id` | TEXT | UUID chiave primaria |
| `vehicle_id` | TEXT | FK app-enforced → `vehicles.id` |
| `vehicle_service_type_id` | TEXT | FK app-enforced → `vehicle_service_types.id` |
| `date` | INTEGER | epoch-day `Long` |
| `amount` | REAL | costo del servizio |
| `place` | TEXT? | luogo opzionale |
| `notes` | TEXT? | note a testo libero opzionali |
| `odometer` | INTEGER? | lettura km opzionale |

### `VehicleServiceReminder`

Tabella `vehicle_service_reminders`. Una regola che indica all'utente di ripetere un servizio ogni N km.

| Colonna | Tipo | Note |
|---------|------|------|
| `id` | TEXT | UUID chiave primaria |
| `vehicle_id` | TEXT | FK app-enforced → `vehicles.id` |
| `vehicle_service_type_id` | TEXT | FK app-enforced → `vehicle_service_types.id` |
| `every` | INTEGER | intervallo in km |

### `Attachment`

Tabella `attachments`. Un file associato a un record owner (un `Vehicle` o un `VehicleService`).

| Colonna | Tipo | Note |
|---------|------|------|
| `id` | TEXT | UUID chiave primaria |
| `owner_type` | TEXT | `AttachmentOwnerType.name` — identifica il tipo di entity owner |
| `owner_id` | TEXT | UUID del record owner (nessuna FK a livello DB) |
| `collection` | TEXT | Chiave della collection, es. `"vehicle_services:attachments"` |
| `file_name` | TEXT | Nome visualizzato del file originale |
| `mime_type` | TEXT | Stringa MIME type, es. `"application/pdf"` |
| `size_bytes` | INTEGER | Dimensione del file in byte |
| `local_path` | TEXT | Percorso relativo dentro `filesDir/attachments/`, es. `"<uuid>.pdf"` |
| `created_at` | INTEGER | Millisecondi Unix epoch |

Il trio `owner_type` + `owner_id` + `collection` è coperto dall'indice `idx_attachments_owner` per ricerche veloci. Non esiste alcuna `FOREIGN KEY` SQLite — la pulizia è responsabilità dell'applicazione (vedi [12 — Pattern Notevoli](12-notable-patterns.md)).

### `AttachmentOwnerType`

Un enum che associa ogni tipo di entity owner alle proprie *collection* nominate:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AttachmentOwnerType.kt, lines 3-6
enum class AttachmentOwnerType(val collections: List<AttachmentCollection>) {
    VEHICLE(Vehicle.attachmentCollections),
    VEHICLE_SERVICE(VehicleService.attachmentCollections)
}
```

Ogni valore fa riferimento alla lista `attachmentCollections` definita nel companion object dell'entity corrispondente. Il sistema allegati è completamente polimorfico: aggiungere supporto per un nuovo tipo di entity richiede solo un nuovo valore dell'enum e la lista nel companion — nessuna modifica allo schema.

### `AttachmentCollection`

Una data class che descrive un gruppo logico di file all'interno di un owner:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AttachmentCollection.kt, lines 4-8
data class AttachmentCollection(
    @StringRes val label: Int,  // ID risorsa stringa per la visualizzazione
    val key: String,            // salvato nella colonna del DB
    val singleFile: Boolean     // true → il repository sostituisce il file esistente all'aggiunta
)
```

`VehicleService` dichiara due collection:

| Chiave | `singleFile` | Significato |
|--------|-------------|-------------|
| `"vehicle_services:receipt"` | `true` | Slot per una singola ricevuta; aggiungere un nuovo file sostituisce quello esistente |
| `"vehicle_services:attachments"` | `false` | Slot multi-file per allegati generici |

`Vehicle` dichiara una collection:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/Vehicle.kt, lines 27-35
companion object {
    val attachmentCollections = listOf(
        AttachmentCollection(
            label = R.string.attachment_collection_vehicles_generic,
            key = "vehicles:generic",
            singleFile = false
        )
    )
}
```

La collection `vehicles:generic` è multi-file e funge da archivio documenti generico per il record del veicolo.

## Enumerazioni

### `FuelType`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelType.kt, lines 3-4
enum class FuelType {
    PETROL, DIESEL
}
```

Memorizzata in SQLite come stringa `name` (`"PETROL"` o `"DIESEL"`) tramite `VehicleTypeConverters`.

### `FuelUnit`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelUnit.kt, lines 3-7
enum class FuelUnit {
    LITERS;
    fun physicalUnit(): String = "L"
}
```

Per ora esiste solo `LITERS`. `physicalUnit()` restituisce la stringa di visualizzazione `"L"`.

## Snapshot delle Impostazioni

`AppSettings` non è un'entity — è una data class che rispecchia ciò che `AppSettingsDataStore` legge da DataStore:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AppSettings.kt, lines 5-12
data class AppSettings(
    val locale: String = "",
    val colorSeed: Int? = null,
    val dateFormat: String = "d/m/Y",
    val currency: String = "EUR",
    val backupAgentUrl: String = "",
    val backupApiKey: String = ""
)
```

Due funzioni di estensione su `AppSettings` formattano una `LocalDate` (`formatDate`) e restituiscono il simbolo della valuta (`currencySymbol`). Vedi [10 — Configurazione e Ambiente](10-configuration-env.md).

## Proiezioni DAO

Sono data class in sola lettura popolate da query SQL `SELECT`; non vengono mai persistite.

| Classe | Colonne | Usata per |
|--------|---------|-----------|
| `VehicleMaxOdometer` | `vehicleId`, `maxOdometer` | Odometro massimo per veicolo su tutti i rifornimenti o servizi |
| `ServiceTypeLastOdometer` | `vehicleId`, `vehicleServiceTypeId`, `lastOdometer` | Ultima lettura odometro per tipo di servizio per veicolo |
| `ServiceTypeLastService` | `vehicleId`, `vehicleServiceTypeId`, `lastOdometer`, `lastDate?`, `lastAmount?` | Record completo del servizio più recente per ogni combinazione tipo/veicolo |

`ServiceTypeLastService` è la proiezione più ricca; alimenta l'elenco dei *promemoria di servizio*, che calcola quanti km mancano al prossimo servizio previsto.

## Diagramma delle Relazioni

```mermaid
flowchart LR
    V["vehicles\nid (PK)"]
    R["vehicle_refuels\nvehicle_id (app-FK)"]
    ST["vehicle_service_types\nid (PK)"]
    SV["vehicle_services\nvehicle_id (app-FK)\nvehicle_service_type_id (app-FK)"]
    SR["vehicle_service_reminders\nvehicle_id (app-FK)\nvehicle_service_type_id (app-FK)"]
    AT["attachments\nowner_type + owner_id (app-FK, polimorfico)"]

    V --> R
    V --> SV
    V --> SR
    ST --> SV
    ST --> SR
    SV --> AT
    V --> AT
```

Tutti i riferimenti sono *gestiti dall'applicazione* — SQLite non ha vincoli `FOREIGN KEY` abilitati. La tabella `attachments` è *polimorfica*: `owner_type` contiene il nome del tipo di entity come stringa, e `owner_id` il suo UUID. Qualsiasi entity registrata in `AttachmentOwnerType` può avere allegati.
