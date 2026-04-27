package com.davideccia.myvehicles.ui.screen

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.ServiceTypeLastOdometer
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleMaxOdometer
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.dialog.VehicleServiceReminderFormDialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceReminderListScreen(
    reminders: LazyPagingItems<VehicleServiceReminder>,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    maxRefuelOdometerByVehicle: List<VehicleMaxOdometer>,
    maxServiceOdometerByVehicle: List<VehicleMaxOdometer>,
    lastServiceOdometerByVehicleAndType: List<ServiceTypeLastOdometer>,
    onAddReminder: (VehicleServiceReminder) -> Unit,
    onEditReminder: (VehicleServiceReminder) -> Unit,
    onDeleteReminder: (VehicleServiceReminder) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var reminderToEdit by remember { mutableStateOf<VehicleServiceReminder?>(null) }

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
        when {
            refreshState is LoadState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            refreshState is LoadState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.service_reminders_loading_error),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            reminders.itemCount == 0 -> {
                Column(
                    modifier = Modifier.fillMaxSize().padding(innerPadding),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Notifications,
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
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = reminders.itemCount) { index ->
                        reminders[index]?.let { r ->
                            val vehicle = vehicles.find { it.id == r.vehicleId }
                            val vehicleName = vehicle?.let { "${it.brand} ${it.model}" } ?: r.vehicleId
                            val serviceType = serviceTypes.find { it.id == r.vehicleServiceTypeId }

                            val currentOdometer = maxOf(
                                vehicle?.purchaseOdometer ?: 0L,
                                maxRefuelOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L,
                                maxServiceOdometerByVehicle.find { it.vehicleId == r.vehicleId }?.maxOdometer ?: 0L
                            )
                            val lastServiceOdometer = lastServiceOdometerByVehicleAndType
                                .find { it.vehicleId == r.vehicleId && it.vehicleServiceTypeId == r.vehicleServiceTypeId }
                                ?.lastOdometer ?: 0L
                            val nextDueOdometer = lastServiceOdometer + r.every
                            val isExpired = currentOdometer >= nextDueOdometer
                            val progress = if (r.every > 0) {
                                ((currentOdometer - lastServiceOdometer).toFloat() / r.every.toFloat())
                                    .coerceIn(0f, 1f)
                            } else 1f

                            ReminderItem(
                                reminder = r,
                                vehicleName = vehicleName,
                                serviceType = serviceType,
                                currentOdometer = currentOdometer,
                                nextDueOdometer = nextDueOdometer,
                                progress = progress,
                                isExpired = isExpired,
                                onEdit = { reminderToEdit = r },
                                onDelete = { onDeleteReminder(r) }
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

@Composable
private fun ReminderItem(
    reminder: VehicleServiceReminder,
    vehicleName: String,
    serviceType: VehicleServiceType?,
    currentOdometer: Long,
    nextDueOdometer: Long,
    progress: Float,
    isExpired: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val cardColors = if (isExpired) {
        CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
    } else {
        CardDefaults.cardColors()
    }

    val onCardColor = if (isExpired) MaterialTheme.colorScheme.onErrorContainer
    else MaterialTheme.colorScheme.onSurface

    val onCardVariantColor = if (isExpired) MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.7f)
    else MaterialTheme.colorScheme.onSurfaceVariant

    val statusText = if (isExpired) {
        stringResource(R.string.reminder_overdue_by, currentOdometer - nextDueOdometer)
    } else {
        stringResource(R.string.reminder_remaining, nextDueOdometer - currentOdometer)
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = cardColors
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .padding(top = 12.dp, bottom = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            if (isExpired) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isExpired -> Icon(
                            imageVector = Icons.Default.Warning,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onError,
                            modifier = Modifier.size(22.dp)
                        )
                        serviceType != null -> Text(
                            text = serviceType.icon,
                            style = MaterialTheme.typography.titleMedium
                        )
                        else -> Icon(
                            imageVector = Icons.Default.Notifications,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceType?.label ?: vehicleName,
                        style = MaterialTheme.typography.titleMedium,
                        color = onCardColor
                    )
                    Text(
                        text = "$vehicleName · ${stringResource(R.string.reminder_every_km, reminder.every)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = onCardVariantColor
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = stringResource(R.string.cd_edit_service_reminder),
                        tint = onCardVariantColor
                    )
                }
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.Delete,
                        contentDescription = stringResource(R.string.cd_delete_service_reminder),
                        tint = onCardVariantColor
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = if (isExpired) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary,
                trackColor = if (isExpired) MaterialTheme.colorScheme.error.copy(alpha = 0.2f)
                else MaterialTheme.colorScheme.surfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = if (isExpired) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.End)
            )
        }
    }
}
