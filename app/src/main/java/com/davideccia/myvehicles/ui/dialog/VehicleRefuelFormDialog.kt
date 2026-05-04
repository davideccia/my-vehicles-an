package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.data.formatDate
import com.davideccia.myvehicles.ui.component.TankStatusBar
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleRefuelFormDialog(
    refuel: VehicleRefuel?,
    vehicles: List<Vehicle>,
    settings: AppSettings,
    odometerTooLowError: Long? = null,
    onConfirm: (VehicleRefuel) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = refuel != null

    var selectedVehicleId by remember { mutableStateOf(refuel?.vehicleId ?: vehicles.firstOrNull()?.id ?: "") }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    val initialDateMillis = (refuel?.date ?: LocalDate.now()).toEpochDay() * 86400000L
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)
    var showDatePicker by remember { mutableStateOf(false) }
    var selectedDate by remember { mutableStateOf(refuel?.date ?: LocalDate.now()) }

    var unitPriceStr by remember { mutableStateOf(refuel?.unitPrice?.let { "%.3f".format(it) } ?: "") }
    var litersStr by remember { mutableStateOf(refuel?.liters?.let { "%.2f".format(it) } ?: "") }
    var totalPriceStr by remember { mutableStateOf(refuel?.totalPrice?.let { "%.2f".format(it) } ?: "") }
    var userEditedTotal by remember { mutableStateOf(false) }

    var tankStatusEnabled by remember { mutableStateOf(refuel?.tankStatus != null) }
    var tankStatusValue by remember { mutableStateOf(refuel?.tankStatus?.toFloat() ?: 50f) }
    var placeStr by remember { mutableStateOf(refuel?.place ?: "") }
    var odometerStr by remember { mutableStateOf(refuel?.odometer?.toString() ?: "") }

    var submitAttempted by remember { mutableStateOf(false) }

    val fuelUnitLabel = vehicles.find { it.id == selectedVehicleId }?.fuelUnit?.physicalUnit() ?: FuelUnit.LITERS.physicalUnit()

    LaunchedEffect(unitPriceStr, litersStr) {
        if (!userEditedTotal) {
            val up = unitPriceStr.toDoubleOrNull()
            val lt = litersStr.toDoubleOrNull()
            if (up != null && lt != null) {
                totalPriceStr = "%.2f".format(up * lt)
            }
        }
    }

    val vehicleIdError = submitAttempted && selectedVehicleId.isBlank()
    val unitPriceError = submitAttempted && unitPriceStr.toDoubleOrNull() == null
    val litersError = submitAttempted && litersStr.toDoubleOrNull() == null
    val totalPriceError = submitAttempted && totalPriceStr.toDoubleOrNull() == null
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

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isEditing) R.string.action_edit_refuel else R.string.action_add_refuel))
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
                        ?.let { "${it.brand} ${it.model} (${it.plateNumber})" }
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
                            .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = vehicleDropdownExpanded,
                        onDismissRequest = { vehicleDropdownExpanded = false }
                    ) {
                        vehicles.forEach { v ->
                            DropdownMenuItem(
                                text = { Text("${v.brand} ${v.model} (${v.plateNumber})") },
                                onClick = {
                                    selectedVehicleId = v.id
                                    vehicleDropdownExpanded = false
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
                    value = unitPriceStr,
                    onValueChange = { unitPriceStr = it },
                    label = { Text(stringResource(R.string.label_unit_price)) },
                    isError = unitPriceError,
                    supportingText = if (unitPriceError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = litersStr,
                    onValueChange = { litersStr = it },
                    label = { Text(fuelUnitLabel) },
                    isError = litersError,
                    supportingText = if (litersError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = totalPriceStr,
                    onValueChange = { totalPriceStr = it; userEditedTotal = true },
                    label = { Text(stringResource(R.string.label_total_price)) },
                    isError = totalPriceError,
                    supportingText = if (totalPriceError) {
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = stringResource(R.string.label_tank_status),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = tankStatusEnabled,
                        onCheckedChange = { tankStatusEnabled = it }
                    )
                }
                if (tankStatusEnabled) {
                    Text(
                        text = "${stringResource(R.string.label_tank_status)}: ${tankStatusValue.toInt()}%",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Slider(
                        value = tankStatusValue,
                        onValueChange = { tankStatusValue = it },
                        valueRange = 0f..100f,
                        modifier = Modifier.fillMaxWidth()
                    )
                    TankStatusBar(
                        tankStatus = tankStatusValue.toInt(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = placeStr,
                    onValueChange = { placeStr = it },
                    label = { Text(stringResource(R.string.label_place)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    submitAttempted = true
                    if (selectedVehicleId.isBlank()) return@TextButton
                    val up = unitPriceStr.toDoubleOrNull() ?: return@TextButton
                    val lt = litersStr.toDoubleOrNull() ?: return@TextButton
                    val tp = totalPriceStr.toDoubleOrNull() ?: return@TextButton
                    val odometer = odometerStr.toLongOrNull() ?: return@TextButton
                    onConfirm(
                        VehicleRefuel(
                            id = refuel?.id ?: UUID.randomUUID().toString(),
                            vehicleId = selectedVehicleId,
                            date = selectedDate,
                            unitPrice = up,
                            liters = lt,
                            totalPrice = tp,
                            tankStatus = if (tankStatusEnabled) tankStatusValue.toInt() else null,
                            place = placeStr.trim().ifBlank { null },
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
