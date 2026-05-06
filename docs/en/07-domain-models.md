# 07 — Domain Models

> See also: [06 — Repository](06-repository-datasource.md), [03 — Data Flow](03-data-flow.md).

Models live in the package `com.davideccia.myvehicles.data` (files
`app/src/main/java/com/davideccia/myvehicles/data/*.kt`). They are divided into three families:

1. **Room Entities** — annotated with `@Entity`, persisted to SQLite.
2. **Projection classes** — non-persisted `data class`es, populated by aggregate SQL queries.
3. **Configuration / support models** — enums, `AppSettings` with extensions, HTTP DTOs (in
   `data/remote/`, see [06](06-repository-datasource.md)).

---

## Room Entities

### `Vehicle`

**File**: `data/Vehicle.kt`

```kotlin
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["plate_number"], unique = true)]
)
data class Vehicle(
    @PrimaryKey val id: String,                                // app-side generated UUID
    @ColumnInfo(name = "plate_number") val plateNumber: String,
    val brand: String,
    val model: String,
    val year: Int,
    @ColumnInfo(name = "fuel_type") val fuelType: FuelType,    // PETROL/DIESEL
    @ColumnInfo(name = "fuel_unit") val fuelUnit: FuelUnit,    // LITERS
    @ColumnInfo(name = "purchase_date") val purchaseDate: LocalDate? = null,
    @ColumnInfo(name = "purchase_odometer") val purchaseOdometer: Long? = null,
    val color: String = "#4CAF50"
)
```

Notes:

- `plateNumber` has a **unique** index: two vehicles cannot have the same license plate.
- `purchaseOdometer` participates in the historical maximum calculation for odometer validation
  (see `VehicleRefuelViewModel`/`VehicleServiceViewModel`).
- `color` is a hex string: used to color `VehicleItem` in lists.

### `VehicleRefuel`

**File**: `data/VehicleRefuel.kt`

```kotlin
@Entity(tableName = "vehicle_refuels")
data class VehicleRefuel(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    val date: LocalDate,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    val liters: Double,
    @ColumnInfo(name = "total_price") val totalPrice: Double,
    @ColumnInfo(name = "tank_status") val tankStatus: Int? = null,   // 0..100
    val place: String? = null,
    val odometer: Long? = null
)
```

`vehicleId` is a *logical* FK (not declared as `@ForeignKey`) to `Vehicle.id`. Consistency is
enforced at the application level via `VehicleViewModel.deleteVehicle`.

### `VehicleService`

**File**: `data/VehicleService.kt`

```kotlin
@Entity(tableName = "vehicle_services")
data class VehicleService(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "vehicle_service_type_id") val vehicleServiceTypeId: String,
    val date: LocalDate,
    val amount: Double,
    val place: String? = null,
    val notes: String? = null,
    val odometer: Long? = null
)
```

Logical references to `Vehicle.id` and `VehicleServiceType.id`.

### `VehicleServiceType`

**File**: `data/VehicleServiceType.kt`

```kotlin
@Entity(tableName = "vehicle_service_types")
data class VehicleServiceType(
    @PrimaryKey val id: String,
    val icon: String,    // key consistent with IconRegistry (e.g. "mdi-car-wrench")
    val label: String
)
```

The `icon` field is a string that `iconVectorForKey(...)` (`ui/dialog/IconRegistry.kt`) translates
into a Material 3 `ImageVector`.

### `VehicleServiceReminder`

**File**: `data/VehicleServiceReminder.kt`

```kotlin
@Entity(tableName = "vehicle_service_reminders")
data class VehicleServiceReminder(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "vehicle_service_type_id") val vehicleServiceTypeId: String,
    val every: Int   // interval in km
)
```

The `every` field represents the **service interval in kilometers**. The reminder UI calculates the
remaining time by comparing `every` with `(currentOdometer − lastServiceOdometer)`.

---

## Projection Classes

Not persisted: populated by Room from SELECT statements with aliases.

### `VehicleMaxOdometer`

**File**: `data/VehicleMaxOdometer.kt`

```kotlin
data class VehicleMaxOdometer(val vehicleId: String, val maxOdometer: Long)
```

Returned by `VehicleRefuelDao.getMaxOdometerByVehicle()` and
`VehicleServiceDao.getMaxOdometerByVehicle()`.

### `ServiceTypeLastService`

**File**: `data/ServiceTypeLastService.kt`

```kotlin
data class ServiceTypeLastService(
    val vehicleId: String,
    val vehicleServiceTypeId: String,
    val lastOdometer: Long,
    val lastDate: LocalDate?,
    val lastAmount: Double?
)
```

Populated by `VehicleServiceDao.getLastServiceByVehicleAndType()`.

### `ServiceTypeLastOdometer`

**File**: `data/ServiceTypeLastOdometer.kt`

```kotlin
data class ServiceTypeLastOdometer(
    val vehicleId: String,
    val vehicleServiceTypeId: String,
    val lastOdometer: Long
)
```

A lighter variant of the previous one. At present it is not referenced by any active query but is
kept as a support type for future evolution.

---

## Enums

### `FuelType`

**File**: `data/FuelType.kt`

```kotlin
enum class FuelType { PETROL, DIESEL }
```

Persisted as a string via `VehicleTypeConverters.fuelTypeToString`.

### `FuelUnit`

**File**: `data/FuelUnit.kt`

```kotlin
enum class FuelUnit {
    LITERS;

    fun physicalUnit(): String = "L"
}
```

Currently a single value — designed for future extensions (e.g. `GALLONS`).

---

## `AppSettings` + Extensions

**File**: `data/AppSettings.kt`

```kotlin
data class AppSettings(
    val locale: String = "",
    val colorSeed: Int? = null,
    val dateFormat: String = "d/m/Y",
    val currency: String = "EUR",
    val backupAgentUrl: String = ""
)

fun AppSettings.formatDate(date: LocalDate): String = when (dateFormat) {
    "Y-m-d" -> date.toString()
    else -> "%d/%02d/%d".format(date.dayOfMonth, date.monthValue, date.year)
}

fun AppSettings.currencySymbol(): String = when (currency) {
    "USD" -> "$"
    else -> "€"
}
```

Characteristics:

- **Safe defaults**: every field has a default value (empty locale = use system, European date
  format, EUR currency).
- The two extensions (`formatDate`, `currencySymbol`) are **pure functions** and are used throughout
  Screens to avoid duplicating formatting.

`AppSettings` is produced by `AppSettingsDataStore.settings` and exposed by
`SettingsViewModel.settings`. It is passed as a parameter to Screens that need it
(`VehicleRefuelsScreen`, `VehicleServicesScreen`, `VehicleServiceListScreen`,
`VehicleServiceReminderListScreen`).

---

## Seed Data (`DatabaseSeeder.kt`)

**File**: `data/DatabaseSeeder.kt`

`suspend fun seedDatabase(db: AppDatabase)` clears all tables (`db.clearAllTables()`) and inserts
two demo vehicles:

- **Fiat Punto** (`AA123BB`, diesel, purchased 2019-06-01) with 8 refuels and 1 service.
- **Alfa Romeo Giulia** (`CC456DD`, petrol, purchased 2021-03-15) with 8 refuels and 1 service.

Plus one service type `"Tagliando"` (`mdi-car-wrench`) and a 10,000 km reminder for each vehicle.

The color of each vehicle is chosen from `PREDEFINED_COLOR_HEX_LIST.random()`. The `id`s are
`UUID.randomUUID().toString()`.

The action can be triggered from `SettingsScreen` (`Seed database`) via
`SettingsViewModel.seedDatabase()`.

---

## HTTP DTOs (recap)

DTOs are not pure "domain models", but live in the data layer. Summary from the previous chapter:

| File                           | Contents                                                          |
|--------------------------------|-------------------------------------------------------------------|
| `data/remote/PingResponse.kt`  | `PingResponse(status, timestamp)`                                 |
| `data/remote/BackupRequest.kt` | `TableBackupRequest`, `BackupResponse`, `RestoreTableResponse<T>` |

Payloads transmit Room entities (`Vehicle`, `VehicleRefuel`, …) directly, serialized via Gson with a
custom `TypeAdapter` for `LocalDate` (ISO format `YYYY-MM-DD`).

---

## Logical Relational Schema

```text
┌─────────────────────┐         ┌─────────────────────────────┐
│ VehicleServiceType  │         │ Vehicle                     │
│ id (PK)             │◀───┐    │ id (PK)                     │
│ icon, label         │    │    │ plate_number (UNIQUE)        │
└─────────────────────┘    │    │ brand, model, year, …        │
                           │    └────────┬────────────────────┘
                           │             │
                           │             │
        ┌──────────────────┘             │
        │                                │
        ▼                                ▼
┌─────────────────────────────┐  ┌─────────────────────┐  ┌─────────────────────────┐
│ VehicleServiceReminder      │  │ VehicleRefuel       │  │ VehicleService          │
│ id (PK)                     │  │ id (PK)             │  │ id (PK)                 │
│ vehicle_id ──────────────────┼──┤ vehicle_id          │  │ vehicle_id              │
│ vehicle_service_type_id ────┐│  │ date, liters, …     │  │ vehicle_service_type_id │
│ every                       ││  └─────────────────────┘  │ date, amount, …         │
└─────────────────────────────┘│                            └─────────────────────────┘
                               │                                       │
                               └───────────────────────────────────────┘
```

All references between tables are **logical** (no `@ForeignKey`). Integrity is guaranteed by:

- creation/editing goes through ViewModels which always pass an existing id (selected from
  a dropdown);
- deletion of a `Vehicle` is blocked by `VehicleViewModel.deleteVehicle` if dependents exist.
