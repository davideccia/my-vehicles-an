package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import com.materialkolor.dynamicColorScheme

/** Brand accent: the single seed every color role derives from. Blue end of the brand gradient. */
val BrandSeed = Color(0xFF1E5AA8)

private val AppThemeTraits = ThemeTraits(monochrome = false, colorAccents = true, outlines = true)

/**
 * App theme root. The palette is derived from [BrandSeed] via material-kolor; the user only
 * chooses light or dark.
 *
 * @param darkTheme dark mode; follows the system by default.
 */
@Composable
fun MyVehiclesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = dynamicColorScheme(seedColor = BrandSeed, isDark = darkTheme, isAmoled = false)

    // Typography and shapes are intentionally left at the Material 3 defaults; the app
    // renders the stock type scale and corner sizes, so passing them explicitly would
    // only be noise. Call sites read them back through MaterialTheme.typography/shapes.
    CompositionLocalProvider(
        LocalSemanticColors provides rememberSemanticColors(colorScheme, darkTheme),
        LocalThemeTraits provides AppThemeTraits,
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
