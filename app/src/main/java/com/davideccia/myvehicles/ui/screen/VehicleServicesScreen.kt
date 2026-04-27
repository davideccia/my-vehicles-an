package com.davideccia.myvehicles.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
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
import androidx.paging.compose.LazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleService
import com.davideccia.myvehicles.data.VehicleServiceType

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VehicleServicesScreen(
    services: LazyPagingItems<VehicleService>,
    vehicles: List<Vehicle>,
    serviceTypes: List<VehicleServiceType>,
    settings: AppSettings,
    onAddService: (VehicleService) -> Unit,
    onEditService: (VehicleService) -> Unit,
    onDeleteService: (VehicleService) -> Unit,
    onAddServiceType: (VehicleServiceType) -> Unit,
    onEditServiceType: (VehicleServiceType) -> Unit,
    onDeleteServiceType: (VehicleServiceType) -> Unit,
    modifier: Modifier = Modifier
) {
    var showServiceTypes by rememberSaveable { mutableStateOf(false) }
    var showServicesList by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = showServiceTypes || showServicesList) {
        showServiceTypes = false
        showServicesList = false
    }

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

    if (showServicesList) {
        VehicleServiceListScreen(
            services = services,
            vehicles = vehicles,
            serviceTypes = serviceTypes,
            settings = settings,
            onAddService = onAddService,
            onEditService = onEditService,
            onDeleteService = onDeleteService,
            onBack = { showServicesList = false },
            modifier = modifier
        )
        return
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.nav_services)) }
            )
        },
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 8.dp)
        ) {
            Card(
                onClick = { showServicesList = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Build,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.action_manage_services),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.padding(top = 8.dp))

            Card(
                onClick = { showServiceTypes = true },
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.List,
                        contentDescription = null,
                        modifier = Modifier.size(24.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(16.dp))
                    Text(
                        text = stringResource(R.string.action_manage_service_types),
                        style = MaterialTheme.typography.titleMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
