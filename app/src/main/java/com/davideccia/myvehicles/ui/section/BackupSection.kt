package com.davideccia.myvehicles.ui.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Circle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Error
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.InfoStatBox
import com.davideccia.myvehicles.ui.component.Notice
import com.davideccia.myvehicles.ui.component.NoticeDensity
import com.davideccia.myvehicles.ui.component.SectionCard
import com.davideccia.myvehicles.ui.component.SectionTitle
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.theme.SemanticTone
import com.davideccia.myvehicles.data.remote.DashboardStatsData
import com.davideccia.myvehicles.ui.viewmodel.BackupState
import com.davideccia.myvehicles.ui.viewmodel.DashboardStatsState
import com.davideccia.myvehicles.ui.viewmodel.PingState
import com.davideccia.myvehicles.ui.viewmodel.RestoreState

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
    dashboardStatsState: DashboardStatsState,
    onUrlChange: (String) -> Unit,
    onClearUrl: () -> Unit,
    onApiKeyChange: (String) -> Unit,
    onClearApiKey: () -> Unit,
    onPing: () -> Unit,
    onBackup: () -> Unit,
    onRestoreRequested: () -> Unit,
    onReloadDashboardStats: () -> Unit,
) {
    val focusManager = LocalFocusManager.current
    val inputsValid = urlIsValid && apiKeyInput.isNotBlank()

    SectionCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
            ) {
                Icon(
                    imageVector = Icons.Default.Backup,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                SectionTitle(text = stringResource(R.string.settings_backup_section))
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
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.cd_clear_backup_url),
                            )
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
                            Icon(
                                Icons.Default.Clear,
                                contentDescription = stringResource(R.string.cd_clear_api_key),
                            )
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
                        modifier = Modifier.size(Defaults.InlineProgressSize),
                        strokeWidth = Defaults.InlineProgressStroke,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(Defaults.ContentPaddingSmall))
                }
                Text(stringResource(R.string.settings_backup_test_connection))
            }

            when (val state = pingState) {
                is PingState.Idle -> Notice(
                    message = stringResource(R.string.settings_backup_ping_not_executed),
                    tone = SemanticTone.Primary,
                    icon = Icons.Default.Circle,
                    density = NoticeDensity.Compact,
                )
                is PingState.Success -> Notice(
                    message = stringResource(R.string.settings_backup_ping_ok, state.timestamp),
                    tone = SemanticTone.Success,
                    icon = Icons.Default.CheckCircle,
                    density = NoticeDensity.Compact,
                )
                is PingState.Error -> Notice(
                    message = stringResource(R.string.settings_backup_ping_error, state.message),
                    tone = SemanticTone.Error,
                    icon = Icons.Default.Error,
                    density = NoticeDensity.Compact,
                )
                else -> Unit
            }

            HorizontalDivider()

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                SectionTitle(text = stringResource(R.string.settings_backup_stats_section))
                IconButton(
                    onClick = onReloadDashboardStats,
                    enabled = inputsValid && dashboardStatsState !is DashboardStatsState.Loading
                ) {
                    if (dashboardStatsState is DashboardStatsState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(Defaults.InlineProgressSize),
                            strokeWidth = Defaults.InlineProgressStroke,
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else {
                        Icon(
                            Icons.Default.Refresh,
                            contentDescription = stringResource(R.string.settings_backup_stats_reload)
                        )
                    }
                }
            }

            val statsData = if (dashboardStatsState is DashboardStatsState.Success)
                dashboardStatsState.data
            else
                DashboardStatsData(0, 0, 0, 0, 0)
            DashboardStatsCards(
                data = statsData,
                enabled = dashboardStatsState is DashboardStatsState.Success
            )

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

@Composable
private fun DashboardStatsCards(data: DashboardStatsData, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(Defaults.ContentPaddingSmall)
    ) {
        InfoStatBox(modifier = Modifier.weight(1f), value = data.vehicles.toString(), enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_car),
                contentDescription = stringResource(R.string.settings_backup_stats_label_vehicles),
                modifier = Modifier.size(Defaults.IconSizeSmall),
                tint = tint
            )
        }
        InfoStatBox(modifier = Modifier.weight(1f), value = data.refuels.toString(), enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_gas_station),
                contentDescription = stringResource(R.string.settings_backup_stats_label_refuels),
                modifier = Modifier.size(Defaults.IconSizeSmall),
                tint = tint
            )
        }
        InfoStatBox(modifier = Modifier.weight(1f), value = data.services.toString(), enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_car_wrench),
                contentDescription = stringResource(R.string.settings_backup_stats_label_services),
                modifier = Modifier.size(Defaults.IconSizeSmall),
                tint = tint
            )
        }
        InfoStatBox(modifier = Modifier.weight(1f), value = data.serviceTypes.toString(), enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_wrench_cog),
                contentDescription = stringResource(R.string.settings_backup_stats_label_service_types),
                modifier = Modifier.size(Defaults.IconSizeSmall),
                tint = tint
            )
        }
        InfoStatBox(modifier = Modifier.weight(1f), value = data.serviceReminders.toString(), enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_wrench_clock),
                contentDescription = stringResource(R.string.settings_backup_stats_label_service_reminders),
                modifier = Modifier.size(Defaults.IconSizeSmall),
                tint = tint
            )
        }
    }
}
