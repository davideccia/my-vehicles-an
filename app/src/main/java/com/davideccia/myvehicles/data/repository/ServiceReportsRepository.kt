package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import com.davideccia.myvehicles.data.reports.toEpochDayRange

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

    suspend fun mostExpensiveService(filters: ReportFilters): MostExpensiveServiceRow? {
        val range = filters.toEpochDayRange()
        return dao.getMostExpensiveService(
            vehicleId = filters.vehicleId,
            fromEpochDay = range?.first,
            toEpochDay = range?.second,
        )
    }
}
