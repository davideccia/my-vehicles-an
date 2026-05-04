package com.davideccia.myvehicles.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class VehicleDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VehicleDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.vehicleDao()
    }

    @After
    fun teardown() {
        db.close()
    }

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
        dao.insert(vehicle())
        assertEquals(1, dao.getAll().first().size)
    }

    @Test
    fun read_returnsInsertedVehicle() = runTest {
        dao.insert(vehicle())
        val result = dao.getAll().first()
        assertEquals("v1", result[0].id)
        assertEquals("AA000AA", result[0].plateNumber)
    }

    @Test
    fun update_changesVehicle() = runTest {
        dao.insert(vehicle())
        dao.update(vehicle().copy(brand = "Alfa Romeo", model = "Giulia"))
        val result = dao.getAll().first()
        assertEquals("Alfa Romeo", result[0].brand)
        assertEquals("Giulia", result[0].model)
    }

    @Test
    fun delete_removesVehicle() = runTest {
        val v = vehicle()
        dao.insert(v)
        dao.delete(v)
        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test
    fun getById_returnsVehicleWhenExists() = runTest {
        dao.insert(vehicle())
        val result = dao.getById("v1")
        assertNotNull(result)
        assertEquals("v1", result?.id)
    }

    @Test
    fun getById_returnsNullWhenNotFound() = runTest {
        assertNull(dao.getById("unknown"))
    }
}
