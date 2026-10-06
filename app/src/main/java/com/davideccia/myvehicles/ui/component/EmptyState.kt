package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.text.style.TextAlign
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.accent

/**
 * Role: centered placeholder for an empty list: large muted icon over a message. Fills the
 * available space; apply screen insets through [modifier] (e.g. `Modifier.padding(innerPadding)`).
 */
@Composable
fun EmptyState(
    icon: Painter,
    message: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Defaults.EmptyStateGap, Alignment.CenterVertically),
    ) {
        Icon(
            painter = icon,
            contentDescription = null,
            modifier = Modifier.size(Defaults.EmptyStateIconSize),
            tint = SemanticTone.Neutral.accent,
        )
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = SemanticTone.Neutral.accent,
            textAlign = TextAlign.Center,
        )
    }
}
