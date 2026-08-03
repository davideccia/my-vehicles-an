package com.davideccia.myvehicles.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.VehicleCount
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VehicleServiceRepositoryTest {

    private val fakeDao = FakeVehicleServiceDao()
    private val repo = VehicleServiceRepository(fakeDao)

    private fun service() = VehicleService(
        id = "s1",
        vehicleId = "v1",
        vehicleServiceTypeId = "st1",
        date = LocalDate.of(2024, 3, 10),
        amount = 89.50,
        odometer = 20000L
    )

    @Test
    fun create_insertsService() = runTest {
        repo.insert(service())
        assertEquals(1, fakeDao.items.size)
    }

    @Test
    fun read_countReturnsInsertedService() = runTest {
        repo.insert(service())
        assertEquals(1, repo.countByVehicleId("v1"))
    }

    @Test
    fun update_changesService() = runTest {
        repo.insert(service())
        repo.update(service().copy(amount = 120.0))
        assertEquals(120.0, fakeDao.items[0].amount, 0.001)
    }

    @Test
    fun delete_removesService() = runTest {
        val s = service()
        repo.insert(s)
        repo.delete(s)
        assertTrue(fakeDao.items.isEmpty())
    }

    @Test
    fun getMaxOdometerForVehicle_delegatesToDao() = runTest {
        fakeDao.maxOdometerResult = 25000L
        assertEquals(25000L, repo.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_returnsNullWhenNoneSet() = runTest {
        assertEquals(null, repo.getMaxOdometerForVehicle("v1"))
    }
}

private class FakeVehicleServiceDao : VehicleServiceDao {
    val items = mutableListOf<VehicleService>()
    var maxOdometerResult: Long? = null

    override fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleService> =
        object : PagingSource<Int, VehicleService>() {
            override fun getRefreshKey(state: PagingState<Int, VehicleService>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VehicleService> =
                LoadResult.Page(items.toList(), null, null)
        }

    override suspend fun insert(service: VehicleService) {
        items.add(service)
    }

    override suspend fun update(service: VehicleService) {
        val idx = items.indexOfFirst { it.id == service.id }
        if (idx >= 0) items[idx] = service
    }

    override suspend fun delete(service: VehicleService) {
        items.remove(service)
    }

    override suspend fun countByVehicleId(vehicleId: String) =
        items.count { it.vehicleId == vehicleId }

    override fun getCountByVehicle(): Flow<List<VehicleCount>> = flowOf(emptyList())
    override fun getMaxOdometerByVehicle(): Flow<List<VehicleMaxOdometer>> = flowOf(emptyList())
    override suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? = maxOdometerResult

    override fun getLastServiceByVehicleAndType(): Flow<List<ServiceTypeLastService>> = flowOf(emptyList())

    override suspend fun getSpendByServiceType(
        vehicleId: String?,
        fromEpochDay: Long?,
        toEpochDay: Long?,
    ): List<ServiceTypeSpendRow> = emptyList()

    override suspend fun getTotalSpendByVehicle(
        fromEpochDay: Long?,
        toEpochDay: Long?,
    ): List<VehicleServiceSpendRow> = emptyList()

    override suspend fun getMostExpensiveService(
        vehicleId: String?,
        fromEpochDay: Long?,
        toEpochDay: Long?,
    ): MostExpensiveServiceRow? = null

    override suspend fun backupData(): List<VehicleService> = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleService>) { this.items.addAll(items) }
}
