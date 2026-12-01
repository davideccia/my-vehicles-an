package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.imePadding
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.allServiceIconOptions
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.data.VehicleServiceType
import java.util.UUID

@Composable
fun VehicleServiceTypeFormDialog(
    serviceType: VehicleServiceType?,
    onConfirm: (VehicleServiceType) -> Unit,
    onDismiss: () -> Unit
) {
    val isEditing = serviceType != null
    var label by remember { mutableStateOf(serviceType?.label ?: "") }
    var selectedIconKey by remember { mutableStateOf(serviceType?.icon ?: allServiceIconOptions.first().key) }
    var submitAttempted by remember { mutableStateOf(false) }
    var iconSearch by remember { mutableStateOf("") }

    val filteredIcons = remember(iconSearch) {
        if (iconSearch.isBlank()) allServiceIconOptions
        else allServiceIconOptions.filter { it.key.contains(iconSearch.trim(), ignoreCase = true) }
    }
    val gridState = rememberLazyGridState()

    val labelError = submitAttempted && label.isBlank()

    LaunchedEffect(Unit) {
        val index = allServiceIconOptions.indexOfFirst { it.key == selectedIconKey }
        if (index >= 0) gridState.scrollToItem(index)
    }

    val submit = fun() {
        submitAttempted = true
        if (label.isBlank()) return
        onConfirm(
            VehicleServiceType(
                id = serviceType?.id ?: UUID.randomUUID().toString(),
                icon = selectedIconKey,
                label = label.trim()
            )
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        // Keeps the actions above the keyboard while a field is focused.
        modifier = Modifier.imePadding(),
        title = { Text(stringResource(if (isEditing) R.string.action_edit_service_type else R.string.action_add_service_type)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
            ) {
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
                OutlinedTextField(
                    value = iconSearch,
                    onValueChange = { iconSearch = it },
                    label = { Text(stringResource(R.string.label_search_icons)) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    trailingIcon = {
                        if (iconSearch.isNotBlank()) {
                            IconButton(onClick = { iconSearch = "" }) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = stringResource(R.string.cd_clear_icon_search)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (filteredIcons.isEmpty()) {
                    Text(
                        text = stringResource(R.string.label_no_icons_found),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    LazyVerticalGrid(
                        state = gridState,
                        columns = GridCells.Fixed(5),
                        horizontalArrangement = Arrangement.spacedBy(Defaults.GridSpacing),
                        verticalArrangement = Arrangement.spacedBy(Defaults.GridSpacing),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(Defaults.IconPickerHeight)
                    ) {
                        items(filteredIcons, key = { it.key }, contentType = { "icon" }) { option ->
                            val selected = option.key == selectedIconKey
                            Icon(
                                imageVector = option.vector,
                                // option.key is a raw registry key ("car_wrench"); reading it
                                // out is worse than useless. Name the cell instead, and let
                                // selectable carry the role and the selected state.
                                contentDescription = stringResource(
                                    R.string.cd_select_icon,
                                    option.key.replace('_', ' '),
                                ),
                                tint = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .selectable(
                                        selected = selected,
                                        role = Role.RadioButton,
                                        onClick = { selectedIconKey = option.key },
                                    )
                                    .size(Defaults.IconPickerCellSize)
                                    .then(
                                        if (selected) Modifier.border(
                                            width = Defaults.IconPickerSelectedBorderWidth,
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = MaterialTheme.shapes.small
                                        ) else Modifier
                                    )
                                    .padding(Defaults.IconPickerCellPadding)
                            )
                        }
                    }
                }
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
