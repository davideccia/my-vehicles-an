package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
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

    private suspend fun insertVehicle(id: String = "v1") {
        vehicleDao.insert(
            Vehicle(id = id, plateNumber = "AA${id}AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL)
        )
    }

    private suspend fun insertServiceType(id: String = "st1") {
        serviceTypeDao.insert(VehicleServiceType(id = id, icon = "wrench", label = "Oil Change"))
    }

    private fun reminder(id: String = "rem1", vehicleId: String = "v1", serviceTypeId: String = "st1") =
        VehicleServiceReminder(id = id, vehicleId = vehicleId, vehicleServiceTypeId = serviceTypeId, every = 10000)

    private suspend fun loadPage(vehicleId: String?): PagingSource.LoadResult.Page<Int, VehicleServiceReminder> {
        return dao.getAllPaged(vehicleId).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
    }

    @Test
    fun insert_and_getAllPaged_returnsReminder() = runTest {
        insertVehicle()
        insertServiceType()
        dao.insert(reminder())
        val result = loadPage(null)
        assertEquals(1, result.data.size)
        assertEquals("rem1", result.data[0].id)
        assertEquals(10000, result.data[0].every)
    }

    @Test
    fun update_reminder_updatesRecord() = runTest {
        insertVehicle()
        insertServiceType()
        dao.insert(reminder())
        dao.update(reminder().copy(every = 15000))
        val result = loadPage(null)
        assertEquals(15000, result.data[0].every)
    }

    @Test
    fun delete_reminder_removesRecord() = runTest {
        insertVehicle()
        insertServiceType()
        val rem = reminder()
        dao.insert(rem)
        dao.delete(rem)
        assertEquals(0, loadPage(null).data.size)
    }

    @Test
    fun countByVehicleId_returnsCorrectCount() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        insertServiceType()
        dao.insert(reminder(id = "rem1", vehicleId = "v1"))
        dao.insert(reminder(id = "rem2", vehicleId = "v1"))
        dao.insert(reminder(id = "rem3", vehicleId = "v2"))
        assertEquals(2, dao.countByVehicleId("v1"))
        assertEquals(1, dao.countByVehicleId("v2"))
        assertEquals(0, dao.countByVehicleId("v3"))
    }

    @Test
    fun getAllPaged_withVehicleIdFilter_returnsOnlyMatchingVehicle() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        insertServiceType()
        dao.insert(reminder(id = "rem1", vehicleId = "v1"))
        dao.insert(reminder(id = "rem2", vehicleId = "v2"))
        val result = loadPage("v1")
        assertEquals(1, result.data.size)
        assertEquals("v1", result.data[0].vehicleId)
    }

    @Test
    fun getAllPaged_withNullFilter_returnsAllReminders() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        insertServiceType()
        dao.insert(reminder(id = "rem1", vehicleId = "v1"))
        dao.insert(reminder(id = "rem2", vehicleId = "v2"))
        assertEquals(2, loadPage(null).data.size)
    }
}
