package com.davideccia.myvehicles.data.local.dao

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.davideccia.myvehicles.data.VehicleServiceType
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
class VehicleServiceTypeDaoTest {

    private lateinit var db: AppDatabase
    private lateinit var dao: VehicleServiceTypeDao

    @Before
    fun setup() {
        db = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            AppDatabase::class.java
        ).allowMainThreadQueries().build()
        dao = db.vehicleServiceTypeDao()
    }

    @After
    fun teardown() {
        db.close()
    }

    private fun serviceType(id: String = "st1", label: String = "Oil Change") =
        VehicleServiceType(id = id, icon = "oil", label = label)

    @Test
    fun getAll_empty_returnsEmptyList() = runTest {
        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test
    fun insert_and_getAll_returnsServiceType() = runTest {
        dao.insert(serviceType())
        val result = dao.getAll().first()
        assertEquals(1, result.size)
        assertEquals("st1", result[0].id)
        assertEquals("Oil Change", result[0].label)
    }

    @Test
    fun update_serviceType_updatesRecord() = runTest {
        dao.insert(serviceType())
        dao.update(serviceType().copy(label = "Engine Oil Change", icon = "engine"))
        val result = dao.getAll().first()
        assertEquals("Engine Oil Change", result[0].label)
        assertEquals("engine", result[0].icon)
    }

    @Test
    fun delete_serviceType_removesRecord() = runTest {
        val st = serviceType()
        dao.insert(st)
        dao.delete(st)
        assertTrue(dao.getAll().first().isEmpty())
    }

    @Test
    fun getAll_orderedByLabelAscending() = runTest {
        dao.insert(serviceType(id = "st1", label = "Tires"))
        dao.insert(serviceType(id = "st2", label = "Brakes"))
        dao.insert(serviceType(id = "st3", label = "Oil Change"))
        val result = dao.getAll().first()
        assertEquals(listOf("Brakes", "Oil Change", "Tires"), result.map { it.label })
    }
}
