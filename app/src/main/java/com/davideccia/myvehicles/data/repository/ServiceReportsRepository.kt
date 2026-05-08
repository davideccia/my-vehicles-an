package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import java.time.LocalDate

class ServiceReportsRepository(private val dao: VehicleServiceDao) {

    suspend fun totalSpendByVehicle(year: Int?, month: Int?): List<VehicleServiceSpendRow> {
        val range = toEpochDayRange(year, month)
        return dao.getTotalSpendByVehicle(
            fromEpochDay = range?.first,
            toEpochDay = range?.second,
        )
    }

    suspend fun spendByServiceType(filters: ReportFilters): List<ServiceTypeSpendRow> {
        val range = toEpochDayRange(filters.year, filters.month)
        return dao.getSpendByServiceType(
            vehicleId = filters.vehicleId,
            fromEpochDay = range?.first,
            toEpochDay = range?.second,
        )
    }

    suspend fun lastServicePerType(vehicleId: String?): List<ServiceTypeLastService> {
        val all = dao.getLastServiceByVehicleAndTypeSnapshot()
        return if (vehicleId == null) all else all.filter { it.vehicleId == vehicleId }
    }

    suspend fun mostExpensiveService(vehicleId: String?): MostExpensiveServiceRow? =
        dao.getMostExpensiveService(vehicleId)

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
