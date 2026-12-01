package com.davideccia.myvehicles.ui.screen

import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.davideccia.myvehicles.ui.component.ColorDot
import androidx.compose.material3.Card
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Notifications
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.itemContentType
import androidx.paging.compose.itemKey
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.util.formatDate
import com.davideccia.myvehicles.ui.rememberShortVehicleLabel
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleServiceReminderFormDialog
import com.davideccia.myvehicles.ui.component.iconVectorForKey
import com.davideccia.myvehicles.ui.report.rememberReminderOdometers
import com.davideccia.myvehicles.ui.component.EmptyState
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceReminderListScreen(
    reminders: LazyPagingItems<VehicleServiceReminder>,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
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
    val vehicleById = remember(vehicles) { vehicles.associateBy { it.id } }
    val serviceTypeById = remember(serviceTypes) { serviceTypes.associateBy { it.id } }
    val odometers = rememberReminderOdometers(
        maxRefuelOdometerByVehicle, maxServiceOdometerByVehicle, lastServiceByVehicleAndType
    )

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
                title = { Text(stringResource(R.string.nav_service_reminders), modifier = Modifier.semantics { heading() }) },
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

        // Only the top inset clips the fixed header; the bottom one goes into the list's
        // contentPadding so rows scroll behind the system bars instead of being cut off.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding)
        ) {
            ExposedDropdownMenuBox(
                expanded = vehicleDropdownExpanded,
                onExpandedChange = { vehicleDropdownExpanded = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ContentPaddingSmall)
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
                    EmptyState(
                        icon = painterResource(R.drawable.ic_wrench_clock),
                        message = stringResource(R.string.service_reminders_empty)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = Defaults.ContentPadding,
                            end = Defaults.ContentPadding,
                            top = Defaults.ContentPadding,
                            bottom = innerPadding.calculateBottomPadding() + Defaults.FabListBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
                    ) {
                        items(
                            count = reminders.itemCount,
                            key = reminders.itemKey { it.id },
                            contentType = reminders.itemContentType { "reminder" },
                        ) { index ->
                            reminders[index]?.let { r ->
                                val vehicle = vehicleById[r.vehicleId]
                                val vehicleName = vehicle?.let(shortVehicleLabelOf) ?: r.vehicleId
                                val plate = vehicle?.plateNumber
                                val serviceType = serviceTypeById[r.vehicleServiceTypeId]
                                val lastService = odometers.lastService(r)
                                val prog = odometers.progress(r)
                                ReminderItem(
                                    reminder = r,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicle?.color ?: "#4CAF50",
                                    plate = plate,
                                    serviceType = serviceType,
                                    lastService = lastService,
                                    isOverdue = prog.isOverdue,
                                    onEdit = { reminderToEdit = r },
                                    onDelete = { reminderToDelete = r }
                                )
                            }
                        }
                        if (reminders.loadState.append is LoadState.Loading) {
                            item(contentType = "loading") {
                                Box(
                                    modifier = Modifier.fillMaxWidth().padding(Defaults.ContentPaddingSmall),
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
    isOverdue: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        // Smaller bottom inset: the 48dp icon buttons of the action row already carry their own room.
        Column(
            modifier = Modifier.padding(
                start = Defaults.ContentPadding,
                top = Defaults.ContentPadding,
                end = Defaults.ContentPadding,
                bottom = Defaults.ContentPaddingSmall,
            )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = serviceType?.let { iconVectorForKey(it.icon) } ?: Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(Defaults.ItemSpacing))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceType?.label ?: vehicleName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
                    ) {
                        // The vehicle color is user data: it identifies the vehicle across lists.
                        ColorDot(color = rememberVehicleColor(vehicleColor), size = Defaults.ReportColorDotSize)
                        Text(
                            text = buildString {
                                append(vehicleName)
                                plate?.let { append(" ($it)") }
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(Defaults.ContentPaddingSmall))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = stringResource(R.string.reminder_every_km, reminder.every),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (lastService?.lastDate != null) {
                        Text(
                            text = "${stringResource(R.string.reminder_last_service_prefix)} ${lastService.lastDate.formatDate()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isOverdue) {
                    Text(
                        text = stringResource(R.string.reminder_overdue_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }
            }
            Spacer(modifier = Modifier.height(Defaults.ContentPaddingSmall))
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall, Alignment.End)
            ) {
                FilledTonalIconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_service_reminder))
                }
                FilledTonalIconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_service_reminder))
                }
            }
        }
    }
}
