package com.davideccia.myvehicles.ui.component

import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Icon-only footer action for list cards. Thin wrapper over [ActionPillButton]: the
 * [ButtonColors] container/content are mapped onto [ActionPillColors] so existing call sites keep
 * their signature. Pill is [Defaults.PillHeight] tall inside a 48dp touch target.
 */
@Composable
fun CardActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors()
) {
    ActionPillButton(
        icon = icon,
        contentDescription = contentDescription,
        onClick = onClick,
        modifier = modifier,
        colors = ActionPillColors(colors.containerColor, colors.contentColor),
    )
}

/**
 * Colours for the destructive footer action: softer than `errorContainer`, which goes near-black
 * in the dark theme.
 */
@Composable
fun deleteActionColors(): ButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = MaterialTheme.colorScheme.error.copy(alpha = Defaults.ActionPillDestructiveAlpha),
    contentColor = MaterialTheme.colorScheme.error
)
