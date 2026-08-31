package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleServiceReminder
import com.davideccia.myvehicles.data.VehicleServiceType
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceReminderFormDialog(
    reminder: VehicleServiceReminder?,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    onConfirm: (VehicleServiceReminder) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = reminder != null

    var selectedVehicleId by remember {
        mutableStateOf(
            reminder?.vehicleId ?: vehicles.firstOrNull()?.id ?: ""
        )
    }
    var vehicleDropdownExpanded by remember { mutableStateOf(false) }

    var selectedServiceTypeId by remember {
        mutableStateOf(
            reminder?.vehicleServiceTypeId ?: serviceTypes.firstOrNull()?.id ?: ""
        )
    }
    var serviceTypeDropdownExpanded by remember { mutableStateOf(false) }

    var everyStr by remember { mutableStateOf(reminder?.every?.toString() ?: "") }

    var submitAttempted by remember { mutableStateOf(false) }

    val vehicleIdError = submitAttempted && selectedVehicleId.isBlank()
    val serviceTypeIdError = submitAttempted && selectedServiceTypeId.isBlank()
    val everyError =
        submitAttempted && (everyStr.toIntOrNull() == null || everyStr.toIntOrNull()!! <= 0)

    val vehicleLabelOf = rememberVehicleLabel()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(stringResource(if (isEditing) R.string.action_edit_service_reminder else R.string.action_add_service_reminder))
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
                    val selectedLabel = serviceTypes.find { it.id == selectedServiceTypeId }?.label
                        ?: stringResource(R.string.label_service_type)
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
                                onClick = {
                                    selectedServiceTypeId = st.id
                                    serviceTypeDropdownExpanded = false
                                }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = everyStr,
                    onValueChange = { everyStr = it.filter { c -> c.isDigit() } },
                    label = { Text(stringResource(R.string.label_every_km)) },
                    isError = everyError,
                    supportingText = if (everyError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                    val every = everyStr.toIntOrNull()?.takeIf { it > 0 } ?: return@TextButton
                    onConfirm(
                        VehicleServiceReminder(
                            id = reminder?.id ?: UUID.randomUUID().toString(),
                            vehicleId = selectedVehicleId,
                            vehicleServiceTypeId = selectedServiceTypeId,
                            every = every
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
