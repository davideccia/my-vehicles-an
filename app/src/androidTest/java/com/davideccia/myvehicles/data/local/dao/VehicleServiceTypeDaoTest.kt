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

    private fun serviceType() = VehicleServiceType(id = "st1", icon = "build", label = "Oil Change")

    @Test
    fun create_insertsServiceType() = runTest {
        dao.insert(serviceType())
        assertEquals(1, dao.getAll().first().size)
    }

    @Test
    fun read_returnsInsertedServiceType() = runTest {
        dao.insert(serviceType())
        val result = dao.getAll().first()
        assertEquals("st1", result[0].id)
        assertEquals("Oil Change", result[0].label)
    }

    @Test
    fun update_changesServiceType() = runTest {
        dao.insert(serviceType())
        dao.update(serviceType().copy(label = "Engine Oil", icon = "engineering"))
        val result = dao.getAll().first()
        assertEquals("Engine Oil", result[0].label)
        assertEquals("engineering", result[0].icon)
    }

    @Test
    fun delete_removesServiceType() = runTest {
        val st = serviceType()
        dao.insert(st)
        dao.delete(st)
        assertTrue(dao.getAll().first().isEmpty())
    }
}
