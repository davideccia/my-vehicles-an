package com.davideccia.myvehicles.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDateTime

@Entity(tableName = "vehicle_refuels")
data class VehicleRefuel(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "vehicle_id") val vehicleId: String,
    val date: LocalDateTime,
    @ColumnInfo(name = "unit_price") val unitPrice: Double,
    val liters: Double,
    @ColumnInfo(name = "total_price") val totalPrice: Double,
    @ColumnInfo(name = "tank_status") val tankStatus: Int? = null,
    val place: String? = null,
    val odometer: Long? = null
)
