package com.davideccia.myvehicles.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Translucent "glass" family (tabs, pills, category rows): one place for fill and border alphas.
 * Selected uses `primaryContainer` / `primary`; unselected uses `surfaceVariant` / `outline`.
 * Retune here, never per call site.
 */
object GlassButtonDefaults {
    /** Selected fill alpha, dark. */
    const val SelectedFillAlphaDark = 0.55f
    /** Selected fill alpha, light. */
    const val SelectedFillAlphaLight = 0.72f
    /** Unselected fill alpha, dark. */
    const val UnselectedFillAlphaDark = 0.35f
    /** Unselected fill alpha, light. */
    const val UnselectedFillAlphaLight = 0.60f
    /** Selected border alpha, dark. */
    const val SelectedBorderAlphaDark = 0.55f
    /** Selected border alpha, light. */
    const val SelectedBorderAlphaLight = 0.45f
    /** Unselected border alpha, dark. */
    const val UnselectedBorderAlphaDark = 0.40f
    /** Unselected border alpha, light. */
    const val UnselectedBorderAlphaLight = 0.60f

    /** Glass fill for the given state. */
    @Composable
    @ReadOnlyComposable
    fun fillColor(selected: Boolean): Color {
        val s = MaterialTheme.colorScheme
        val dark = isDarkSurface()
        return if (selected) {
            s.primaryContainer.copy(alpha = if (dark) SelectedFillAlphaDark else SelectedFillAlphaLight)
        } else {
            s.surfaceVariant.copy(alpha = if (dark) UnselectedFillAlphaDark else UnselectedFillAlphaLight)
        }
    }

    /** Glass border color for the given state. */
    @Composable
    @ReadOnlyComposable
    fun borderColor(selected: Boolean): Color {
        val s = MaterialTheme.colorScheme
        val dark = isDarkSurface()
        return if (selected) {
            s.primary.copy(alpha = if (dark) SelectedBorderAlphaDark else SelectedBorderAlphaLight)
        } else {
            s.outline.copy(alpha = if (dark) UnselectedBorderAlphaDark else UnselectedBorderAlphaLight)
        }
    }

    /** Hairline glass border for the given state. */
    @Composable
    @ReadOnlyComposable
    fun border(selected: Boolean): BorderStroke = BorderStroke(Defaults.HairlineWidth, borderColor(selected))
}
