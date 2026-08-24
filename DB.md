Table vehicles {
  id            varchar     [pk, not null]          // UUID
  plate_number  varchar     [not null, unique]
  brand         varchar     [not null]
  model         varchar     [not null]
  year          int         [not null]
  fuel_type     varchar     [not null, note: 'PETROL | DIESEL']
  fuel_unit     varchar     [not null, note: 'LITERS']
  purchase_date bigint                              // LocalDate stored as epoch-day Long
  purchase_odometer bigint
  color         varchar     [not null, default: '#4CAF50']
}

Table vehicle_refuels {
  id            varchar     [pk, not null]          // UUID
  vehicle_id    varchar     [not null]
  date          bigint      [not null]              // LocalDateTime as epoch-milli Long (UTC convention, since v7)
  unit_price    double      [not null]
  liters        double      [not null]
  total_price   double      [not null]
  tank_status   int                                 // 0-100%, nullable
  place         varchar
  odometer      bigint
}

Table vehicle_service_types {
  id            varchar     [pk, not null]          // UUID
  icon          varchar     [not null]
  label         varchar     [not null]
}

Table vehicle_services {
  id                      varchar   [pk, not null]  // UUID
  vehicle_id              varchar   [not null]
  vehicle_service_type_id varchar   [not null]
  date                    bigint    [not null]      // LocalDate as epoch-day Long
  amount                  double    [not null]
  place                   varchar
  notes                   varchar
  odometer                bigint
}

Table vehicle_service_reminders {
  id                      varchar   [pk, not null]  // UUID
  vehicle_id              varchar   [not null]
  vehicle_service_type_id varchar   [not null]
  every                   int       [not null]      // interval in km or days
}

Table attachments {
  id            varchar     [pk, not null]          // UUID
  owner_type    varchar     [not null]              // AttachmentOwnerType
  owner_id      varchar     [not null]
  collection    varchar     [not null]              // e.g. 'vehicles:generic', 'vehicle_services:receipt'
  file_name     varchar     [not null]
  mime_type     varchar     [not null]
  size_bytes    bigint      [not null]
  local_path    varchar     [not null]
  created_at    bigint      [not null]              // epoch millis

  indexes {
    (owner_type, owner_id, collection) [name: 'idx_attachments_owner']
  }
}

// Logical references (app-enforced, no DB-level FK)
Ref: vehicle_refuels.vehicle_id > vehicles.id
Ref: vehicle_services.vehicle_id > vehicles.id
Ref: vehicle_services.vehicle_service_type_id > vehicle_service_types.id
Ref: vehicle_service_reminders.vehicle_id > vehicles.id
Ref: vehicle_service_reminders.vehicle_service_type_id > vehicle_service_types.id
Ref: attachments.owner_id > vehicles.id (or vehicle_services.id, etc. — polymorphic via owner_type)

// DAO read-only projections (not persisted tables):
//   VehicleMaxOdometer         — vehicleId, maxOdometer: bigint
//   ServiceTypeLastOdometer    — vehicleId, vehicleServiceTypeId, lastOdometer: bigint
//   ServiceTypeLastService     — vehicleId, vehicleServiceTypeId, lastOdometer: bigint, lastDate: bigint?, lastAmount: double?
//
// Notes:
//   - Type converters: FuelType/FuelUnit ↔ TEXT, LocalDate ↔ INTEGER (epoch-day), LocalDateTime ↔ INTEGER (epoch-milli, UTC convention)
//   - Schema v7: vehicle_refuels.date moved from LocalDate to LocalDateTime (column stays INTEGER; value unit changes from days to millis). Migration backfills existing rows to noon UTC.
//   - OnConflictStrategy.ABORT is the default across all DAOs
//   - All paginated queries use pageSize = 20
//   - No CASCADE DELETE — deletions are sequenced app-side
