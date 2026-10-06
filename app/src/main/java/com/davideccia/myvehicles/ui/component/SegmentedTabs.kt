package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.GlassButtonDefaults
import com.davideccia.myvehicles.ui.theme.pressScale

/**
 * Role: tabs / mutually exclusive toggles. Equal-width glass buttons (fill and border from
 * [GlassButtonDefaults]), height [Defaults.GlassButtonHeight], press-scale feedback.
 * Exactly one [selected] option is highlighted.
 */
@Composable
fun <T> SegmentedTabs(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    icon: ((T) -> ImageVector?)? = null,
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(Defaults.GlassButtonGap),
    ) {
        options.forEach { option ->
            SegmentedTab(
                text = label(option),
                icon = icon?.invoke(option),
                selected = option == selected,
                onClick = { onSelect(option) },
            )
        }
    }
}

@Composable
private fun RowScope.SegmentedTab(
    text: String,
    icon: ImageVector?,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer
    else MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        selected = selected,
        onClick = onClick,
        modifier = Modifier
            .weight(1f)
            .height(Defaults.GlassButtonHeight)
            .pressScale(interactionSource),
        shape = RoundedCornerShape(Defaults.CardCornerRadius),
        color = GlassButtonDefaults.fillColor(selected),
        contentColor = contentColor,
        border = GlassButtonDefaults.border(selected),
        interactionSource = interactionSource,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = Defaults.GlassButtonPaddingHorizontal),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Defaults.GlassButtonGap, Alignment.CenterHorizontally),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(Defaults.IconSizeSmall))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}
