package com.davideccia.myvehicles.ui.screen

import androidx.activity.compose.BackHandler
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
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.davideccia.myvehicles.data.AttachmentOwnerType
import com.davideccia.myvehicles.data.ServiceTypeLastService
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.component.CardActionButton
import com.davideccia.myvehicles.ui.component.deleteActionColors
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
    settings: AppSettings,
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
            settings = settings,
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
            settings = settings,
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
            settings = settings,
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
                title = { Text(stringResource(R.string.nav_services)) }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_service))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                    .padding(horizontal = 16.dp, vertical = 8.dp)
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
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_car_wrench),
                            contentDescription = null,
                            modifier = Modifier.size(72.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = stringResource(R.string.services_empty),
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
                            bottom = FabListBottomPadding
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(count = services.itemCount) { index ->
                            services[index]?.let { s ->
                                val vehicle = vehicles.find { it.id == s.vehicleId }
                                val vehicleName = vehicle?.let(shortVehicleLabelOf) ?: s.vehicleId
                                val vehicleColor = vehicle?.color ?: "#4CAF50"
                                val serviceType = serviceTypes.find { it.id == s.vehicleServiceTypeId }
                                ServiceItem(
                                    service = s,
                                    vehicleName = vehicleName,
                                    vehicleColor = vehicleColor,
                                    serviceType = serviceType,
                                    settings = settings,
                                    onEdit = { serviceToEdit = s },
                                    onDelete = { serviceToDelete = s },
                                    onAttachments = { serviceForAttachmentsId = s.id }
                                )
                            }
                        }
                        if (services.loadState.append is LoadState.Loading) {
                            item {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(8.dp),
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
    settings: AppSettings,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onAttachments: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(rememberVehicleColor(vehicleColor))
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Text(
                    text = serviceType?.label ?: vehicleName,
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = vehicleName,
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    text = buildString {
                        append("${settings.formatDate(service.date)} · ${settings.currencySymbol()}${"%.2f".format(service.amount)}")
                        service.place?.let { append(" · $it") }
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                service.notes?.let { notes ->
                    Text(
                        text = notes.lines().first(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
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
                        contentDescription = stringResource(R.string.cd_attachments),
                        onClick = onAttachments,
                        modifier = Modifier.weight(1f)
                    )
                    CardActionButton(
                        icon = Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_service),
                        onClick = onEdit,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                // Last of an odd number of actions: alone on its row, so it takes the whole width.
                CardActionButton(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.cd_delete_service),
                    onClick = onDelete,
                    modifier = Modifier.fillMaxWidth(),
                    colors = deleteActionColors()
                )
            }
        }
    }
}
