package com.davideccia.myvehicles.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.davideccia.myvehicles.ui.theme.Defaults

/**
 * Role: the single modal dialog of the app (replaces `AlertDialog`).
 *
 * Layout: [title], optional [description], scrollable [content] slot, [footer] slot (typically
 * [AppDialogActions]). Entrance is a [Defaults.AnimationDuration] fade plus scale from
 * [Defaults.DialogScale].
 *
 * Dismiss semantics match `AlertDialog`: [onDismissRequest] fires on outside tap and back press
 * (subject to [properties]). The content area scrolls when taller than the window and the
 * dialog is padded above the IME.
 */
@Composable
fun AppDialog(
    onDismissRequest: () -> Unit,
    title: String,
    modifier: Modifier = Modifier,
    description: String? = null,
    properties: DialogProperties = DialogProperties(),
    content: (@Composable () -> Unit)? = null,
    footer: (@Composable () -> Unit)? = null,
) {
    Dialog(onDismissRequest = onDismissRequest, properties = properties) {
        val visibleState = remember { MutableTransitionState(false).apply { targetState = true } }
        AnimatedVisibility(
            visibleState = visibleState,
            enter = fadeIn(tween(Defaults.AnimationDuration)) +
                scaleIn(tween(Defaults.AnimationDuration), initialScale = Defaults.DialogScale),
        ) {
            Surface(
                modifier = modifier
                    .widthIn(min = Defaults.DialogMinWidth, max = Defaults.DialogMaxWidth)
                    .imePadding(),
                shape = RoundedCornerShape(Defaults.CardCornerRadius),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
            ) {
                Column(
                    modifier = Modifier.padding(Defaults.ContentPaddingMedium),
                    verticalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (description != null) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (content != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) { content() }
                    }
                    if (footer != null) footer()
                }
            }
        }
    }
}
