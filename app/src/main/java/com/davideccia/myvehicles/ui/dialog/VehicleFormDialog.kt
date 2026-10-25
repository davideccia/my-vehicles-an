package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.ColorDot
import com.davideccia.myvehicles.ui.component.LabeledDropdown
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.data.FuelType
import com.davideccia.myvehicles.data.FuelUnit
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_HEX_LIST
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_NAME_RES
import com.davideccia.myvehicles.ui.theme.contentColorForVehicleColor
import com.davideccia.myvehicles.ui.theme.rememberVehicleColor
import java.time.Instant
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
    var fuelUnit by remember { mutableStateOf(vehicle?.fuelUnit ?: FuelUnit.LITERS) }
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

    val submit = fun() {
        submitAttempted = true
        val yearInt = year.toIntOrNull() ?: return
        if (plateNumber.isBlank() || brand.isBlank() || model.isBlank()) return
        val purchaseOdometer = purchaseOdometerStr.toLongOrNull() ?: return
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

    AlertDialog(
        onDismissRequest = onDismiss,
        // Keeps the actions above the keyboard while a field is focused.
        modifier = Modifier.imePadding(),
        title = { Text(stringResource(if (isEditing) R.string.action_edit_vehicle else R.string.action_add_vehicle)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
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
                    ColorDot(color = rememberVehicleColor(selectedColor))
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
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
                                .size(Defaults.ColorPickerRingSize)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) Defaults.ColorPickerSwatchSelectedSize else Defaults.ColorPickerSwatchSize)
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
                                    modifier = Modifier.size(Defaults.ColorPickerCheckSize)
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
                LabeledDropdown(
                    selectedLabel = stringResource(fuelType.labelRes()),
                    options = FuelType.entries.map { it to stringResource(it.labelRes()) },
                    onSelected = { fuelType = it },
                    label = stringResource(R.string.label_fuel_type),
                    modifier = Modifier.fillMaxWidth()
                )
                LabeledDropdown(
                    selectedLabel = stringResource(fuelUnit.labelRes()),
                    options = FuelUnit.entries.map { it to stringResource(it.labelRes()) },
                    onSelected = { fuelUnit = it },
                    label = stringResource(R.string.label_fuel_unit),
                    modifier = Modifier.fillMaxWidth()
                )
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
            TextButton(onClick = submit) { Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
