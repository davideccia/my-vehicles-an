package com.davideccia.myvehicles.ui.theme

import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color

/**
 * Accent of the entity (vehicle, source) a surface stands for. A surface provides it; child
 * controls read it so the whole surface reads as one color. Null means no accent: use theme defaults.
 */
val LocalAccent = compositionLocalOf<Color?> { null }
