package com.davideccia.myvehicles.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.paging.LoadState
import androidx.paging.compose.LazyPagingItems
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.VehicleRefuel
import com.davideccia.myvehicles.ui.component.TankStatusBar
import com.davideccia.myvehicles.ui.dialog.VehicleRefuelFormDialog

@Composable
fun VehicleRefuelsScreen(
    refuels: LazyPagingItems<VehicleRefuel>,
    vehicles: List<Vehicle>,
    onAddRefuel: (VehicleRefuel) -> Unit,
    onEditRefuel: (VehicleRefuel) -> Unit,
    onDeleteRefuel: (VehicleRefuel) -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddDialog by rememberSaveable { mutableStateOf(false) }
    var refuelToEdit by remember { mutableStateOf<VehicleRefuel?>(null) }

    if (showAddDialog) {
        VehicleRefuelFormDialog(
            refuel = null,
            vehicles = vehicles,
            onConfirm = { r -> onAddRefuel(r); showAddDialog = false },
            onDismiss = { showAddDialog = false }
        )
    }

    refuelToEdit?.let { r ->
        VehicleRefuelFormDialog(
            refuel = r,
            vehicles = vehicles,
            onConfirm = { updated -> onEditRefuel(updated); refuelToEdit = null },
            onDismiss = { refuelToEdit = null }
        )
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = stringResource(R.string.action_add_refuel))
            }
        },
        modifier = modifier
    ) { innerPadding ->
        val refreshState = refuels.loadState.refresh
        when {
            refreshState is LoadState.Loading -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(top = 16.dp),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }
            }
            refreshState is LoadState.Error -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(top = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text(stringResource(R.string.refuels_loading_error)) }
            }
            refuels.itemCount == 0 -> {
                Box(
                    modifier = Modifier.fillMaxSize().padding(innerPadding).padding(top = 16.dp),
                    contentAlignment = Alignment.Center
                ) { Text(stringResource(R.string.refuels_empty)) }
            }
            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 16.dp,
                        bottom = innerPadding.calculateBottomPadding() + 88.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(count = refuels.itemCount) { index ->
                        refuels[index]?.let { r ->
                            val vehicleName = vehicles.find { it.id == r.vehicleId }
                                ?.let { "${it.brand} ${it.model}" } ?: r.vehicleId
                            RefuelItem(
                                refuel = r,
                                vehicleName = vehicleName,
                                onEdit = { refuelToEdit = r },
                                onDelete = { onDeleteRefuel(r) }
                            )
                        }
                    }
                    if (refuels.loadState.append is LoadState.Loading) {
                        item {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(8.dp),
                                contentAlignment = Alignment.Center
                            ) { CircularProgressIndicator() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RefuelItem(
    refuel: VehicleRefuel,
    vehicleName: String,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(text = vehicleName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "${refuel.date} · ${refuel.liters}L · €${"%.2f".format(refuel.totalPrice)}",
                    style = MaterialTheme.typography.bodySmall
                )
                TankStatusBar(
                    tankStatus = refuel.tankStatus,
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
                )
            }
            IconButton(onClick = onEdit) {
                Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.cd_edit_refuel))
            }
            IconButton(onClick = onDelete) {
                Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.cd_delete_refuel))
            }
        }
    }
}
