package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.container
import com.davideccia.myvehicles.ui.theme.content
import com.davideccia.myvehicles.ui.theme.pressScale

/**
 * Container/content pair of an [ActionPillButton]. Pick by meaning: [neutral], [primary],
 * [warning], [tertiary], [destructive].
 */
@Immutable
class ActionPillColors(val container: Color, val content: Color) {
    companion object {
        /** Default tonal action. */
        @Composable
        fun neutral() = ActionPillColors(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )

        /** Main action of a row. */
        @Composable
        fun primary() = ActionPillColors(SemanticTone.Primary.container, SemanticTone.Primary.content)

        /** Caution action. */
        @Composable
        fun warning() = ActionPillColors(SemanticTone.Warning.container, SemanticTone.Warning.content)

        /** Secondary accent action (e.g. attachments). */
        @Composable
        fun tertiary() = ActionPillColors(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )

        /** Delete action: soft error tint, since `errorContainer` goes near-black in dark theme. */
        @Composable
        fun destructive() = ActionPillColors(
            MaterialTheme.colorScheme.error.copy(alpha = Defaults.ActionPillDestructiveAlpha),
            MaterialTheme.colorScheme.error,
        )
    }
}

/**
 * Role: row/card footer action. Icon-only pill is [Defaults.PillHeight] and fills the width the
 * caller allots (weight/fillMaxWidth); with [label] it is [Defaults.PillHeightLarge] and wraps its
 * content. The clickable area is at least [Defaults.MinTouchTarget]; press gives the shared
 * `pressScale` spring + haptic.
 */
@Composable
fun ActionPillButton(
    icon: ImageVector,
    contentDescription: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ActionPillColors = ActionPillColors.neutral(),
    label: String? = null,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val height = if (label == null) Defaults.PillHeight else Defaults.PillHeightLarge
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Surface(
            modifier = (if (label == null) Modifier.fillMaxWidth() else Modifier)
                .height(height)
                .pressScale(interactionSource, enabled),
            shape = Defaults.PillShape,
            color = colors.container.copy(alpha = colors.container.alpha * if (enabled) 1f else Defaults.DisabledAlpha),
            contentColor = colors.content.copy(alpha = if (enabled) 1f else Defaults.DisabledAlpha),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = if (label == null) Defaults.GlassButtonGap else Defaults.ActionPillPaddingHorizontal),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Defaults.ActionPillGap, Alignment.CenterHorizontally),
            ) {
                Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(Defaults.IconSizeSmall))
                if (label != null) {
                    Text(text = label, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}
