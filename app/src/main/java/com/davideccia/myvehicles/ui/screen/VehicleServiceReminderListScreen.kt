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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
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
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleServiceReminderFormDialog
import com.davideccia.myvehicles.ui.dialog.iconVectorForKey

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
        val refreshState = reminders.loadState.refresh

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Vehicle filter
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
                    // Global overdue banner — checked across all loaded items in snapshot
                    val anyOverdue = reminders.itemSnapshotList.items.any { r ->
                        val currentOdometer = maxOf(
                            maxRefuelOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L,
                            maxServiceOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L
                        )
                        val lastOdometer = lastServiceByVehicleAndType
                            .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }
                            ?.lastOdometer ?: 0L
                        currentOdometer >= lastOdometer + r.every
                    }

                    if (anyOverdue) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                            shape = RoundedCornerShape(0.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Warning,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.reminder_overdue_alert_banner),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                            }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.error.copy(alpha = 0.3f))
                    }

                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 88.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(count = reminders.itemCount) { index ->
                            reminders[index]?.let { r ->
                                val vehicle = vehicles.find { it.id == r.vehicleId }
                                val vehicleName = vehicle?.let { "${it.brand} ${it.model}" } ?: r.vehicleId
                                val plate = vehicle?.plateNumber
                                val serviceType = serviceTypes.find { it.id == r.vehicleServiceTypeId }
                                val lastService = lastServiceByVehicleAndType
                                    .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }

                                // currentOdometer = max(latestService.odometer, latestRefuel.odometer)
                                val currentOdometer = maxOf(
                                    maxRefuelOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L,
                                    maxServiceOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L
                                )
                                val lastServiceOdometer = lastService?.lastOdometer ?: 0L
                                val recommendedOdometer = lastServiceOdometer + r.every
                                val isOverdue = currentOdometer >= recommendedOdometer
                                val progress = if (r.every > 0) {
                                    ((currentOdometer - lastServiceOdometer).toFloat() / r.every.toFloat())
                                        .coerceIn(0f, 1f)
                                } else 1f

                                ReminderItem(
                                    reminder = r,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicle?.color ?: "#4CAF50",
                                    plate = plate,
                                    serviceType = serviceType,
                                    lastService = lastService,
                                    settings = settings,
                                    currentOdometer = currentOdometer,
                                    lastServiceOdometer = lastServiceOdometer,
                                    recommendedOdometer = recommendedOdometer,
                                    progress = progress,
                                    isOverdue = isOverdue,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReminderItem(
    reminder: VehicleServiceReminder,
    vehicleName: String,
    vehicleColor: String,
    plate: String?,
    serviceType: VehicleServiceType?,
    lastService: ServiceTypeLastService?,
    settings: AppSettings,
    currentOdometer: Long,
    lastServiceOdometer: Long,
    recommendedOdometer: Long,
    progress: Float,
    isOverdue: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cardColors = if (isOverdue) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    } else {
        CardDefaults.cardColors()
    }

    val onCardColor = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSurface

    val onCardVariant = if (isOverdue) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.onSurfaceVariant

    val statusText = if (isOverdue) {
        stringResource(R.string.reminder_overdue_by, currentOdometer - recommendedOdometer)
    } else {
        stringResource(R.string.reminder_remaining, recommendedOdometer - currentOdometer)
    }

    Card(modifier = Modifier.fillMaxWidth(), colors = cardColors) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(Color(android.graphics.Color.parseColor(vehicleColor)))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp)
                    .padding(top = 12.dp, bottom = 10.dp)
            ) {
            // Header: icon + label + actions
            Row(verticalAlignment = Alignment.CenterVertically) {
                serviceType?.let {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(
                                if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.15f)
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = iconVectorForKey(it.icon),
                            contentDescription = null,
                            tint = if (isOverdue) MaterialTheme.colorScheme.error
                                   else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                }
                Text(
                    text = serviceType?.label ?: vehicleName,
                    style = MaterialTheme.typography.titleMedium,
                    color = onCardColor,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_service_reminder),
                        tint = onCardVariant
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.cd_delete_service_reminder),
                        tint = onCardVariant
                    )
                }
            }

            // Vehicle + every info
            Spacer(modifier = Modifier.height(2.dp))
            val vehicleLabel = buildString {
                append(vehicleName)
                plate?.let { append(" ($it)") }
                append(" · ")
                append(stringResource(R.string.reminder_every_km, reminder.every))
            }
            Text(
                text = vehicleLabel,
                style = MaterialTheme.typography.bodySmall,
                color = onCardVariant
            )

            // Last service info
            if (lastService?.lastDate != null) {
                Spacer(modifier = Modifier.height(2.dp))
                val lastInfo = buildString {
                    append(stringResource(R.string.reminder_last_service_prefix))
                    append(" ")
                    append(settings.formatDate(lastService.lastDate))
                    lastService.lastAmount?.let { append(" · ${settings.currencySymbol()}${"%.2f".format(it)}") }
                }
                Text(
                    text = lastInfo,
                    style = MaterialTheme.typography.bodySmall,
                    color = onCardVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Odometer info row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                OdometerLabel(
                    label = stringResource(R.string.reminder_odometer_current),
                    value = currentOdometer,
                    onCardColor = onCardVariant
                )
                OdometerLabel(
                    label = stringResource(R.string.reminder_odometer_last_service),
                    value = lastServiceOdometer,
                    onCardColor = onCardVariant
                )
                OdometerLabel(
                    label = stringResource(R.string.reminder_odometer_recommended),
                    value = recommendedOdometer,
                    onCardColor = if (isOverdue) MaterialTheme.colorScheme.error else onCardVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                trackColor = if (isOverdue) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            // Status text
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOverdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
            }
        }
    }
}

@Composable
private fun OdometerLabel(label: String, value: Long, onCardColor: androidx.compose.ui.graphics.Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = onCardColor
        )
        Text(
            text = "$value km",
            style = MaterialTheme.typography.labelMedium,
            color = onCardColor
        )
    }
}
