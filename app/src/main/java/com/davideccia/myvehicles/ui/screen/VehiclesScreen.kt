package com.davideccia.myvehicles.ui.screen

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
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.PreviewScreenSizes
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.PagingData
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemKey
import androidx.paging.compose.collectAsLazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleFormDialog
import com.davideccia.myvehicles.ui.dialog.labelRes
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import com.davideccia.myvehicles.ui.viewmodel.DeleteVehicleError
import com.davideccia.myvehicles.ui.viewmodel.SaveVehicleError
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

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_vehicles)) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_vehicle))
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) { Snackbar(it) } },
        modifier = modifier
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
                        bottom = innerPadding.calculateBottomPadding() + 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = vehicles.itemCount, key = vehicles.itemKey { it.id }) { index ->
                        vehicles[index]?.let { v ->
                            VehicleItem(
                                vehicle = v,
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
private fun VehicleItem(vehicle: Vehicle, onEdit: () -> Unit, onDelete: () -> Unit, onAttachments: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(rememberVehicleColor(vehicle.color))
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${vehicle.brand} ${vehicle.model}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "${vehicle.plateNumber} · ${vehicle.year} · ${stringResource(vehicle.fuelType.labelRes())}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                IconButton(onClick = onAttachments) {
                    Icon(Icons.Default.AttachFile, contentDescription = stringResource(R.string.cd_add_attachment))
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_vehicle))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_vehicle))
                }
            }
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
