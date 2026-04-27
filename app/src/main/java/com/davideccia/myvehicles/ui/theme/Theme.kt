package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.dynamicColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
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

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}