package com.davideccia.myvehicles.ui.component

import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import com.davideccia.myvehicles.ui.theme.LocalAccent
import com.davideccia.myvehicles.ui.theme.ThemeTraitsDefaults
import androidx.compose.material3.MaterialTheme

/**
 * [SettingsItem] with a trailing switch. The whole row toggles (Role.Switch); the switch tracks
 * the [LocalAccent] when accents are on.
 */
@Composable
fun SettingsSwitchItem(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    SettingsItem(
        title = title,
        subtitle = subtitle,
        icon = icon,
        enabled = enabled,
        modifier = modifier.toggleable(
            value = checked,
            enabled = enabled,
            role = Role.Switch,
            onValueChange = onCheckedChange,
        ),
        trailing = { AccentSwitch(checked = checked, enabled = enabled) },
    )
}

/** Non-interactive switch (the row handles input) colored by [LocalAccent] via [ThemeTraitsDefaults]. */
@Composable
internal fun AccentSwitch(checked: Boolean, enabled: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val accent = ThemeTraitsDefaults.accentColor(LocalAccent.current ?: scheme.primary, neutral = scheme.primary)
    Switch(
        checked = checked,
        onCheckedChange = null,
        enabled = enabled,
        colors = SwitchDefaults.colors(checkedTrackColor = accent),
    )
}
