package com.davideccia.myvehicles.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

/**
 * Semantic meaning of a surface or indicator. Success and Warning resolve through
 * [LocalSemanticColors]; the rest through `MaterialTheme.colorScheme`.
 */
enum class SemanticTone { Neutral, Primary, Success, Warning, Error }

/** Fill of a tinted surface of this tone; pair with [content]. */
val SemanticTone.container: Color
    @Composable @ReadOnlyComposable get() {
        val s = MaterialTheme.colorScheme
        val c = LocalSemanticColors.current
        return when (this) {
            SemanticTone.Neutral -> s.surfaceVariant
            SemanticTone.Primary -> s.primaryContainer
            SemanticTone.Success -> c.successContainer
            SemanticTone.Warning -> c.warningContainer
            SemanticTone.Error -> s.errorContainer
        }
    }

/** Content color drawn on [container]. */
val SemanticTone.content: Color
    @Composable @ReadOnlyComposable get() {
        val s = MaterialTheme.colorScheme
        val c = LocalSemanticColors.current
        return when (this) {
            SemanticTone.Neutral -> s.onSurfaceVariant
            SemanticTone.Primary -> s.onPrimaryContainer
            SemanticTone.Success -> c.onSuccessContainer
            SemanticTone.Warning -> c.onWarningContainer
            SemanticTone.Error -> s.onErrorContainer
        }
    }

/** Standalone tinted text or icon color on a neutral background. */
val SemanticTone.accent: Color
    @Composable @ReadOnlyComposable get() {
        val s = MaterialTheme.colorScheme
        val c = LocalSemanticColors.current
        return when (this) {
            SemanticTone.Neutral -> s.onSurfaceVariant
            SemanticTone.Primary -> s.primary
            SemanticTone.Success -> c.success
            SemanticTone.Warning -> c.warning
            SemanticTone.Error -> s.error
        }
    }
