package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.surfaceColorAtElevation
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Visual-style switches layered on top of the color scheme.
 *
 * @property monochrome neutral surfaces, no tint, no shadows, no elevation.
 * @property colorAccents entity accents ([LocalAccent]) tint edges and controls.
 * @property outlines cards draw a hairline border.
 */
@Immutable
data class ThemeTraits(
    val monochrome: Boolean = false,
    val colorAccents: Boolean = true,
    val outlines: Boolean = true,
)

/** Current [ThemeTraits]; provided by `MyVehiclesTheme`. Read only through [ThemeTraitsDefaults]. */
val LocalThemeTraits = compositionLocalOf { ThemeTraits() }

/**
 * Adapters that resolve a visual decision against the active [ThemeTraits].
 * Components call these instead of branching on a trait themselves.
 */
object ThemeTraitsDefaults {
    private val traits: ThemeTraits
        @Composable @ReadOnlyComposable get() = LocalThemeTraits.current

    /** Card fill: elevation-3 surface, or `surfaceContainerHigh` (`primaryContainer` if [selected]) in monochrome. */
    @Composable
    @ReadOnlyComposable
    fun surfaceColor(selected: Boolean = false): Color {
        val scheme = MaterialTheme.colorScheme
        return if (traits.monochrome) {
            if (selected) scheme.primaryContainer else scheme.surfaceContainerHigh
        } else {
            scheme.surfaceColorAtElevation(3.dp)
        }
    }

    /**
     * Hairline border for a card, or null when outlines are off.
     * Monochrome alpha 0.42 dark / 0.34 light on outlineVariant (primary when [selected]).
     */
    @Composable
    @ReadOnlyComposable
    fun borderColor(selected: Boolean = false): Color {
        val scheme = MaterialTheme.colorScheme
        val dark = isDarkSurface()
        return if (traits.monochrome) {
            val base = if (selected) scheme.primary else scheme.outlineVariant
            base.copy(alpha = if (dark) 0.42f else 0.34f)
        } else {
            scheme.outlineVariant.copy(alpha = if (dark) 0.6f else 0.7f)
        }
    }

    /** Hairline [BorderStroke] honoring the `outlines` trait, or null. */
    @Composable
    @ReadOnlyComposable
    fun outline(selected: Boolean = false): BorderStroke? =
        if (traits.outlines) BorderStroke(Defaults.HairlineWidth, borderColor(selected)) else null

    /** Card elevation: [Defaults.CardElevation], or 0 in monochrome. */
    @Composable
    @ReadOnlyComposable
    fun cardElevation(): Dp = if (traits.monochrome) 0.dp else Defaults.CardElevation

    /**
     * Divider color. Themed: outlineVariant lerped 0.18 toward surfaceTint at alpha 0.55.
     * Monochrome: outlineVariant at alpha 0.28.
     */
    @Composable
    @ReadOnlyComposable
    fun dividerColor(): Color {
        val scheme = MaterialTheme.colorScheme
        return if (traits.monochrome) {
            scheme.outlineVariant.copy(alpha = 0.28f)
        } else {
            lerp(scheme.outlineVariant, scheme.surfaceTint, 0.18f).copy(alpha = 0.55f)
        }
    }

    /** Accent for tinted text, icons and edges; falls back to [neutral] when accents are off or monochrome. */
    @Composable
    @ReadOnlyComposable
    fun accentColor(accent: Color, neutral: Color = MaterialTheme.colorScheme.onSurfaceVariant): Color =
        if (traits.monochrome || !traits.colorAccents) neutral else accent

    /** Icon pill background: [accent] container when accents are on, neutral container otherwise. */
    @Composable
    @ReadOnlyComposable
    fun iconBackground(accent: Color = MaterialTheme.colorScheme.primaryContainer): Color =
        if (traits.monochrome || !traits.colorAccents) {
            MaterialTheme.colorScheme.surfaceContainerHighest
        } else {
            accent
        }
}

/** True when the active scheme background is dark; decides dark/light from the palette, not the stored mode. */
@Composable
@ReadOnlyComposable
internal fun isDarkSurface(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f
