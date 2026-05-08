package com.davideccia.myvehicles.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.dao.VehicleRefuelDao
import kotlinx.coroutines.flow.Flow

class VehicleRefuelRepository(private val dao: VehicleRefuelDao) {
    fun getAllPaged(vehicleId: String? = null): Flow<PagingData<VehicleRefuel>> =
        Pager(PagingConfig(pageSize = 5, initialLoadSize = 5)) { dao.getAllPaged(vehicleId) }.flow

    suspend fun insert(refuel: VehicleRefuel) = dao.insert(refuel)
    suspend fun update(refuel: VehicleRefuel) = dao.update(refuel)
    suspend fun delete(refuel: VehicleRefuel) = dao.delete(refuel)
    suspend fun countByVehicleId(vehicleId: String): Int = dao.countByVehicleId(vehicleId)
    suspend fun getMaxOdometerForVehicle(vehicleId: String): Long? = dao.getMaxOdometerForVehicle(vehicleId)
}
