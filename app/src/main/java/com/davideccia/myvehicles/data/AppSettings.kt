package com.davideccia.myvehicles.data

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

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

fun AppSettings.formatDate(dateTime: LocalDateTime): String = formatDate(dateTime.toLocalDate())

// Time is always 24h: there is no timeFormat setting.
fun AppSettings.formatTime(time: LocalTime): String = "%02d:%02d".format(time.hour, time.minute)

fun AppSettings.formatDateTime(dateTime: LocalDateTime): String =
    "${formatDate(dateTime)} ${formatTime(dateTime.toLocalTime())}"

fun AppSettings.currencySymbol(): String = when (currency) {
    "USD" -> "$"
    else -> "€"
}
