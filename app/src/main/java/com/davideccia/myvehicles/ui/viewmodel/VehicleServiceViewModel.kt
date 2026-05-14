package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.annotation.VisibleForTesting
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.AttachmentRepository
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
class VehicleServiceViewModel(app: Application) : AndroidViewModel(app) {
    private var repository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
    private var refuelRepository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private var vehicleRepository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private var attachmentRepository = AttachmentRepository(app, AppDatabase.getInstance(app).attachmentDao())

    @VisibleForTesting
    internal constructor(
        app: Application,
        serviceRepo: VehicleServiceRepository,
        refuelRepo: VehicleRefuelRepository,
        vehicleRepo: VehicleRepository
    ) : this(app) {
        repository = serviceRepo
        refuelRepository = refuelRepo
        vehicleRepository = vehicleRepo
    }

    private val _vehicleFilter = MutableStateFlow<String?>(null)
    val vehicleFilter: StateFlow<String?> = _vehicleFilter.asStateFlow()

    val services: Flow<PagingData<VehicleService>> = _vehicleFilter
        .flatMapLatest { vehicleId -> repository.getAllPaged(vehicleId) }
        .cachedIn(viewModelScope)

    private val _addServiceResult = MutableSharedFlow<SaveRecordResult>()
    val addServiceResult: SharedFlow<SaveRecordResult> = _addServiceResult

    fun setVehicleFilter(vehicleId: String?) { _vehicleFilter.value = vehicleId }

    fun addService(service: VehicleService) = viewModelScope.launch {
        val newOdometer = service.odometer
        if (newOdometer != null) {
            val max = maxOdometerForVehicle(service.vehicleId)
            if (max != null && newOdometer < max) {
                _addServiceResult.emit(SaveRecordResult.OdometerTooLow(max))
                return@launch
            }
        }
        repository.insert(service)
        _addServiceResult.emit(SaveRecordResult.Success)
    }

    fun editService(service: VehicleService) = viewModelScope.launch { repository.update(service) }
    fun deleteService(service: VehicleService) = viewModelScope.launch {
        attachmentRepository.removeAllForOwner(AttachmentOwnerType.VEHICLE_SERVICE.name, service.id)
        repository.delete(service)
    }

    private suspend fun maxOdometerForVehicle(vehicleId: String): Long? {
        val vehicle = vehicleRepository.getById(vehicleId)
        val maxRefuel = refuelRepository.getMaxOdometerForVehicle(vehicleId)
        val maxService = repository.getMaxOdometerForVehicle(vehicleId)
        return listOfNotNull(vehicle?.purchaseOdometer, maxRefuel, maxService).maxOrNull()
    }
}
