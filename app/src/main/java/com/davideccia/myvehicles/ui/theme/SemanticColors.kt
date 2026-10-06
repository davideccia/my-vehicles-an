package com.davideccia.myvehicles.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.materialkolor.ktx.from
import com.materialkolor.ktx.harmonizeWithPrimary
import com.materialkolor.ktx.toneColor
import com.materialkolor.palettes.TonalPalette

/**
 * Colour roles Material 3 does not define but the app needs (Success and Warning).
 *
 * Success has to read as success. The rest of the scheme is always dynamic here — either the
 * system wallpaper palette or a user-picked material-kolor seed — so borrowing `tertiary`
 * would mean "backup succeeded" could render red under the wrong seed, right next to the
 * `error` role it has to be told apart from. Material 3 keeps `error` outside dynamic colour
 * for that reason; the same argument applies to success.
 *
 * Instead of hardcoding a green, the source green is *harmonized* towards the active scheme's
 * primary — Material's own recipe for custom colours in a dynamic scheme. It stays green, but
 * shifts to sit with whatever palette is live. Tones then follow the M3 convention:
 * 40/100/90/10 in light, 80/20/30/90 in dark, which is what makes dark mode invert correctly.
 */
@Immutable
data class SemanticColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
)

/** The green already on screen before this existed, kept so the app stays recognizable. */
private val SuccessSource = Color(0xFF2E7D32)

/** Amber source for Warning, harmonized to primary with the same recipe as Success. */
private val WarningSource = Color(0xFFF5BD48)

private fun SemanticColors(
    palette: TonalPalette,
    warningPalette: TonalPalette,
    darkTheme: Boolean,
): SemanticColors =
    if (darkTheme) {
        SemanticColors(
            success = palette.toneColor(80),
            onSuccess = palette.toneColor(20),
            successContainer = palette.toneColor(30),
            onSuccessContainer = palette.toneColor(90),
            warning = warningPalette.toneColor(80),
            onWarning = warningPalette.toneColor(20),
            warningContainer = warningPalette.toneColor(30),
            onWarningContainer = warningPalette.toneColor(90),
        )
    } else {
        SemanticColors(
            success = palette.toneColor(40),
            onSuccess = palette.toneColor(100),
            successContainer = palette.toneColor(90),
            onSuccessContainer = palette.toneColor(10),
            warning = warningPalette.toneColor(40),
            onWarning = warningPalette.toneColor(100),
            warningContainer = warningPalette.toneColor(90),
            onWarningContainer = warningPalette.toneColor(10),
        )
    }

/**
 * HCT blending is not free, so key the result on the only two inputs that can change it
 * rather than recomputing it on every recomposition.
 */
@Composable
internal fun rememberSemanticColors(
    colorScheme: ColorScheme,
    darkTheme: Boolean,
): SemanticColors = remember(colorScheme.primary, darkTheme) {
    SemanticColors(
        palette = TonalPalette.from(colorScheme.harmonizeWithPrimary(SuccessSource)),
        warningPalette = TonalPalette.from(colorScheme.harmonizeWithPrimary(WarningSource)),
        darkTheme = darkTheme,
    )
}

/**
 * Reads as `LocalSemanticColors.current` inside any composable under [MyVehiclesTheme].
 * Static because these values only change when the theme itself is rebuilt.
 */
val LocalSemanticColors = staticCompositionLocalOf {
    SemanticColors(
        palette = TonalPalette.from(SuccessSource),
        warningPalette = TonalPalette.from(WarningSource),
        darkTheme = false,
    )
}
