package com.davideccia.myvehicles.data

import java.time.LocalDate

data class ServiceTypeLastService(
    val vehicleId: String,
    val vehicleServiceTypeId: String,
    val lastOdometer: Long,
    val lastDate: LocalDate?,
    val lastAmount: Double?
)
