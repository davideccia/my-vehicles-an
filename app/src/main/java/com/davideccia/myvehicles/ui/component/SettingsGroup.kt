package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.ThemeTraitsDefaults

/**
 * Titled group of settings rows inside one bordered card (radius [Defaults.SettingsCornerRadius]).
 * Rows ([SettingsItem], [SettingsSwitchItem]) sit edge to edge; separate them with [SettingsDivider].
 * Only this outer card carries a border.
 */
@Composable
fun SettingsGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)) {
        if (title != null) SectionTitle(title)
        SurfaceCard(shape = RoundedCornerShape(Defaults.SettingsCornerRadius)) {
            Column(content = content)
        }
    }
}

/** Hairline divider between rows of a [SettingsGroup], inset to the row content. */
@Composable
fun SettingsDivider(modifier: Modifier = Modifier) {
    HorizontalDivider(
        modifier = modifier.padding(horizontal = Defaults.ContentPadding),
        thickness = Defaults.HairlineWidth,
        color = ThemeTraitsDefaults.dividerColor(),
    )
}
