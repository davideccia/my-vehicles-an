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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.ui.viewmodel.SaveRecordResult
import kotlinx.coroutines.flow.SharedFlow
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.component.TankStatusBar
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleRefuelFormDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleRefuelsScreen(
    refuels: LazyPagingItems<VehicleRefuel>,
    vehicles: List<Vehicle>,
    settings: AppSettings,
    vehicleFilter: String?,
    onVehicleFilterChange: (String?) -> Unit,
    addRefuelResult: SharedFlow<SaveRecordResult>,
    onAddRefuel: (VehicleRefuel) -> Unit,
    onEditRefuel: (VehicleRefuel) -> Unit,
    onDeleteRefuel: (VehicleRefuel) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var addOdometerError by remember { mutableStateOf<Long?>(null) }
    var refuelToEdit by remember { mutableStateOf<VehicleRefuel?>(null) }
    var refuelToDelete by remember { mutableStateOf<VehicleRefuel?>(null) }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(addRefuelResult) {
        addRefuelResult.collect { result ->
            when (result) {
                is SaveRecordResult.Success -> {
                    showAddDialog = false
                    addOdometerError = null
                }
                is SaveRecordResult.OdometerTooLow -> {
                    addOdometerError = result.maxOdometer
                }
            }
        }
    }

    if (showAddDialog) {
        VehicleRefuelFormDialog(
            refuel = null,
            vehicles = vehicles,
            settings = settings,
            odometerTooLowError = addOdometerError,
            onConfirm = { r ->
                addOdometerError = null
                onAddRefuel(r)
            },
            onDismiss = {
                showAddDialog = false
                addOdometerError = null
            }
        )
    }

    refuelToEdit?.let { r ->
        VehicleRefuelFormDialog(
            refuel = r,
            vehicles = vehicles,
            settings = settings,
            onConfirm = { updated -> onEditRefuel(updated); refuelToEdit = null },
            onDismiss = { refuelToEdit = null }
        )
    }

    refuelToDelete?.let { r ->
        DeleteConfirmationDialog(
            onConfirm = { onDeleteRefuel(r); refuelToDelete = null },
            onDismiss = { refuelToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(title = { Text(stringResource(R.string.nav_refuels)) })
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_refuel))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        val refreshState = refuels.loadState.refresh

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            ExposedDropdownMenuBox(
                expanded = vehicleDropdownExpanded,
                onExpandedChange = { vehicleDropdownExpanded = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
            ) {
                val selectedLabel = vehicleFilter
                    ?.let { id -> vehicles.find { it.id == id }?.let { "${it.brand} ${it.model} (${it.plateNumber})" } }
                    ?: stringResource(R.string.reminder_filter_all_vehicles)
                OutlinedTextField(
                    value = selectedLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_vehicle)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleDropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = vehicleDropdownExpanded,
                    onDismissRequest = { vehicleDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reminder_filter_all_vehicles)) },
                        onClick = { onVehicleFilterChange(null); vehicleDropdownExpanded = false }
                    )
                    vehicles.forEach { v ->
                        DropdownMenuItem(
                            text = { Text("${v.brand} ${v.model} (${v.plateNumber})") },
                            onClick = { onVehicleFilterChange(v.id); vehicleDropdownExpanded = false }
                        )
                    }
                }
            }

            when {
                refreshState is LoadState.Loading -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                refreshState is LoadState.Error -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(
                            text = stringResource(R.string.refuels_loading_error),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                refuels.itemCount == 0 -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_gas_station),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.refuels_empty),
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
                            top = 8.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(count = refuels.itemCount) { index ->
                            refuels[index]?.let { r ->
                                val vehicle = vehicles.find { it.id == r.vehicleId }
                                val vehicleName = vehicle?.let { "${it.brand} ${it.model}" } ?: r.vehicleId
                                val vehicleColor = vehicle?.color ?: "#4CAF50"
                                val vehicleFuelUnit = vehicle?.fuelUnit?.physicalUnit() ?: "L"
                                RefuelItem(
                                    refuel = r,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicleColor,
                                    fuelUnit = vehicleFuelUnit,
                                    settings = settings,
                                    onEdit = { refuelToEdit = r },
                                    onDelete = { refuelToDelete = r }
                                )
                            }
                        }
                        if (refuels.loadState.append is LoadState.Loading) {
                            item {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    contentAlignment = Alignment.Center
                                ) { CircularProgressIndicator() }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RefuelItem(
    refuel: VehicleRefuel,
    vehicleName: String,
    vehicleColor: String,
    fuelUnit: String,
    settings: AppSettings,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(Color(android.graphics.Color.parseColor(vehicleColor)))
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = vehicleName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${settings.formatDate(refuel.date)} · ${refuel.liters}${fuelUnit} · ${settings.currencySymbol()}${"%.2f".format(refuel.totalPrice)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                refuel.tankStatus?.let { ts ->
                    TankStatusBar(
                        tankStatus = ts,
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_refuel))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_refuel))
            }
            }
        }
    }
}
