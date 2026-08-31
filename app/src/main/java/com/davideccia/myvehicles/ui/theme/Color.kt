package com.davideccia.myvehicles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance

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

/**
 * Foreground colour to draw on top of a user-picked vehicle colour. That colour is arbitrary
 * — the predefined palette includes pure white and yellow — so a fixed tint would vanish at
 * the light end. Derive it from luminance instead.
 */
fun contentColorForVehicleColor(color: Color): Color =
    if (color.luminance() > 0.5f) Color.Black else Color.White
