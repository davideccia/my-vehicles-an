package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.reports.AverageIntervalRow
import com.davideccia.myvehicles.data.reports.AveragePriceByFuelUnitRow
import com.davideccia.myvehicles.data.reports.ConsumptionRow
import com.davideccia.myvehicles.data.reports.CostPerKmRow
import com.davideccia.myvehicles.data.reports.MostExpensiveRefuelRow
import com.davideccia.myvehicles.data.reports.ReportFilters
import com.davideccia.myvehicles.data.reports.VehicleSpendRow
import com.davideccia.myvehicles.data.repository.RefuelReportsRepository
import com.davideccia.myvehicles.data.repository.VehicleRepository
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
    val costPerKm: ReportSection<List<CostPerKmRow>> = ReportSection.Idle,
    val avgConsumption: ReportSection<List<ConsumptionRow>> = ReportSection.Idle,
    val avgPriceByFuelUnit: ReportSection<List<AveragePriceByFuelUnitRow>> = ReportSection.Idle,
    val totalSpend: ReportSection<List<VehicleSpendRow>> = ReportSection.Idle,
    val mostExpensive: ReportSection<MostExpensiveRefuelRow> = ReportSection.Idle,
    val avgInterval: ReportSection<List<AverageIntervalRow>> = ReportSection.Idle,
)

class ReportsViewModel(app: Application) : AndroidViewModel(app) {
    private val repo = RefuelReportsRepository(AppDatabase.getInstance(app).vehicleRefuelDao())
    private val vehicleRepo = VehicleRepository(AppDatabase.getInstance(app).vehicleDao())

    val vehicles: StateFlow<List<Vehicle>> = vehicleRepo.getAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _state = MutableStateFlow(ReportsUiState())
    val state: StateFlow<ReportsUiState> = _state.asStateFlow()

    private var loadJob: Job? = null

    init { reload() }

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
        loadJob?.cancel()
        loadJob = viewModelScope.launch {
            val f = _state.value.filters

            // Mark all sections as loading upfront so the UI shows skeletons immediately
            _state.update {
                it.copy(
                    costPerKm = ReportSection.Loading,
                    avgConsumption = ReportSection.Loading,
                    avgPriceByFuelUnit = ReportSection.Loading,
                    totalSpend = ReportSection.Loading,
                    mostExpensive = ReportSection.Loading,
                    avgInterval = ReportSection.Loading,
                )
            }

            // Each query runs serially — await completes before the next begins
            val costPerKm = runCatching { repo.costPerKm(f) }
            _state.update { it.copy(costPerKm = costPerKm.toListSection()) }

            val avgConsumption = runCatching { repo.averageConsumption(f) }
            _state.update { it.copy(avgConsumption = avgConsumption.toListSection()) }

            val avgPrice = runCatching { repo.averagePriceByFuelUnit(f) }
            _state.update { it.copy(avgPriceByFuelUnit = avgPrice.toListSection()) }

            val totalSpend = runCatching { repo.totalSpendByVehicle(f.year, f.month) }
            _state.update { it.copy(totalSpend = totalSpend.toListSection()) }

            val mostExpensive = runCatching { repo.mostExpensiveRefuel(f.vehicleId) }
            _state.update { it.copy(mostExpensive = mostExpensive.toNullableSection()) }

            val avgInterval = runCatching { repo.averageRefuelInterval(f.vehicleId) }
            _state.update { it.copy(avgInterval = avgInterval.toListSection()) }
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
