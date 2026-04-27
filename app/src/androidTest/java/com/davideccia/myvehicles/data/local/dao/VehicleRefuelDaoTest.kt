package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.time.LocalDate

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

    private suspend fun insertVehicle(id: String = "v1") {
        vehicleDao.insert(
            Vehicle(id = id, plateNumber = "AA${id}AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL)
        )
    }

    private fun refuel(id: String = "r1", vehicleId: String = "v1", odometer: Long? = 10000L) = VehicleRefuel(
        id = id,
        vehicleId = vehicleId,
        date = LocalDate.of(2024, 1, 15),
        unitPrice = 1.85,
        liters = 40.0,
        totalPrice = 74.0,
        tankStatus = 100,
        odometer = odometer
    )

    @Test
    fun insert_and_getAllPaged_returnsRefuel() = runTest {
        insertVehicle()
        dao.insert(refuel())
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(1, result.data.size)
        assertEquals("r1", result.data[0].id)
    }

    @Test
    fun update_refuel_updatesRecord() = runTest {
        insertVehicle()
        dao.insert(refuel())
        dao.update(refuel().copy(liters = 55.0, totalPrice = 101.75))
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(55.0, result.data[0].liters, 0.001)
    }

    @Test
    fun delete_refuel_removesRecord() = runTest {
        insertVehicle()
        val r = refuel()
        dao.insert(r)
        dao.delete(r)
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(0, result.data.size)
    }

    @Test
    fun countByVehicleId_returnsCorrectCount() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        dao.insert(refuel(id = "r1", vehicleId = "v1"))
        dao.insert(refuel(id = "r2", vehicleId = "v1"))
        dao.insert(refuel(id = "r3", vehicleId = "v2"))
        assertEquals(2, dao.countByVehicleId("v1"))
        assertEquals(1, dao.countByVehicleId("v2"))
        assertEquals(0, dao.countByVehicleId("v3"))
    }

    @Test
    fun getAllPaged_withVehicleIdFilter_returnsOnlyMatchingVehicle() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        dao.insert(refuel(id = "r1", vehicleId = "v1"))
        dao.insert(refuel(id = "r2", vehicleId = "v2"))
        val result = dao.getAllPaged("v1").load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(1, result.data.size)
        assertEquals("v1", result.data[0].vehicleId)
    }

    @Test
    fun getMaxOdometerByVehicle_returnsMaxOdometer() = runTest {
        insertVehicle("v1")
        dao.insert(refuel(id = "r1", vehicleId = "v1", odometer = 10000L))
        dao.insert(refuel(id = "r2", vehicleId = "v1", odometer = 15000L))
        dao.insert(refuel(id = "r3", vehicleId = "v1", odometer = 12000L))
        val result = dao.getMaxOdometerByVehicle().first()
        assertEquals(1, result.size)
        assertEquals(15000L, result[0].maxOdometer)
    }
}
