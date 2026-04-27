package com.davideccia.myvehicles.data

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import kotlinx.coroutines.flow.Flow

class VehicleRepository(private val dao: VehicleDao) {
    fun getAllPaged(): Flow<PagingData<Vehicle>> =
        Pager(PagingConfig(pageSize = 20)) { dao.getAllPaged() }.flow

    fun getAll(): Flow<List<Vehicle>> = dao.getAll()

    suspend fun insert(vehicle: Vehicle) = dao.insert(vehicle)
    suspend fun update(vehicle: Vehicle) = dao.update(vehicle)
    suspend fun delete(vehicle: Vehicle) = dao.delete(vehicle)
}
