package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.reports.AverageIntervalRow
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.ConsumptionRow
import com.davideccia.myvehicles.data.reports.CostPerKmRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.MostExpensiveServiceRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.ServiceTypeSpendRow
import com.davideccia.myvehicles.data.reports.VehicleServiceSpendRow
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import com.davideccia.myvehicles.data.repository.RefuelReportsRepository
import com.davideccia.myvehicles.data.repository.ServiceReportsRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
import com.davideccia.myvehicles.data.repository.VehicleServiceTypeRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface ReportSection<out T> {
    data object Idle : ReportSection<Nothing>
    data object Loading : ReportSection<Nothing>
    data class Ready<T>(val value: T) : ReportSection<T>
    data object Empty : ReportSection<Nothing>
    data class Error(val messageRes: Int) : ReportSection<Nothing>
}

data class ReportsUiState(
    val filters: ReportFilters = ReportFilters(),
    // Refuels cluster
    val costPerKm: ReportSection<List<CostPerKmRow>> = ReportSection.Idle,
    val avgConsumption: ReportSection<List<ConsumptionRow>> = ReportSection.Idle,
    val avgPriceByFuelUnit: ReportSection<List<AveragePriceByFuelUnitRow>> = ReportSection.Idle,
    val totalSpend: ReportSection<List<VehicleSpendRow>> = ReportSection.Idle,
    val mostExpensive: ReportSection<MostExpensiveRefuelRow> = ReportSection.Idle,
    val avgInterval: ReportSection<List<AverageIntervalRow>> = ReportSection.Idle,
    // Services cluster
    val serviceTotalSpend: ReportSection<List<VehicleServiceSpendRow>> = ReportSection.Idle,
    val spendByServiceType: ReportSection<List<ServiceTypeSpendRow>> = ReportSection.Idle,
    val lastServicePerType: ReportSection<List<ServiceTypeLastService>> = ReportSection.Idle,
    val mostExpensiveService: ReportSection<MostExpensiveServiceRow> = ReportSection.Idle,
)

class ReportsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RefuelReportsRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private val serviceRepo = ServiceReportsRepository(AppDatabase.getInstance(app).vehicleServiceDao())
    private val vehicleRepo = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())
    private val serviceTypeRepo = VehicleServiceTypeRepository(AppDatabase.getInstance(app).vehicleServiceTypeDao())

    val vehicles: StateFlow<List<Vehicle>> = vehicleRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val serviceTypes: StateFlow<List<VehicleServiceType>> = serviceTypeRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init {
        reload()
    }

    fun setVehicleFilter(id: String?) {
        _state.update { it.copy(filters = it.filters.copy(vehicleId = id)) }
        reload()
    }

    fun setYearFilter(year: Int?) {
        _state.update { it.copy(filters = it.filters.copy(year = year)) }
        reload()
    }

    fun setMonthFilter(month: Int?) {
        _state.update { it.copy(filters = it.filters.copy(month = month)) }
        reload()
    }

    fun refresh() = reload()

    private fun reload() {
        val filters = _state.value.filters
        loadJob?.cancel()
        _state.update {
            it.copy(
                costPerKm = ReportSection.Loading,
                avgConsumption = ReportSection.Loading,
                avgPriceByFuelUnit = ReportSection.Loading,
                totalSpend = ReportSection.Loading,
                mostExpensive = ReportSection.Loading,
                avgInterval = ReportSection.Loading,
                serviceTotalSpend = ReportSection.Loading,
                spendByServiceType = ReportSection.Loading,
                lastServicePerType = ReportSection.Loading,
                mostExpensiveService = ReportSection.Loading,
            )
        }
        loadJob = viewModelScope.launch {
            val costPerKm = runCatching { repo.costPerKm(filters) }
            _state.update { it.copy(costPerKm = costPerKm.toListSection()) }

            val avgConsumption = runCatching { repo.averageConsumption(filters) }
            _state.update { it.copy(avgConsumption = avgConsumption.toListSection()) }

            val avgPrice = runCatching { repo.averagePriceByFuelUnit(filters) }
            _state.update { it.copy(avgPriceByFuelUnit = avgPrice.toListSection()) }

            val totalSpend = runCatching { repo.totalSpendByVehicle(filters.year, filters.month) }
            _state.update { it.copy(totalSpend = totalSpend.toListSection()) }

            val mostExpensive = runCatching { repo.mostExpensiveRefuel(null) }
            _state.update { it.copy(mostExpensive = mostExpensive.toNullableSection()) }

            val avgInterval = runCatching { repo.averageRefuelInterval(filters.vehicleId) }
            _state.update { it.copy(avgInterval = avgInterval.toListSection()) }

            val serviceTotalSpend = runCatching { serviceRepo.totalSpendByVehicle(filters.year, filters.month) }
            _state.update { it.copy(serviceTotalSpend = serviceTotalSpend.toListSection()) }

            val byType = runCatching { serviceRepo.spendByServiceType(filters) }
            _state.update { it.copy(spendByServiceType = byType.toListSection()) }

            val lastPerType = runCatching { serviceRepo.lastServicePerType(filters.vehicleId) }
            _state.update { it.copy(lastServicePerType = lastPerType.toListSection()) }

            val mostExpensiveService = runCatching { serviceRepo.mostExpensiveService(filters.vehicleId) }
            _state.update { it.copy(mostExpensiveService = mostExpensiveService.toNullableSection()) }
        }
    }

    private fun <T> Result<List<T>>.toListSection(): ReportSection<List<T>> = fold(
        onSuccess = { list ->
            if (list.isEmpty()) ReportSection.Empty else ReportSection.Ready(list)
        },
        onFailure = { ReportSection.Error(R.string.reports_section_error) },
    )

    private fun <T : Any> Result<T?>.toNullableSection(): ReportSection<T> = fold(
        onSuccess = { value ->
            if (value == null) ReportSection.Empty else ReportSection.Ready(value)
        },
        onFailure = { ReportSection.Error(R.string.reports_section_error) },
    )
}
