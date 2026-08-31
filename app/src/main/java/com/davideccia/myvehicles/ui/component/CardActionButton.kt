package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp

/**
 * Icon-only footer action for list cards. Shorter than a stock button so a row of them doesn't
 * dominate the card, while the tonal background still spans whatever width the caller allots.
 */
@Composable
fun CardActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    colors: ButtonColors = ButtonDefaults.filledTonalButtonColors()
) {
    FilledTonalButton(
        onClick = onClick,
        modifier = modifier.height(36.dp).minimumInteractiveComponentSize(),
        contentPadding = PaddingValues(0.dp),
        colors = colors
    ) {
        Icon(icon, contentDescription = contentDescription, modifier = Modifier.size(18.dp))
    }
}

/**
 * Colours for the destructive footer action: softer than `errorContainer`, which goes near-black
 * in the dark theme.
 */
@Composable
fun deleteActionColors(): ButtonColors = ButtonDefaults.filledTonalButtonColors(
    containerColor = MaterialTheme.colorScheme.error.copy(alpha = 0.12f),
    contentColor = MaterialTheme.colorScheme.error
)
