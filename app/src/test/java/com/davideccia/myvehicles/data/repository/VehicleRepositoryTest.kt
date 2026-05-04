package com.davideccia.myvehicles.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleRepositoryTest {

    private val fakeDao = FakeVehicleDao()
    private val repo = VehicleRepository(fakeDao)

    private fun vehicle() = Vehicle(
        id = "v1",
        plateNumber = "AA000AA",
        brand = "Fiat",
        model = "500",
        year = 2020,
        fuelType = FuelType.PETROL,
        fuelUnit = FuelUnit.LITERS
    )

    @Test
    fun create_insertsVehicle() = runTest {
        repo.insert(vehicle())
        assertEquals(1, fakeDao.items.size)
    }

    @Test
    fun read_returnsInsertedVehicle() = runTest {
        repo.insert(vehicle())
        val result = repo.getAll().first()
        assertEquals(1, result.size)
        assertEquals("v1", result[0].id)
    }

    @Test
    fun update_changesVehicle() = runTest {
        repo.insert(vehicle())
        repo.update(vehicle().copy(brand = "Alfa Romeo"))
        val result = repo.getAll().first()
        assertEquals("Alfa Romeo", result[0].brand)
    }

    @Test
    fun delete_removesVehicle() = runTest {
        val v = vehicle()
        repo.insert(v)
        repo.delete(v)
        assertTrue(repo.getAll().first().isEmpty())
    }

    @Test
    fun getById_returnsVehicleWhenExists() = runTest {
        repo.insert(vehicle())
        assertNotNull(repo.getById("v1"))
        assertEquals("v1", repo.getById("v1")?.id)
    }

    @Test
    fun getById_returnsNullWhenNotFound() = runTest {
        assertNull(repo.getById("unknown"))
    }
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

    override suspend fun insert(vehicle: Vehicle) {
        items.add(vehicle)
    }

    override suspend fun update(vehicle: Vehicle) {
        val idx = items.indexOfFirst { it.id == vehicle.id }
        if (idx >= 0) items[idx] = vehicle
    }

    override suspend fun delete(vehicle: Vehicle) {
        items.remove(vehicle)
    }

    override suspend fun getById(id: String): Vehicle? = items.find { it.id == id }
    override suspend fun backupData(): List<Vehicle> = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<Vehicle>) { this.items.addAll(items) }
}
