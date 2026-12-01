package com.davideccia.myvehicles.ui.screen

import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import com.davideccia.myvehicles.ui.component.ColorDot
import androidx.compose.material3.Card
import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.davideccia.myvehicles.util.CURRENCY_SYMBOL
import com.davideccia.myvehicles.ui.rememberShortVehicleLabel
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.component.EmptyState
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleServiceFormDialog
import com.davideccia.myvehicles.ui.viewmodel.SaveRecordResult
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import kotlinx.coroutines.flow.SharedFlow

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServicesScreen(
    services: LazyPagingItems<VehicleService>,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    addServiceResult: SharedFlow<SaveRecordResult>,
    onAddService: (VehicleService) -> Unit,
    onEditService: (VehicleService) -> Unit,
    onDeleteService: (VehicleService) -> Unit,
    onAddServiceType: (VehicleServiceType) -> Unit,
    onEditServiceType: (VehicleServiceType) -> Unit,
    onDeleteServiceType: (VehicleServiceType) -> Unit,
    reminders: LazyPagingItems<VehicleServiceReminder>,
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceByVehicleAndType: List<ServiceTypeLastService>,
    vehicleFilter: String?,
    onVehicleFilterChange: (String?) -> Unit,
    serviceVehicleFilter: String?,
    onServiceVehicleFilterChange: (String?) -> Unit,
    onAddReminder: (VehicleServiceReminder) -> Unit,
    onEditReminder: (VehicleServiceReminder) -> Unit,
    onDeleteReminder: (VehicleServiceReminder) -> Unit,
    modifier: Modifier = Modifier
) {
    var showServiceTypes by rememberSaveable { mutableStateOf(false) }
    var showReminders by rememberSaveable { mutableStateOf(false) }
    var serviceForAttachmentsId by rememberSaveable { mutableStateOf<String?>(null) }
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var addOdometerError by remember { mutableStateOf<Long?>(null) }
    var serviceToEdit by remember { mutableStateOf<VehicleService?>(null) }
    var serviceToDelete by remember { mutableStateOf<VehicleService?>(null) }
    var serviceVehicleDropdownExpanded by remember { mutableStateOf(false) }
    val vehicleById = remember(vehicles) { vehicles.associateBy { it.id } }
    val serviceTypeById = remember(serviceTypes) { serviceTypes.associateBy { it.id } }

    LaunchedEffect(addServiceResult) {
        addServiceResult.collect { result ->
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

    BackHandler(enabled = showServiceTypes || showReminders || serviceForAttachmentsId != null) {
        showServiceTypes = false
        showReminders = false
        serviceForAttachmentsId = null
    }

    if (showServiceTypes) {
        VehicleServiceTypesScreen(
            serviceTypes = serviceTypes,
            onAdd = onAddServiceType,
            onEdit = onEditServiceType,
            onDelete = onDeleteServiceType,
            onBack = { showServiceTypes = false },
            modifier = modifier
        )
        return
    }

    serviceForAttachmentsId?.let { id ->
        AttachmentsScreen(
            ownerType = AttachmentOwnerType.VEHICLE_SERVICE,
            ownerId = id,
            title = stringResource(R.string.attachments_title, stringResource(R.string.nav_services)),
            onBack = { serviceForAttachmentsId = null },
            modifier = modifier
        )
        return
    }

    if (showReminders) {
        VehicleServiceReminderListScreen(
            reminders = reminders,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            maxRefuelOdometerByVehicle = maxRefuelOdometerByVehicle,
            maxServiceOdometerByVehicle = maxServiceOdometerByVehicle,
            lastServiceByVehicleAndType = lastServiceByVehicleAndType,
            vehicleFilter = vehicleFilter,
            onVehicleFilterChange = onVehicleFilterChange,
            onAddReminder = onAddReminder,
            onEditReminder = onEditReminder,
            onDeleteReminder = onDeleteReminder,
            onBack = { showReminders = false },
            modifier = modifier
        )
        return
    }

    if (showAddDialog) {
        VehicleServiceFormDialog(
            service = null,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            odometerTooLowError = addOdometerError,
            onConfirm = { s ->
                addOdometerError = null
                onAddService(s)
            },
            onDismiss = {
                showAddDialog = false
                addOdometerError = null
            }
        )
    }

    serviceToEdit?.let { s ->
        VehicleServiceFormDialog(
            service = s,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            onConfirm = { updated -> onEditService(updated); serviceToEdit = null },
            onDismiss = { serviceToEdit = null }
        )
    }

    serviceToDelete?.let { s ->
        DeleteConfirmationDialog(
            onConfirm = { onDeleteService(s); serviceToDelete = null },
            onDismiss = { serviceToDelete = null }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_services), modifier = Modifier.semantics { heading() }) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_service))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        // Only the top inset clips the fixed header; the bottom one goes into the list's
        // contentPadding so rows scroll behind the system bars instead of being cut off.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = innerPadding.calculateTopPadding())
                .consumeWindowInsets(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ContentPaddingSmall),
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                OutlinedButton(
                    onClick = { showServiceTypes = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_wrench_cog),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.nav_service_types))
                }
                OutlinedButton(
                    onClick = { showReminders = true },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        painter = painterResource(R.drawable.ic_wrench_clock),
                        contentDescription = null,
                        modifier = Modifier.size(ButtonDefaults.IconSize)
                    )
                    Spacer(modifier = Modifier.size(ButtonDefaults.IconSpacing))
                    Text(stringResource(R.string.nav_service_reminders))
                }
            }

            ExposedDropdownMenuBox(
                expanded = serviceVehicleDropdownExpanded,
                onExpandedChange = { serviceVehicleDropdownExpanded = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ContentPaddingSmall)
            ) {
                val vehicleLabelOf = rememberVehicleLabel()
                val selectedLabel = serviceVehicleFilter
                    ?.let { id -> vehicles.find { it.id == id }?.let(vehicleLabelOf) }
                    ?: stringResource(R.string.reminder_filter_all_vehicles)
                OutlinedTextField(
                    value = selectedLabel,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_vehicle)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceVehicleDropdownExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = serviceVehicleDropdownExpanded,
                    onDismissRequest = { serviceVehicleDropdownExpanded = false }
                ) {
                    DropdownMenuItem(
                        text = { Text(stringResource(R.string.reminder_filter_all_vehicles)) },
                        onClick = { onServiceVehicleFilterChange(null); serviceVehicleDropdownExpanded = false }
                    )
                    vehicles.forEach { v ->
                        DropdownMenuItem(
                            text = { Text(vehicleLabelOf(v)) },
                            onClick = { onServiceVehicleFilterChange(v.id); serviceVehicleDropdownExpanded = false }
                        )
                    }
                }
            }

            val shortVehicleLabelOf = rememberShortVehicleLabel()
            val refreshState = services.loadState.refresh
            when {
                refreshState is LoadState.Loading -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) { CircularProgressIndicator() }
                }
                refreshState is LoadState.Error -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = stringResource(R.string.services_loading_error),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                services.itemCount == 0 -> {
                    EmptyState(
                        icon = painterResource(R.drawable.ic_car_wrench),
                        message = stringResource(R.string.services_empty)
                    )
                }
                else -> {
                    LazyColumn(
                        contentPadding = PaddingValues(
                            start = Defaults.ContentPadding,
                            end = Defaults.ContentPadding,
                            top = Defaults.ContentPaddingSmall,
                            bottom = innerPadding.calculateBottomPadding() + Defaults.FabListBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing)
                    ) {
                        items(
                            count = services.itemCount,
                            key = services.itemKey { it.id },
                            contentType = services.itemContentType { "service" },
                        ) { index ->
                            services[index]?.let { s ->
                                val vehicle = vehicleById[s.vehicleId]
                                val vehicleName = vehicle?.let(shortVehicleLabelOf) ?: s.vehicleId
                                val vehicleColor = vehicle?.color ?: "#4CAF50"
                                val serviceType = serviceTypeById[s.vehicleServiceTypeId]
                                ServiceItem(
                                    service = s,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicleColor,
                                    serviceType = serviceType,
                                    onEdit = { serviceToEdit = s },
                                    onDelete = { serviceToDelete = s },
                                    onAttachments = { serviceForAttachmentsId = s.id }
                                )
                            }
                        }
                        if (services.loadState.append is LoadState.Loading) {
                            item(contentType = "loading") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(Defaults.ContentPaddingSmall),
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
private fun ServiceItem(
    service: VehicleService,
    vehicleName: String,
    vehicleColor: String,
    serviceType: VehicleServiceType?,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAttachments: () -> Unit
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
                ColorDot(color = rememberVehicleColor(vehicleColor))
                Spacer(modifier = Modifier.width(Defaults.ItemSpacing))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceType?.label ?: vehicleName,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = vehicleName,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
            Text(
                text = buildString {
                    append("${service.date.formatDate()} · ${CURRENCY_SYMBOL}${"%.2f".format(service.amount)}")
                    service.place?.let { append(" · $it") }
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = Defaults.ContentPaddingSmall)
            )
            service.notes?.let { notes ->
                Text(
                    text = notes.lines().first(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
            Spacer(modifier = Modifier.height(Defaults.ContentPaddingSmall))
            HorizontalDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall, Alignment.End)
            ) {
                FilledTonalIconButton(onClick = onAttachments) {
                    Icon(Icons.Default.AttachFile, contentDescription = stringResource(R.string.cd_attachments))
                }
                FilledTonalIconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_service))
                }
                FilledTonalIconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_service))
                }
            }
        }
    }
}
