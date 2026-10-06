package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.davideccia.myvehicles.ui.theme.accent
import com.davideccia.myvehicles.ui.theme.container
import com.davideccia.myvehicles.ui.theme.content

/** Size/spacing preset of a [Notice]. */
enum class NoticeDensity { Comfortable, Compact }

/**
 * Role: inline banner or hint (overdue alert, ping result). Full width, tinted by [tone]
 * (container + content; icon uses `accent`). [NoticeDensity.Comfortable] for standalone banners,
 * [NoticeDensity.Compact] for hints inside a card.
 */
@Composable
fun Notice(
    message: String,
    tone: SemanticTone,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    density: NoticeDensity = NoticeDensity.Comfortable,
) {
    val compact = density == NoticeDensity.Compact
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(Defaults.CompactCornerRadius),
        color = tone.container,
        contentColor = tone.content,
    ) {
        Row(
            modifier = if (compact) {
                Modifier.padding(
                    horizontal = Defaults.NoticeCompactPaddingHorizontal,
                    vertical = Defaults.NoticeCompactPaddingVertical,
                )
            } else {
                Modifier.padding(Defaults.NoticePadding)
            },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(
                if (compact) Defaults.NoticeCompactGap else Defaults.NoticeGap
            ),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tone.accent,
                    modifier = Modifier.size(if (compact) Defaults.NoticeCompactIconSize else Defaults.NoticeIconSize),
                )
            }
            Text(
                text = message,
                style = if (compact) MaterialTheme.typography.bodySmall else MaterialTheme.typography.bodyMedium,
            )
        }
    }
}
