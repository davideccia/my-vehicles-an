package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.foundation.shape.RoundedCornerShape
import com.davideccia.myvehicles.ui.theme.CardBorder
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.LocalAccent
import com.davideccia.myvehicles.ui.theme.ThemeTraitsDefaults
import com.davideccia.myvehicles.ui.theme.cardFill
import com.davideccia.myvehicles.ui.theme.pressScale

/**
 * Base neutral card of the design layer. Fill, elevation and border resolve through
 * [ThemeTraitsDefaults] / [CardBorder] / [cardFill]; the fill is never tinted.
 *
 * @param accent entity accent: tints the edge ([CardBorder.tinted]) and is published through
 * [LocalAccent] so child controls match. Null keeps the neutral hairline.
 * @param selected selected state (monochrome swaps fill/border to primary variants).
 * @param onClick when set, the card is clickable with press-scale feedback.
 */
@Composable
fun SurfaceCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    selected: Boolean = false,
    onClick: (() -> Unit)? = null,
    shape: Shape = RoundedCornerShape(Defaults.CardCornerRadius),
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = cardFill(selected))
    val elevation = CardDefaults.cardElevation(defaultElevation = ThemeTraitsDefaults.cardElevation())
    val border = if (accent != null) CardBorder.tinted(accent) else CardBorder.default(selected)
    CompositionLocalProvider(LocalAccent provides (accent ?: LocalAccent.current)) {
        if (onClick != null) {
            val source = remember { MutableInteractionSource() }
            Card(
                onClick = onClick,
                modifier = modifier.pressScale(source),
                shape = shape,
                colors = colors,
                elevation = elevation,
                border = border,
                interactionSource = source,
                content = content,
            )
        } else {
            Card(
                modifier = modifier,
                shape = shape,
                colors = colors,
                elevation = elevation,
                border = border,
                content = content,
            )
        }
    }
}
