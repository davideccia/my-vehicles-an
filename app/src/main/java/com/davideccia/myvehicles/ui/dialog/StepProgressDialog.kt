package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.AppDialog
import com.davideccia.myvehicles.ui.component.AppDialogAction
import com.davideccia.myvehicles.ui.component.AppDialogActions
import com.davideccia.myvehicles.ui.component.StatusStepRow
import com.davideccia.myvehicles.ui.component.StatusStepUi
import com.davideccia.myvehicles.ui.theme.Defaults

@Composable
fun StepProgressDialog(
    title: String,
    steps: List<StatusStepUi>,
    isFinished: Boolean,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = {},
        title = title,
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        content = {
            Column(verticalArrangement = Arrangement.spacedBy(Defaults.ContentPadding)) {
                steps.forEach { step -> StatusStepRow(step) }
            }
        },
        footer = {
            AppDialogActions(
                primary = AppDialogAction(stringResource(R.string.action_ok), onDismiss, enabled = isFinished),
            )
        },
    )
}
