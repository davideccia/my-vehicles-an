package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDateTime

@RunWith(AndroidJUnit4::class)
class VehicleRefuelDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VehicleRefuelDao
    private lateinit var vehicleDao: VehicleDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.vehicleRefuelDao()
        vehicleDao = db.vehicleDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    private suspend fun insertVehicle() {
        vehicleDao.insert(Vehicle(id = "v1", plateNumber = "AA000AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.LITERS))
    }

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

    private suspend fun loadPage() =
        dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page

    @Test
    fun create_insertsRefuel() = runTest {
        insertVehicle()
        dao.insert(refuel())
        assertEquals(1, loadPage().data.size)
    }

    @Test
    fun read_returnsInsertedRefuel() = runTest {
        insertVehicle()
        dao.insert(refuel())
        val result = loadPage()
        assertEquals("r1", result.data[0].id)
        assertEquals(40.0, result.data[0].liters, 0.001)
    }

    @Test
    fun update_changesRefuel() = runTest {
        insertVehicle()
        dao.insert(refuel())
        dao.update(refuel().copy(liters = 55.0, totalPrice = 101.75))
        val result = loadPage()
        assertEquals(55.0, result.data[0].liters, 0.001)
    }

    @Test
    fun delete_removesRefuel() = runTest {
        insertVehicle()
        val r = refuel()
        dao.insert(r)
        dao.delete(r)
        assertEquals(0, loadPage().data.size)
    }

    @Test
    fun getMaxOdometerForVehicle_returnsMaxAcrossMultipleRefuels() = runTest {
        insertVehicle()
        dao.insert(refuel().copy(id = "r1", odometer = 10000L))
        dao.insert(refuel().copy(id = "r2", odometer = 15000L))
        dao.insert(refuel().copy(id = "r3", odometer = 12000L))
        assertEquals(15000L, dao.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_ignoresOtherVehicles() = runTest {
        insertVehicle()
        vehicleDao.insert(Vehicle(id = "v2", plateNumber = "BB111BB", brand = "Fiat", model = "500", year = 2021, fuelType = FuelType.PETROL, fuelUnit = FuelUnit.LITERS))
        dao.insert(refuel().copy(id = "r1", vehicleId = "v1", odometer = 10000L))
        dao.insert(refuel().copy(id = "r2", vehicleId = "v2", odometer = 99000L))
        assertEquals(10000L, dao.getMaxOdometerForVehicle("v1"))
    }

    @Test
    fun getMaxOdometerForVehicle_returnsNullWhenNoData() = runTest {
        assertNull(dao.getMaxOdometerForVehicle("v1"))
    }
}
