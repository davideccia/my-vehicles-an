package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.accent
import com.davideccia.myvehicles.ui.theme.container

/**
 * Role: compact statistic tile (icon over a bold value), laid out in a weighted row. Neutral
 * container; icon and value use [tone]'s `accent`, dimmed by [Defaults.DisabledAlpha] when
 * not [enabled]. [icon] receives the tint to apply.
 */
@Composable
fun InfoStatBox(
    value: String,
    modifier: Modifier = Modifier,
    tone: SemanticTone = SemanticTone.Primary,
    enabled: Boolean = true,
    icon: @Composable (tint: Color) -> Unit,
) {
    val contentColor = if (enabled) tone.accent
    else MaterialTheme.colorScheme.onSurface.copy(alpha = Defaults.DisabledAlpha)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(Defaults.CompactCornerRadius),
        color = SemanticTone.Neutral.container,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    vertical = Defaults.InfoStatBoxPaddingVertical,
                    horizontal = Defaults.InfoStatBoxPaddingHorizontal,
                ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Defaults.InfoStatBoxGap),
        ) {
            icon(contentColor)
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center,
            )
        }
    }
}
