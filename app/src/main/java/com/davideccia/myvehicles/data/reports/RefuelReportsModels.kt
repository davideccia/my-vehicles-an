package com.davideccia.myvehicles.data.reports

import androidx.room.ColumnInfo
import com.davideccia.myvehicles.data.FuelUnit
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
    val vehicleId: String,
    val totalKm: Long,
    val totalCost: Double,
    val costPerKm: Double,
)

data class ConsumptionRow(
    val vehicleId: String,
    val totalKm: Long,
    val totalLiters: Double,
    val litersPer100Km: Double,
)

data class AveragePriceByFuelUnitRow(
    @ColumnInfo(name = "fuelUnit") val fuelUnit: FuelUnit,
    @ColumnInfo(name = "avgPrice") val avgPrice: Double,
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

/**
 * Inclusive epoch-day bounds for the selected year/month, or null when no year is set
 * (meaning: no date restriction). Used to feed the `fromEpochDay`/`toEpochDay` params
 * that every report query accepts.
 */
fun toEpochDayRange(year: Int?, month: Int?): Pair<Long, Long>? {
    if (year == null) return null
    return if (month != null) {
        val from = java.time.LocalDate.of(year, month, 1)
        val to = from.plusMonths(1).minusDays(1)
        from.toEpochDay() to to.toEpochDay()
    } else {
        val from = java.time.LocalDate.of(year, 1, 1)
        val to = java.time.LocalDate.of(year, 12, 31)
        from.toEpochDay() to to.toEpochDay()
    }
}

fun ReportFilters.toEpochDayRange(): Pair<Long, Long>? = toEpochDayRange(year, month)
