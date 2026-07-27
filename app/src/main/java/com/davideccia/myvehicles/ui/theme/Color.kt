package com.davideccia.myvehicles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

/**
 * Resolves a stored vehicle color hex to a [Color], falling back to the theme primary when
 * the string is missing or malformed. `android.graphics.Color.parseColor` throws on bad
 * input, so every call site must go through here — a corrupted value (bad migration,
 * restored backup) would otherwise crash whatever list is rendering it.
 */
@Composable
fun rememberVehicleColor(
    hex: String?,
    fallback: Color = MaterialTheme.colorScheme.primary,
): Color = remember(hex, fallback) {
    hex?.let { runCatching { Color(android.graphics.Color.parseColor(it)) }.getOrNull() } ?: fallback
}

val Purple80 = Color(0xFFD0BCFF)
val PurpleGrey80 = Color(0xFFCCC2DC)
val Pink80 = Color(0xFFEFB8C8)

val Purple40 = Color(0xFF6650a4)
val PurpleGrey40 = Color(0xFF625b71)
val Pink40 = Color(0xFF7D5260)