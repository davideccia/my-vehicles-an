package com.davideccia.myvehicles.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import java.time.LocalDate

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
