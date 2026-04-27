package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleServiceTypeRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VehicleServiceTypeViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleServiceTypeRepository(
        AppDatabase.getInstance(app).vehicleServiceTypeDao()
    )

    val serviceTypes: StateFlow<List<VehicleServiceType>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun add(type: VehicleServiceType) = viewModelScope.launch { repository.insert(type) }
    fun edit(type: VehicleServiceType) = viewModelScope.launch { repository.update(type) }
    fun delete(type: VehicleServiceType) = viewModelScope.launch { repository.delete(type) }
}
