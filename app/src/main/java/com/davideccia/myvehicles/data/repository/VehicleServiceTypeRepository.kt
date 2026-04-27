package com.davideccia.myvehicles.data.repository

import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.dao.VehicleServiceTypeDao
import kotlinx.coroutines.flow.Flow

class VehicleServiceTypeRepository(private val dao: VehicleServiceTypeDao) {
    fun getAll(): Flow<List<VehicleServiceType>> = dao.getAll()

    suspend fun insert(type: VehicleServiceType) = dao.insert(type)
    suspend fun update(type: VehicleServiceType) = dao.update(type)
    suspend fun delete(type: VehicleServiceType) = dao.delete(type)
}
