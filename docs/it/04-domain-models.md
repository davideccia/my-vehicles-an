# 04 — Modelli di dominio

> Vedi anche: [05 — Persistenza & Repository](05-persistence-repository.md), il riferimento DBML in [`DB.md`](../../DB.md).

Il modello dati è piccolo: cinque entità Room (≈ classi le cui istanze sono righe di una tabella
SQLite — Room genera lo schema SQL da queste dichiarazioni) più un pugno di enum e proiezioni
read-only. Tutte le entità stanno direttamente in `data/`, **non** in un sotto-package.

## Le cinque entità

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
    Vehicle "1" <.. "0..*" VehicleRefuel : logica
    Vehicle "1" <.. "0..*" VehicleService : logica
    Vehicle "1" <.. "0..*" VehicleServiceReminder : logica
    VehicleServiceType "1" <.. "0..*" VehicleService : logica
    VehicleServiceType "1" <.. "0..*" VehicleServiceReminder : logica
```

I riferimenti tratteggiati sono *logici* — non ci sono `FOREIGN KEY` nello schema SQL. Vedi
[12 — Pattern notevoli](12-notable-patterns.md) per scoprire come l'app applica l'integrità
referenziale via codice.

### `Vehicle`

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/Vehicle.kt, righe 9-25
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

`data class` (≈ record/POJO con `equals`, `hashCode`, `copy`, `toString` auto-generati) regala
semantica per valore. `@Entity` e `@PrimaryKey` sono annotation Room consumate da KSP a
compile-time per generare schema e query.

### `VehicleRefuel` — campioni di campi opzionali

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/VehicleRefuel.kt, righe 8-20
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

Il `?` in coda al tipo Kotlin denota la nullabilità (≈ Optional in Java/Swift) — Room mappa
questi campi su colonne SQLite nullable.

## Enum

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelType.kt
enum class FuelType { PETROL, DIESEL }

// app/src/main/java/com/davideccia/myvehicles/data/FuelUnit.kt
enum class FuelUnit { LITERS; fun physicalUnit(): String = "L" }
```

`FuelUnit` ha un solo valore (`LITERS`) ma resta enum per compatibilità futura.

## Type converter

Room conosce solo i tipi primitivi SQLite (`INTEGER`, `REAL`, `TEXT`, `BLOB`). I tipi Kotlin
custom devono passare per metodi `@TypeConverter` registrati sul database:

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/local/VehicleTypeConverters.kt, righe 7-15
class VehicleTypeConverters {
    @TypeConverter fun fuelTypeToString(value: FuelType): String = value.name
    @TypeConverter fun stringToFuelType(value: String): FuelType = FuelType.valueOf(value)
    @TypeConverter fun fuelUnitToString(value: FuelUnit): String = value.name
    @TypeConverter fun stringToFuelUnit(value: String): FuelUnit = FuelUnit.valueOf(value)
    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }
}
```

Quindi `LocalDate` (≈ una data senza ora, come `java.time.LocalDate` o `LocalDate` di NodaTime)
viene salvata come `INTEGER` (epoch day), mentre i due enum diventano `TEXT` con il nome del
valore.

## Proiezioni read-only

Alcune query DAO ritornano *proiezioni*: piccole data class che corrispondono alla colonna di una
query aggregata, non a una riga di tabella. Non hanno `@Entity` perché non vengono mai scritte.

| Classe | Restituita da | Forma |
|--------|---------------|-------|
| `VehicleMaxOdometer` | `VehicleRefuelDao.getMaxOdometerByVehicle()` | `(vehicleId, maxOdometer)` |
| `ServiceTypeLastOdometer` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer)` |
| `ServiceTypeLastService` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer, lastDate?, lastAmount?)` |
| `RefuelReportsModels.kt` | query `RefuelReportsRepository` | righe aggregate per chart e KPI |
| `ServiceReportsModels.kt` | query `ServiceReportsRepository` | totali per intervento, righe recenti, … |

## Modello impostazioni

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

`AppSettings` è la snapshot prodotta da `AppSettingsDataStore` — **non** è un'entità Room; è
persistita in un Preferences DataStore separato. Vedi [10 — Configurazione & Settings](10-configuration-env.md).
Il file definisce anche due funzioni di estensione: `formatDate(LocalDate): String` e
`currencySymbol(): String`, usate ovunque si renderizzi un valore all'utente.
