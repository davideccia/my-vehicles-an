package com.davideccia.myvehicles.ui.dialog

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.AppDialog
import com.davideccia.myvehicles.ui.component.AppDialogAction
import com.davideccia.myvehicles.ui.component.AppDialogActions

@Composable
fun RestoreConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
) {
    AppDialog(
        onDismissRequest = onDismiss,
        title = stringResource(R.string.settings_restore_dialog_title),
        description = stringResource(R.string.settings_restore_confirm_message),
        footer = {
            AppDialogActions(
                primary = AppDialogAction(stringResource(R.string.settings_restore_run), onConfirm, destructive = true),
                secondary = listOf(AppDialogAction(stringResource(R.string.action_cancel), onDismiss)),
            )
        },
    )
}
