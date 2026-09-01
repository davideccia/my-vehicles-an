package com.davideccia.myvehicles.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.constraints.ConstraintManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.Vehicle

/**
 * Read-only vehicle picker pushed from [CarReportsScreen]. Returns a [Selection] via
 * `ScreenManager.pushForResult`.
 */
class VehiclePickerScreen(
    carContext: CarContext,
    private val vehicles: List<Vehicle>,
    private val selectedVehicleId: String?,
) : Screen(carContext) {

    data class Selection(val vehicleId: String?, val label: String)

    override fun onGetTemplate(): Template {
        val allVehiclesLabel = carContext.getString(R.string.car_all_vehicles)
        val itemList = ItemList.Builder()

        itemList.addItem(
            Row.Builder()
                .setTitle(withCheckmark(allVehiclesLabel, selectedVehicleId == null))
                .setOnClickListener { selectAndFinish(Selection(null, allVehiclesLabel)) }
                .build()
        )

        // A car head unit caps how many rows a single list may hold; trim rather than
        // let the host reject the whole template for a fleet with many vehicles.
        val limit = carContext.getCarService(ConstraintManager::class.java)
            .getContentLimit(ConstraintManager.CONTENT_LIMIT_TYPE_LIST)
        val visibleVehicles = vehicles.take((limit - 1).coerceAtLeast(0))

        visibleVehicles.forEach { vehicle ->
            val label = carContext.getString(
                R.string.vehicle_label_with_plate,
                vehicle.brand,
                vehicle.model,
                vehicle.plateNumber,
            )
            itemList.addItem(
                Row.Builder()
                    .setTitle(withCheckmark(label, vehicle.id == selectedVehicleId))
                    .setOnClickListener { selectAndFinish(Selection(vehicle.id, label)) }
                    .build()
            )
        }

        return ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.car_action_vehicle))
            .setHeaderAction(Action.BACK)
            .setSingleList(itemList.build())
            .build()
    }

    private fun selectAndFinish(selection: Selection) {
        setResult(selection)
        finish()
    }

    private fun withCheckmark(label: String, selected: Boolean): String =
        if (selected) "✓ $label" else label
}
