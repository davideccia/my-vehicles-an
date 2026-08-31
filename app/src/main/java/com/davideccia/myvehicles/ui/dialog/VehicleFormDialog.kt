package com.davideccia.myvehicles.ui.dialog

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_HEX_LIST
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_NAME_RES
import com.davideccia.myvehicles.ui.theme.contentColorForVehicleColor
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.UUID

@StringRes
fun FuelType.labelRes(): Int = when (this) {
    FuelType.PETROL -> R.string.fuel_type_petrol
    FuelType.DIESEL -> R.string.fuel_type_diesel
}

@StringRes
fun FuelUnit.labelRes(): Int = when (this) {
    FuelUnit.LITERS -> R.string.fuel_unit_liters
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleFormDialog(
    vehicle: Vehicle?,
    onConfirm: (Vehicle) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = vehicle != null

    var plateNumber by remember { mutableStateOf(vehicle?.plateNumber ?: "") }
    var brand by remember { mutableStateOf(vehicle?.brand ?: "") }
    var model by remember { mutableStateOf(vehicle?.model ?: "") }
    var year by remember { mutableStateOf(vehicle?.year?.toString() ?: "") }
    var fuelType by remember { mutableStateOf(vehicle?.fuelType ?: FuelType.PETROL) }
    var fuelTypeExpanded by remember { mutableStateOf(false) }
    var fuelUnit by remember { mutableStateOf(vehicle?.fuelUnit ?: FuelUnit.LITERS) }
    var fuelUnitExpanded by remember { mutableStateOf(false) }
    var selectedColor by remember { mutableStateOf(vehicle?.color ?: PREDEFINED_COLOR_HEX_LIST.first()) }
    var showDatePicker by remember { mutableStateOf(false) }
    var purchaseDate by remember { mutableStateOf(vehicle?.purchaseDate) }
    var purchaseOdometerStr by remember { mutableStateOf(vehicle?.purchaseOdometer?.toString() ?: "") }
    var submitAttempted by remember { mutableStateOf(false) }

    val initialDateMillis = vehicle?.purchaseDate?.toEpochDay()?.let { it * 86400000L }
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialDateMillis)

    val plateError = submitAttempted && plateNumber.isBlank()
    val brandError = submitAttempted && brand.isBlank()
    val modelError = submitAttempted && model.isBlank()
    val yearError = submitAttempted && year.toIntOrNull() == null
    val purchaseOdometerError = submitAttempted && purchaseOdometerStr.toLongOrNull() == null

    if (showDatePicker) {
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    datePickerState.selectedDateMillis?.let { millis ->
                        purchaseDate = Instant.ofEpochMilli(millis)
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
            Text(
                stringResource(
                    if (isEditing) R.string.action_edit_vehicle
                    else R.string.action_add_vehicle
                )
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.label_color),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.weight(1f))
                    Box(
                        modifier = Modifier
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(rememberVehicleColor(selectedColor))
                            .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    PREDEFINED_COLOR_HEX_LIST.forEachIndexed { index, colorHex ->
                        val isSelected = colorHex == selectedColor
                        val colorName = stringResource(PREDEFINED_COLOR_NAME_RES[index])
                        Box(
                            modifier = Modifier
                                // Outermost merging node, so description, role, selected
                                // state and the 48dp touch target land on ONE node.
                                .semantics(mergeDescendants = true) { contentDescription = colorName }
                                .minimumInteractiveComponentSize()
                                .selectable(
                                    selected = isSelected,
                                    role = Role.RadioButton,
                                    onClick = { selectedColor = colorHex },
                                )
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 30.dp else 36.dp)
                                    .clip(CircleShape)
                                    .background(rememberVehicleColor(colorHex))
                            )
                            if (isSelected) {
                                Icon(
                                    Icons.Default.Check,
                                    contentDescription = null,
                                    tint = contentColorForVehicleColor(
                                        rememberVehicleColor(colorHex)
                                    ),
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
                OutlinedTextField(
                    value = plateNumber,
                    onValueChange = { plateNumber = it.uppercase() },
                    label = { Text(stringResource(R.string.label_plate_number)) },
                    isError = plateError,
                    supportingText = if (plateError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text(stringResource(R.string.label_brand)) },
                    isError = brandError,
                    supportingText = if (brandError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = model,
                    onValueChange = { model = it },
                    label = { Text(stringResource(R.string.label_model)) },
                    isError = modelError,
                    supportingText = if (modelError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = year,
                    onValueChange = { year = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.label_year)) },
                    isError = yearError,
                    supportingText = if (yearError) {
                        { Text(stringResource(R.string.error_invalid_year)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                ExposedDropdownMenuBox(
                    expanded = fuelTypeExpanded,
                    onExpandedChange = { fuelTypeExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = stringResource(fuelType.labelRes()),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_fuel_type)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = fuelTypeExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = fuelTypeExpanded,
                        onDismissRequest = { fuelTypeExpanded = false }
                    ) {
                        FuelType.entries.forEach { type ->
                            DropdownMenuItem(
                                text = { Text(stringResource(type.labelRes())) },
                                onClick = {
                                    fuelType = type
                                    fuelTypeExpanded = false
                                }
                            )
                        }
                    }
                }
                ExposedDropdownMenuBox(
                    expanded = fuelUnitExpanded,
                    onExpandedChange = { fuelUnitExpanded = it },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = stringResource(fuelUnit.labelRes()),
                        onValueChange = {},
                        readOnly = true,
                        label = { Text(stringResource(R.string.label_fuel_unit)) },
                        trailingIcon = {
                            ExposedDropdownMenuDefaults.TrailingIcon(expanded = fuelUnitExpanded)
                        },
                        modifier = Modifier
                            .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                            .fillMaxWidth()
                    )
                    ExposedDropdownMenu(
                        expanded = fuelUnitExpanded,
                        onDismissRequest = { fuelUnitExpanded = false }
                    ) {
                        FuelUnit.entries.forEach { unit ->
                            DropdownMenuItem(
                                text = { Text(stringResource(unit.labelRes())) },
                                onClick = {
                                    fuelUnit = unit
                                    fuelUnitExpanded = false
                                }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = purchaseOdometerStr,
                    onValueChange = { purchaseOdometerStr = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.label_purchase_odometer)) },
                    isError = purchaseOdometerError,
                    supportingText = if (purchaseOdometerError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = purchaseDate?.toString() ?: "",
                    onValueChange = {},
                    readOnly = true,
                    label = { Text(stringResource(R.string.label_purchase_date)) },
                    trailingIcon = {
                        IconButton(onClick = { showDatePicker = true }) {
                            Icon(Icons.Default.DateRange, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    submitAttempted = true
                    val yearInt = year.toIntOrNull() ?: return@TextButton
                    if (plateNumber.isBlank() || brand.isBlank() || model.isBlank()) return@TextButton
                    val purchaseOdometer = purchaseOdometerStr.toLongOrNull() ?: return@TextButton
                    onConfirm(
                        Vehicle(
                            id = vehicle?.id ?: UUID.randomUUID().toString(),
                            plateNumber = plateNumber.trim(),
                            brand = brand.trim(),
                            model = model.trim(),
                            year = yearInt,
                            fuelType = fuelType,
                            fuelUnit = fuelUnit,
                            purchaseDate = purchaseDate,
                            purchaseOdometer = purchaseOdometer,
                            color = selectedColor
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
