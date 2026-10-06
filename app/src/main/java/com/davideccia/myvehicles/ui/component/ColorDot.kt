package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Role: circular color swatch (vehicle color, theme seed). Outlined with a hairline; a [selected]
 * dot gets a thick `onSurface` ring. Optional [content] (e.g. a check icon) is centered inside.
 * Make it interactive by passing a `selectable`/`clickable` [modifier].
 */
@Composable
fun ColorDot(
    color: Color,
    modifier: Modifier = Modifier,
    size: Dp = Defaults.ColorDotSize,
    selected: Boolean = false,
    content: (@Composable BoxScope.() -> Unit)? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val ring = if (selected) {
        Modifier.border(Defaults.ColorDotSelectedBorderWidth, scheme.onSurface, CircleShape)
    } else {
        Modifier.border(Defaults.HairlineWidth, scheme.outline, CircleShape)
    }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(color)
            .then(ring),
        contentAlignment = Alignment.Center,
    ) {
        content?.invoke(this)
    }
}
