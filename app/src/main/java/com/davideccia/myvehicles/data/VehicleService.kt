package com.davideccia.myvehicles.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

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
