package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.dao.VehicleServiceTypeDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceTypeRepositoryTest {

    private val fakeDao = FakeVehicleServiceTypeDao()
    private val repo = VehicleServiceTypeRepository(fakeDao)

    private fun serviceType() = VehicleServiceType(id = "st1", icon = "build", label = "Oil Change")

    @Test
    fun create_insertsServiceType() = runTest {
        repo.insert(serviceType())
        assertEquals(1, fakeDao.items.size)
    }

    @Test
    fun read_returnsInsertedServiceType() = runTest {
        repo.insert(serviceType())
        val result = repo.getAll().first()
        assertEquals(1, result.size)
        assertEquals("st1", result[0].id)
    }

    @Test
    fun update_changesServiceType() = runTest {
        repo.insert(serviceType())
        repo.update(serviceType().copy(label = "Engine Oil"))
        val result = repo.getAll().first()
        assertEquals("Engine Oil", result[0].label)
    }

    @Test
    fun delete_removesServiceType() = runTest {
        val st = serviceType()
        repo.insert(st)
        repo.delete(st)
        assertTrue(repo.getAll().first().isEmpty())
    }
}

private class FakeVehicleServiceTypeDao : VehicleServiceTypeDao {
    val items = mutableListOf<VehicleServiceType>()

    override fun getAll(): Flow<List<VehicleServiceType>> = flowOf(items.toList())

    override suspend fun insert(type: VehicleServiceType) {
        items.add(type)
    }

    override suspend fun update(type: VehicleServiceType) {
        val idx = items.indexOfFirst { it.id == type.id }
        if (idx >= 0) items[idx] = type
    }

    override suspend fun delete(type: VehicleServiceType) {
        items.remove(type)
    }

    override suspend fun backupData(): List<VehicleServiceType> = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleServiceType>) { this.items.addAll(items) }
}
