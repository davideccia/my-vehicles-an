package com.davideccia.myvehicles.car

import android.content.Context
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import com.davideccia.myvehicles.data.repository.RefuelReportsRepository
import com.davideccia.myvehicles.data.repository.ServiceReportsRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/** Aggregated report values for a single [ReportFilters] selection, ready to render on Auto. */
data class CarReportsSnapshot(
    val fuelSpend: Double?,
    val serviceSpend: Double?,
    val costPerKm: Double?,
    val consumptionPer100Km: Double?,
    val avgFuelPrice: Double?,
    val fuelUnit: FuelUnit?,
)

/**
 * Data access for the Android Auto surface. Built directly from a [Context] — no Activity,
 * no ViewModel — since `androidx.car.app.Session` is not a `ViewModelStoreOwner` and the
 * report repositories are thin enough to construct on the spot, same as every phone ViewModel
 * does from `AppDatabase.getInstance()`.
 */
class CarReportsLoader(context: Context) {
    private val db = AppDatabase.getInstance(context)
    private val refuelReports = RefuelReportsRepository(db.vehicleRefuelDao())
    private val serviceReports = ServiceReportsRepository(db.vehicleServiceDao())
    private val vehicleRepo = VehicleRepository(db.vehicleDao())

    suspend fun vehicles(): List<Vehicle> = vehicleRepo.getAll().first()

    suspend fun load(filters: ReportFilters): CarReportsSnapshot = coroutineScope {
        val fuelSpendDeferred = async { refuelReports.totalSpendByVehicle(filters.year, filters.month) }
        val serviceSpendDeferred = async { serviceReports.totalSpendByVehicle(filters.year, filters.month) }
        val costPerKmDeferred = async { refuelReports.costPerKm(filters) }
        val consumptionDeferred = async { refuelReports.averageConsumption(filters) }
        val avgPriceDeferred = async { refuelReports.averagePriceByFuelUnit(filters) }

        // totalSpendByVehicle carries no :vehicleId param in SQL (see RefuelReportsRepository /
        // ServiceReportsRepository) — it always returns one row per vehicle, so the vehicle
        // filter has to be applied here rather than trusted to the query.
        val fuelSpend = fuelSpendDeferred.await()
            .filterFuelSpendByVehicle(filters.vehicleId)
            .sumOfOrNull { it.total }
        val serviceSpend = serviceSpendDeferred.await()
            .filterServiceSpendByVehicle(filters.vehicleId)
            .sumOfOrNull { it.total }

        // costPerKm/averageConsumption already scope to filters.vehicleId at the DAO fetch
        // (getRefuelsWithOdometer(vehicleId)), so with "all vehicles" this aggregates every
        // vehicle's totals into one weighted figure instead of picking just the first row.
        val costPerKmRows = costPerKmDeferred.await()
        val costPerKm = costPerKmRows.takeIf { it.isNotEmpty() }?.let { rows ->
            val totalCost = rows.sumOf { it.totalCost }
            val totalKm = rows.sumOf { it.totalKm }
            totalCost.takeIf { totalKm > 0 }?.div(totalKm)
        }

        val consumptionRows = consumptionDeferred.await()
        val consumption = consumptionRows.takeIf { it.isNotEmpty() }?.let { rows ->
            val totalLiters = rows.sumOf { it.totalLiters }
            val totalKm = rows.sumOf { it.totalKm }
            totalLiters.takeIf { totalKm > 0 }?.div(totalKm)?.times(100)
        }

        val avgPriceRow = avgPriceDeferred.await().firstOrNull()

        CarReportsSnapshot(
            fuelSpend = fuelSpend,
            serviceSpend = serviceSpend,
            costPerKm = costPerKm,
            consumptionPer100Km = consumption,
            avgFuelPrice = avgPriceRow?.avgPrice,
            fuelUnit = avgPriceRow?.fuelUnit,
        )
    }
}

private fun <T> List<T>.sumOfOrNull(selector: (T) -> Double): Double? =
    takeIf { it.isNotEmpty() }?.sumOf(selector)

private fun List<VehicleSpendRow>.filterFuelSpendByVehicle(vehicleId: String?): List<VehicleSpendRow> =
    if (vehicleId == null) this else filter { it.vehicleId == vehicleId }

private fun List<VehicleServiceSpendRow>.filterServiceSpendByVehicle(vehicleId: String?): List<VehicleServiceSpendRow> =
    if (vehicleId == null) this else filter { it.vehicleId == vehicleId }
