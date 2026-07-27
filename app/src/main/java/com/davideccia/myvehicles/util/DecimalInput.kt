package com.davideccia.myvehicles.util

import java.util.Locale

/**
 * Decimal handling for numeric text fields.
 *
 * `"%.2f".format(x)` uses the default locale, so on it-IT it emits "12,34", which
 * `toDoubleOrNull()` (dot-only) then rejects — silently invalidating auto-computed
 * fields and pre-filled edit forms. Format always with [Locale.US] and accept both
 * separators on the way back in.
 */
fun formatDecimal(value: Double, decimals: Int): String =
    String.format(Locale.US, "%.${decimals}f", value)

/** Parses user input accepting either `,` or `.` as decimal separator. */
fun String.parseDecimal(): Double? = trim().replace(',', '.').toDoubleOrNull()
