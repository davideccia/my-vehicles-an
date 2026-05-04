# 07 — Modelli di dominio

> Vedi anche: [06 — Repository](06-repository-datasource.md), [03 — Flusso dati](03-flusso-dati.md).

I modelli vivono nel package `com.davideccia.myvehicles.data` (file
`app/src/main/java/com/davideccia/myvehicles/data/*.kt`). Si dividono in tre famiglie:

1. **Entity Room** — annotate `@Entity`, persistite su SQLite.
2. **Projection class** — `data class` non persistite, popolate da query SQL aggregate.
3. **Modelli di configurazione / supporto** — enum, `AppSettings` con estensioni, DTO HTTP (in
   `data/remote/`, vedi [06](06-repository-datasource.md)).

---

## Entity Room

### `Vehicle`

**File**: `data/Vehicle.kt`

```kotlin
@Entity(
    tableName = "vehicles",
    indices = [Index(value = ["plate_number"], unique = true)]
)
data class Vehicle(
    @PrimaryKey val id: String,                                // UUID generato lato app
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

Note:

- `plateNumber` ha indice **univoco**: due veicoli non possono avere la stessa targa.
- `purchaseOdometer` partecipa al calcolo del massimo storico per la validazione contachilometri (
  vedi `VehicleRefuelViewModel`/`VehicleServiceViewModel`).
- `color` è una stringa esadecimale: usata per colorare `VehicleItem` nelle liste.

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

`vehicleId` è una FK *logica* (non dichiarata come `@ForeignKey`) verso `Vehicle.id`. La consistenza
è garantita lato applicazione tramite `VehicleViewModel.deleteVehicle`.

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

Riferimenti logici a `Vehicle.id` e `VehicleServiceType.id`.

### `VehicleServiceType`

**File**: `data/VehicleServiceType.kt`

```kotlin
@Entity(tableName = "vehicle_service_types")
data class VehicleServiceType(
    @PrimaryKey val id: String,
    val icon: String,    // chiave coerente con IconRegistry (es. "mdi-car-wrench")
    val label: String
)
```

Il campo `icon` è una stringa che `iconVectorForKey(...)` (`ui/dialog/IconRegistry.kt`) traduce in
`ImageVector` Material 3.

### `VehicleServiceReminder`

**File**: `data/VehicleServiceReminder.kt`

```kotlin
@Entity(tableName = "vehicle_service_reminders")
data class VehicleServiceReminder(
    @PrimaryKey val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    @ColumnInfo(name = "vehicle_service_type_id") val vehicleServiceTypeId: String,
    val every: Int   // intervallo in km
)
```

Il campo `every` rappresenta la **periodicità in chilometri** di un intervento. La UI dei promemoria
calcola il tempo residuo confrontando `every` con `(odometroAttuale − odometroUltimoIntervento)`.

---

## Projection class

Non persistite: vengono popolate da Room a partire dai SELECT con alias.

### `VehicleMaxOdometer`

**File**: `data/VehicleMaxOdometer.kt`

```kotlin
data class VehicleMaxOdometer(val vehicleId: String, val maxOdometer: Long)
```

Restituita da `VehicleRefuelDao.getMaxOdometerByVehicle()` e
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

Popolata da `VehicleServiceDao.getLastServiceByVehicleAndType()`.

### `ServiceTypeLastOdometer`

**File**: `data/ServiceTypeLastOdometer.kt`

```kotlin
data class ServiceTypeLastOdometer(
    val vehicleId: String,
    val vehicleServiceTypeId: String,
    val lastOdometer: Long
)
```

Variante più leggera della precedente. Allo stato attuale non è referenziata da nessuna query attiva
ma è mantenuta come tipo di supporto per future evoluzioni.

---

## Enum

### `FuelType`

**File**: `data/FuelType.kt`

```kotlin
enum class FuelType { PETROL, DIESEL }
```

Persistito come stringa via `VehicleTypeConverters.fuelTypeToString`.

### `FuelUnit`

**File**: `data/FuelUnit.kt`

```kotlin
enum class FuelUnit {
    LITERS;

    fun physicalUnit(): String = "L"
}
```

Per ora un singolo valore — predisposto per future estensioni (es. `GALLONS`).

---

## `AppSettings` + estensioni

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

Caratteristiche:

- **Default sicuri**: ogni campo ha un valore predefinito (lingua vuota = usa il sistema, formato
  data europeo, valuta EUR).
- Le due estensioni (`formatDate`, `currencySymbol`) sono **funzioni pure** e vengono usate ovunque
  dagli Screen per non duplicare la formattazione.

`AppSettings` è prodotto da `AppSettingsDataStore.settings` ed è esposto da
`SettingsViewModel.settings`. È passato come parametro agli Screen che lo richiedono (
`VehicleRefuelsScreen`, `VehicleServicesScreen`, `VehicleServiceListScreen`,
`VehicleServiceReminderListScreen`).

---

## Dati seed (`DatabaseSeeder.kt`)

**File**: `data/DatabaseSeeder.kt`

`suspend fun seedDatabase(db: AppDatabase)` cancella tutte le tabelle (`db.clearAllTables()`) e
inserisce due veicoli demo:

- **Fiat Punto** (`AA123BB`, diesel, acquistato 2019-06-01) con 8 rifornimenti e 1 tagliando.
- **Alfa Romeo Giulia** (`CC456DD`, benzina, acquistato 2021-03-15) con 8 rifornimenti e 1
  tagliando.

Più un tipo di servizio "Tagliando" (`mdi-car-wrench`) e un promemoria di 10 000 km per ciascuno.

Il colore di ciascun veicolo è scelto da `PREDEFINED_COLOR_HEX_LIST.random()`. Gli `id` sono
`UUID.randomUUID().toString()`.

L'azione è invocabile dalla `SettingsScreen` (`Seed database`) via
`SettingsViewModel.seedDatabase()`.

---

## DTO HTTP (recap)

I DTO non sono "modelli di dominio" puri, ma vivono nel layer dati. Riassunto dal capitolo
precedente:

| File                           | Contenuto                                                         |
|--------------------------------|-------------------------------------------------------------------|
| `data/remote/PingResponse.kt`  | `PingResponse(status, timestamp)`                                 |
| `data/remote/BackupRequest.kt` | `TableBackupRequest`, `BackupResponse`, `RestoreTableResponse<T>` |

I payload trasmettono direttamente le entity Room (`Vehicle`, `VehicleRefuel`, …) serializzate via
Gson con un `TypeAdapter` custom per `LocalDate` (formato ISO `YYYY-MM-DD`).

---

## Schema relazionale logico

```text
┌─────────────────────┐         ┌─────────────────────────────┐
│ VehicleServiceType  │         │ Vehicle                     │
│ id (PK)             │◀───┐    │ id (PK)                     │
│ icon, label         │    │    │ plate_number (UNIQUE)       │
└─────────────────────┘    │    │ brand, model, year, …       │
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

I riferimenti tra tabelle sono tutti **logici** (nessun `@ForeignKey`). L'integrità è garantita da:

- la creazione/modifica avviene tramite ViewModel che passano sempre un id esistente (selezionato da
  dropdown);
- la cancellazione di un `Vehicle` è bloccata da `VehicleViewModel.deleteVehicle` se esistono
  dipendenti.
