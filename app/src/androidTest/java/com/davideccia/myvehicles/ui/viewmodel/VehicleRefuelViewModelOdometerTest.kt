package com.davideccia.myvehicles.ui.viewmodel

import androidx.paging.PagingSource
import androidx.paging.PagingState
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleCount
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.RefuelDateRow
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import com.davideccia.myvehicles.data.repository.VehicleServiceRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class VehicleRefuelViewModelOdometerTest {

    private val fakeRefuelDao = FakeRefuelDao()
    private val fakeServiceDao = FakeServiceDao()
    private val fakeVehicleDao = FakeVehicleDao()
    private lateinit var viewModel: VehicleRefuelViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        viewModel = VehicleRefuelViewModel(
            ApplicationProvider.getApplicationContext(),
            VehicleRefuelRepository(fakeRefuelDao),
            VehicleServiceRepository(fakeServiceDao),
            VehicleRepository(fakeVehicleDao)
        )
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
    }

    @Test
    fun addRefuel_blocksWhenOdometerBelowMax() = runTest {
        fakeRefuelDao.items.add(refuel("r1", vehicleId = "v1", odometer = 15000))
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 10000))

        assertNotNull(result)
        assertTrue(result is SaveRecordResult.OdometerTooLow)
        assertEquals(15000L, (result as SaveRecordResult.OdometerTooLow).maxOdometer)
        assertEquals(1, fakeRefuelDao.items.size)
        job.cancel()
    }

    @Test
    fun addRefuel_savesWhenOdometerEqualToMax() = runTest {
        fakeRefuelDao.items.add(refuel("r1", vehicleId = "v1", odometer = 15000))
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 15000))

        assertTrue(result is SaveRecordResult.Success)
        assertEquals(2, fakeRefuelDao.items.size)
        job.cancel()
    }

    @Test
    fun addRefuel_savesWhenOdometerAboveMax() = runTest {
        fakeRefuelDao.items.add(refuel("r1", vehicleId = "v1", odometer = 15000))
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 20000))

        assertTrue(result is SaveRecordResult.Success)
        assertEquals(2, fakeRefuelDao.items.size)
        job.cancel()
    }

    @Test
    fun addRefuel_considersVehiclePurchaseOdometer() = runTest {
        fakeVehicleDao.items.add(vehicle("v1", purchaseOdometer = 50000))
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 30000))

        assertTrue(result is SaveRecordResult.OdometerTooLow)
        assertEquals(50000L, (result as SaveRecordResult.OdometerTooLow).maxOdometer)
        job.cancel()
    }

    @Test
    fun addRefuel_considersServiceOdometer() = runTest {
        fakeServiceDao.maxOdometerResult = 25000L
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 10000))

        assertTrue(result is SaveRecordResult.OdometerTooLow)
        assertEquals(25000L, (result as SaveRecordResult.OdometerTooLow).maxOdometer)
        job.cancel()
    }

    @Test
    fun addRefuel_savesFirstRecordWithNoMax() = runTest {
        var result: SaveRecordResult? = null
        val job = launch(UnconfinedTestDispatcher()) {
            viewModel.addRefuelResult.collect { result = it }
        }

        viewModel.addRefuel(refuel("new", vehicleId = "v1", odometer = 5000))

        assertTrue(result is SaveRecordResult.Success)
        assertEquals(1, fakeRefuelDao.items.size)
        job.cancel()
    }
}

private fun refuel(id: String = "r1", vehicleId: String = "v1", odometer: Long = 10000) = VehicleRefuel(
    id = id,
    vehicleId = vehicleId,
    date = LocalDateTime.of(2024, 1, 15, 12, 0),
    unitPrice = 1.85,
    liters = 40.0,
    totalPrice = 74.0,
    odometer = odometer
)

private fun vehicle(id: String = "v1", purchaseOdometer: Long? = null) = Vehicle(
    id = id,
    plateNumber = "AA000AA",
    brand = "Fiat",
    model = "500",
    year = 2020,
    fuelType = FuelType.PETROL,
    fuelUnit = FuelUnit.LITERS,
    purchaseOdometer = purchaseOdometer
)

private class FakeRefuelDao : VehicleRefuelDao {
    val items = mutableListOf<VehicleRefuel>()

    override fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleRefuel> =
        object : PagingSource<Int, VehicleRefuel>() {
            override fun getRefreshKey(state: PagingState<Int, VehicleRefuel>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VehicleRefuel> =
                LoadResult.Page(items.toList(), null, null)
        }

    override suspend fun insert(refuel: VehicleRefuel) { items.add(refuel) }
    override suspend fun update(refuel: VehicleRefuel) {}
    override suspend fun delete(refuel: VehicleRefuel) { items.remove(refuel) }
    override suspend fun countByVehicleId(vehicleId: String) = items.count { it.vehicleId == vehicleId }
    override fun getCountByVehicle(): Flow<List<VehicleCount>> = flowOf(emptyList())
    override fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>> = flowOf(emptyList())
    override suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? =
        items.filter { it.vehicleId == vehicleId }.mapNotNull { it.odometer }.maxOrNull()
    override suspend fun backupData() = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleRefuel>) { this.items.addAll(items) }
    override suspend fun getRefuelsWithOdometer(vehicleId: String?): List<VehicleRefuel> =
        items.filter { it.odometer != null && (vehicleId == null || it.vehicleId == vehicleId) }
            .sortedWith(compareBy({ it.vehicleId }, { it.date }))
    override suspend fun getAveragePriceByFuelUnit(vehicleId: String?, fromMillis: Long?, toMillisExclusive: Long?): List<AveragePriceByFuelUnitRow> = emptyList()
    override suspend fun getTotalSpendByVehicle(fromMillis: Long?, toMillisExclusive: Long?): List<VehicleSpendRow> = emptyList()
    override suspend fun getMostExpensiveRefuel(vehicleId: String?, fromMillis: Long?, toMillisExclusive: Long?): MostExpensiveRefuelRow? = null
    override suspend fun getRefuelDates(vehicleId: String?): List<RefuelDateRow> = emptyList()
}

private class FakeServiceDao : VehicleServiceDao {
    val items = mutableListOf<VehicleService>()
    var maxOdometerResult: Long? = null

    override fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleService> =
        object : PagingSource<Int, VehicleService>() {
            override fun getRefreshKey(state: PagingState<Int, VehicleService>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VehicleService> =
                LoadResult.Page(items.toList(), null, null)
        }

    override suspend fun insert(service: VehicleService) { items.add(service) }
    override suspend fun update(service: VehicleService) {}
    override suspend fun delete(service: VehicleService) { items.remove(service) }
    override suspend fun countByVehicleId(vehicleId: String) = items.count { it.vehicleId == vehicleId }
    override fun getCountByVehicle(): Flow<List<VehicleCount>> = flowOf(emptyList())
    override fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>> = flowOf(emptyList())
    override suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? = maxOdometerResult
    override fun getLastServiceByVehicleAndType(): Flow<List<ServiceTypeLastService>> = flowOf(emptyList())
    override suspend fun getSpendByServiceType(vehicleId: String?, fromEpochDay: Long?, toEpochDay: Long?): List<ServiceTypeSpendRow> = emptyList()
    override suspend fun getTotalSpendByVehicle(fromEpochDay: Long?, toEpochDay: Long?): List<VehicleServiceSpendRow> = emptyList()
    override suspend fun getMostExpensiveService(vehicleId: String?, fromEpochDay: Long?, toEpochDay: Long?): MostExpensiveServiceRow? = null
    override suspend fun getLastServiceByVehicleAndTypeSnapshot(): List<ServiceTypeLastService> = emptyList()
    override suspend fun backupData() = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleService>) { this.items.addAll(items) }
}

private class FakeVehicleDao : VehicleDao {
    val items = mutableListOf<Vehicle>()

    override fun getAllPaged(): PagingSource<Int, Vehicle> =
        object : PagingSource<Int, Vehicle>() {
            override fun getRefreshKey(state: PagingState<Int, Vehicle>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, Vehicle> =
                LoadResult.Page(items.toList(), null, null)
        }

    override fun getAll(): Flow<List<Vehicle>> = flowOf(items.toList())
    override suspend fun getById(id: String): Vehicle? = items.find { it.id == id }
    override suspend fun insert(vehicle: Vehicle) { items.add(vehicle) }
    override suspend fun update(vehicle: Vehicle) {}
    override suspend fun delete(vehicle: Vehicle) { items.remove(vehicle) }
    override suspend fun backupData() = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<Vehicle>) { this.items.addAll(items) }
}
