package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.util.formatDecimal
import com.davideccia.myvehicles.util.parseDecimal
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceFormDialog(
    service: VehicleService?,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    settings: AppSettings,
    odometerTooLowError: Long? = null,
    onConfirm: (VehicleService) -> Unit,
    onDismiss: () -> Unit,
) {
    val isEditing = service != null

    var selectedVehicleId by remember {
        mutableStateOf(
            service?.vehicleId ?: vehicles.firstOrNull()?.id ?: ""
        )
    }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    var selectedServiceTypeId by remember {
        mutableStateOf(
            service?.vehicleServiceTypeId ?: serviceTypes.firstOrNull()?.id ?: ""
        )
    }
    var serviceTypeDropdownExpanded by remember { mutableStateOf(false) }

    val initialDateMillis = (service?.date ?: LocalDate.now()).toEpochDay() * 86400000L
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(service?.date ?: LocalDate.now()) }

    var amountStr by remember { mutableStateOf(service?.amount?.let { formatDecimal(it, 2) } ?: "") }
    var placeStr by remember { mutableStateOf(service?.place ?: "") }
    var notesStr by remember { mutableStateOf(service?.notes ?: "") }
    var odometerStr by remember { mutableStateOf(service?.odometer?.toString() ?: "") }

    var submitAttempted by remember { mutableStateOf(false) }

    val vehicleIdError = submitAttempted && selectedVehicleId.isBlank()
    val serviceTypeIdError = submitAttempted && selectedServiceTypeId.isBlank()
    val amountError = submitAttempted && amountStr.parseDecimal() == null
    val odometerError = submitAttempted && odometerStr.toLongOrNull() == null
    val odometerTooLow = odometerTooLowError != null

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        selectedDate = Instant.ofEpochMilli(millis)
                            .atZone(ZoneOffset.UTC)
                            .toLocalDate()
                    }
                    showDatePicker = false
                }) { Text(stringResource(R.string.action_ok)) }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    val vehicleLabelOf = rememberVehicleLabel()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isEditing) R.string.action_edit_service else R.string.action_add_service))
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExposedDropdownMenuBox(
                    expanded = vehicleDropdownExpanded,
                    onExpandedChange = { vehicleDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val selectedLabel = vehicles.find { it.id == selectedVehicleId }
                        ?.let { vehicleLabelOf(it) }
                        ?: stringResource(R.string.label_vehicle)
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_vehicle)) },
                        isError = vehicleIdError,
                        supportingText = if (vehicleIdError) {
                            { Text(stringResource(R.string.error_required_field)) }
                        } else null,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = vehicleDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = vehicleDropdownExpanded,
                        onDismissRequest = { vehicleDropdownExpanded = false }
                    ) {
                        vehicles.forEach { v ->
                            DropdownMenuItem(
                                text = { Text(vehicleLabelOf(v)) },
                                onClick = {
                                    selectedVehicleId = v.id
                                    vehicleDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = serviceTypeDropdownExpanded,
                    onExpandedChange = { serviceTypeDropdownExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    val selectedLabel = serviceTypes.find { it.id == selectedServiceTypeId }?.label ?: stringResource(R.string.label_service_type)
                    OutlinedTextField(
                        value = selectedLabel,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_service_type)) },
                        isError = serviceTypeIdError,
                        supportingText = if (serviceTypeIdError) {
                            { Text(stringResource(R.string.error_required_field)) }
                        } else null,
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = serviceTypeDropdownExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(
                                type = ExposedDropdownMenuAnchorType.PrimaryNotEditable,
                                enabled = true
                            )
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = serviceTypeDropdownExpanded,
                        onDismissRequest = { serviceTypeDropdownExpanded = false }
                    ) {
                        serviceTypes.forEach { st ->
                            DropdownMenuItem(
                                text = { Text(st.label) },
                                leadingIcon = {
                                    Icon(
                                        imageVector = iconVectorForKey(st.icon),
                                        contentDescription = null
                                    )
                                },
                                onClick = {
                                    selectedServiceTypeId = st.id
                                    serviceTypeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = settings.formatDate(selectedDate),
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_date)) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = amountStr,
                    onValueChange = { amountStr = it },
                    label = { Text(stringResource(R.string.label_amount)) },
                    isError = amountError,
                    supportingText = if (amountError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = odometerStr,
                    onValueChange = { odometerStr = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.label_odometer)) },
                    isError = odometerError || odometerTooLow,
                    supportingText = when {
                        odometerError -> { { Text(stringResource(R.string.error_required_field)) } }
                        odometerTooLow -> { { Text(stringResource(R.string.error_odometer_too_low, odometerTooLowError!!)) } }
                        else -> null
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = placeStr,
                    onValueChange = { placeStr = it },
                    label = { Text(stringResource(R.string.label_place)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = notesStr,
                    onValueChange = { notesStr = it },
                    label = { Text(stringResource(R.string.label_notes)) },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    submitAttempted = true
                    if (selectedVehicleId.isBlank()) return@TextButton
                    if (selectedServiceTypeId.isBlank()) return@TextButton
                    val amount = amountStr.parseDecimal() ?: return@TextButton
                    val odometer = odometerStr.toLongOrNull() ?: return@TextButton
                    onConfirm(
                        VehicleService(
                            id = service?.id ?: UUID.randomUUID().toString(),
                            vehicleId = selectedVehicleId,
                            vehicleServiceTypeId = selectedServiceTypeId,
                            date = selectedDate,
                            amount = amount,
                            place = placeStr.trim().ifBlank { null },
                            notes = notesStr.trim().ifBlank { null },
                            odometer = odometer
                        )
                    )
                }
            ) {
                Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        }
    )
}
