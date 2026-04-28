package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleServiceReminderDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VehicleServiceReminderDao
    private lateinit var vehicleDao: VehicleDao
    private lateinit var serviceTypeDao: VehicleServiceTypeDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.vehicleServiceReminderDao()
        vehicleDao = db.vehicleDao()
        serviceTypeDao = db.vehicleServiceTypeDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun insertPrerequisites() {
        vehicleDao.insert(Vehicle(id = "v1", plateNumber = "AA000AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.PETROL))
        serviceTypeDao.insert(VehicleServiceType(id = "st1", icon = "build", label = "Oil Change"))
    }

    private fun reminder() = VehicleServiceReminder(
        id = "rem1",
        vehicleId = "v1",
        vehicleServiceTypeId = "st1",
        every = 10000
    )

    private suspend fun loadPage() =
        dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page

    @Test
    fun create_insertsReminder() = runTest {
        insertPrerequisites()
        dao.insert(reminder())
        assertEquals(1, loadPage().data.size)
    }

    @Test
    fun read_returnsInsertedReminder() = runTest {
        insertPrerequisites()
        dao.insert(reminder())
        val result = loadPage()
        assertEquals("rem1", result.data[0].id)
        assertEquals(10000, result.data[0].every)
    }

    @Test
    fun update_changesReminder() = runTest {
        insertPrerequisites()
        dao.insert(reminder())
        dao.update(reminder().copy(every = 15000))
        val result = loadPage()
        assertEquals(15000, result.data[0].every)
    }

    @Test
    fun delete_removesReminder() = runTest {
        insertPrerequisites()
        val rem = reminder()
        dao.insert(rem)
        dao.delete(rem)
        assertEquals(0, loadPage().data.size)
    }
}
