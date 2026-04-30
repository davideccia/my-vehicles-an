package com.davideccia.myvehicles.data.repository

import androidx.paging.PagingSource
import androidx.paging.PagingState
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.local.dao.VehicleServiceReminderDao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VehicleServiceReminderRepositoryTest {

    private val fakeDao = FakeVehicleServiceReminderDao()
    private val repo = VehicleServiceReminderRepository(fakeDao)

    private fun reminder() = VehicleServiceReminder(
        id = "rem1",
        vehicleId = "v1",
        vehicleServiceTypeId = "st1",
        every = 10000
    )

    @Test
    fun create_insertsReminder() = runTest {
        repo.insert(reminder())
        assertEquals(1, fakeDao.items.size)
    }

    @Test
    fun read_countReturnsInsertedReminder() = runTest {
        repo.insert(reminder())
        assertEquals(1, repo.countByVehicleId("v1"))
    }

    @Test
    fun update_changesReminder() = runTest {
        repo.insert(reminder())
        repo.update(reminder().copy(every = 15000))
        assertEquals(15000, fakeDao.items[0].every)
    }

    @Test
    fun delete_removesReminder() = runTest {
        val rem = reminder()
        repo.insert(rem)
        repo.delete(rem)
        assertTrue(fakeDao.items.isEmpty())
    }
}

private class FakeVehicleServiceReminderDao : VehicleServiceReminderDao {
    val items = mutableListOf<VehicleServiceReminder>()

    override fun getAllPaged(vehicleId: String?): PagingSource<Int, VehicleServiceReminder> =
        object : PagingSource<Int, VehicleServiceReminder>() {
            override fun getRefreshKey(state: PagingState<Int, VehicleServiceReminder>) = null
            override suspend fun load(params: LoadParams<Int>): LoadResult<Int, VehicleServiceReminder> =
                LoadResult.Page(items.toList(), null, null)
        }

    override suspend fun insert(reminder: VehicleServiceReminder) {
        items.add(reminder)
    }

    override suspend fun update(reminder: VehicleServiceReminder) {
        val idx = items.indexOfFirst { it.id == reminder.id }
        if (idx >= 0) items[idx] = reminder
    }

    override suspend fun delete(reminder: VehicleServiceReminder) {
        items.remove(reminder)
    }

    override suspend fun countByVehicleId(vehicleId: String) =
        items.count { it.vehicleId == vehicleId }

    override suspend fun backupData(): List<VehicleServiceReminder> = items.toList()
    override suspend fun deleteAll() { items.clear() }
    override suspend fun insertAll(items: List<VehicleServiceReminder>) { this.items.addAll(items) }
}
