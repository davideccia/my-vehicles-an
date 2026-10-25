package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.util.formatDate
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.ui.component.LabeledDropdown
import com.davideccia.myvehicles.ui.component.iconVectorForKey
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType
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

    var selectedServiceTypeId by remember {
        mutableStateOf(
            service?.vehicleServiceTypeId ?: serviceTypes.firstOrNull()?.id ?: ""
        )
    }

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
    val submit = fun() {
        submitAttempted = true
        if (selectedVehicleId.isBlank()) return
        if (selectedServiceTypeId.isBlank()) return
        val amount = amountStr.parseDecimal() ?: return
        val odometer = odometerStr.toLongOrNull() ?: return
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

    AlertDialog(
        onDismissRequest = onDismiss,
        // Keeps the actions above the keyboard while a field is focused.
        modifier = Modifier.imePadding(),
        title = { Text(stringResource(if (isEditing) R.string.action_edit_service else R.string.action_add_service)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                LabeledDropdown(
                    selectedLabel = vehicles.find { it.id == selectedVehicleId }
                        ?.let { vehicleLabelOf(it) }
                        ?: stringResource(R.string.label_vehicle),
                    options = vehicles.map { v -> v.id to vehicleLabelOf(v) },
                    onSelected = { selectedVehicleId = it },
                    label = stringResource(R.string.label_vehicle),
                    isError = vehicleIdError,
                    errorText = stringResource(R.string.error_required_field),
                    modifier = Modifier.fillMaxWidth()
                )
                LabeledDropdown(
                    selectedLabel = serviceTypes.find { it.id == selectedServiceTypeId }?.label
                        ?: stringResource(R.string.label_service_type),
                    options = serviceTypes.map { st -> st.id to st.label },
                    onSelected = { selectedServiceTypeId = it },
                    label = stringResource(R.string.label_service_type),
                    isError = serviceTypeIdError,
                    errorText = stringResource(R.string.error_required_field),
                    modifier = Modifier.fillMaxWidth(),
                    optionLeadingIcon = { id ->
                        val icon = serviceTypes.find { it.id == id }?.icon
                        if (icon != null) Icon(imageVector = iconVectorForKey(icon), contentDescription = null)
                    },
                )
                OutlinedTextField(
                    value = selectedDate.formatDate(),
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
            TextButton(onClick = submit) { Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
