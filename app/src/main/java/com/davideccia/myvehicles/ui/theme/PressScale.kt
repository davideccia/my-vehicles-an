package com.davideccia.myvehicles.ui.theme

import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Press feedback: spring-scales the element to [Defaults.PressedScale] while [interactionSource]
 * reports a press and fires a `VirtualKey` haptic on press start. The animated value is read
 * inside `graphicsLayer`, so scaling does not recompose.
 */
@Composable
fun Modifier.pressScale(interactionSource: InteractionSource, enabled: Boolean = true): Modifier {
    val pressed by interactionSource.collectIsPressedAsState()
    val active = pressed && enabled
    val haptic = LocalHapticFeedback.current
    LaunchedEffect(active) {
        if (active) haptic.performHapticFeedback(HapticFeedbackType.VirtualKey)
    }
    val scale = animateFloatAsState(
        targetValue = if (active) Defaults.PressedScale else 1f,
        animationSpec = spring(Defaults.BouncyDamping, Defaults.BouncyStiffness),
        label = "pressScale",
    )
    return this.graphicsLayer {
        val s = scale.value
        scaleX = s
        scaleY = s
    }
}
