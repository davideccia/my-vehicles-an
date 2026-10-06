package com.davideccia.myvehicles.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.formatDate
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
import com.davideccia.myvehicles.ui.component.ColorDot
import com.davideccia.myvehicles.ui.component.ReportCard
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.report.OverdueBanner
import com.davideccia.myvehicles.ui.report.ReminderReportCard
import com.davideccia.myvehicles.ui.report.computeReminderProgress
import com.davideccia.myvehicles.ui.viewmodel.ReportsUiState
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import java.time.LocalDate
import java.time.Month
import java.time.format.TextStyle
import java.util.Locale

private const val DEFAULT_VEHICLE_COLOR = "#4CAF50"

// Built from a resource so a locale can reorder or re-punctuate it; this is the single
// place the "Brand Model (PLATE)" label is composed for this screen.
@Composable
private fun Vehicle?.displayName(fallback: String = ""): String =
    this?.let {
        stringResource(R.string.vehicle_label_with_plate, it.brand, it.model, it.plateNumber)
    } ?: fallback

private fun Vehicle?.colorOrDefault(): String = this?.color ?: DEFAULT_VEHICLE_COLOR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportsScreen(
    state: ReportsUiState,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    settings: AppSettings,
    reminders: LazyPagingItems<VehicleServiceReminder>,
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
    onVehicleSelected: (String?) -> Unit,
    onYearSelected: (Int?) -> Unit,
    onMonthSelected: (Int?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val vehicleById = remember(vehicles) { vehicles.associateBy { it.id } }
    val serviceTypeById = remember(serviceTypes) { serviceTypes.associateBy { it.id } }
    val currentYear = LocalDate.now().year
    val years = (2020..currentYear).toList().reversed()

    // Pinned keeps the bar in place and only applies the M3 scrolled tonal tint; enterAlways
    // would hide the bar on scroll, which is a behaviour change nobody asked for.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_reports), modifier = Modifier.semantics { heading() }) },
                scrollBehavior = scrollBehavior,
            )
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
    ) { innerPadding ->
        LazyColumn(
            // Insets belong in contentPadding, not Modifier.padding: that keeps the viewport
            // full-height so the list scrolls under the app bar (which is what makes the bar's
            // scrolled tint mean anything) instead of being clipped to below it.
            contentPadding = PaddingValues(
                start = Defaults.ContentPadding,
                end = Defaults.ContentPadding,
                top = innerPadding.calculateTopPadding() + Defaults.ContentPaddingSmall,
                bottom = innerPadding.calculateBottomPadding() + Defaults.ContentPaddingExpanded,
            ),
            verticalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
        ) {
            item {
                FiltersRow(
                    filters = state.filters,
                    vehicles = vehicles,
                    years = years,
                    onVehicleSelected = onVehicleSelected,
                    onYearSelected = onYearSelected,
                    onMonthSelected = onMonthSelected,
                )
            }

            item { ClusterHeader(title = stringResource(R.string.reports_cluster_reminders)) }

            remindersClusterItems(
                reminders = reminders,
                vehicleById = vehicleById,
                serviceTypeById = serviceTypeById,
                settings = settings,
                maxRefuelOdometerByVehicle = maxRefuelOdometerByVehicle,
                maxServiceOdometerByVehicle = maxServiceOdometerByVehicle,
                lastServiceByVehicleAndType = lastServiceByVehicleAndType,
            )

            item { ClusterHeader(title = stringResource(R.string.reports_cluster_refuels)) }

            refuelsClusterItems(state = state, vehicleById = vehicleById, settings = settings)

            item { ClusterHeader(title = stringResource(R.string.reports_cluster_services)) }

            servicesClusterItems(
                state = state,
                vehicleById = vehicleById,
                serviceTypeById = serviceTypeById,
                settings = settings,
            )
        }
    }
}

private fun LazyListScope.remindersClusterItems(
    reminders: LazyPagingItems<VehicleServiceReminder>,
    vehicleById: Map<String, Vehicle>,
    serviceTypeById: Map<String, VehicleServiceType>,
    settings: AppSettings,
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
) {
    if (reminders.itemCount == 0) {
        item {
            Text(
                text = stringResource(R.string.service_reminders_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val anyOverdue = reminders.itemSnapshotList.items.any { r ->
        val currentOdometer = maxOf(
            maxRefuelOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L,
            maxServiceOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L
        )
        val lastServiceOdometer = lastServiceByVehicleAndType
            .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }
            ?.lastOdometer ?: 0L
        currentOdometer >= lastServiceOdometer + r.every
    }

    if (anyOverdue) {
        item { OverdueBanner() }
    }

    items(count = reminders.itemCount, key = reminders.itemKey { it.id }) { index ->
        reminders[index]?.let { r ->
            val vehicle = vehicleById[r.vehicleId]
            val vehicleName = vehicle?.let {
                stringResource(R.string.vehicle_label, it.brand, it.model)
            } ?: r.vehicleId
            val plate = vehicle?.plateNumber
            val serviceType = serviceTypeById[r.vehicleServiceTypeId]
            val lastService = lastServiceByVehicleAndType
                .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }
            val prog = computeReminderProgress(
                maxRefuelOdometerByVehicle, maxServiceOdometerByVehicle, lastServiceByVehicleAndType, r
            )
            ReminderReportCard(
                reminder = r,
                vehicleName = vehicleName,
                vehicleColor = vehicle?.color ?: "#4CAF50",
                plate = plate,
                serviceType = serviceType,
                lastService = lastService,
                settings = settings,
                currentOdometer = prog.currentOdometer,
                lastServiceOdometer = prog.lastServiceOdometer,
                recommendedOdometer = prog.recommendedOdometer,
                progress = prog.progress,
                isOverdue = prog.isOverdue,
            )
        }
    }
}

private fun LazyListScope.refuelsClusterItems(
    state: ReportsUiState,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_most_expensive),
            section = state.mostExpensive,
        ) { row ->
            MostExpensiveContent(row = row, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_avg_price),
            section = state.avgPriceByFuelUnit,
        ) { rows ->
            AvgPriceByFuelUnitContent(rows = rows, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_total_spend),
            section = state.totalSpend,
        ) { rows ->
            TotalSpendContent(rows = rows, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_cost_per_km),
            section = state.costPerKm,
        ) { rows ->
            CostPerKmContent(rows = rows, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_efficiency),
            section = state.avgConsumption,
        ) { rows ->
            EfficiencyContent(rows = rows, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_consumption),
            section = state.avgConsumption,
        ) { rows ->
            ConsumptionContent(rows = rows, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_refuels_avg_interval),
            section = state.avgInterval,
        ) { rows ->
            AvgIntervalContent(rows = rows, vehicleById = vehicleById)
        }
    }
}

@Composable
private fun ClusterHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleLarge,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = Defaults.ContentPaddingSmall)
            .semantics { heading() },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FiltersRow(
    filters: ReportFilters,
    vehicles: List<Vehicle>,
    years: List<Int>,
    onVehicleSelected: (String?) -> Unit,
    onYearSelected: (Int?) -> Unit,
    onMonthSelected: (Int?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        var vehicleExpanded by remember { mutableStateOf(false) }
        ExposedDropdownMenuBox(
            expanded = vehicleExpanded,
            onExpandedChange = { vehicleExpanded = it },
            modifier = Modifier.fillMaxWidth(),
        ) {
            val vehicleLabel = vehicles.find { it.id == filters.vehicleId }
                .displayName(stringResource(R.string.reminder_filter_all_vehicles))
            OutlinedTextField(
                value = vehicleLabel,
                onValueChange = {},
                readOnly = true,
                label = { Text(stringResource(R.string.label_vehicle)) },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleExpanded) },
                modifier = Modifier
                    .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                    .fillMaxWidth(),
            )
            ExposedDropdownMenu(
                expanded = vehicleExpanded,
                onDismissRequest = { vehicleExpanded = false },
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.reminder_filter_all_vehicles)) },
                    onClick = { onVehicleSelected(null); vehicleExpanded = false },
                )
                vehicles.forEach { v ->
                    DropdownMenuItem(
                        text = { Text(v.displayName()) },
                        onClick = { onVehicleSelected(v.id); vehicleExpanded = false },
                    )
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
            var yearExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = yearExpanded,
                onExpandedChange = { yearExpanded = it },
                modifier = Modifier.weight(1f),
            ) {
                OutlinedTextField(
                    value = filters.year?.toString() ?: stringResource(R.string.reports_filter_all),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.reports_filter_year)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = yearExpanded,
                    onDismissRequest = { yearExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reports_filter_all)) },
                        onClick = { onYearSelected(null); yearExpanded = false },
                    )
                    years.forEach { y ->
                        DropdownMenuItem(
                            text = { Text(y.toString()) },
                            onClick = { onYearSelected(y); yearExpanded = false },
                        )
                    }
                }
            }

            var monthExpanded by remember { mutableStateOf(false) }
            ExposedDropdownMenuBox(
                expanded = monthExpanded,
                onExpandedChange = { monthExpanded = it },
                modifier = Modifier.weight(1f),
            ) {
                val monthLabel = filters.month
                    ?.let { Month.of(it).getDisplayName(TextStyle.FULL, Locale.getDefault()) }
                    ?: stringResource(R.string.reports_filter_all)
                OutlinedTextField(
                    value = monthLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.reports_filter_month)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth(),
                )
                ExposedDropdownMenu(
                    expanded = monthExpanded,
                    onDismissRequest = { monthExpanded = false },
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reports_filter_all)) },
                        onClick = { onMonthSelected(null); monthExpanded = false },
                    )
                    (1..12).forEach { m ->
                        DropdownMenuItem(
                            text = { Text(Month.of(m).getDisplayName(TextStyle.FULL, Locale.getDefault())) },
                            onClick = { onMonthSelected(m); monthExpanded = false },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleColorDot(color: String, modifier: Modifier = Modifier) {
    ColorDot(
        color = rememberVehicleColor(color),
        modifier = modifier,
        size = Defaults.ReportColorDotSize,
    )
}

@Composable
private fun VehicleRow(
    vehicleColor: String,
    vehicleName: String,
    trailing: @Composable RowScope.() -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        VehicleColorDot(color = vehicleColor)
        Spacer(modifier = Modifier.width(Defaults.ContentPaddingSmall))
        Text(
            text = vehicleName,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
        )
        trailing()
    }
}

@Composable
private fun AvgPriceByFuelUnitContent(
    rows: List<AveragePriceByFuelUnitRow>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = row.fuelUnit.physicalUnit(),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${settings.currencySymbol()}${"%.3f".format(row.avgPrice)} / ${row.fuelUnit.physicalUnit()}",
                    style = MaterialTheme.typography.headlineSmall,
                )
            }
        }
    }
}

@Composable
private fun CostPerKmContent(
    rows: List<CostPerKmRow>,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(
                            R.string.unit_cost_per_km,
                            "%.3f".format(row.costPerKm),
                            settings.currencySymbol(),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.reports_km_in_range, row.totalKm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun EfficiencyContent(
    rows: List<ConsumptionRow>,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    val fuelUnitByVehicle = remember(vehicleById) {
        vehicleById.mapValues { (_, v) -> v.fuelUnit.physicalUnit() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            val fuelUnit = fuelUnitByVehicle[row.vehicleId] ?: "L"
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(
                            R.string.unit_distance_per_fuel,
                            "%.2f".format(row.totalKm / row.totalLiters),
                            fuelUnit,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.reports_km_in_range, row.totalKm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun ConsumptionContent(
    rows: List<ConsumptionRow>,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    val fuelUnitByVehicle = remember(vehicleById) {
        vehicleById.mapValues { (_, v) -> v.fuelUnit.physicalUnit() }
    }
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            val fuelUnit = fuelUnitByVehicle[row.vehicleId] ?: "L"
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(
                            R.string.unit_fuel_per_100km,
                            "%.1f".format(row.litersPer100Km),
                            fuelUnit,
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.reports_km_in_range, row.totalKm),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalSpendContent(
    rows: List<VehicleSpendRow>,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Text(
                    text = "${settings.currencySymbol()}${"%.2f".format(row.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun MostExpensiveContent(
    row: MostExpensiveRefuelRow,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    val vehicle = vehicleById[row.vehicleId]
    val fuelUnit = vehicle?.fuelUnit?.physicalUnit() ?: "L"
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        VehicleColorDot(color = vehicle.colorOrDefault())
        Spacer(modifier = Modifier.width(Defaults.ContentPaddingSmall))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = vehicle.displayName(row.vehicleId), style = MaterialTheme.typography.bodyMedium)
            row.date?.let {
                Text(
                    text = settings.formatDate(it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            row.place?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = stringResource(
                R.string.unit_price_per_fuel,
                "%.3f".format(row.unitPrice),
                settings.currencySymbol(),
                fuelUnit,
            ),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun AvgIntervalContent(
    rows: List<AverageIntervalRow>,
    vehicleById: Map<String, Vehicle>,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = stringResource(R.string.reports_avg_interval_days, "%.1f".format(row.avgDays)),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Text(
                        text = stringResource(R.string.reports_avg_interval_sample, row.sampleSize),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

private fun LazyListScope.servicesClusterItems(
    state: ReportsUiState,
    vehicleById: Map<String, Vehicle>,
    serviceTypeById: Map<String, VehicleServiceType>,
    settings: AppSettings,
) {
    item {
        ReportCard(
            title = stringResource(R.string.reports_services_total_spend),
            section = state.serviceTotalSpend,
        ) { rows ->
            ServiceTotalSpendContent(rows = rows, vehicleById = vehicleById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_services_spend_by_type),
            section = state.spendByServiceType,
        ) { rows ->
            SpendByServiceTypeContent(rows = rows, serviceTypeById = serviceTypeById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_services_last_per_type),
            section = state.lastServicePerType,
        ) { rows ->
            LastServicePerTypeContent(rows = rows, vehicleById = vehicleById, serviceTypeById = serviceTypeById, settings = settings)
        }
    }

    item { HorizontalDivider() }

    item {
        ReportCard(
            title = stringResource(R.string.reports_services_most_expensive),
            section = state.mostExpensiveService,
        ) { row ->
            MostExpensiveServiceContent(row = row, vehicleById = vehicleById, serviceTypeById = serviceTypeById, settings = settings)
        }
    }
}

@Composable
private fun ServiceTotalSpendContent(
    rows: List<VehicleServiceSpendRow>,
    vehicleById: Map<String, Vehicle>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Text(
                    text = "${settings.currencySymbol()}${"%.2f".format(row.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun SpendByServiceTypeContent(
    rows: List<ServiceTypeSpendRow>,
    serviceTypeById: Map<String, VehicleServiceType>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val label = serviceTypeById[row.vehicleServiceTypeId]?.label ?: row.vehicleServiceTypeId
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    text = "${settings.currencySymbol()}${"%.2f".format(row.total)}",
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
        }
    }
}

@Composable
private fun LastServicePerTypeContent(
    rows: List<ServiceTypeLastService>,
    vehicleById: Map<String, Vehicle>,
    serviceTypeById: Map<String, VehicleServiceType>,
    settings: AppSettings,
) {
    Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        rows.forEachIndexed { index, row ->
            if (index > 0) HorizontalDivider()
            val vehicle = vehicleById[row.vehicleId]
            val typeLabel = serviceTypeById[row.vehicleServiceTypeId]?.label ?: row.vehicleServiceTypeId
            VehicleRow(
                vehicleColor = vehicle.colorOrDefault(),
                vehicleName = vehicle.displayName(row.vehicleId),
            ) {
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    row.lastDate?.let {
                        Text(
                            text = settings.formatDate(it),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (row.lastOdometer > 0) {
                        Text(
                            text = stringResource(R.string.reports_services_last_odometer, row.lastOdometer),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MostExpensiveServiceContent(
    row: MostExpensiveServiceRow,
    vehicleById: Map<String, Vehicle>,
    serviceTypeById: Map<String, VehicleServiceType>,
    settings: AppSettings,
) {
    val vehicle = vehicleById[row.vehicleId]
    val typeLabel = serviceTypeById[row.vehicleServiceTypeId]?.label ?: row.vehicleServiceTypeId
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth(),
    ) {
        VehicleColorDot(color = vehicle.colorOrDefault())
        Spacer(modifier = Modifier.width(Defaults.ContentPaddingSmall))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = vehicle.displayName(row.vehicleId), style = MaterialTheme.typography.bodyMedium)
            Text(
                text = typeLabel,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            row.date?.let {
                Text(
                    text = settings.formatDate(it),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            row.place?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Text(
            text = "${settings.currencySymbol()}${"%.2f".format(row.amount)}",
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}
