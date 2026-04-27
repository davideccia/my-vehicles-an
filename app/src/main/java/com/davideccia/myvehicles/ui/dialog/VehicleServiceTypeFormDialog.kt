package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.LocalCarWash
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.VehicleServiceType
import java.util.UUID

data class SelectableIcon(val key: String, val vector: ImageVector)

val serviceIconOptions = listOf(
    SelectableIcon("build", Icons.Default.Build),
    SelectableIcon("handyman", Icons.Default.Handyman),
    SelectableIcon("engineering", Icons.Default.Engineering),
    SelectableIcon("tire_repair", Icons.Default.TireRepair),
    SelectableIcon("local_car_wash", Icons.Default.LocalCarWash),
    SelectableIcon("local_gas_station", Icons.Default.LocalGasStation),
    SelectableIcon("battery_full", Icons.Default.BatteryFull),
    SelectableIcon("electric_bolt", Icons.Default.ElectricBolt),
    SelectableIcon("ac_unit", Icons.Default.AcUnit),
    SelectableIcon("directions_car", Icons.Default.DirectionsCar),
    SelectableIcon("schedule", Icons.Default.Schedule),
    SelectableIcon("settings", Icons.Default.Settings),
    SelectableIcon("check_circle", Icons.Default.CheckCircle),
    SelectableIcon("warning", Icons.Default.Warning),
)

fun iconVectorForKey(key: String): ImageVector =
    serviceIconOptions.firstOrNull { it.key == key }?.vector ?: Icons.Default.Build

@Composable
fun VehicleServiceTypeFormDialog(
    serviceType: VehicleServiceType?,
    onConfirm: (VehicleServiceType) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = serviceType != null
    var label by remember { mutableStateOf(serviceType?.label ?: "") }
    var selectedIconKey by remember { mutableStateOf(serviceType?.icon ?: serviceIconOptions.first().key) }
    var submitAttempted by remember { mutableStateOf(false) }

    val labelError = submitAttempted && label.isBlank()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (isEditing) R.string.action_edit_service_type
                    else R.string.action_add_service_type
                )
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(stringResource(R.string.label_service_type_label)) },
                    isError = labelError,
                    supportingText = if (labelError) {
                        { Text(stringResource(R.string.error_required_field)) }
                    } else null,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = stringResource(R.string.label_service_type_icon),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LazyVerticalGrid(
                    columns = GridCells.Fixed(5),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(serviceIconOptions) { option ->
                        val selected = option.key == selectedIconKey
                        Icon(
                            imageVector = option.vector,
                            contentDescription = option.key,
                            tint = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .size(40.dp)
                                .border(
                                    width = if (selected) 2.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0f),
                                    shape = RoundedCornerShape(8.dp)
                                )
                                .clickable { selectedIconKey = option.key }
                                .padding(6.dp)
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    submitAttempted = true
                    if (label.isBlank()) return@TextButton
                    onConfirm(
                        VehicleServiceType(
                            id = serviceType?.id ?: UUID.randomUUID().toString(),
                            icon = selectedIconKey,
                            label = label.trim()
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
