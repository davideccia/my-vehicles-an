package com.davideccia.myvehicles.util

import java.time.LocalDate
import java.time.format.DateTimeFormatter

const val CURRENCY_SYMBOL = "€"

private val DATE_FORMATTER = DateTimeFormatter.ofPattern("dd/MM/yyyy")

fun LocalDate.formatDate(): String = format(DATE_FORMATTER)
