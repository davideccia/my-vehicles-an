# 04 — Domain Models

> See also: [05 — Persistence & Repositories](05-persistence-repository.md), the [`DB.md`](../../DB.md) DBML reference at the repo root.

The data model is small: five Room entities (≈ classes whose instances are rows in a SQLite
table — Room generates the SQL schema from these declarations) plus a handful of enums and
read-only projections. All entities live directly in `data/`, **not** under a sub-package.

## The five entities

```mermaid
classDiagram
    class Vehicle {
        +String id (PK, UUID)
        +String plateNumber (unique)
        +String brand
        +String model
        +int year
        +FuelType fuelType
        +FuelUnit fuelUnit
        +LocalDate? purchaseDate
        +Long? purchaseOdometer
        +String color
    }
    class VehicleRefuel {
        +String id (PK)
        +String vehicleId
        +LocalDate date
        +double unitPrice
        +double liters
        +double totalPrice
        +Int? tankStatus  (0..100)
        +String? place
        +Long? odometer
    }
    class VehicleService {
        +String id (PK)
        +String vehicleId
        +String vehicleServiceTypeId
        +LocalDate date
        +double amount
        +String? place
        +String? notes
        +Long? odometer
    }
    class VehicleServiceType {
        +String id (PK)
        +String icon
        +String label
    }
    class VehicleServiceReminder {
        +String id (PK)
        +String vehicleId
        +String vehicleServiceTypeId
        +int every
    }
    Vehicle "1" <.. "0..*" VehicleRefuel : logical
    Vehicle "1" <.. "0..*" VehicleService : logical
    Vehicle "1" <.. "0..*" VehicleServiceReminder : logical
    VehicleServiceType "1" <.. "0..*" VehicleService : logical
    VehicleServiceType "1" <.. "0..*" VehicleServiceReminder : logical
```

The dotted references are *logical* — there are no `FOREIGN KEY` declarations in the SQL schema.
See [12 — Notable Patterns](12-notable-patterns.md) for how the app enforces referential integrity
in code instead.

### `Vehicle`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/Vehicle.kt, lines 9-25
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["plate_number"], unique = true)]
)
data class Vehicle(
    @PrimaryKey
    val id: String,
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

`data class` (≈ a record/POJO with auto-generated `equals`, `hashCode`, `copy`, and `toString`)
makes value semantics free. `@Entity` and `@PrimaryKey` are Room annotations consumed by KSP at
compile time to generate the schema and the bound queries.

### `VehicleRefuel` — sample of the optional fields

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/VehicleRefuel.kt, lines 8-20
@Entity(tableName = "vehicle_refuels")
data class VehicleRefuel(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    val date: LocalDate,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    val liters: Double,
    @ColumnInfo(name = "total_price") val totalPrice: Double,
    @ColumnInfo(name = "tank_status") val tankStatus: Int? = null,
    val place: String? = null,
    val odometer: Long? = null
)
```

The trailing `?` on Kotlin types denotes nullability (≈ Optional in Java/Swift) — Room maps these
to nullable SQLite columns.

## Enums

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelType.kt
enum class FuelType { PETROL, DIESEL }

// app/src/main/java/com/davideccia/myvehicles/data/FuelUnit.kt
enum class FuelUnit { LITERS; fun physicalUnit(): String = "L" }
```

`FuelUnit` is currently single-valued (`LITERS`) but kept as an enum for forward compatibility.

## Type converters

Room only knows about primitive SQLite types (`INTEGER`, `REAL`, `TEXT`, `BLOB`). Custom Kotlin
types must be converted via `@TypeConverter` methods registered on the database:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/VehicleTypeConverters.kt, lines 7-15
class VehicleTypeConverters {
    @TypeConverter fun fuelTypeToString(value: FuelType): String = value.name
    @TypeConverter fun stringToFuelType(value: String): FuelType = FuelType.valueOf(value)
    @TypeConverter fun fuelUnitToString(value: FuelUnit): String = value.name
    @TypeConverter fun stringToFuelUnit(value: String): FuelUnit = FuelUnit.valueOf(value)
    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }
}
```

So `LocalDate` (≈ a date without a time, like `java.time.LocalDate` or NodaTime's `LocalDate`) is
stored as an `INTEGER` column holding the epoch day, and the two enums become `TEXT` columns
holding the enum name.

## Read-only projections

Some DAO queries return *projections*: small data classes that match the column shape of an
aggregate query, not a full row. They are not annotated with `@Entity` because they are never
written to the DB.

| Class | Returned by | Shape |
|-------|-------------|-------|
| `VehicleMaxOdometer` | `VehicleRefuelDao.getMaxOdometerByVehicle()` | `(vehicleId, maxOdometer)` |
| `ServiceTypeLastOdometer` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer)` |
| `ServiceTypeLastService` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer, lastDate?, lastAmount?)` |
| `RefuelReportsModels.kt` | `RefuelReportsRepository` queries | rows aggregated for charts and KPIs |
| `ServiceReportsModels.kt` | `ServiceReportsRepository` queries | service totals, recent rows, etc. |

## Settings model

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/AppSettings.kt
data class AppSettings(
    val locale: String = "",
    val colorSeed: Int? = null,
    val dateFormat: String = "d/m/Y",
    val currency: String = "EUR",
    val backupAgentUrl: String = "",
    val backupApiKey: String = ""
)
```

`AppSettings` is the snapshot type produced by `AppSettingsDataStore` — it is **not** a Room
entity; it is persisted to a separate Preferences DataStore. See [10 — Configuration & Settings](10-configuration-env.md).
The file also defines two extension functions: `formatDate(LocalDate): String` and
`currencySymbol(): String`, used everywhere a value is rendered to the user.
