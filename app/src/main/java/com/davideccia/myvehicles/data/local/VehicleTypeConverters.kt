package com.davideccia.myvehicles.data.local

import androidx.room.TypeConverter
import com.davideccia.myvehicles.data.FuelType
import java.time.LocalDate

class VehicleTypeConverters {
    @TypeConverter fun fuelTypeToString(value: FuelType): String = value.name
    @TypeConverter fun stringToFuelType(value: String): FuelType = FuelType.valueOf(value)
    @TypeConverter fun localDateToLong(value: LocalDate?): Long? = value?.toEpochDay()
    @TypeConverter fun longToLocalDate(value: Long?): LocalDate? = value?.let { LocalDate.ofEpochDay(it) }
}