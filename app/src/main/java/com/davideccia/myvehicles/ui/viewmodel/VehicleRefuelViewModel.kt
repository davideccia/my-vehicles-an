package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class VehicleRefuelViewModel(app: Application) : AndroidViewModel(app) {
    private val repository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())

    val refuels: Flow<PagingData<VehicleRefuel>> = repository.getAllPaged().cachedIn(viewModelScope)

    fun addRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.insert(refuel) }
    fun editRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.update(refuel) }
    fun deleteRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.delete(refuel) }
}
