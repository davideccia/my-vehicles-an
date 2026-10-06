package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.container
import com.davideccia.myvehicles.ui.theme.content

/**
 * Role: inline status indicator (pill) such as "Overdue" or "OK". Tinted by [tone] via
 * `container`/`content`. Not interactive; for banners use [Notice].
 */
@Composable
fun StatusBadge(
    text: String,
    tone: SemanticTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
) {
    Surface(
        modifier = modifier,
        shape = Defaults.PillShape,
        color = tone.container,
        contentColor = tone.content,
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = Defaults.BadgePaddingHorizontal,
                vertical = Defaults.BadgePaddingVertical,
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Defaults.BadgeGap),
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, modifier = Modifier.size(Defaults.BadgeIconSize))
            }
            Text(text = text, style = MaterialTheme.typography.labelMedium)
        }
    }
}
