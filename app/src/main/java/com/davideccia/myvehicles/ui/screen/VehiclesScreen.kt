package com.davideccia.myvehicles.ui.screen

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.activity.compose.BackHandler
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import androidx.paging.compose.collectAsLazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.FabListBottomPadding
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.component.CardActionButton
import com.davideccia.myvehicles.ui.component.deleteActionColors
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleFormDialog
import com.davideccia.myvehicles.ui.dialog.labelRes
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import com.davideccia.myvehicles.ui.viewmodel.DeleteVehicleError
import com.davideccia.myvehicles.ui.viewmodel.SaveVehicleError
import com.davideccia.myvehicles.ui.theme.contentColorForVehicleColor
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.flowOf

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehiclesScreen(
    vehicles: LazyPagingItems<Vehicle>,
    onAddVehicle: (Vehicle) -> Unit,
    onEditVehicle: (Vehicle) -> Unit,
    onDeleteVehicle: (Vehicle) -> Unit,
    deleteError: SharedFlow<DeleteVehicleError>? = null,
    saveError: SharedFlow<SaveVehicleError>? = null,
    refuelCounts: Map<String, Int> = emptyMap(),
    serviceCounts: Map<String, Int> = emptyMap(),
    odometers: Map<String, Long> = emptyMap(),
    modifier: Modifier = Modifier
) {
    var vehicleForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var vehicleToEdit by remember { mutableStateOf<Vehicle?>(null) }
    var vehicleToDelete by remember { mutableStateOf<Vehicle?>(null) }
    val snackbarHostState = remember { SnackbarHostState() }
    val errorHasRefuels = stringResource(R.string.error_vehicle_has_refuels)
    val errorHasServices = stringResource(R.string.error_vehicle_has_services)
    val errorHasServiceReminders = stringResource(R.string.error_vehicle_has_service_reminders)
    val errorDuplicatePlate = stringResource(R.string.error_vehicle_duplicate_plate)
    val errorSaveUnknown = stringResource(R.string.error_unknown)

    LaunchedEffect(deleteError) {
        deleteError?.collect { error ->
            val message = when (error) {
                DeleteVehicleError.HasRefuels -> errorHasRefuels
                DeleteVehicleError.HasServices -> errorHasServices
                DeleteVehicleError.HasServiceReminders -> errorHasServiceReminders
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    LaunchedEffect(saveError) {
        saveError?.collect { error ->
            val message = when (error) {
                SaveVehicleError.DuplicatePlate -> errorDuplicatePlate
                SaveVehicleError.Unknown -> errorSaveUnknown
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    BackHandler(enabled = vehicleForAttachmentsId != null) {
        vehicleForAttachmentsId = null
    }

    vehicleForAttachmentsId?.let { id ->
        AttachmentsScreen(
            ownerType = AttachmentOwnerType.VEHICLE,
            ownerId = id,
            title = stringResource(R.string.attachments_title, stringResource(R.string.nav_vehicles)),
            onBack = { vehicleForAttachmentsId = null },
            modifier = modifier
        )
        return
    }

    if (showAddDialog) {
        VehicleFormDialog(
            vehicle = null,
            onConfirm = { v -> onAddVehicle(v); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }

    vehicleToEdit?.let { v ->
        VehicleFormDialog(
            vehicle = v,
            onConfirm = { updated -> onEditVehicle(updated); vehicleToEdit = null },
            onDismiss = { vehicleToEdit = null }
        )
    }

    vehicleToDelete?.let { v ->
        DeleteConfirmationDialog(
            onConfirm = { onDeleteVehicle(v); vehicleToDelete = null },
            onDismiss = { vehicleToDelete = null }
        )
    }

    // Pinned keeps the bar in place and only applies the M3 scrolled tonal tint; enterAlways
    // would hide the bar on scroll, which is a behaviour change nobody asked for.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_vehicles)) },
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_vehicle))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it) } },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        val refreshState = vehicles.loadState.refresh
        when {
            refreshState is LoadState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            refreshState is LoadState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.vehicles_loading_error),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            vehicles.itemCount == 0 -> {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_car),
                        contentDescription = null,
                        modifier = Modifier.size(72.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = stringResource(R.string.vehicles_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + FabListBottomPadding
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(count = vehicles.itemCount, key = vehicles.itemKey { it.id }) { index ->
                        vehicles[index]?.let { v ->
                            VehicleItem(
                                vehicle = v,
                                refuelCount = refuelCounts[v.id] ?: 0,
                                serviceCount = serviceCounts[v.id] ?: 0,
                                odometer = odometers[v.id],
                                onEdit = { vehicleToEdit = v },
                                onDelete = { vehicleToDelete = v },
                                onAttachments = { vehicleForAttachmentsId = v.id }
                            )
                        }
                    }
                    if (vehicles.loadState.append is LoadState.Loading) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VehicleItem(
    vehicle: Vehicle,
    refuelCount: Int,
    serviceCount: Int,
    odometer: Long?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAttachments: () -> Unit
) {
    val accent = rememberVehicleColor(vehicle.color)
    val onAccent = contentColorForVehicleColor(accent)
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(accent)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(
                                R.string.vehicle_label,
                                vehicle.brand,
                                vehicle.model,
                            ),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "${vehicle.plateNumber} · ${vehicle.year} · ${stringResource(vehicle.fuelType.labelRes())}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    OdometerChip(odometer = odometer, accent = accent, onAccent = onAccent)
                }
                Spacer(modifier = Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                    VehicleStat(
                        icon = R.drawable.ic_gas_station,
                        label = stringResource(R.string.settings_backup_stats_label_refuels),
                        value = refuelCount.toString(),
                        accent = accent,
                        onAccent = onAccent
                    )
                    VehicleStat(
                        icon = R.drawable.ic_car_wrench,
                        label = stringResource(R.string.settings_backup_stats_label_services),
                        value = serviceCount.toString(),
                        accent = accent,
                        onAccent = onAccent
                    )
                }
                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider()
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CardActionButton(
                        icon = Icons.Default.AttachFile,
                        contentDescription = stringResource(R.string.cd_add_attachment),
                        onClick = onAttachments,
                        modifier = Modifier.weight(1f)
                    )
                    CardActionButton(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_vehicle),
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Last of an odd number of actions: alone on its row, so it takes the whole width.
                CardActionButton(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.cd_delete_vehicle),
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = deleteActionColors()
                )
            }
        }
    }
}

/** Current odometer, top-right of the card. Reads `—` until a refuel or service records one. */
@Composable
private fun OdometerChip(odometer: Long?, accent: Color, onAccent: Color) {
    Row(
        modifier = Modifier
            .clip(MaterialTheme.shapes.small)
            .background(accent)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(R.drawable.ic_car),
            contentDescription = stringResource(R.string.reminder_odometer_current),
            modifier = Modifier.size(16.dp),
            tint = onAccent
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = odometer?.let { stringResource(R.string.reports_services_last_odometer, it) } ?: "—",
            style = MaterialTheme.typography.labelLarge,
            color = onAccent
        )
    }
}

/** One counter: a tinted chip holding the icon, then `: value`. */
@Composable
private fun VehicleStat(
    @DrawableRes icon: Int,
    label: String,
    value: String,
    accent: Color,
    onAccent: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .background(accent)
                .padding(6.dp)
        ) {
            Icon(
                painter = painterResource(icon),
                contentDescription = label,
                modifier = Modifier.size(18.dp),
                tint = onAccent
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.vehicle_stat_value, value),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold
        )
    }
}

/** The screen preview renders no cards (empty paging data), so preview the card itself. */
@Preview(showBackground = true)
@Composable
private fun VehicleItemPreview() {
    MyVehiclesTheme {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val panda = Vehicle(
                id = "1",
                plateNumber = "AB123CD",
                brand = "Fiat",
                model = "Panda",
                year = 2019,
                fuelType = FuelType.PETROL,
                fuelUnit = FuelUnit.LITERS
            )
            VehicleItem(
                vehicle = panda,
                refuelCount = 42,
                serviceCount = 7,
                odometer = 128_450,
                onEdit = {},
                onDelete = {},
                onAttachments = {}
            )
            // No history yet — the odometer tile must fall back without breaking alignment.
            VehicleItem(
                vehicle = panda.copy(id = "2", brand = "Volkswagen", model = "Golf", color = "#2196F3"),
                refuelCount = 0,
                serviceCount = 0,
                odometer = null,
                onEdit = {},
                onDelete = {},
                onAttachments = {}
            )
        }
    }
}

@PreviewScreenSizes
@Composable
private fun VehiclesScreenPreview() {
    MyVehiclesTheme {
        val vehicles = flowOf(PagingData.empty<Vehicle>()).collectAsLazyPagingItems()
        VehiclesScreen(vehicles = vehicles, onAddVehicle = {}, onEditVehicle = {}, onDeleteVehicle = {})
    }
}
