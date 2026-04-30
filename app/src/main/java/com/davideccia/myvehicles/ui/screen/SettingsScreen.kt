package com.davideccia.myvehicles.ui.screen

import android.util.Patterns
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Error
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Surface
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.davideccia.myvehicles.BuildConfig
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.theme.PREDEFINED_COLOR_INT_LIST
import com.davideccia.myvehicles.ui.viewmodel.BackupState
import com.davideccia.myvehicles.ui.viewmodel.BackupStep
import com.davideccia.myvehicles.ui.viewmodel.BackupStepKey
import com.davideccia.myvehicles.ui.viewmodel.BackupStepStatus
import com.davideccia.myvehicles.ui.viewmodel.PingState
import com.davideccia.myvehicles.ui.viewmodel.RestoreState
import com.davideccia.myvehicles.ui.viewmodel.RestoreStep
import com.davideccia.myvehicles.ui.viewmodel.RestoreStepKey
import com.davideccia.myvehicles.ui.viewmodel.SettingsViewModel

private fun isValidUrl(url: String): Boolean {
    if (url.isBlank()) return false
    if (!url.startsWith("http://") && !url.startsWith("https://")) return false
    return Patterns.WEB_URL.matcher(url).matches()
}

@Composable
private fun BackupStepRow(step: BackupStep) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            when (step.status) {
                is BackupStepStatus.Running -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                is BackupStepStatus.Success -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(20.dp)
                )
                is BackupStepStatus.Error -> Icon(
                    Icons.Default.Error,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = when (step.key) {
                    BackupStepKey.PING -> stringResource(R.string.settings_backup_step_ping)
                    BackupStepKey.UPLOAD -> stringResource(R.string.settings_backup_step_upload)
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (step.detail.isNotEmpty()) {
                Text(
                    text = when (step.key) {
                        BackupStepKey.UPLOAD -> stringResource(R.string.settings_backup_step_upload_ok, step.detail.toIntOrNull() ?: 0)
                        else -> step.detail
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (step.status is BackupStepStatus.Error) {
                Text(
                    text = step.status.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun BackupProgressDialog(
    state: BackupState.Progress,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.settings_backup_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.steps.forEach { step -> BackupStepRow(step) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = state.isFinished) {
                Text(stringResource(R.string.action_ok))
            }
        }
    )
}

@Composable
private fun RestoreStepRow(step: RestoreStep) {
    Row(
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(modifier = Modifier.size(20.dp), contentAlignment = Alignment.Center) {
            when (step.status) {
                is BackupStepStatus.Running -> CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp
                )
                is BackupStepStatus.Success -> Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF2E7D32),
                    modifier = Modifier.size(20.dp)
                )
                is BackupStepStatus.Error -> Icon(
                    Icons.Default.Error,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = when (step.key) {
                    RestoreStepKey.PING -> stringResource(R.string.settings_restore_step_ping)
                    RestoreStepKey.IMPORT -> stringResource(R.string.settings_restore_step_import)
                },
                style = MaterialTheme.typography.bodyMedium
            )
            if (step.detail.isNotEmpty()) {
                Text(
                    text = when (step.key) {
                        RestoreStepKey.IMPORT -> stringResource(R.string.settings_restore_step_import_ok, step.detail.toIntOrNull() ?: 0)
                        else -> step.detail
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (step.status is BackupStepStatus.Error) {
                Text(
                    text = step.status.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }
        }
    }
}

@Composable
private fun RestoreProgressDialog(
    state: RestoreState.Progress,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(dismissOnBackPress = false, dismissOnClickOutside = false),
        title = { Text(stringResource(R.string.settings_restore_dialog_title)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                state.steps.forEach { step -> RestoreStepRow(step) }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss, enabled = state.isFinished) {
                Text(stringResource(R.string.action_ok))
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsViewModel: SettingsViewModel = viewModel()) {
    val settings by settingsViewModel.settings.collectAsState()
    val pingState by settingsViewModel.pingState.collectAsState()
    val backupState by settingsViewModel.backupState.collectAsState()
    val restoreState by settingsViewModel.restoreState.collectAsState()
    val focusManager = LocalFocusManager.current

    var localeMenuExpanded by remember { mutableStateOf(false) }
    var dateFormatMenuExpanded by remember { mutableStateOf(false) }
    var currencyMenuExpanded by remember { mutableStateOf(false) }
    var titleTapCount by remember { mutableStateOf(0) }
    var showSeedDialog by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var backupUrlInput by remember { mutableStateOf("") }

    LaunchedEffect(settings.backupAgentUrl) {
        backupUrlInput = settings.backupAgentUrl
    }

    val urlIsValid = isValidUrl(backupUrlInput)
    val urlHasError = backupUrlInput.isNotBlank() && !urlIsValid

    val localeOptions = listOf(
        "it" to "Italiano",
        "en" to "English",
    )
    val selectedLocaleName = localeOptions.firstOrNull { it.first == settings.locale }?.second
        ?: localeOptions.first().second

    val dateFormatOptions = listOf(
        "d/m/Y" to stringResource(R.string.settings_date_format_dmy),
        "Y-m-d" to stringResource(R.string.settings_date_format_ymd),
    )
    val selectedDateFormatName = dateFormatOptions.firstOrNull { it.first == settings.dateFormat }?.second
        ?: dateFormatOptions.first().second

    val currencyOptions = listOf(
        "EUR" to "€ (EUR)",
        "USD" to "$ (USD)",
    )
    val selectedCurrencyName = currencyOptions.firstOrNull { it.first == settings.currency }?.second
        ?: currencyOptions.first().second

    if (showSeedDialog) {
        AlertDialog(
            onDismissRequest = { showSeedDialog = false },
            title = { Text(stringResource(R.string.dialog_seed_title)) },
            text = { Text(stringResource(R.string.dialog_seed_message)) },
            confirmButton = {
                TextButton(onClick = {
                    settingsViewModel.seedDatabase()
                    showSeedDialog = false
                }) {
                    Text(stringResource(R.string.action_seed_confirm), color = Color.Red)
                }
            },
            dismissButton = {
                TextButton(onClick = { showSeedDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showRestoreConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirmDialog = false },
            title = { Text(stringResource(R.string.settings_restore_dialog_title)) },
            text = { Text(stringResource(R.string.settings_restore_confirm_message)) },
            confirmButton = {
                TextButton(onClick = {
                    settingsViewModel.performRestore()
                    showRestoreConfirmDialog = false
                }) {
                    Text(stringResource(R.string.settings_restore_run), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirmDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (backupState is BackupState.Progress) {
        BackupProgressDialog(
            state = backupState as BackupState.Progress,
            onDismiss = { settingsViewModel.resetBackupState() }
        )
    }

    if (restoreState is RestoreState.Progress) {
        RestoreProgressDialog(
            state = restoreState as RestoreState.Progress,
            onDismiss = { settingsViewModel.resetRestoreState() }
        )
    }

    Scaffold { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = stringResource(R.string.nav_settings),
                style = MaterialTheme.typography.headlineSmall,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        titleTapCount++
                        if (titleTapCount >= 5) {
                            showSeedDialog = true
                            titleTapCount = 0
                        }
                    }
            )

            Text(
                text = stringResource(R.string.settings_language_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = localeMenuExpanded,
                onExpandedChange = { localeMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedLocaleName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = localeMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = localeMenuExpanded,
                    onDismissRequest = { localeMenuExpanded = false }
                ) {
                    localeOptions.forEach { (tag, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setLocale(tag)
                                localeMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_date_format_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = dateFormatMenuExpanded,
                onExpandedChange = { dateFormatMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedDateFormatName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dateFormatMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = dateFormatMenuExpanded,
                    onDismissRequest = { dateFormatMenuExpanded = false }
                ) {
                    dateFormatOptions.forEach { (format, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setDateFormat(format)
                                dateFormatMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_currency_section),
                style = MaterialTheme.typography.titleMedium
            )

            ExposedDropdownMenuBox(
                expanded = currencyMenuExpanded,
                onExpandedChange = { currencyMenuExpanded = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = selectedCurrencyName,
                    onValueChange = {},
                    readOnly = true,
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = currencyMenuExpanded) },
                    modifier = Modifier
                        .menuAnchor(type = ExposedDropdownMenuAnchorType.PrimaryNotEditable, enabled = true)
                        .fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = currencyMenuExpanded,
                    onDismissRequest = { currencyMenuExpanded = false }
                ) {
                    currencyOptions.forEach { (code, displayName) ->
                        DropdownMenuItem(
                            text = { Text(displayName) },
                            onClick = {
                                settingsViewModel.setCurrency(code)
                                currencyMenuExpanded = false
                            },
                            contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding
                        )
                    }
                }
            }

            HorizontalDivider()

            Text(
                text = stringResource(R.string.settings_color_section),
                style = MaterialTheme.typography.titleMedium
            )

            FilterChip(
                selected = settings.colorSeed == null,
                onClick = { settingsViewModel.setColorSeed(null) },
                label = { Text(stringResource(R.string.settings_color_device)) },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                PREDEFINED_COLOR_INT_LIST.forEach { seed ->
                    val isSelected = settings.colorSeed == seed
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(Color(seed))
                            .then(
                                if (isSelected) Modifier.border(3.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                else Modifier.border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            .clickable { settingsViewModel.setColorSeed(seed) }
                    )
                }
            }

            HorizontalDivider()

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
                        value = backupUrlInput,
                        onValueChange = { newValue ->
                            backupUrlInput = newValue
                            settingsViewModel.setBackupAgentUrl(newValue)
                        },
                        label = { Text(stringResource(R.string.settings_backup_agent_url_label)) },
                        placeholder = { Text(stringResource(R.string.settings_backup_agent_url_placeholder)) },
                        isError = urlHasError,
                        supportingText = if (urlHasError) {
                            { Text(stringResource(R.string.settings_backup_url_error)) }
                        } else null,
                        trailingIcon = if (backupUrlInput.isNotEmpty()) {
                            {
                                IconButton(onClick = {
                                    backupUrlInput = ""
                                    settingsViewModel.setBackupAgentUrl("")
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
                        keyboardActions = KeyboardActions(onDone = {
                            settingsViewModel.setBackupAgentUrl(backupUrlInput)
                            focusManager.clearFocus()
                        }),
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )

                    Button(
                        onClick = { settingsViewModel.pingBackupAgent() },
                        enabled = urlIsValid && pingState !is PingState.Loading,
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
                        is PingState.Success -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = Color(0xFFE8F5E9),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_backup_ping_ok, state.timestamp),
                                    color = Color(0xFF2E7D32),
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        is PingState.Error -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    Icons.Default.Error,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = stringResource(R.string.settings_backup_ping_error, state.message),
                                    color = MaterialTheme.colorScheme.onErrorContainer,
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                        else -> Unit
                    }

                    HorizontalDivider()

                    Button(
                        onClick = { settingsViewModel.performBackup() },
                        enabled = urlIsValid && backupState !is BackupState.Progress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_backup_run))
                    }

                    androidx.compose.material3.OutlinedButton(
                        onClick = { showRestoreConfirmDialog = true },
                        enabled = urlIsValid && restoreState !is RestoreState.Progress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(stringResource(R.string.settings_restore_run))
                    }
                }
            }

            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}
