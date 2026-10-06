package com.davideccia.myvehicles.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.stringResource
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.ui.theme.accent
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.viewmodel.BackupStepStatus

data class StatusStepUi(
    val label: String,
    val detail: String,
    val status: BackupStepStatus,
)

@Composable
fun StatusStepRow(step: StatusStepUi) {
    val state = stringResource(
        when (step.status) {
            is BackupStepStatus.Running -> R.string.backup_step_running
            is BackupStepStatus.Success -> R.string.backup_step_success
            is BackupStepStatus.Error -> R.string.backup_step_error
        }
    )
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(Defaults.ItemSpacing),
        modifier = Modifier
            .fillMaxWidth()
            // The tick/cross icon is the only thing that says whether this step passed, and
            // the label never does. Announce it as the row's state rather than as a separate
            // icon, so TalkBack reads "label, completed" in one go.
            .semantics(mergeDescendants = true) { stateDescription = state }
    ) {
        Box(modifier = Modifier.size(Defaults.StepIconBoxSize), contentAlignment = Alignment.Center) {
            when (step.status) {
                is BackupStepStatus.Running -> CircularProgressIndicator(
                    modifier = Modifier.size(Defaults.StepSpinnerSize),
                    strokeWidth = Defaults.InlineProgressStroke
                )
                is BackupStepStatus.Success -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = SemanticTone.Success.accent,
                    modifier = Modifier.size(Defaults.StepIconBoxSize)
                )
                is BackupStepStatus.Error -> Icon(
                    Icons.Default.Error,
                    contentDescription = null,
                    tint = SemanticTone.Error.accent,
                    modifier = Modifier.size(Defaults.StepIconBoxSize)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(Defaults.SpacingTiny)) {
            Text(text = step.label, style = MaterialTheme.typography.bodyMedium)
            if (step.detail.isNotEmpty()) {
                Text(
                    text = step.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (step.status is BackupStepStatus.Error) {
                Text(
                    text = step.status.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = SemanticTone.Error.accent
                )
            }
        }
    }
}
