package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val refuelRepository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())

    val vehicles: Flow<PagingData<Vehicle>> = repository.getAllPaged().cachedIn(viewModelScope)

    val allVehicles: StateFlow<List<Vehicle>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deleteError = MutableSharedFlow<Unit>()
    val deleteError: SharedFlow<Unit> = _deleteError

    fun addVehicle(vehicle: Vehicle) = viewModelScope.launch { repository.insert(vehicle) }
    fun editVehicle(vehicle: Vehicle) = viewModelScope.launch { repository.update(vehicle) }
    fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
        if (refuelRepository.countByVehicleId(vehicle.id) > 0) {
            _deleteError.emit(Unit)
        } else {
            repository.delete(vehicle)
        }
    }
}
