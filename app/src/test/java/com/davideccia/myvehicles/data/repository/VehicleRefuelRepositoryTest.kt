package com.davideccia.myvehicles.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.davideccia.myvehicles.data.VehicleCount
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.RefuelDateRow
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDateTime

class VehicleRefuelRepositoryTest {

    private val fakeDao = FakeVehicleRefuelDao()
    private val repo = VehicleRefuelRepository(fakeDao)

    private fun refuel() = VehicleRefuel(
        id = "r1",
        vehicleId = "v1",
        date = LocalDateTime.of(2024, 1, 15, 12, 0),
        unitPrice = 1.85,
        liters = 40.0,
        totalPrice = 74.0,
        tankStatus = 100,
        odometer = 10000L
    )

    @Test
    fun create_insertsRefuel() = runTest {
        repo.insert(refuel())
        assertEquals(1, fakeDao.items.size)
    }

    @Test
    fun read_countReturnsInsertedRefuel() = runTest {
        repo.insert(refuel())
        assertEquals(1, repo.countByVehicleId("v1"))
    }

    @Test
    fun update_changesRefuel() = runTest {
        repo.insert(refuel())
        repo.update(refuel().copy(liters = 55.0))
        assertEquals(55.0, fakeDao.items[0].liters, 0.001)
    }

    @Test
    fun delete_removesRefuel() = runTest {
        val r = refuel()
        repo.insert(r)
        repo.delete(r)
        assertTrue(fakeDao.items.isEmpty())
    }

    @Test
    fun getMaxOdometerForVehicle_delegatesToDao() = runTest {
        fakeDao.maxOdometerResult = 12000L
        assertEquals(12000L, repo.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_returnsNullWhenNoneSet() = runTest {
        assertEquals(null, repo.getMaxOdometerForVehicle("v1"))
    }
}

private class FakeVehicleRefuelDao : VehicleRefuelDao {
    val items = mutableListOf<VehicleRefuel>()
    var maxOdometerResult: Long? = null

    override fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleRefuel> =
        object : PagingSource<Int, VehicleRefuel>() {
            override fun getRefreshKey(state: PagingState<Int, VehicleRefuel>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VehicleRefuel> =
                LoadResult.Page(items.toList(), null, null)
        }

    override suspend fun insert(refuel: VehicleRefuel) {
        items.add(refuel)
    }

    override suspend fun update(refuel: VehicleRefuel) {
        val idx = items.indexOfFirst { it.id == refuel.id }
        if (idx >= 0) items[idx] = refuel
    }

    override suspend fun delete(refuel: VehicleRefuel) {
        items.remove(refuel)
    }

    override suspend fun countByVehicleId(vehicleId: String) =
        items.count { it.vehicleId == vehicleId }

    override fun getCountByVehicle(): Flow<List<VehicleCount>> = flowOf(emptyList())
    override fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>> = flowOf(emptyList())
    override suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? = maxOdometerResult

    override suspend fun backupData(): List<VehicleRefuel> = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleRefuel>) { this.items.addAll(items) }

    override suspend fun getRefuelsWithOdometer(vehicleId: String?): List<VehicleRefuel> =
        items.filter { it.odometer != null && (vehicleId == null || it.vehicleId == vehicleId) }
            .sortedWith(compareBy({ it.vehicleId }, { it.date }))

    override suspend fun getAveragePriceByFuelUnit(vehicleId: String?, fromMillis: Long?, toMillisExclusive: Long?): List<AveragePriceByFuelUnitRow> =
        emptyList()

    override suspend fun getTotalSpendByVehicle(fromMillis: Long?, toMillisExclusive: Long?): List<VehicleSpendRow> =
        emptyList()

    override suspend fun getMostExpensiveRefuel(
        vehicleId: String?,
        fromMillis: Long?,
        toMillisExclusive: Long?,
    ): MostExpensiveRefuelRow? = null

    override suspend fun getRefuelDates(vehicleId: String?): List<RefuelDateRow> =
        emptyList()
}
