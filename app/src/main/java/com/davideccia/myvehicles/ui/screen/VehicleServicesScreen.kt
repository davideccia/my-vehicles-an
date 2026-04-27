package com.davideccia.myvehicles.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.VehicleServiceType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServicesScreen(
    serviceTypes: List<VehicleServiceType>,
    onAddServiceType: (VehicleServiceType) -> Unit,
    onEditServiceType: (VehicleServiceType) -> Unit,
    onDeleteServiceType: (VehicleServiceType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showServiceTypes by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showServiceTypes) { showServiceTypes = false }

    if (showServiceTypes) {
        VehicleServiceTypesScreen(
            serviceTypes = serviceTypes,
            onAdd = onAddServiceType,
            onEdit = onEditServiceType,
            onDelete = onDeleteServiceType,
            onBack = { showServiceTypes = false },
            modifier = modifier
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_services)) },
                actions = {
                    IconButton(onClick = { showServiceTypes = true }) {
                        Icon(
                            Icons.Default.List,
                            contentDescription = stringResource(R.string.action_manage_service_types)
                        )
                    }
                }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    modifier = Modifier.size(72.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = stringResource(R.string.services_empty),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
