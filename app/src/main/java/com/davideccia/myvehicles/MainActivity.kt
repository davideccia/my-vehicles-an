package com.davideccia.myvehicles

import android.app.LocaleManager
import android.os.Bundle
import android.os.LocaleList
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.isSystemInDarkTheme
import com.davideccia.myvehicles.data.ThemeMode
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.navigationsuite.NavigationSuiteScaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.paging.compose.collectAsLazyPagingItems
import com.davideccia.myvehicles.ui.screen.ReportsScreen
import com.davideccia.myvehicles.ui.screen.SettingsScreen
import com.davideccia.myvehicles.ui.screen.VehicleRefuelsScreen
import com.davideccia.myvehicles.ui.screen.VehicleServicesScreen
import com.davideccia.myvehicles.ui.screen.VehiclesScreen
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.MyVehiclesTheme
import com.davideccia.myvehicles.ui.viewmodel.ReportsViewModel
import com.davideccia.myvehicles.ui.viewmodel.SettingsViewModel
import com.davideccia.myvehicles.ui.viewmodel.VehicleRefuelViewModel
import com.davideccia.myvehicles.ui.viewmodel.VehicleServiceReminderViewModel
import com.davideccia.myvehicles.ui.viewmodel.VehicleServiceTypeViewModel
import com.davideccia.myvehicles.ui.viewmodel.VehicleServiceViewModel
import com.davideccia.myvehicles.ui.viewmodel.VehicleViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MyVehiclesApp()
        }
    }
}

enum class AppDestinations(
    @StringRes val label: Int,
    @DrawableRes val icon: Int,
) {
    VEHICLES(R.string.nav_vehicles, R.drawable.ic_car),
    REFUELS(R.string.nav_refuels, R.drawable.ic_gas_station),
    SERVICES(R.string.nav_services, R.drawable.ic_car_wrench),
    REPORTS(R.string.nav_reports, R.drawable.ic_chart_areaspline),
    SETTINGS(R.string.nav_settings, R.drawable.ic_cogs),
}

@Composable
fun MyVehiclesApp(
    vehicleViewModel: VehicleViewModel = viewModel(),
    refuelViewModel: VehicleRefuelViewModel = viewModel(),
    serviceTypeViewModel: VehicleServiceTypeViewModel = viewModel(),
    serviceViewModel: VehicleServiceViewModel = viewModel(),
    reminderViewModel: VehicleServiceReminderViewModel = viewModel(),
    settingsViewModel: SettingsViewModel = viewModel(),
    reportsViewModel: ReportsViewModel = viewModel(),
) {
    val settings by settingsViewModel.settings.collectAsState()
    val context = LocalContext.current

    LaunchedEffect(settings.locale) {
        val localeManager = context.getSystemService(LocaleManager::class.java)
        localeManager.applicationLocales = if (settings.locale.isEmpty()) {
            LocaleList.getEmptyLocaleList()
        } else {
            LocaleList.forLanguageTags(settings.locale)
        }
    }

    val darkTheme = when (settings.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    MyVehiclesTheme(darkTheme = darkTheme) {
        var currentDestination by rememberSaveable { mutableStateOf(AppDestinations.VEHICLES) }
        val vehicles = vehicleViewModel.vehicles.collectAsLazyPagingItems()
        val allVehicles by vehicleViewModel.allVehicles.collectAsState()
        val refuels = refuelViewModel.refuels.collectAsLazyPagingItems()
        val refuelVehicleFilter by refuelViewModel.vehicleFilter.collectAsState()
        val serviceTypes by serviceTypeViewModel.serviceTypes.collectAsState()
        val services = serviceViewModel.services.collectAsLazyPagingItems()
        val serviceVehicleFilter by serviceViewModel.vehicleFilter.collectAsState()
        val reminders = reminderViewModel.reminders.collectAsLazyPagingItems()
        val maxRefuelOdometerByVehicle by reminderViewModel.maxRefuelOdometerByVehicle.collectAsState()
        val maxServiceOdometerByVehicle by reminderViewModel.maxServiceOdometerByVehicle.collectAsState()
        val refuelCountByVehicle by vehicleViewModel.refuelCountByVehicle.collectAsState()
        val serviceCountByVehicle by vehicleViewModel.serviceCountByVehicle.collectAsState()
        val lastServiceByVehicleAndType by reminderViewModel.lastServiceByVehicleAndType.collectAsState()
        val vehicleFilter by reminderViewModel.vehicleFilter.collectAsState()
        val reportsState by reportsViewModel.state.collectAsState()
        val reportsVehicles by reportsViewModel.vehicles.collectAsState()
        val reportsServiceTypes by reportsViewModel.serviceTypes.collectAsState()

        NavigationSuiteScaffold(
            navigationSuiteItems = {
                AppDestinations.entries.forEach { dest ->
                    item(
                        icon = {
                            Icon(
                                painterResource(dest.icon),
                                contentDescription = stringResource(dest.label)
                            )
                        },
                        label = null, //{ Text(stringResource(dest.label)) },
                        selected = dest == currentDestination,
                        onClick = { currentDestination = dest }
                    )
                }
            }
        ) {
            AnimatedContent(
                targetState = currentDestination,
                transitionSpec = {
                    val spec = tween<Float>(Defaults.ScreenEnterDuration, easing = Defaults.ScreenEnterEasing)
                    fadeIn(spec) togetherWith fadeOut(spec)
                },
                label = "destinationContent"
            ) { destination ->
            when (destination) {
                AppDestinations.VEHICLES -> VehiclesScreen(
                    vehicles = vehicles,
                    onAddVehicle = vehicleViewModel::addVehicle,
                    onEditVehicle = vehicleViewModel::editVehicle,
                    onDeleteVehicle = vehicleViewModel::deleteVehicle,
                    deleteError = vehicleViewModel.deleteError,
                    saveError = vehicleViewModel.saveError,
                    refuelCounts = refuelCountByVehicle.associate { it.vehicleId to it.count },
                    serviceCounts = serviceCountByVehicle.associate { it.vehicleId to it.count },
                    // A vehicle's current odometer is the highest reading across both histories.
                    odometers = (maxRefuelOdometerByVehicle + maxServiceOdometerByVehicle)
                        .groupingBy { it.vehicleId }
                        .fold(0L) { acc, row -> maxOf(acc, row.maxOdometer) }
                )
                AppDestinations.REFUELS -> VehicleRefuelsScreen(
                    refuels = refuels,
                    vehicles = allVehicles,
                    vehicleFilter = refuelVehicleFilter,
                    onVehicleFilterChange = refuelViewModel::setVehicleFilter,
                    addRefuelResult = refuelViewModel.addRefuelResult,
                    onAddRefuel = refuelViewModel::addRefuel,
                    onEditRefuel = refuelViewModel::editRefuel,
                    onDeleteRefuel = refuelViewModel::deleteRefuel
                )
                AppDestinations.SERVICES -> VehicleServicesScreen(
                    services = services,
                    vehicles = allVehicles,
                    serviceTypes = serviceTypes,
                    addServiceResult = serviceViewModel.addServiceResult,
                    onAddService = serviceViewModel::addService,
                    onEditService = serviceViewModel::editService,
                    onDeleteService = serviceViewModel::deleteService,
                    onAddServiceType = serviceTypeViewModel::add,
                    onEditServiceType = serviceTypeViewModel::edit,
                    onDeleteServiceType = serviceTypeViewModel::delete,
                    reminders = reminders,
                    maxRefuelOdometerByVehicle = maxRefuelOdometerByVehicle,
                    maxServiceOdometerByVehicle = maxServiceOdometerByVehicle,
                    lastServiceByVehicleAndType = lastServiceByVehicleAndType,
                    vehicleFilter = vehicleFilter,
                    onVehicleFilterChange = reminderViewModel::setVehicleFilter,
                    serviceVehicleFilter = serviceVehicleFilter,
                    onServiceVehicleFilterChange = serviceViewModel::setVehicleFilter,
                    onAddReminder = reminderViewModel::addReminder,
                    onEditReminder = reminderViewModel::editReminder,
                    onDeleteReminder = reminderViewModel::deleteReminder
                )
                AppDestinations.REPORTS -> ReportsScreen(
                    state = reportsState,
                    vehicles = reportsVehicles,
                    serviceTypes = reportsServiceTypes,
                    reminders = reminders,
                    maxRefuelOdometerByVehicle = maxRefuelOdometerByVehicle,
                    maxServiceOdometerByVehicle = maxServiceOdometerByVehicle,
                    lastServiceByVehicleAndType = lastServiceByVehicleAndType,
                    onVehicleSelected = { id ->
                        reportsViewModel.setVehicleFilter(id)
                        reminderViewModel.setVehicleFilter(id)
                    },
                    onYearSelected = reportsViewModel::setYearFilter,
                    onMonthSelected = reportsViewModel::setMonthFilter,
                )
                AppDestinations.SETTINGS -> SettingsScreen(settingsViewModel = settingsViewModel)
            }
            }
        }
    }
}
