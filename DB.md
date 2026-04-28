## DB SCHEMA — myvehicles.db (Room, v8)

### ENTITIES

vehicles [PK: id:String(UUID)]
  plateNumber:String UNIQUE
  brand:String
  model:String
  year:Int
  fuelType:Enum(PETROL|DIESEL)
  fuelUnit:Enum(LITERS)
  purchaseDate:LocalDate?
  purchaseOdometer:Long?
  color:String DEFAULT='#4CAF50'

vehicle_refuels [PK: id:String(UUID)]
  vehicleId:String → vehicles.id
  date:LocalDate
  unitPrice:Double
  liters:Double
  totalPrice:Double
  tankStatus:Int (0-100%)
  place:String?
  odometer:Long?

vehicle_service_types [PK: id:String(UUID)]
  icon:String
  label:String

vehicle_services [PK: id:String(UUID)]
  vehicleId:String → vehicles.id
  vehicleServiceTypeId:String → vehicle_service_types.id
  date:LocalDate
  amount:Double
  place:String?
  notes:String?
  odometer:Long?

vehicle_service_reminders [PK: id:String(UUID)]
  vehicleId:String → vehicles.id
  vehicleServiceTypeId:String → vehicle_service_types.id
  every:Int (interval km/days)

### RELATIONSHIPS

vehicles 1──N vehicle_refuels
vehicles 1──N vehicle_services
vehicles 1──N vehicle_service_reminders
vehicle_service_types 1──N vehicle_services
vehicle_service_types 1──N vehicle_service_reminders

### QUERY PROJECTIONS (non-entity)

VehicleMaxOdometer: vehicleId, maxOdometer:Long
ServiceTypeLastOdometer: vehicleId, vehicleServiceTypeId, lastOdometer:Long
ServiceTypeLastService: vehicleId, vehicleServiceTypeId, lastOdometer:Long, lastDate:LocalDate?, lastAmount:Double?

### NOTES
- No CASCADE DELETE (enforced app-side)
- No FK constraints at DB level
- Type converters: FuelType, FuelUnit (String), LocalDate (Long)
- Pagination: pageSize=20 in all DAOs
- OnConflictStrategy.ABORT default