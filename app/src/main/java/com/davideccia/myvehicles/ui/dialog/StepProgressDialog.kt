package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.StatusStepRow
import com.davideccia.myvehicles.ui.component.StatusStepUi

@Composable
fun StepProgressDialog(
    title: String,
    steps: List<StatusStepUi>,
    isFinished: Boolean,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                steps.forEach { step -> StatusStepRow(step) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = isFinished) {
                Text(stringResource(R.string.action_ok))
            }
        },
    )
}
