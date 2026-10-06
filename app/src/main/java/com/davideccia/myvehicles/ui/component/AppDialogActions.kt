package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.pressScale

/** One footer action of [AppDialogActions]. */
data class AppDialogAction(
    val label: String,
    val onClick: () -> Unit,
    val enabled: Boolean = true,
    /** Paints the action with the error role (irreversible confirmations). */
    val destructive: Boolean = false,
)

/** Arrangement strategy of [AppDialogActions]. */
enum class AppDialogActionsLayout {
    /** Always one row; primary at the right. */
    Horizontal,
    /** Always a column; primary on top. */
    Vertical,
    /** Row, falling back to a column when any label overflows. */
    Auto,
}

/**
 * Role: footer buttons of [AppDialog].
 *
 * [primary] is filled; every entry of [secondary] is outlined. Horizontal layout reverses the
 * logical order so the primary lands on the right, with [secondary] to its left in reverse
 * (the first secondary sits closest to the primary). Vertical layout puts the primary first.
 * Buttons are [Defaults.DialogButtonHeight] tall and honor each action's `enabled`.
 */
@Composable
fun AppDialogActions(
    primary: AppDialogAction,
    modifier: Modifier = Modifier,
    secondary: List<AppDialogAction> = emptyList(),
    layout: AppDialogActionsLayout = AppDialogActionsLayout.Auto,
) {
    var overflow by remember(primary.label, secondary.map { it.label }) { mutableStateOf(false) }
    val stacked = when (layout) {
        AppDialogActionsLayout.Horizontal -> false
        AppDialogActionsLayout.Vertical -> true
        AppDialogActionsLayout.Auto -> overflow
    }
    val onOverflow: () -> Unit = { if (layout == AppDialogActionsLayout.Auto) overflow = true }

    if (stacked) {
        Column(
            modifier = modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
        ) {
            ActionButton(primary, true, Modifier.fillMaxWidth(), onOverflow)
            secondary.forEach { ActionButton(it, false, Modifier.fillMaxWidth(), onOverflow) }
        }
    } else {
        Row(
            modifier = modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall),
        ) {
            secondary.asReversed().forEach { ActionButton(it, false, Modifier.weight(1f), onOverflow) }
            ActionButton(primary, true, Modifier.weight(1f), onOverflow)
        }
    }
}

@Composable
private fun ActionButton(
    action: AppDialogAction,
    filled: Boolean,
    modifier: Modifier,
    onOverflow: () -> Unit,
) {
    val interaction = remember { MutableInteractionSource() }
    val buttonModifier = modifier
        .height(Defaults.DialogButtonHeight)
        .pressScale(interaction, action.enabled)
    val shape = RoundedCornerShape(Defaults.CardCornerRadius)
    val label: @Composable () -> Unit = {
        Text(
            text = action.label,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (it.hasVisualOverflow) onOverflow() },
        )
    }
    if (filled) {
        val colors = if (action.destructive) {
            ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.error,
                contentColor = MaterialTheme.colorScheme.onError,
            )
        } else {
            ButtonDefaults.buttonColors()
        }
        Button(action.onClick, buttonModifier, action.enabled, shape = shape, colors = colors,
            interactionSource = interaction, content = { label() })
    } else {
        OutlinedButton(action.onClick, buttonModifier, action.enabled, shape = shape,
            interactionSource = interaction, content = { label() })
    }
}
