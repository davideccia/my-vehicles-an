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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.ActionPillButton
import com.davideccia.myvehicles.ui.component.ActionPillColors
import com.davideccia.myvehicles.ui.component.EmptyState
import com.davideccia.myvehicles.ui.component.SurfaceCard
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.data.VehicleServiceType
import com.davideccia.myvehicles.ui.dialog.DeleteConfirmationDialog
import com.davideccia.myvehicles.ui.dialog.VehicleServiceTypeFormDialog
import com.davideccia.myvehicles.ui.component.iconVectorForKey

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServiceTypesScreen(
    serviceTypes: List<VehicleServiceType>,
    onAdd: (VehicleServiceType) -> Unit,
    onEdit: (VehicleServiceType) -> Unit,
    onDelete: (VehicleServiceType) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var typeToEdit by remember { mutableStateOf<VehicleServiceType?>(null) }
    var typeToDelete by remember { mutableStateOf<VehicleServiceType?>(null) }

    if (showAddDialog) {
        VehicleServiceTypeFormDialog(
            serviceType = null,
            onConfirm = { t -> onAdd(t); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }

    typeToEdit?.let { t ->
        VehicleServiceTypeFormDialog(
            serviceType = t,
            onConfirm = { updated -> onEdit(updated); typeToEdit = null },
            onDismiss = { typeToEdit = null }
        )
    }

    typeToDelete?.let { t ->
        DeleteConfirmationDialog(
            onConfirm = { onDelete(t); typeToDelete = null },
            onDismiss = { typeToDelete = null }
        )
    }

    // Pinned keeps the bar in place and only applies the M3 scrolled tonal tint; enterAlways
    // would hide the bar on scroll, which is a behaviour change nobody asked for.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_service_types)) },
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
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_service_type))
            }
        },
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection)
    ) { innerPadding ->
        if (serviceTypes.isEmpty()) {
            EmptyState(
                icon = painterResource(R.drawable.ic_wrench_cog),
                message = stringResource(R.string.service_types_empty),
                modifier = Modifier.padding(innerPadding)
            )
        } else {
            LazyColumn(
                contentPadding = PaddingValues(
                    start = Defaults.ContentPadding,
                    end = Defaults.ContentPadding,
                    top = innerPadding.calculateTopPadding() + Defaults.ContentPadding,
                    bottom = innerPadding.calculateBottomPadding() + Defaults.FabListBottomPadding
                ),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                items(serviceTypes, key = { it.id }) { t ->
                    ServiceTypeItem(
                        serviceType = t,
                        onEdit = { typeToEdit = t },
                        onDelete = { typeToDelete = t }
                    )
                }
            }
        }
    }
}

@Composable
private fun ServiceTypeItem(
    serviceType: VehicleServiceType,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    SurfaceCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ItemSpacing)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(Defaults.PillHeight)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = iconVectorForKey(serviceType.icon),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(Defaults.IconSize)
                    )
                }
                Spacer(modifier = Modifier.width(Defaults.ItemSpacing))
                Text(
                    text = serviceType.label,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f)
                )
            }
            Spacer(modifier = Modifier.height(Defaults.ItemSpacing))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(Defaults.ContentPaddingSmall))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                ActionPillButton(
                    icon = Icons.Default.Edit,
                    contentDescription = stringResource(R.string.cd_edit_service_type),
                    onClick = onEdit,
                    modifier = Modifier.weight(1f)
                )
                // Only two actions here, so both fit the first grid row.
                ActionPillButton(
                    icon = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.cd_delete_service_type),
                    onClick = onDelete,
                    modifier = Modifier.weight(1f),
                    colors = ActionPillColors.destructive()
                )
            }
        }
    }
}
