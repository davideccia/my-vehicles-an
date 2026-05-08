package com.davideccia.myvehicles.data.reports

import androidx.room.ColumnInfo
import java.time.LocalDate

data class ServiceTypeSpendRow(
    @ColumnInfo(name = "vehicleServiceTypeId") val vehicleServiceTypeId: String,
    @ColumnInfo(name = "total") val total: Double,
)

data class VehicleServiceSpendRow(
    @ColumnInfo(name = "vehicleId") val vehicleId: String,
    @ColumnInfo(name = "total") val total: Double,
)

data class MostExpensiveServiceRow(
    @ColumnInfo(name = "vehicleId") val vehicleId: String,
    @ColumnInfo(name = "vehicleServiceTypeId") val vehicleServiceTypeId: String,
    @ColumnInfo(name = "date") val date: LocalDate?,
    @ColumnInfo(name = "place") val place: String?,
    @ColumnInfo(name = "amount") val amount: Double,
)
