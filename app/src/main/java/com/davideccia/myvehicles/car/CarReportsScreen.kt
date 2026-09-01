package com.davideccia.myvehicles.car

import androidx.car.app.CarContext
import androidx.car.app.Screen
import androidx.car.app.ScreenManager
import androidx.car.app.model.Action
import androidx.car.app.model.ItemList
import androidx.car.app.model.ListTemplate
import androidx.car.app.model.Row
import androidx.car.app.model.Template
import androidx.lifecycle.lifecycleScope
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.Vehicle
import com.davideccia.myvehicles.data.currencySymbol
import com.davideccia.myvehicles.data.preferences.AppSettingsDataStore
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Read-only Android Auto surface for the phone's Reports screen: three directly clickable
 * period clusters (this month, default / this year / all time) plus a vehicle filter row,
 * backed by [CarReportsLoader]. Built without a ViewModel — `Session` isn't a
 * `ViewModelStoreOwner`, and the report repositories are thin enough to own here directly,
 * the same way every phone ViewModel builds them from `AppDatabase.getInstance()`.
 */
class CarReportsScreen(carContext: CarContext) : Screen(carContext) {

    private val loader = CarReportsLoader(carContext)

    // Built against the application context, not the raw CarContext: the backing
    // `by preferencesDataStore(...)` delegate is keyed per-Context, and a second instance
    // over the same file throws "There are multiple DataStores active for the same file"
    // once the phone UI is alive at the same time.
    private val settingsDataStore = AppSettingsDataStore(carContext.applicationContext)

    private var period = CarReportPeriod.DEFAULT
    private var vehicleId: String? = null
    private var vehicleLabel: String = carContext.getString(R.string.car_all_vehicles)
    private var vehicles: List<Vehicle> = emptyList()
    private var settings: AppSettings = AppSettings()
    private var snapshot: CarReportsSnapshot? = null

    init {
        lifecycleScope.launch {
            settings = settingsDataStore.settings.first()
            vehicles = loader.vehicles()
            reload()
        }
    }

    private fun reload() {
        snapshot = null
        invalidate()
        lifecycleScope.launch {
            snapshot = loader.load(period.toFilters(vehicleId))
            invalidate()
        }
    }

    override fun onGetTemplate(): Template {
        val builder = ListTemplate.Builder()
            .setTitle(carContext.getString(R.string.nav_reports))
            .setHeaderAction(Action.APP_ICON)

        val current = snapshot
        if (current == null) {
            builder.setLoading(true)
        } else {
            builder.setLoading(false)
            builder.setSingleList(buildContentList(current))
        }
        return builder.build()
    }

    private fun buildContentList(snapshot: CarReportsSnapshot): ItemList {
        val items = ItemList.Builder()

        items.addItem(
            Row.Builder()
                .setTitle(carContext.getString(R.string.car_action_vehicle))
                .addText(vehicleLabel)
                .setOnClickListener { openVehiclePicker() }
                .build()
        )

        CarReportPeriod.entries.forEach { candidate ->
            val label = carContext.getString(candidate.labelRes)
            items.addItem(
                Row.Builder()
                    .setTitle(if (candidate == period) "✓ $label" else label)
                    .setOnClickListener { selectPeriod(candidate) }
                    .build()
            )
        }

        val metricRows = buildMetricRows(snapshot)
        if (metricRows.isEmpty()) {
            items.addItem(Row.Builder().setTitle(carContext.getString(R.string.car_no_data)).build())
        } else {
            metricRows.forEach { items.addItem(it) }
        }

        return items.build()
    }

    private fun buildMetricRows(snapshot: CarReportsSnapshot): List<Row> {
        val currency = settings.currencySymbol()
        val rows = mutableListOf<Row>()

        snapshot.fuelSpend?.let {
            rows += metricRow(R.string.car_metric_fuel_spend, "$currency${"%.2f".format(it)}")
        }
        snapshot.serviceSpend?.let {
            rows += metricRow(R.string.car_metric_service_spend, "$currency${"%.2f".format(it)}")
        }
        snapshot.costPerKm?.let {
            rows += metricRow(R.string.car_metric_cost_per_km, "$currency${"%.3f".format(it)}/km")
        }
        snapshot.consumptionPer100Km?.let { value ->
            val unit = snapshot.fuelUnit?.physicalUnit() ?: "L"
            rows += metricRow(R.string.car_metric_consumption, "%.1f $unit/100km".format(value))
        }
        snapshot.avgFuelPrice?.let { value ->
            val unit = snapshot.fuelUnit?.physicalUnit() ?: "L"
            rows += metricRow(R.string.car_metric_avg_price, "$currency${"%.3f".format(value)}/$unit")
        }
        return rows
    }

    private fun metricRow(titleRes: Int, value: String): Row =
        Row.Builder()
            .setTitle(carContext.getString(titleRes))
            .addText(value)
            .build()

    private fun selectPeriod(selected: CarReportPeriod) {
        if (selected == period) return
        period = selected
        reload()
    }

    private fun openVehiclePicker() {
        val screenManager = carContext.getCarService(ScreenManager::class.java)
        screenManager.pushForResult(VehiclePickerScreen(carContext, vehicles, vehicleId)) { result ->
            val selection = result as? VehiclePickerScreen.Selection ?: return@pushForResult
            if (selection.vehicleId != vehicleId) {
                vehicleId = selection.vehicleId
                vehicleLabel = selection.label
                reload()
            }
        }
    }
}
