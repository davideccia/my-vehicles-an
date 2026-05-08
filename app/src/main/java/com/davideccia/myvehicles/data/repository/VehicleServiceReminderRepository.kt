package com.davideccia.myvehicles.data.repository

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.local.dao.VehicleServiceReminderDao
import kotlinx.coroutines.flow.Flow

class VehicleServiceReminderRepository(private val dao: VehicleServiceReminderDao) {
    fun getAllPaged(vehicleId: String? = null): Flow<PagingData<VehicleServiceReminder>> =
        Pager(PagingConfig(pageSize = 5, initialLoadSize = 5)) { dao.getAllPaged(vehicleId) }.flow

    suspend fun insert(reminder: VehicleServiceReminder) = dao.insert(reminder)
    suspend fun update(reminder: VehicleServiceReminder) = dao.update(reminder)
    suspend fun delete(reminder: VehicleServiceReminder) = dao.delete(reminder)
    suspend fun countByVehicleId(vehicleId: String): Int = dao.countByVehicleId(vehicleId)
}
