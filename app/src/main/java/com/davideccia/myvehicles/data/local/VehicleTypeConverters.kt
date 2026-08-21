package com.davideccia.myvehicles.data.local

import androidx.room.TypeConverter
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class VehicleTypeConverters {
    @TypeConverter fun fuelTypeToString(value: FuelType): String = value.name
    @TypeConverter fun stringToFuelType(value: String): FuelType = FuelType.valueOf(value)
    @TypeConverter fun fuelUnitToString(value: FuelUnit): String = value.name
    @TypeConverter fun stringToFuelUnit(value: String): FuelUnit = FuelUnit.valueOf(value)
    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }

    // LocalDateTime has no zone: UTC here is a pure serialization convention, not a shift.
    @TypeConverter fun localDateTimeToLong(value: LocalDateTime?): Long? =
        value?.toInstant(ZoneOffset.UTC)?.toEpochMilli()
    @TypeConverter fun longToLocalDateTime(value: Long?): LocalDateTime? =
        value?.let { LocalDateTime.ofInstant(Instant.ofEpochMilli(it), ZoneOffset.UTC) }
}
