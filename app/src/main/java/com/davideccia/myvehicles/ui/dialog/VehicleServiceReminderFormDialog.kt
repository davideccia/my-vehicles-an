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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.rememberVehicleLabel
import com.davideccia.myvehicles.ui.component.LabeledDropdown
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

    var selectedServiceTypeId by remember {
        mutableStateOf(
            reminder?.vehicleServiceTypeId ?: serviceTypes.firstOrNull()?.id ?: ""
        )
    }

    var everyStr by remember { mutableStateOf(reminder?.every?.toString() ?: "") }

    var submitAttempted by remember { mutableStateOf(false) }

    val vehicleIdError = submitAttempted && selectedVehicleId.isBlank()
    val serviceTypeIdError = submitAttempted && selectedServiceTypeId.isBlank()
    val everyError =
        submitAttempted && (everyStr.toIntOrNull() == null || everyStr.toIntOrNull()!! <= 0)

    val vehicleLabelOf = rememberVehicleLabel()
    val submit = fun() {
        submitAttempted = true
        if (selectedVehicleId.isBlank()) return
        if (selectedServiceTypeId.isBlank()) return
        val every = everyStr.toIntOrNull()?.takeIf { it > 0 } ?: return
        onConfirm(
            VehicleServiceReminder(
                id = reminder?.id ?: UUID.randomUUID().toString(),
                vehicleId = selectedVehicleId,
                vehicleServiceTypeId = selectedServiceTypeId,
                every = every
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        // Keeps the actions above the keyboard while a field is focused.
        modifier = Modifier.imePadding(),
        title = { Text(stringResource(if (isEditing) R.string.action_edit_service_reminder else R.string.action_add_service_reminder)) },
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
                    modifier = Modifier.fillMaxWidth()
                )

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
            TextButton(onClick = submit) { Text(stringResource(if (isEditing) R.string.action_save else R.string.action_add)) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(R.string.action_cancel)) }
        },
    )
}
