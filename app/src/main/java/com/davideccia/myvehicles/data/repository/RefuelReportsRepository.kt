package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.reports.AverageIntervalRow
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.ConsumptionRow
import com.davideccia.myvehicles.data.reports.CostPerKmRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import com.davideccia.myvehicles.data.reports.toEpochMillisRange
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit

class RefuelReportsRepository(private val dao: VehicleRefuelDao) {

    // Note: costPerKm/averageConsumption deliberately fetch refuels *unfiltered by date*.
    // A km delta needs the previous refuel even when it falls outside the selected period,
    // so the range filter is applied to `curr.date` only and the whole delta is attributed
    // to the period the later refuel belongs to. Filtering in SQL would drop the anchor row.
    suspend fun costPerKm(filters: ReportFilters): List<CostPerKmRow> {
        return dao.getRefuelsWithOdometer(filters.vehicleId)
            .groupBy { it.vehicleId }
            .mapNotNull { (vId, refuels) ->
                var totalKm = 0L
                var totalCost = 0.0
                refuels.zipWithNext { prev, curr ->
                    val kmDelta = curr.odometer!! - prev.odometer!!
                    if (kmDelta > 0 && curr.date.inRange(filters.year, filters.month)) {
                        totalKm += kmDelta
                        totalCost += curr.totalPrice
                    }
                }
                if (totalKm == 0L) null
                else CostPerKmRow(
                    vehicleId = vId,
                    totalKm = totalKm,
                    totalCost = totalCost,
                    costPerKm = totalCost / totalKm,
                )
            }
            .sortedByDescending { it.costPerKm }
    }

    suspend fun averageConsumption(filters: ReportFilters): List<ConsumptionRow> {
        return dao.getRefuelsWithOdometer(filters.vehicleId)
            .groupBy { it.vehicleId }
            .mapNotNull { (vId, refuels) ->
                var totalKm = 0L
                var totalLiters = 0.0
                refuels.zipWithNext { prev, curr ->
                    val kmDelta = curr.odometer!! - prev.odometer!!
                    if (kmDelta > 0 && curr.date.inRange(filters.year, filters.month)) {
                        totalKm += kmDelta
                        totalLiters += curr.liters
                    }
                }
                if (totalKm == 0L) null
                else ConsumptionRow(
                    vehicleId = vId,
                    totalKm = totalKm,
                    totalLiters = totalLiters,
                    litersPer100Km = totalLiters / totalKm * 100,
                )
            }
            .sortedByDescending { it.litersPer100Km }
    }

    suspend fun averagePriceByFuelUnit(filters: ReportFilters): List<AveragePriceByFuelUnitRow> {
        val range = toEpochMillisRange(filters.year, filters.month)
        return dao.getAveragePriceByFuelUnit(
            vehicleId = filters.vehicleId,
            fromMillis = range?.first,
            toMillisExclusive = range?.second,
        )
    }

    suspend fun totalSpendByVehicle(year: Int?, month: Int?): List<VehicleSpendRow> {
        val range = toEpochMillisRange(year, month)
        return dao.getTotalSpendByVehicle(
            fromMillis = range?.first,
            toMillisExclusive = range?.second,
        )
    }

    suspend fun mostExpensiveRefuel(filters: ReportFilters): MostExpensiveRefuelRow? {
        val range = filters.toEpochMillisRange()
        return dao.getMostExpensiveRefuel(
            vehicleId = filters.vehicleId,
            fromMillis = range?.first,
            toMillisExclusive = range?.second,
        )
    }

    suspend fun averageRefuelInterval(vehicleId: String?): List<AverageIntervalRow> {
        return dao.getRefuelDates(vehicleId)
            .groupBy { it.vehicleId }
            .mapNotNull { (vId, rows) ->
                val dates = rows.mapNotNull { it.date }
                if (dates.size < 2) return@mapNotNull null
                val deltas = dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a.toLocalDate(), b.toLocalDate()) }
                AverageIntervalRow(
                    vehicleId = vId,
                    avgDays = deltas.average(),
                    sampleSize = deltas.size,
                )
            }
    }

    private fun LocalDateTime.inRange(year: Int?, month: Int?): Boolean {
        if (year != null && this.year != year) return false
        if (month != null && this.monthValue != month) return false
        return true
    }

}
