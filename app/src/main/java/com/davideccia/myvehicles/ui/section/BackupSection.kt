package com.davideccia.myvehicles.ui.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.data.remote.DashboardStatsData
import com.davideccia.myvehicles.ui.viewmodel.BackupState
import com.davideccia.myvehicles.ui.viewmodel.DashboardStatsState
import com.davideccia.myvehicles.ui.viewmodel.PingState
import com.davideccia.myvehicles.ui.viewmodel.RestoreState

@Composable
fun BackupStatsSection(
    state: DashboardStatsState,
    inputsValid: Boolean,
    onReload: () -> Unit,
) {
    if (state is DashboardStatsState.Idle) return

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.settings_backup_stats_section),
                style = MaterialTheme.typography.titleMedium
            )

            when (state) {
                is DashboardStatsState.Loading -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp)
                        Text(
                            text = stringResource(R.string.settings_backup_stats_loading),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is DashboardStatsState.Success -> {
                    DashboardStatsCards(data = state.data)
                }
                is DashboardStatsState.Error -> {
                    Text(
                        text = stringResource(R.string.settings_backup_stats_error, state.message),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                is DashboardStatsState.Idle -> Unit
            }

            Button(
                onClick = onReload,
                enabled = inputsValid && state !is DashboardStatsState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (state is DashboardStatsState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                } else {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_backup_stats_reload))
            }
        }
    }
}

@Composable
fun BackupSection(
    urlInput: String,
    urlIsValid: Boolean,
    urlHasError: Boolean,
    apiKeyInput: String,
    apiKeyHasError: Boolean,
    pingState: PingState,
    backupState: BackupState,
    restoreState: RestoreState,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onApiKeyChange: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onPing: () -> Unit,
    onBackup: () -> Unit,
    onRestoreRequested: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val inputsValid = urlIsValid && apiKeyInput.isNotBlank()

    ElevatedCard(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = stringResource(R.string.settings_backup_section),
                    style = MaterialTheme.typography.titleMedium
                )
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlChange,
                label = { Text(stringResource(R.string.settings_backup_agent_url_label)) },
                placeholder = { Text(stringResource(R.string.settings_backup_agent_url_placeholder)) },
                isError = urlHasError,
                supportingText = if (urlHasError) {
                    { Text(stringResource(R.string.settings_backup_url_error)) }
                } else null,
                trailingIcon = if (urlInput.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            onClearUrl()
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                } else null,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Uri,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = apiKeyInput,
                onValueChange = onApiKeyChange,
                enabled = urlIsValid,
                label = { Text(stringResource(R.string.settings_backup_api_key_label)) },
                placeholder = { Text(stringResource(R.string.settings_backup_api_key_placeholder)) },
                isError = apiKeyHasError,
                supportingText = if (apiKeyHasError) {
                    { Text(stringResource(R.string.settings_backup_api_key_error)) }
                } else null,
                trailingIcon = if (apiKeyInput.isNotEmpty()) {
                    {
                        IconButton(onClick = {
                            onClearApiKey()
                            focusManager.clearFocus()
                        }) {
                            Icon(Icons.Default.Clear, contentDescription = null)
                        }
                    }
                } else null,
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Password,
                    imeAction = ImeAction.Done
                ),
                keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = onPing,
                enabled = inputsValid && pingState !is PingState.Loading,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (pingState is PingState.Loading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_backup_test_connection))
            }

            when (val state = pingState) {
                is PingState.Success -> PingResultBanner(
                    icon = Icons.Default.CheckCircle,
                    message = stringResource(R.string.settings_backup_ping_ok, state.timestamp),
                    backgroundColor = Color(0xFFE8F5E9),
                    contentColor = Color(0xFF2E7D32),
                )
                is PingState.Error -> PingResultBanner(
                    icon = Icons.Default.Error,
                    message = stringResource(R.string.settings_backup_ping_error, state.message),
                    backgroundColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                )
                else -> Unit
            }

            HorizontalDivider()

            Button(
                onClick = onBackup,
                enabled = inputsValid && backupState !is BackupState.Progress,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_backup_run))
            }

            OutlinedButton(
                onClick = onRestoreRequested,
                enabled = inputsValid && restoreState !is RestoreState.Progress,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(stringResource(R.string.settings_restore_run))
            }
        }
    }
}

@Composable
private fun DashboardStatsCards(data: DashboardStatsData) {
    val items = listOf(
        stringResource(R.string.settings_backup_stats_label_vehicles) to data.vehicles,
        stringResource(R.string.settings_backup_stats_label_refuels) to data.refuels,
        stringResource(R.string.settings_backup_stats_label_services) to data.services,
        stringResource(R.string.settings_backup_stats_label_service_types) to data.serviceTypes,
        stringResource(R.string.settings_backup_stats_label_service_reminders) to data.serviceReminders,
    )
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items.forEach { (label, count) ->
            ElevatedCard(
                modifier = Modifier.weight(1f),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier
                        .padding(vertical = 8.dp, horizontal = 4.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        maxLines = 2
                    )
                }
            }
        }
    }
}

@Composable
private fun PingResultBanner(
    icon: ImageVector,
    message: String,
    backgroundColor: Color,
    contentColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = backgroundColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = message,
                color = contentColor,
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
