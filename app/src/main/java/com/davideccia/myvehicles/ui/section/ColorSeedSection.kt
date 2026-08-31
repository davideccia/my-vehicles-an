package com.davideccia.myvehicles.ui.section

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_INT_LIST
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_NAME_RES

@Composable
fun ColorSeedSection(
    colorSeed: Int?,
    onColorSeedSelected: (Int?) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        FilterChip(
            selected = colorSeed == null,
            onClick = { onColorSeedSelected(null) },
            label = { Text(stringResource(R.string.settings_color_device)) },
            modifier = Modifier.fillMaxWidth()
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.horizontalScroll(rememberScrollState())
        ) {
            PREDEFINED_COLOR_INT_LIST.forEachIndexed { index, seed ->
                val isSelected = colorSeed == seed
                val name = stringResource(PREDEFINED_COLOR_NAME_RES[index])
                Box(
                    // minimumInteractiveComponentSize grows the touch rect to 48dp while the
                    // swatch keeps its 44dp look; selectable gives TalkBack a role and a
                    // selected state, which a bare clickable Box has neither of.
                    modifier = Modifier
                        // Outermost merging node, so the description, the RadioButton role,
                        // the selected state and the 48dp touch target all land on ONE node
                        // instead of four siblings TalkBack has to stitch together.
                        .semantics(mergeDescendants = true) { contentDescription = name }
                        .minimumInteractiveComponentSize()
                        .selectable(
                            selected = isSelected,
                            role = Role.RadioButton,
                            onClick = { onColorSeedSelected(seed) },
                        )
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(Color(seed))
                        .then(
                            if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                            else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                        )
                )
            }
        }
    }
}
