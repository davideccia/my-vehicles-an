package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.ServiceTypeLastOdometer
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleServiceReminderRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class VehicleServiceReminderViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repository = VehicleServiceReminderRepository(db.vehicleServiceReminderDao())

    val reminders: Flow<PagingData<VehicleServiceReminder>> = repository.getAllPaged().cachedIn(viewModelScope)

    val maxRefuelOdometerByVehicle: StateFlow<List<VehicleMaxOdometer>> =
        db.vehicleRefuelDao().getMaxOdometerByVehicle()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val maxServiceOdometerByVehicle: StateFlow<List<VehicleMaxOdometer>> =
        db.vehicleServiceDao().getMaxOdometerByVehicle()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val lastServiceOdometerByVehicleAndType: StateFlow<List<ServiceTypeLastOdometer>> =
        db.vehicleServiceDao().getLastOdometerByVehicleAndType()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addReminder(reminder: VehicleServiceReminder) = viewModelScope.launch { repository.insert(reminder) }
    fun editReminder(reminder: VehicleServiceReminder) = viewModelScope.launch { repository.update(reminder) }
    fun deleteReminder(reminder: VehicleServiceReminder) = viewModelScope.launch { repository.delete(reminder) }
}
