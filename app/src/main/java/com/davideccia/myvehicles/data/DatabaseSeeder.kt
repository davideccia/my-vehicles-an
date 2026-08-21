package com.davideccia.myvehicles.data

import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_HEX_LIST
import java.time.LocalDate
import java.util.UUID
import kotlin.random.Random

suspend fun seedDatabase(db: AppDatabase) {
    db.clearAllTables()

    val tagliandoId = UUID.randomUUID().toString()
    db.vehicleServiceTypeDao().insert(
        VehicleServiceType(id = tagliandoId, icon = "mdi-car-wrench", label = "Tagliando")
    )

    val puntoId = UUID.randomUUID().toString()
    db.vehicleDao().insert(
        Vehicle(
            id = puntoId,
            plateNumber = "AA123BB",
            brand = "Fiat",
            model = "Punto",
            year = 2019,
            fuelType = FuelType.DIESEL,
            fuelUnit = FuelUnit.LITERS,
            purchaseDate = LocalDate.of(2019, 6, 1),
            purchaseOdometer = 0,
            color = PREDEFINED_COLOR_HEX_LIST.random()
        )
    )
    db.vehicleServiceReminderDao().insert(
        VehicleServiceReminder(
            id = UUID.randomUUID().toString(),
            vehicleId = puntoId,
            vehicleServiceTypeId = tagliandoId,
            every = 10000
        )
    )
    val now = LocalDate.now()
    val twoMonthsAgo = now.minusMonths(2)
    val oneMonthAgo = now.minusMonths(1)
    listOf(
        Triple(twoMonthsAgo.withDayOfMonth(10), 50000L, Triple(40.0, 1.82, 72.80)),
        Triple(twoMonthsAgo.withDayOfMonth(11), 51200L, Triple(38.5, 1.79, 68.92)),
        Triple(twoMonthsAgo.withDayOfMonth(12), 52500L, Triple(42.0, 1.85, 77.70)),
        Triple(oneMonthAgo.withDayOfMonth(1),   53800L, Triple(39.0, 1.80, 70.20)),
        Triple(oneMonthAgo.withDayOfMonth(2),   55000L, Triple(41.5, 1.83, 75.95)),
        Triple(oneMonthAgo.withDayOfMonth(3),   56300L, Triple(38.0, 1.78, 67.64)),
        Triple(oneMonthAgo.withDayOfMonth(4),   57500L, Triple(40.0, 1.86, 74.40)),
        Triple(oneMonthAgo.withDayOfMonth(5),   58700L, Triple(37.5, 1.81, 67.88)),
    ).forEach { (date, odometer, prices) ->
        val (liters, unitPrice, totalPrice) = prices
        db.vehicleRefuelDao().insert(
            VehicleRefuel(
                id = UUID.randomUUID().toString(),
                vehicleId = puntoId,
                date = date.atTime(12, 0),
                liters = liters,
                unitPrice = unitPrice,
                totalPrice = totalPrice,
                tankStatus = listOf(25, 50, 75, 100).random(),
                odometer = odometer
            )
        )
    }
    db.vehicleServiceDao().insert(
        VehicleService(
            id = UUID.randomUUID().toString(),
            vehicleId = puntoId,
            vehicleServiceTypeId = tagliandoId,
            date = oneMonthAgo.withDayOfMonth(10),
            amount = 150.0,
            odometer = 50000L
        )
    )

    val giuliaId = UUID.randomUUID().toString()
    db.vehicleDao().insert(
        Vehicle(
            id = giuliaId,
            plateNumber = "CC456DD",
            brand = "Alfa Romeo",
            model = "Giulia",
            year = 2021,
            fuelType = FuelType.PETROL,
            fuelUnit = FuelUnit.LITERS,
            purchaseDate = LocalDate.of(2021, 3, 15),
            purchaseOdometer = 0,
            color = PREDEFINED_COLOR_HEX_LIST.random()
        )
    )
    db.vehicleServiceReminderDao().insert(
        VehicleServiceReminder(
            id = UUID.randomUUID().toString(),
            vehicleId = giuliaId,
            vehicleServiceTypeId = tagliandoId,
            every = 10000
        )
    )
    listOf(
        Triple(twoMonthsAgo.withDayOfMonth(10), 80000L, Triple(45.0, 1.82, 81.90)),
        Triple(twoMonthsAgo.withDayOfMonth(11), 81500L, Triple(43.5, 1.79, 77.87)),
        Triple(twoMonthsAgo.withDayOfMonth(12), 83200L, Triple(46.0, 1.85, 85.10)),
        Triple(oneMonthAgo.withDayOfMonth(1),   85000L, Triple(44.0, 1.80, 79.20)),
        Triple(oneMonthAgo.withDayOfMonth(2),   87000L, Triple(47.5, 1.83, 86.93)),
        Triple(oneMonthAgo.withDayOfMonth(3),   89000L, Triple(45.0, 1.78, 80.10)),
        Triple(oneMonthAgo.withDayOfMonth(4),   91000L, Triple(46.5, 1.86, 86.49)),
        Triple(oneMonthAgo.withDayOfMonth(5),   92500L, Triple(44.0, 1.81, 79.64)),
    ).forEach { (date, odometer, prices) ->
        val (liters, unitPrice, totalPrice) = prices
        db.vehicleRefuelDao().insert(
            VehicleRefuel(
                id = UUID.randomUUID().toString(),
                vehicleId = giuliaId,
                date = date.atTime(12, 0),
                liters = liters,
                unitPrice = unitPrice,
                totalPrice = totalPrice,
                tankStatus = listOf(25, 50, 75, 100).random(),
                odometer = odometer
            )
        )
    }
    db.vehicleServiceDao().insert(
        VehicleService(
            id = UUID.randomUUID().toString(),
            vehicleId = giuliaId,
            vehicleServiceTypeId = tagliandoId,
            date = oneMonthAgo.withDayOfMonth(8),
            amount = 250.0,
            odometer = 80000L
        )
    )
}
