package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import com.davideccia.myvehicles.data.repository.VehicleServiceRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class VehicleRefuelViewModel(app: Application) : AndroidViewModel(app) {
    private var repository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private var serviceRepository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
    private var vehicleRepository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())

    @VisibleForTesting
    internal constructor(
        app: Application,
        refuelRepo: VehicleRefuelRepository,
        serviceRepo: VehicleServiceRepository,
        vehicleRepo: VehicleRepository
    ) : this(app) {
        repository = refuelRepo
        serviceRepository = serviceRepo
        vehicleRepository = vehicleRepo
    }

    private val _vehicleFilter = MutableStateFlow<String?>(null)
    val vehicleFilter: StateFlow<String?> = _vehicleFilter.asStateFlow()

    val refuels: Flow<PagingData<VehicleRefuel>> = _vehicleFilter
        .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
        .cachedIn(viewModelScope)

    private val _addRefuelResult = MutableSharedFlow<SaveRecordResult>()
    val addRefuelResult: SharedFlow<SaveRecordResult> = _addRefuelResult

    fun setVehicleFilter(vehicleId: String?) { _vehicleFilter.value = vehicleId }

    fun addRefuel(refuel: VehicleRefuel) = viewModelScope.launch {
        val newOdometer = refuel.odometer
        if (newOdometer != null) {
            val max = maxOdometerForVehicle(refuel.vehicleId)
            if (max != null && newOdometer < max) {
                _addRefuelResult.emit(SaveRecordResult.OdometerTooLow(max))
                return@launch
            }
        }
        repository.insert(refuel)
        _addRefuelResult.emit(SaveRecordResult.Success)
    }

    fun editRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.update(refuel) }
    fun deleteRefuel(refuel: VehicleRefuel) = viewModelScope.launch { repository.delete(refuel) }

    private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
        val vehicle = vehicleRepository.getById(vehicleId)
        val maxRefuel = repository.getMaxOdometerForVehicle(vehicleId)
        val maxService = serviceRepository.getMaxOdometerForVehicle(vehicleId)
        return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
    }
}
