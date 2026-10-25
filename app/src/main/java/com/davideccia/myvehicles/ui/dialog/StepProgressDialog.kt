package com.davideccia.myvehicles.ui.dialog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.window.DialogProperties
import com.davideccia.myvehicles.R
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
    AlertDialog(
        onDismissRequest = {},
        title = { Text(title) },
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(Defaults.ContentPadding),
            ) {
                steps.forEach { step -> StatusStepRow(step) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = isFinished) { Text(stringResource(R.string.action_ok)) }
        },
    )
}
