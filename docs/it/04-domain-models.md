# 04 — Modelli di dominio

> Vedi anche: [05 — Persistenza e Repository](05-persistence-repository.md), il riferimento DBML [`DB.md`](../../DB.md) nella radice del repo.

Il modello dei dati è piccolo: cinque entità Room (classi le cui istanze rappresentano righe di
una tabella SQLite — Room genera lo schema SQL a partire da queste dichiarazioni) più una manciata
di enum e projection in sola lettura. Tutte le entità vivono direttamente in `data/`, **non** in
un sub-package.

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
    Vehicle "1" <.. "0..*" VehicleRefuel : logical
    Vehicle "1" <.. "0..*" VehicleService : logical
    Vehicle "1" <.. "0..*" VehicleServiceReminder : logical
    VehicleServiceType "1" <.. "0..*" VehicleService : logical
    VehicleServiceType "1" <.. "0..*" VehicleServiceReminder : logical
```

I riferimenti tratteggiati sono *logici*: nello schema SQL non sono dichiarate `FOREIGN KEY`. In
[12 — Pattern notevoli](12-notable-patterns.md) si vede come l'app garantisca l'integrità
referenziale a livello di codice.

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

Una `data class` (un record/POJO con `equals`, `hashCode`, `copy` e `toString` generati
automaticamente) regala la semantica per valore senza scrivere boilerplate. `@Entity` e
`@PrimaryKey` sono annotazioni di Room che KSP processa a tempo di compilazione per generare lo
schema e le query tipizzate.

### `VehicleRefuel` — esempio di campi opzionali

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

Il `?` in coda ai tipi Kotlin segnala che il valore può essere null (analogo all'`Optional` di
Java/Swift): Room mappa questi campi su colonne SQLite nullable.

## Enum

```kotlin
// app/src/main/java/com/davideccia/myvehicles/data/FuelType.kt
enum class FuelType { PETROL, DIESEL }

// app/src/main/java/com/davideccia/myvehicles/data/FuelUnit.kt
enum class FuelUnit { LITERS; fun physicalUnit(): String = "L" }
```

`FuelUnit` ha attualmente un solo valore (`LITERS`), ma è mantenuto come enum per consentire
estensioni future.

## Type converter

Room conosce solo i tipi primitivi di SQLite (`INTEGER`, `REAL`, `TEXT`, `BLOB`). I tipi Kotlin
custom devono essere convertiti tramite metodi annotati con `@TypeConverter` registrati sul
database:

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

In questo modo `LocalDate` (una data senza orario, come `java.time.LocalDate` o il `LocalDate` di
NodaTime) viene memorizzato in una colonna `INTEGER` che contiene il giorno epocale, mentre i due
enum diventano colonne `TEXT` con il nome della costante.

## Projection in sola lettura

Alcune query nei DAO restituiscono delle *projection*: piccole data class che corrispondono alla
forma colonnare di una query aggregata, non a una riga intera. Non sono annotate con `@Entity`
perché non vengono mai scritte sul database.

| Classe | Restituita da | Forma |
|--------|---------------|-------|
| `VehicleMaxOdometer` | `VehicleRefuelDao.getMaxOdometerByVehicle()` | `(vehicleId, maxOdometer)` |
| `ServiceTypeLastOdometer` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer)` |
| `ServiceTypeLastService` | `VehicleServiceDao` | `(vehicleId, vehicleServiceTypeId, lastOdometer, lastDate?, lastAmount?)` |
| `RefuelReportsModels.kt` | query di `RefuelReportsRepository` | righe aggregate per grafici e KPI |
| `ServiceReportsModels.kt` | query di `ServiceReportsRepository` | totali per servizio, righe recenti, ecc. |

## Modello delle impostazioni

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

`AppSettings` è il tipo snapshot prodotto da `AppSettingsDataStore`: **non** è un'entità Room ed è
persistito in un Preferences DataStore separato. Vedi
[10 — Configurazione e impostazioni](10-configuration-env.md). Lo stesso file definisce anche due
extension function — `formatDate(LocalDate): String` e `currencySymbol(): String` — usate ovunque
si renderizzi un valore all'utente.
