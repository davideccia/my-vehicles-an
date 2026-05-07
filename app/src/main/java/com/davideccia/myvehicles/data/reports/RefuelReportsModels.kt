package com.davideccia.myvehicles.data.reports

import androidx.room.ColumnInfo
import java.time.LocalDate

// DAO projection rows
data class VehicleSpendRow(
    @ColumnInfo(name = "vehicleId") val vehicleId: String,
    @ColumnInfo(name = "total") val total: Double,
)

data class MostExpensiveRefuelRow(
    @ColumnInfo(name = "vehicleId") val vehicleId: String,
    @ColumnInfo(name = "date") val date: LocalDate?,
    @ColumnInfo(name = "place") val place: String?,
    @ColumnInfo(name = "unitPrice") val unitPrice: Double,
)

data class RefuelDateRow(
    @ColumnInfo(name = "vehicleId") val vehicleId: String,
    @ColumnInfo(name = "date") val date: LocalDate?,
)

// Derived domain models (computed in repository)
data class CostPerKmRow(
    val refuelId: String,
    val vehicleId: String,
    val date: LocalDate,
    val kmDelta: Long,
    val totalPrice: Double,
    val costPerKm: Double,
)

data class ConsumptionRow(
    val refuelId: String,
    val vehicleId: String,
    val date: LocalDate,
    val kmDelta: Long,
    val liters: Double,
    val litersPer100Km: Double,
)

data class AverageIntervalRow(
    val vehicleId: String,
    val avgDays: Double,
    val sampleSize: Int,
)

data class ReportFilters(
    val vehicleId: String? = null,
    val year: Int? = null,
    val month: Int? = null,
)
