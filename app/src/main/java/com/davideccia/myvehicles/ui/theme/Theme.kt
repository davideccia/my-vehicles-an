package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import com.materialkolor.dynamicColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun MyVehiclesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    colorSeed: Int? = null,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = if (colorSeed != null) {
        dynamicColorScheme(seedColor = Color(colorSeed), isDark = darkTheme, isAmoled = false)
    } else {
        if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
    }

    // Typography and shapes are intentionally left at the Material 3 defaults; the app
    // renders the stock type scale and corner sizes, so passing them explicitly would
    // only be noise. Call sites read them back through MaterialTheme.typography/shapes.
    CompositionLocalProvider(
        LocalSemanticColors provides rememberSemanticColors(colorScheme, darkTheme)
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
