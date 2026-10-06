package com.davideccia.myvehicles.ui.component

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AirportShuttle
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.FeaturedPlayList
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AttachMoney
import androidx.compose.material.icons.filled.Autorenew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BatteryFull
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.CarCrash
import androidx.compose.material.icons.filled.CarRepair
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Construction
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DirectionsBus
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.ElectricBolt
import androidx.compose.material.icons.filled.ElectricalServices
import androidx.compose.material.icons.filled.Emergency
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.EvStation
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.Handyman
import androidx.compose.material.icons.filled.Hardware
import androidx.compose.material.icons.filled.HealthAndSafety
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.LocalCarWash
import androidx.compose.material.icons.filled.LocalGasStation
import androidx.compose.material.icons.filled.LocalOffer
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.filled.Loop
import androidx.compose.material.icons.filled.Medication
import androidx.compose.material.icons.filled.MonitorHeart
import androidx.compose.material.icons.filled.NoCrash
import androidx.compose.material.icons.filled.Opacity
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Plumbing
import androidx.compose.material.icons.filled.Power
import androidx.compose.material.icons.filled.PriceCheck
import androidx.compose.material.icons.filled.PriorityHigh
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Recycling
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ReportProblem
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material.icons.filled.TireRepair
import androidx.compose.material.icons.filled.TwoWheeler
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.ui.graphics.vector.ImageVector

data class SelectableIcon(val key: String, val vector: ImageVector)

val allServiceIconOptions: List<SelectableIcon> = listOf(
    // Original 14 icons (kept first for backward compatibility)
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

    // Tools & Repair
    SelectableIcon("construction", Icons.Default.Construction),
    SelectableIcon("hardware", Icons.Default.Hardware),
    SelectableIcon("plumbing", Icons.Default.Plumbing),
    SelectableIcon("electrical_services", Icons.Default.ElectricalServices),
    SelectableIcon("car_repair", Icons.Default.CarRepair),

    // Vehicle & Transport
    SelectableIcon("car_crash", Icons.Default.CarCrash),
    SelectableIcon("no_crash", Icons.Default.NoCrash),
    SelectableIcon("two_wheeler", Icons.Default.TwoWheeler),
    SelectableIcon("airport_shuttle", Icons.Default.AirportShuttle),
    SelectableIcon("directions_bus", Icons.Default.DirectionsBus),
    SelectableIcon("local_shipping", Icons.Default.LocalShipping),
    SelectableIcon("speed", Icons.Default.Speed),
    SelectableIcon("ev_station", Icons.Default.EvStation),

    // Electrical & Battery
    SelectableIcon("battery_charging_full", Icons.Default.BatteryChargingFull),
    SelectableIcon("power", Icons.Default.Power),
    SelectableIcon("flash_on", Icons.Default.FlashOn),

    // Climate & Fluids
    SelectableIcon("water_drop", Icons.Default.WaterDrop),
    SelectableIcon("thermostat", Icons.Default.Thermostat),
    SelectableIcon("opacity", Icons.Default.Opacity),

    // Scheduling & Admin
    SelectableIcon("event", Icons.Default.Event),
    SelectableIcon("calendar_today", Icons.Default.CalendarToday),
    SelectableIcon("history", Icons.Default.History),
    SelectableIcon("assignment", Icons.AutoMirrored.Filled.Assignment),
    SelectableIcon("receipt_long", Icons.AutoMirrored.Filled.ReceiptLong),
    SelectableIcon("receipt", Icons.Default.Receipt),
    SelectableIcon("content_paste", Icons.Default.ContentPaste),
    SelectableIcon("featured_play_list", Icons.AutoMirrored.Filled.FeaturedPlayList),
    SelectableIcon("verified", Icons.Default.Verified),
    SelectableIcon("info", Icons.Default.Info),
    SelectableIcon("priority_high", Icons.Default.PriorityHigh),
    SelectableIcon("report_problem", Icons.Default.ReportProblem),
    SelectableIcon("error", Icons.Default.Error),
    SelectableIcon("autorenew", Icons.Default.Autorenew),

    // Safety & Health
    SelectableIcon("security", Icons.Default.Security),
    SelectableIcon("shield", Icons.Default.Shield),
    SelectableIcon("health_and_safety", Icons.Default.HealthAndSafety),
    SelectableIcon("emergency", Icons.Default.Emergency),
    SelectableIcon("monitor_heart", Icons.Default.MonitorHeart),
    SelectableIcon("medication", Icons.Default.Medication),

    // Finance
    SelectableIcon("payments", Icons.Default.Payments),
    SelectableIcon("attach_money", Icons.Default.AttachMoney),
    SelectableIcon("price_check", Icons.Default.PriceCheck),
    SelectableIcon("local_offer", Icons.Default.LocalOffer),
    SelectableIcon("account_balance", Icons.Default.AccountBalance),

    // Misc Maintenance
    SelectableIcon("cleaning_services", Icons.Default.CleaningServices),
    SelectableIcon("recycling", Icons.Default.Recycling),
    SelectableIcon("loop", Icons.Default.Loop),
    SelectableIcon("refresh", Icons.Default.Refresh),
)

// Built once: this is looked up per visible list row on every recomposition, and a linear
// scan over the ~65 options adds up across three screens.
private val iconVectorByKey: Map<String, ImageVector> =
    allServiceIconOptions.associate { it.key to it.vector }

fun iconVectorForKey(key: String): ImageVector =
    iconVectorByKey[key] ?: Icons.Default.Build
