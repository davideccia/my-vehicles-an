package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Edges for cards. Only the outermost card of a group gets a border; rows inside get none.
 * A border that is the sole marker of a state (selected chip) is drawn directly, not here.
 */
object CardBorder {
    /** Alpha of a tinted card's accent edge. */
    const val TintedAlpha = 0.25f

    /** Neutral hairline per the active traits; null when outlines are off. */
    @Composable
    @ReadOnlyComposable
    fun default(selected: Boolean = false): BorderStroke? = ThemeTraitsDefaults.outline(selected)

    /** Accent-colored hairline at [TintedAlpha] for a tinted card; neutral under monochrome/no-accent traits. */
    @Composable
    @ReadOnlyComposable
    fun tinted(accent: Color): BorderStroke {
        val color = ThemeTraitsDefaults.accentColor(accent, neutral = ThemeTraitsDefaults.borderColor())
        return BorderStroke(Defaults.HairlineWidth, color.copy(alpha = TintedAlpha))
    }
}

/** Neutral card fill. Accent never colors the fill; it lives on the edge and controls. */
@Composable
@ReadOnlyComposable
fun cardFill(selected: Boolean = false): Color = ThemeTraitsDefaults.surfaceColor(selected)
