package com.davideccia.myvehicles.data

data class AppSettings(
    val locale: String = "",
    val colorSeed: Int? = null,
    val dateFormat: String = "d/m/Y",
    val currency: String = "EUR",
    val fuelUnit: String = "L"
)
