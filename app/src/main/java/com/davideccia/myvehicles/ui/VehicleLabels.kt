package com.davideccia.myvehicles.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Vehicle

/**
 * The "Brand Model (PLATE)" picker label, built from a resource in one place.
 *
 * It was concatenated inline in fourteen call sites, which meant no locale could reorder or
 * re-punctuate it. Returned as a lambda rather than exposed as a `@Composable` extension so
 * it can also be called from inside `map`/`let` blocks, where a composable call would not be
 * allowed — most of these labels are built while assembling dropdown option lists.
 */
@Composable
fun rememberVehicleLabel(): (Vehicle) -> String {
    val format = stringResource(R.string.vehicle_label_with_plate)
    return remember(format) {
        { vehicle -> String.format(format, vehicle.brand, vehicle.model, vehicle.plateNumber) }
    }
}

/** Same idea without the plate, for list rows that already show it elsewhere. */
@Composable
fun rememberShortVehicleLabel(): (Vehicle) -> String {
    val format = stringResource(R.string.vehicle_label)
    return remember(format) {
        { vehicle -> String.format(format, vehicle.brand, vehicle.model) }
    }
}
