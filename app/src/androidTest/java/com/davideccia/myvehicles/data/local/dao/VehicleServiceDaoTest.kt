package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

@RunWith(AndroidJUnit4::class)
class VehicleServiceDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VehicleServiceDao
    private lateinit var vehicleDao: VehicleDao
    private lateinit var serviceTypeDao: VehicleServiceTypeDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.vehicleServiceDao()
        vehicleDao = db.vehicleDao()
        serviceTypeDao = db.vehicleServiceTypeDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun insertPrerequisites() {
        vehicleDao.insert(Vehicle(id = "v1", plateNumber = "AA000AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.LITERS))
        serviceTypeDao.insert(VehicleServiceType(id = "st1", icon = "build", label = "Oil Change"))
    }

    private fun service() = VehicleService(
        id = "s1",
        vehicleId = "v1",
        vehicleServiceTypeId = "st1",
        date = LocalDate.of(2024, 3, 10),
        amount = 89.50,
        odometer = 20000L
    )

    private suspend fun loadPage() =
        dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page

    @Test
    fun create_insertsService() = runTest {
        insertPrerequisites()
        dao.insert(service())
        assertEquals(1, loadPage().data.size)
    }

    @Test
    fun read_returnsInsertedService() = runTest {
        insertPrerequisites()
        dao.insert(service())
        val result = loadPage()
        assertEquals("s1", result.data[0].id)
        assertEquals(89.50, result.data[0].amount, 0.001)
    }

    @Test
    fun update_changesService() = runTest {
        insertPrerequisites()
        dao.insert(service())
        dao.update(service().copy(amount = 120.0, place = "Officina Roma"))
        val result = loadPage()
        assertEquals(120.0, result.data[0].amount, 0.001)
        assertEquals("Officina Roma", result.data[0].place)
    }

    @Test
    fun delete_removesService() = runTest {
        insertPrerequisites()
        val s = service()
        dao.insert(s)
        dao.delete(s)
        assertEquals(0, loadPage().data.size)
    }

    @Test
    fun getMaxOdometerForVehicle_returnsMaxAcrossMultipleServices() = runTest {
        insertPrerequisites()
        dao.insert(service().copy(id = "s1", odometer = 20000L))
        dao.insert(service().copy(id = "s2", odometer = 35000L))
        dao.insert(service().copy(id = "s3", odometer = 28000L))
        assertEquals(35000L, dao.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_ignoresOtherVehicles() = runTest {
        insertPrerequisites()
        vehicleDao.insert(Vehicle(id = "v2", plateNumber = "BB111BB", brand = "Fiat", model = "500", year = 2021, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.LITERS))
        dao.insert(service().copy(id = "s1", vehicleId = "v1", odometer = 20000L))
        dao.insert(service().copy(id = "s2", vehicleId = "v2", vehicleServiceTypeId = "st1", odometer = 99000L))
        assertEquals(20000L, dao.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_returnsNullWhenNoData() = runTest {
        assertNull(dao.getMaxOdometerForVehicle("v1"))
    }
}
