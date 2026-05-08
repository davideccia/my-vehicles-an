package com.davideccia.myvehicles.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.dao.VehicleDao
import kotlinx.coroutines.flow.Flow

class VehicleRepository(private val dao: VehicleDao) {
    fun getAllPaged(): Flow<PagingData<Vehicle>> =
        Pager(PagingConfig(pageSize = 7, initialLoadSize = 7)) { dao.getAllPaged() }.flow

    fun getAll(): Flow<List<Vehicle>> = dao.getAll()

    suspend fun getById(id: String): Vehicle? = dao.getById(id)
    suspend fun insert(vehicle: Vehicle) = dao.insert(vehicle)
    suspend fun update(vehicle: Vehicle) = dao.update(vehicle)
    suspend fun delete(vehicle: Vehicle) = dao.delete(vehicle)
}
