package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Padded content section: a [SurfaceCard] with the section radius ([Defaults.SectionCornerRadius], 18dp)
 * and content inset, children spaced by [Defaults.ItemSpacing]. Use for form blocks and detail panels.
 */
@Composable
fun SectionCard(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    SurfaceCard(
        modifier = modifier,
        accent = accent,
        onClick = onClick,
        shape = RoundedCornerShape(Defaults.SectionCornerRadius),
    ) {
        Column(
            modifier = Modifier.padding(Defaults.ContentPadding),
            verticalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
            content = content,
        )
    }
}
