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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.Surface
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.rememberShortVehicleLabel
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.ui.FabListBottomPadding
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleServiceReminderFormDialog
import com.davideccia.myvehicles.ui.dialog.iconVectorForKey
import com.davideccia.myvehicles.ui.report.computeReminderProgress
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceReminderListScreen(
    reminders: LazyPagingItems<VehicleServiceReminder>,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    settings: AppSettings,
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
    vehicleFilter: String?,
    onVehicleFilterChange: (String?) -> Unit,
    onAddReminder: (VehicleServiceReminder) -> Unit,
    onEditReminder: (VehicleServiceReminder) -> Unit,
    onDeleteReminder: (VehicleServiceReminder) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var reminderToEdit by remember { mutableStateOf<VehicleServiceReminder?>(null) }
    var reminderToDelete by remember { mutableStateOf<VehicleServiceReminder?>(null) }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    if (showAddDialog) {
        VehicleServiceReminderFormDialog(
            reminder = null,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            onConfirm = { r -> onAddReminder(r); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }

    reminderToEdit?.let { r ->
        VehicleServiceReminderFormDialog(
            reminder = r,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            onConfirm = { updated -> onEditReminder(updated); reminderToEdit = null },
            onDismiss = { reminderToEdit = null }
        )
    }

    reminderToDelete?.let { r ->
        DeleteConfirmationDialog(
            onConfirm = { onDeleteReminder(r); reminderToDelete = null },
            onDismiss = { reminderToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_service_reminders)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.cd_back)
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_service_reminder))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        val shortVehicleLabelOf = rememberShortVehicleLabel()
        val refreshState = reminders.loadState.refresh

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
                val vehicleLabelOf = rememberVehicleLabel()
                val selectedLabel = vehicleFilter
                    ?.let { id -> vehicles.find { it.id == id }?.let(vehicleLabelOf) }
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
                            text = { Text(vehicleLabelOf(v)) },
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
                            text = stringResource(R.string.service_reminders_loading_error),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                reminders.itemCount == 0 -> {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_wrench_clock),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.service_reminders_empty),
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
                            top = 16.dp,
                            bottom = FabListBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(count = reminders.itemCount) { index ->
                            reminders[index]?.let { r ->
                                val vehicle = vehicles.find { it.id == r.vehicleId }
                                val vehicleName = vehicle?.let(shortVehicleLabelOf) ?: r.vehicleId
                                val plate = vehicle?.plateNumber
                                val serviceType = serviceTypes.find { it.id == r.vehicleServiceTypeId }
                                val lastService = lastServiceByVehicleAndType
                                    .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }
                                val prog = computeReminderProgress(
                                    maxRefuelOdometerByVehicle, maxServiceOdometerByVehicle,
                                    lastServiceByVehicleAndType, r
                                )
                                ReminderItem(
                                    reminder = r,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicle?.color ?: "#4CAF50",
                                    plate = plate,
                                    serviceType = serviceType,
                                    lastService = lastService,
                                    settings = settings,
                                    isOverdue = prog.isOverdue,
                                    onEdit = { reminderToEdit = r },
                                    onDelete = { reminderToDelete = r }
                                )
                            }
                        }
                        if (reminders.loadState.append is LoadState.Loading) {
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
private fun ReminderItem(
    reminder: VehicleServiceReminder,
    vehicleName: String,
    vehicleColor: String,
    plate: String?,
    serviceType: VehicleServiceType?,
    lastService: ServiceTypeLastService?,
    settings: AppSettings,
    isOverdue: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(rememberVehicleColor(vehicleColor))
            )
            Row(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.secondaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = serviceType?.let { iconVectorForKey(it.icon) } ?: Icons.Default.Notifications,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = serviceType?.label ?: vehicleName,
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        if (isOverdue) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                shape = MaterialTheme.shapes.small,
                            ) {
                                Text(
                                    text = stringResource(R.string.reminder_overdue_badge),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                )
                            }
                        }
                    }
                    Text(
                        text = buildString {
                            append(vehicleName)
                            plate?.let { append(" ($it)") }
                            append(" · ")
                            append(stringResource(R.string.reminder_every_km, reminder.every))
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (lastService?.lastDate != null) {
                        Text(
                            text = "${stringResource(R.string.reminder_last_service_prefix)} ${settings.formatDate(lastService.lastDate)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_service_reminder))
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_service_reminder))
                }
            }
        }
    }
}
