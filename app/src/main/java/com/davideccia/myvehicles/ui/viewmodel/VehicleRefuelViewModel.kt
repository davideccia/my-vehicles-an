package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleRefuelViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())

    private val _vehicleFilter = MutableStateFlow<String?>(null)
    val vehicleFilter: StateFlow<String?> = _vehicleFilter.asStateFlow()

    val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
        .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
        .cachedIn(viewModelScope)

    fun setVehicleFilter(vehicleId: String?) { _vehicleFilter.value = vehicleId }

    fun addRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.insert(refuel) }
    fun editRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.update(refuel) }
    fun deleteRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.delete(refuel) }
}
