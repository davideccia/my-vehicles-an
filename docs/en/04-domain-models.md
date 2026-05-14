# 04 — Domain Models

> See also: [05 — Persistence & Repository](05-persistence-repository.md) | [DB.md](../../DB.md) | [03 — Module Structure](03-module-structure.md)

The data model consists of six `@Entity` (≈ a Kotlin class annotated so that Room generates a corresponding SQLite table) classes, two enums, one settings snapshot, and three read-only DAO projections.

## Entities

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

- `id` is a UUID string generated in the UI before calling `insert`.
- `plateNumber` has a unique index — the database rejects duplicates.
- `purchaseDate` and `purchaseOdometer` are optional; they are used as the lower bound when validating odometer readings on new *refuels* and *services*.
- `color` is a hex string (e.g. `#FF0000`) used to colour-code list items.

### `VehicleRefuel`

Table `vehicle_refuels`. Records a single *refuel* event for a vehicle.

| Column | Type | Notes |
|--------|------|-------|
| `id` | TEXT | UUID primary key |
| `vehicle_id` | TEXT | app-enforced FK → `vehicles.id` |
| `date` | INTEGER | `LocalDate` as epoch-day `Long` |
| `unit_price` | REAL | price per litre |
| `liters` | REAL | quantity dispensed |
| `total_price` | REAL | total cost |
| `tank_status` | INTEGER? | 0–100 fill percentage, nullable |
| `place` | TEXT? | free-text location, nullable |
| `odometer` | INTEGER? | km reading, nullable |

### `VehicleServiceType`

Table `vehicle_service_types`. A user-defined category of maintenance work (e.g. *Oil change*, *Tyre rotation*).

| Column | Type | Notes |
|--------|------|-------|
| `id` | TEXT | UUID primary key |
| `icon` | TEXT | Material icon name string |
| `label` | TEXT | Human-readable name |

### `VehicleService`

Table `vehicle_services`. A single maintenance event.

| Column | Type | Notes |
|--------|------|-------|
| `id` | TEXT | UUID primary key |
| `vehicle_id` | TEXT | app-enforced FK → `vehicles.id` |
| `vehicle_service_type_id` | TEXT | app-enforced FK → `vehicle_service_types.id` |
| `date` | INTEGER | epoch-day `Long` |
| `amount` | REAL | cost of the service |
| `place` | TEXT? | optional location |
| `notes` | TEXT? | optional free-text notes |
| `odometer` | INTEGER? | optional km reading |

### `VehicleServiceReminder`

Table `vehicle_service_reminders`. A rule that tells the user to repeat a service every N km.

| Column | Type | Notes |
|--------|------|-------|
| `id` | TEXT | UUID primary key |
| `vehicle_id` | TEXT | app-enforced FK → `vehicles.id` |
| `vehicle_service_type_id` | TEXT | app-enforced FK → `vehicle_service_types.id` |
| `every` | INTEGER | interval in km |

### `Attachment`

Table `attachments`. A file associated with an owner record (a `Vehicle` or a `VehicleService`).

| Column | Type | Notes |
|--------|------|-------|
| `id` | TEXT | UUID string primary key |
| `owner_type` | TEXT | `AttachmentOwnerType.name` — identifies the owner entity type |
| `owner_id` | TEXT | UUID of the owner record (no DB-level FK) |
| `collection` | TEXT | Collection key, e.g. `"vehicle_services:attachments"` |
| `file_name` | TEXT | Display name of the original file |
| `mime_type` | TEXT | MIME type string, e.g. `"application/pdf"` |
| `size_bytes` | INTEGER | File size in bytes |
| `local_path` | TEXT | Relative path inside `filesDir/attachments/`, e.g. `"<uuid>.pdf"` |
| `created_at` | INTEGER | Unix epoch milliseconds |

The `owner_type` + `owner_id` + `collection` trio is covered by the index `idx_attachments_owner` for fast lookups. There is no SQLite `FOREIGN KEY` — cleanup is the app's responsibility (see [12 — Notable Patterns](12-notable-patterns.md)).

### `AttachmentOwnerType`

An enum that binds each owner entity type to its named *collections*:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AttachmentOwnerType.kt, lines 3-6
enum class AttachmentOwnerType(val collections: List<AttachmentCollection>) {
    VEHICLE(Vehicle.attachmentCollections),
    VEHICLE_SERVICE(VehicleService.attachmentCollections)
}
```

Each value references the `attachmentCollections` list defined in the companion object of the corresponding entity. The attachment system is fully polymorphic: adding support for a new entity requires only a new enum value and a companion object list — no schema changes.

### `AttachmentCollection`

A plain data class describing one logical group of files within an owner:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AttachmentCollection.kt, lines 4-8
data class AttachmentCollection(
    @StringRes val label: Int,  // string resource ID for display
    val key: String,            // stored in the DB column
    val singleFile: Boolean     // true → the repo replaces the existing file on add
)
```

`VehicleService` declares two collections:

| Key | `singleFile` | Meaning |
|-----|-------------|---------|
| `"vehicle_services:receipt"` | `true` | Single-file slot for a receipt; adding a new file replaces the existing one |
| `"vehicle_services:attachments"` | `false` | Multi-file slot for general attachments |

`Vehicle` declares one collection:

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

The `vehicles:generic` collection is multi-file and serves as a general document store for the vehicle record.

## Enums

### `FuelType`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelType.kt, lines 3-4
enum class FuelType {
    PETROL, DIESEL
}
```

Stored in SQLite as its `name` string (`"PETROL"` or `"DIESEL"`) by `VehicleTypeConverters`.

### `FuelUnit`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelUnit.kt, lines 3-7
enum class FuelUnit {
    LITERS;
    fun physicalUnit(): String = "L"
}
```

Currently only `LITERS` exists. `physicalUnit()` returns the display string `"L"`.

## Settings Snapshot

`AppSettings` is not an entity — it is a plain data class that mirrors what `AppSettingsDataStore` reads from DataStore:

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

Two extension functions on `AppSettings` format a `LocalDate` (`formatDate`) and return the currency symbol string (`currencySymbol`) based on the stored values. See [10 — Configuration & Env](10-configuration-env.md).

## DAO Projections

These are read-only data classes populated by SQL `SELECT` queries; they are never persisted.

| Class | Columns | Used for |
|-------|---------|---------|
| `VehicleMaxOdometer` | `vehicleId`, `maxOdometer` | Maximum odometer per vehicle across all refuels or services |
| `ServiceTypeLastOdometer` | `vehicleId`, `vehicleServiceTypeId`, `lastOdometer` | Last odometer reading per service type per vehicle |
| `ServiceTypeLastService` | `vehicleId`, `vehicleServiceTypeId`, `lastOdometer`, `lastDate?`, `lastAmount?` | Full record of the most recent service for each type/vehicle combination |

`ServiceTypeLastService` is the richest projection; it powers the *service reminders* list, which computes how many km remain until the next service is due.

## Entity Relationship Diagram

```mermaid
flowchart LR
    V["vehicles\nid (PK)"]
    R["vehicle_refuels\nvehicle_id (app-FK)"]
    ST["vehicle_service_types\nid (PK)"]
    SV["vehicle_services\nvehicle_id (app-FK)\nvehicle_service_type_id (app-FK)"]
    SR["vehicle_service_reminders\nvehicle_id (app-FK)\nvehicle_service_type_id (app-FK)"]
    AT["attachments\nowner_type + owner_id (app-FK, polymorphic)"]

    V --> R
    V --> SV
    V --> SR
    ST --> SV
    ST --> SR
    SV --> AT
    V --> AT
```

All references are *app-enforced* — SQLite has no `FOREIGN KEY` constraints enabled. The `attachments` table is *polymorphic*: `owner_type` names the entity type as a string, and `owner_id` holds its UUID. Any entity registered in `AttachmentOwnerType` can own attachments.
