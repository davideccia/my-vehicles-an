package com.davideccia.myvehicles.data.local.dao

import androidx.paging.PagingSource
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.AppDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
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

    private fun vehicle(id: String = "v1", plate: String = "AA000AA") = Vehicle(
        id = id,
        plateNumber = plate,
        brand = "Fiat",
        model = "500",
        year = 2020,
        fuelType = FuelType.PETROL
    )

    @Test
    fun getAll_empty_returnsEmptyList() = runTest {
        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test
    fun insert_and_getAll_returnsVehicle() = runTest {
        dao.insert(vehicle())
        val result = dao.getAll().first()
        assertEquals(1, result.size)
        assertEquals("v1", result[0].id)
        assertEquals("AA000AA", result[0].plateNumber)
    }

    @Test
    fun update_vehicle_updatesRecord() = runTest {
        dao.insert(vehicle())
        dao.update(vehicle().copy(brand = "Alfa Romeo", model = "Giulia"))
        val result = dao.getAll().first()
        assertEquals("Alfa Romeo", result[0].brand)
        assertEquals("Giulia", result[0].model)
    }

    @Test
    fun delete_vehicle_removesRecord() = runTest {
        val v = vehicle()
        dao.insert(v)
        dao.delete(v)
        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test(expected = android.database.sqlite.SQLiteConstraintException::class)
    fun insert_duplicatePlateNumber_throwsException() = runTest {
        dao.insert(vehicle(id = "v1", plate = "AA000AA"))
        dao.insert(vehicle(id = "v2", plate = "AA000AA"))
    }

    @Test
    fun insert_vehicle_with_custom_color_persists_correctly() = runTest {
        dao.insert(vehicle().copy(color = "#2196F3"))
        val result = dao.getAll().first()
        assertEquals("#2196F3", result[0].color)
    }

    @Test
    fun getAllPaged_returnsInsertedVehicles() = runTest {
        dao.insert(vehicle(id = "v1", plate = "AA000AA"))
        dao.insert(vehicle(id = "v2", plate = "BB111BB"))
        val pagingSource = dao.getAllPaged()
        val result = pagingSource.load(
            PagingSource.LoadParams.Refresh(key = null, loadSize = 10, placeholdersEnabled = false)
        ) as PagingSource.LoadResult.Page
        assertEquals(2, result.data.size)
    }
}
