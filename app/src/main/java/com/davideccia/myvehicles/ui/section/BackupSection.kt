package com.davideccia.myvehicles.ui.section

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.painterResource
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
import com.davideccia.myvehicles.ui.theme.LocalSemanticColors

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
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(stringResource(R.string.settings_backup_test_connection))
            }

            when (val state = pingState) {
                is PingState.Idle -> PingResultBanner(
                    icon = Icons.Default.Circle,
                    message = stringResource(R.string.settings_backup_ping_not_executed),
                    backgroundColor = MaterialTheme.colorScheme.background,
                    contentColor = MaterialTheme.colorScheme.primary,
                )
                is PingState.Success -> PingResultBanner(
                    icon = Icons.Default.CheckCircle,
                    message = stringResource(R.string.settings_backup_ping_ok, state.timestamp),
                    backgroundColor = LocalSemanticColors.current.successContainer,
                    contentColor = LocalSemanticColors.current.onSuccessContainer,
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.settings_backup_stats_section),
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(
                    onClick = onReloadDashboardStats,
                    enabled = inputsValid && dashboardStatsState !is DashboardStatsState.Loading
                ) {
                    if (dashboardStatsState is DashboardStatsState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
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
}

@Composable
private fun DashboardStatsCards(data: DashboardStatsData, enabled: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        StatMiniCard(modifier = Modifier.weight(1f), count = data.vehicles, enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_car),
                contentDescription = stringResource(R.string.settings_backup_stats_label_vehicles),
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
        StatMiniCard(modifier = Modifier.weight(1f), count = data.refuels, enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_gas_station),
                contentDescription = stringResource(R.string.settings_backup_stats_label_refuels),
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
        StatMiniCard(modifier = Modifier.weight(1f), count = data.services, enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_car_wrench),
                contentDescription = stringResource(R.string.settings_backup_stats_label_services),
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
        StatMiniCard(modifier = Modifier.weight(1f), count = data.serviceTypes, enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_wrench_cog),
                contentDescription = stringResource(R.string.settings_backup_stats_label_service_types),
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
        StatMiniCard(modifier = Modifier.weight(1f), count = data.serviceReminders, enabled = enabled) { tint ->
            Icon(
                painter = painterResource(R.drawable.ic_wrench_clock),
                contentDescription = stringResource(R.string.settings_backup_stats_label_service_reminders),
                modifier = Modifier.size(20.dp),
                tint = tint
            )
        }
    }
}

@Composable
private fun StatMiniCard(
    modifier: Modifier = Modifier,
    count: Int,
    enabled: Boolean = true,
    icon: @Composable (tint: Color) -> Unit,
) {
    val contentColor = if (enabled) MaterialTheme.colorScheme.primary
                       else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
    ElevatedCard(
        modifier = modifier,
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
            icon(contentColor)
            Spacer(Modifier.height(4.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                textAlign = TextAlign.Center
            )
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
        shape = MaterialTheme.shapes.small,
        color = backgroundColor,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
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
