package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleServiceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleServiceViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())

    private val _vehicleFilter = MutableStateFlow<String?>(null)
    val vehicleFilter: StateFlow<String?> = _vehicleFilter.asStateFlow()

    val services: Flow<PagingData<VehicleService>> = _vehicleFilter
        .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
        .cachedIn(viewModelScope)

    fun setVehicleFilter(vehicleId: String?) { _vehicleFilter.value = vehicleId }

    fun addService(service: VehicleService) = viewModelScope.launch { repository.insert(service) }
    fun editService(service: VehicleService) = viewModelScope.launch { repository.update(service) }
    fun deleteService(service: VehicleService) = viewModelScope.launch { repository.delete(service) }
}
