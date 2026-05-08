package com.davideccia.myvehicles.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.dao.VehicleServiceDao
import kotlinx.coroutines.flow.Flow

class VehicleServiceRepository(private val dao: VehicleServiceDao) {
    fun getAllPaged(vehicleId: String? = null): Flow<PagingData<VehicleService>> =
        Pager(PagingConfig(pageSize = 5, initialLoadSize = 5)) { dao.getAllPaged(vehicleId) }.flow

    suspend fun insert(service: VehicleService) = dao.insert(service)
    suspend fun update(service: VehicleService) = dao.update(service)
    suspend fun delete(service: VehicleService) = dao.delete(service)
    suspend fun countByVehicleId(vehicleId: String): Int = dao.countByVehicleId(vehicleId)
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? = dao.getMaxOdometerForVehicle(vehicleId)
}
