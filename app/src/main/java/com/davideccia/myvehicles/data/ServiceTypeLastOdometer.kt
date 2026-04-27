package com.davideccia.myvehicles.data

data class ServiceTypeLastOdometer(
    val vehicleId: String,
    val vehicleServiceTypeId: String,
    val lastOdometer: Long
)