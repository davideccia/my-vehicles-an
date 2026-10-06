package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import com.materialkolor.dynamicColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/**
 * App theme root.
 *
 * @param darkTheme dark mode; follows the system by default.
 * @param colorSeed material-kolor seed, or null for the platform dynamic palette.
 * @param amoled pure-black dark surfaces (dark only); off by default.
 * @param monochrome neutral-surface trait (no tint, shadows or elevation); off by default.
 * @param outlines whether cards draw hairline borders.
 * @param colorAccents whether entity accents tint edges and controls.
 */
@Composable
fun MyVehiclesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorSeed: Int? = null,
    amoled: Boolean = false,
    monochrome: Boolean = false,
    outlines: Boolean = true,
    colorAccents: Boolean = true,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (colorSeed != null) {
        dynamicColorScheme(seedColor = Color(colorSeed), isDark = darkTheme, isAmoled = amoled && darkTheme)
    } else {
        val base = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        if (amoled && darkTheme) {
            base.copy(background = Color.Black, surface = Color.Black, surfaceDim = Color.Black)
        } else {
            base
        }
    }
    val traits = remember(monochrome, outlines, colorAccents) {
        ThemeTraits(monochrome = monochrome, colorAccents = colorAccents, outlines = outlines)
    }

    // Typography and shapes are intentionally left at the Material 3 defaults; the app
    // renders the stock type scale and corner sizes, so passing them explicitly would
    // only be noise. Call sites read them back through MaterialTheme.typography/shapes.
    CompositionLocalProvider(
        LocalSemanticColors provides rememberSemanticColors(colorScheme, darkTheme),
        LocalThemeTraits provides traits,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
