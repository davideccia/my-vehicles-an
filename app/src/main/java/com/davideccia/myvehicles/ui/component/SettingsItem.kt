package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.vector.ImageVector
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.LocalAccent
import com.davideccia.myvehicles.ui.theme.ThemeTraitsDefaults

/**
 * Leading icon in a round pill. Background and tint follow [LocalAccent] through
 * [ThemeTraitsDefaults]; neutral under monochrome or accents-off.
 */
@Composable
internal fun SettingsIconPill(icon: ImageVector) {
    val accent = LocalAccent.current
    val scheme = MaterialTheme.colorScheme
    val background = ThemeTraitsDefaults.iconBackground(accent?.let { it } ?: scheme.primaryContainer)
    val tint = ThemeTraitsDefaults.accentColor(accent ?: scheme.primary)
    Box(
        modifier = Modifier.size(Defaults.PillHeight).background(background, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(Defaults.IconSizeSmall))
    }
}

/**
 * Settings row: optional leading icon pill, title, optional subtitle and optional [trailing] slot.
 * Clickable when [onClick] is set. Minimum height [Defaults.TallTouchTarget].
 */
@Composable
fun SettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .alpha(if (enabled) 1f else Defaults.DisabledAlpha)
            .then(if (onClick != null) Modifier.clickable(enabled = enabled, onClick = onClick) else Modifier)
            .defaultMinSize(minHeight = Defaults.TallTouchTarget)
            .padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ContentPaddingSmall),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
    ) {
        if (icon != null) SettingsIconPill(icon)
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        if (trailing != null) trailing()
    }
}
