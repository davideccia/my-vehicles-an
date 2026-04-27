package com.davideccia.myvehicles.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "vehicle_service_types")
data class VehicleServiceType(
    @PrimaryKey val id: String,
    val icon: String,
    val label: String
)
