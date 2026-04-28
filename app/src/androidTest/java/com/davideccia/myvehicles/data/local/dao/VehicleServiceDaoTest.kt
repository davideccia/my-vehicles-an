package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType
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

    private suspend fun insertVehicle(id: String = "v1") {
        vehicleDao.insert(
            Vehicle(id = id, plateNumber = "AA${id}AA", brand = "Fiat", model = "500", year = 2020, fuelType = FuelType.PETROL)
        )
    }

    private suspend fun insertServiceType(id: String = "st1") {
        serviceTypeDao.insert(VehicleServiceType(id = id, icon = "wrench", label = "Oil Change"))
    }

    private fun service(
        id: String = "s1",
        vehicleId: String = "v1",
        serviceTypeId: String = "st1",
        date: LocalDate = LocalDate.of(2024, 3, 10),
        odometer: Long? = 20000L
    ) = VehicleService(
        id = id,
        vehicleId = vehicleId,
        vehicleServiceTypeId = serviceTypeId,
        date = date,
        amount = 89.50,
        odometer = odometer
    )

    @Test
    fun insert_and_getAllPaged_returnsService() = runTest {
        insertVehicle()
        insertServiceType()
        dao.insert(service())
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(1, result.data.size)
        assertEquals("s1", result.data[0].id)
    }

    @Test
    fun update_service_updatesRecord() = runTest {
        insertVehicle()
        insertServiceType()
        dao.insert(service())
        dao.update(service().copy(amount = 120.0, place = "Officina Roma"))
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(120.0, result.data[0].amount, 0.001)
        assertEquals("Officina Roma", result.data[0].place)
    }

    @Test
    fun delete_service_removesRecord() = runTest {
        insertVehicle()
        insertServiceType()
        val s = service()
        dao.insert(s)
        dao.delete(s)
        val result = dao.getAllPaged(null).load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(0, result.data.size)
    }

    @Test
    fun countByVehicleId_returnsCorrectCount() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        insertServiceType()
        dao.insert(service(id = "s1", vehicleId = "v1"))
        dao.insert(service(id = "s2", vehicleId = "v1"))
        dao.insert(service(id = "s3", vehicleId = "v2"))
        assertEquals(2, dao.countByVehicleId("v1"))
        assertEquals(1, dao.countByVehicleId("v2"))
        assertEquals(0, dao.countByVehicleId("v3"))
    }

    @Test
    fun getAllPaged_withVehicleIdFilter_returnsOnlyMatchingVehicle() = runTest {
        insertVehicle("v1")
        insertVehicle("v2")
        insertServiceType()
        dao.insert(service(id = "s1", vehicleId = "v1"))
        dao.insert(service(id = "s2", vehicleId = "v2"))
        val result = dao.getAllPaged("v1").load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(1, result.data.size)
        assertEquals("v1", result.data[0].vehicleId)
    }

    @Test
    fun getMaxOdometerByVehicle_returnsMaxOdometer() = runTest {
        insertVehicle("v1")
        insertServiceType()
        dao.insert(service(id = "s1", odometer = 20000L))
        dao.insert(service(id = "s2", odometer = 25000L))
        dao.insert(service(id = "s3", odometer = 22000L))
        val result = dao.getMaxOdometerByVehicle().first()
        assertEquals(1, result.size)
        assertEquals(25000L, result[0].maxOdometer)
    }

    @Test
    fun getLastServiceByVehicleAndType_returnsLatestService() = runTest {
        insertVehicle("v1")
        insertServiceType("st1")
        val earlier = LocalDate.of(2023, 6, 1)
        val later = LocalDate.of(2024, 3, 10)
        dao.insert(service(id = "s1", date = earlier, odometer = 15000L))
        dao.insert(service(id = "s2", date = later, odometer = 25000L))
        val result = dao.getLastServiceByVehicleAndType().first()
        assertEquals(1, result.size)
        assertEquals(later, result[0].lastDate)
        assertEquals(25000L, result[0].lastOdometer)
    }
}
