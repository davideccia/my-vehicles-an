package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import android.database.sqlite.SQLiteConstraintException
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.paging.PagingData
import androidx.paging.cachedIn
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleCount
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.AttachmentRepository
import com.davideccia.myvehicles.data.repository.VehicleRefuelRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import com.davideccia.myvehicles.data.repository.VehicleServiceReminderRepository
import com.davideccia.myvehicles.data.repository.VehicleServiceRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed class DeleteVehicleError {
    object HasRefuels : DeleteVehicleError()
    object HasServices : DeleteVehicleError()
    object HasServiceReminders : DeleteVehicleError()
}

sealed class SaveVehicleError {
    /** `plate_number` has a unique index and the DAO aborts on conflict. */
    object DuplicatePlate : SaveVehicleError()
    object Unknown : SaveVehicleError()
}

class VehicleViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.getInstance(app)
    private val repository = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val refuelRepository = VehicleRefuelRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private val serviceRepository = VehicleServiceRepository(AppDatabase.getInstance(app).vehicleServiceDao())
    private val serviceReminderRepository = VehicleServiceReminderRepository(AppDatabase.getInstance(app).vehicleServiceReminderDao())
    private val attachmentRepository = AttachmentRepository(app, AppDatabase.getInstance(app).attachmentDao())

    val vehicles: Flow<PagingData<Vehicle>> = repository.getAllPaged().cachedIn(viewModelScope)

    val allVehicles: StateFlow<List<Vehicle>> = repository.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    /** Per-vehicle history counts shown on the vehicle cards. */
    val refuelCountByVehicle: StateFlow<List<VehicleCount>> = db.vehicleRefuelDao().getCountByVehicle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceCountByVehicle: StateFlow<List<VehicleCount>> = db.vehicleServiceDao().getCountByVehicle()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _deleteError = MutableSharedFlow<DeleteVehicleError>()
    val deleteError: SharedFlow<DeleteVehicleError> = _deleteError

    private val _saveError = MutableSharedFlow<SaveVehicleError>()
    val saveError: SharedFlow<SaveVehicleError> = _saveError

    fun addVehicle(vehicle: Vehicle) = viewModelScope.launch {
        saveCatching { repository.insert(vehicle) }
    }

    fun editVehicle(vehicle: Vehicle) = viewModelScope.launch {
        saveCatching { repository.update(vehicle) }
    }

    private suspend inline fun saveCatching(block: () -> Unit) {
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SQLiteConstraintException) {
            _saveError.emit(SaveVehicleError.DuplicatePlate)
        } catch (e: Exception) {
            _saveError.emit(SaveVehicleError.Unknown)
        }
    }

    fun deleteVehicle(vehicle: Vehicle) = viewModelScope.launch {
        when {
            refuelRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasRefuels)
            serviceRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServices)
            serviceReminderRepository.countByVehicleId(vehicle.id) > 0 -> _deleteError.emit(DeleteVehicleError.HasServiceReminders)
            else -> {
                attachmentRepository.removeAllForOwner(AttachmentOwnerType.VEHICLE.name, vehicle.id)
                repository.delete(vehicle)
            }
        }
    }
}
