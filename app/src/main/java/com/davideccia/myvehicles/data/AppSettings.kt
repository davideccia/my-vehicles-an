package com.davideccia.myvehicles.data

import java.time.LocalDate

data class AppSettings(
    val locale: String = "",
    val colorSeed: Int? = null,
    val dateFormat: String = "d/m/Y",
    val currency: String = "EUR",
    val backupAgentUrl: String = "",
    val backupApiKey: String = ""
)

fun AppSettings.formatDate(date: LocalDate): String = when (dateFormat) {
    "Y-m-d" -> date.toString()
    else -> "%d/%02d/%d".format(date.dayOfMonth, date.monthValue, date.year)
}

fun AppSettings.currencySymbol(): String = when (currency) {
    "USD" -> "$"
    else -> "€"
}
