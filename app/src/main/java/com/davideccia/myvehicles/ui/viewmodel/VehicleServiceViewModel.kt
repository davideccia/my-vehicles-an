package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleServiceRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class VehicleServiceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())

    val services: Flow<PagingData<VehicleService>> = repository.getAllPaged().cachedIn(viewModelScope)

    fun addService(service: VehicleService) = viewModelScope.launch { repository.insert(service) }
    fun editService(service: VehicleService) = viewModelScope.launch { repository.update(service) }
    fun deleteService(service: VehicleService) = viewModelScope.launch { repository.delete(service) }
}
