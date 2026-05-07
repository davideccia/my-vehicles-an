package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.reports.AverageIntervalRow
import com.davideccia.myvehicles.data.reports.ConsumptionRow
import com.davideccia.myvehicles.data.reports.CostPerKmRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import java.time.LocalDate
import java.time.temporal.ChronoUnit

class RefuelReportsRepository(private val dao: VehicleRefuelDao) {

    suspend fun costPerKm(vehicleId: String?): List<CostPerKmRow> {
        return dao.getRefuelsWithOdometer(vehicleId)
            .groupBy { it.vehicleId }
            .flatMap { (_, refuels) ->
                refuels.zipWithNext { prev, curr ->
                    val kmDelta = curr.odometer!! - prev.odometer!!
                    if (kmDelta <= 0) null
                    else CostPerKmRow(
                        refuelId = curr.id,
                        vehicleId = curr.vehicleId,
                        date = curr.date,
                        kmDelta = kmDelta,
                        totalPrice = curr.totalPrice,
                        costPerKm = curr.totalPrice / kmDelta,
                    )
                }.filterNotNull()
            }
            .sortedByDescending { it.date }
    }

    suspend fun averageConsumption(vehicleId: String?): List<ConsumptionRow> {
        return dao.getRefuelsWithOdometer(vehicleId)
            .groupBy { it.vehicleId }
            .flatMap { (_, refuels) ->
                refuels.zipWithNext { prev, curr ->
                    val kmDelta = curr.odometer!! - prev.odometer!!
                    if (kmDelta <= 0) null
                    else ConsumptionRow(
                        refuelId = curr.id,
                        vehicleId = curr.vehicleId,
                        date = curr.date,
                        kmDelta = kmDelta,
                        liters = curr.liters,
                        litersPer100Km = curr.liters / kmDelta * 100,
                    )
                }.filterNotNull()
            }
            .sortedByDescending { it.date }
    }

    suspend fun averagePricePerLiter(filters: ReportFilters): Double? {
        val range = toEpochDayRange(filters.year, filters.month)
        return dao.getAveragePricePerLiter(
            vehicleId = filters.vehicleId,
            fromEpochDay = range?.first,
            toEpochDay = range?.second,
        )
    }

    suspend fun totalSpendByVehicle(year: Int?, month: Int?): List<VehicleSpendRow> {
        val range = toEpochDayRange(year, month)
        return dao.getTotalSpendByVehicle(
            fromEpochDay = range?.first,
            toEpochDay = range?.second,
        )
    }

    suspend fun mostExpensiveRefuel(vehicleId: String?): MostExpensiveRefuelRow? {
        return dao.getMostExpensiveRefuel(vehicleId)
    }

    suspend fun averageRefuelInterval(vehicleId: String?): List<AverageIntervalRow> {
        return dao.getRefuelDates(vehicleId)
            .groupBy { it.vehicleId }
            .mapNotNull { (vId, rows) ->
                val dates = rows.mapNotNull { it.date }
                if (dates.size < 2) return@mapNotNull null
                val deltas = dates.zipWithNext { a, b -> ChronoUnit.DAYS.between(a, b) }
                AverageIntervalRow(
                    vehicleId = vId,
                    avgDays = deltas.average(),
                    sampleSize = deltas.size,
                )
            }
    }

    private fun toEpochDayRange(year: Int?, month: Int?): Pair<Long, Long>? {
        if (year == null) return null
        return if (month != null) {
            val from = LocalDate.of(year, month, 1)
            val to = from.plusMonths(1).minusDays(1)
            from.toEpochDay() to to.toEpochDay()
        } else {
            val from = LocalDate.of(year, 1, 1)
            val to = LocalDate.of(year, 12, 31)
            from.toEpochDay() to to.toEpochDay()
        }
    }
}
