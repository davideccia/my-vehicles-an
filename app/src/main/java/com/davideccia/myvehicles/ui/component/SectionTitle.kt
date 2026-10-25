package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Heading above a group of content (Material 3 list subheader: titleSmall, primary).
 * Marked as an accessibility heading.
 */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier
            .padding(horizontal = Defaults.ContentPaddingSmall)
            .semantics { heading() },
    )
}
