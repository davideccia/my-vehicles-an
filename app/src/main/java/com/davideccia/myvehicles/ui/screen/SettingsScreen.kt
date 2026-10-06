package com.davideccia.myvehicles.ui.screen

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.viewmodel.compose.viewModel
import com.davideccia.myvehicles.BuildConfig
import com.davideccia.myvehicles.R
import com.davideccia.myvehicles.ui.component.LabeledDropdown
import com.davideccia.myvehicles.ui.component.SectionTitle
import com.davideccia.myvehicles.ui.component.SettingsGroup
import com.davideccia.myvehicles.ui.component.StatusStepUi
import com.davideccia.myvehicles.ui.theme.Defaults
import com.davideccia.myvehicles.ui.dialog.RestoreConfirmDialog
import com.davideccia.myvehicles.ui.dialog.SeedConfirmDialog
import com.davideccia.myvehicles.ui.dialog.StepProgressDialog
import com.davideccia.myvehicles.ui.section.BackupSection
import com.davideccia.myvehicles.ui.section.ColorSeedSection
import com.davideccia.myvehicles.ui.viewmodel.BackupState
import com.davideccia.myvehicles.ui.viewmodel.BackupStepKey
import com.davideccia.myvehicles.ui.viewmodel.RestoreState
import com.davideccia.myvehicles.ui.viewmodel.RestoreStepKey
import com.davideccia.myvehicles.ui.viewmodel.SettingsViewModel
import com.davideccia.myvehicles.data.local.DB_SCHEMA_VERSION
import com.davideccia.myvehicles.util.isValidUrl

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(settingsViewModel: SettingsViewModel = viewModel()) {
    val settings by settingsViewModel.settings.collectAsState()
    val pingState by settingsViewModel.pingState.collectAsState()
    val backupState by settingsViewModel.backupState.collectAsState()
    val restoreState by settingsViewModel.restoreState.collectAsState()
    val dashboardStatsState by settingsViewModel.dashboardStatsState.collectAsState()

    var titleTapCount by remember { mutableStateOf(0) }
    var showSeedDialog by remember { mutableStateOf(false) }
    var showRestoreConfirmDialog by remember { mutableStateOf(false) }
    var backupUrlInput by remember { mutableStateOf("") }
    var backupApiKeyInput by remember { mutableStateOf("") }

    LaunchedEffect(settings.backupAgentUrl) {
        backupUrlInput = settings.backupAgentUrl
    }
    LaunchedEffect(settings.backupApiKey) {
        backupApiKeyInput = settings.backupApiKey
    }

    val urlIsValid = isValidUrl(backupUrlInput)
    val urlHasError = backupUrlInput.isNotBlank() && !urlIsValid
    val apiKeyHasError = backupApiKeyInput.isBlank()

    val localeOptions = listOf("it" to "Italiano", "en" to "English")
    val selectedLocaleName = localeOptions.firstOrNull { it.first == settings.locale }?.second
        ?: localeOptions.first().second

    val dateFormatOptions = listOf(
        "d/m/Y" to stringResource(R.string.settings_date_format_dmy),
        "Y-m-d" to stringResource(R.string.settings_date_format_ymd),
    )
    val selectedDateFormatName = dateFormatOptions.firstOrNull { it.first == settings.dateFormat }?.second
        ?: dateFormatOptions.first().second

    val currencyOptions = listOf("EUR" to "€ (EUR)", "USD" to "$ (USD)")
    val selectedCurrencyName = currencyOptions.firstOrNull { it.first == settings.currency }?.second
        ?: currencyOptions.first().second

    if (showSeedDialog) {
        SeedConfirmDialog(
            onConfirm = {
                settingsViewModel.seedDatabase()
                showSeedDialog = false
            },
            onDismiss = { showSeedDialog = false },
        )
    }

    if (showRestoreConfirmDialog) {
        RestoreConfirmDialog(
            onConfirm = {
                settingsViewModel.performRestore()
                showRestoreConfirmDialog = false
            },
            onDismiss = { showRestoreConfirmDialog = false },
        )
    }

    if (backupState is BackupState.Progress) {
        val state = backupState as BackupState.Progress
        StepProgressDialog(
            title = stringResource(R.string.settings_backup_dialog_title),
            steps = state.steps.map { step ->
                StatusStepUi(
                    label = when (step.key) {
                        BackupStepKey.PING -> stringResource(R.string.settings_backup_step_ping)
                        BackupStepKey.UPLOAD -> stringResource(R.string.settings_backup_step_upload)
                    },
                    detail = when (step.key) {
                        BackupStepKey.UPLOAD -> if (step.detail.isNotEmpty())
                            stringResource(R.string.settings_backup_step_upload_ok, step.detail.toIntOrNull() ?: 0)
                        else ""
                        else -> step.detail
                    },
                    status = step.status,
                )
            },
            isFinished = state.isFinished,
            onDismiss = { settingsViewModel.resetBackupState() },
        )
    }

    if (restoreState is RestoreState.Progress) {
        val state = restoreState as RestoreState.Progress
        StepProgressDialog(
            title = stringResource(R.string.settings_restore_dialog_title),
            steps = state.steps.map { step ->
                StatusStepUi(
                    label = when (step.key) {
                        RestoreStepKey.PING -> stringResource(R.string.settings_restore_step_ping)
                        RestoreStepKey.IMPORT -> stringResource(R.string.settings_restore_step_import)
                    },
                    detail = when (step.key) {
                        RestoreStepKey.IMPORT -> if (step.detail.isNotEmpty())
                            stringResource(R.string.settings_restore_step_import_ok, step.detail.toIntOrNull() ?: 0)
                        else ""
                        else -> step.detail
                    },
                    status = step.status,
                )
            },
            isFinished = state.isFinished,
            onDismiss = { settingsViewModel.resetRestoreState() },
        )
    }

    // Pinned keeps the bar in place and only applies the M3 scrolled tonal tint; enterAlways
    // would hide the bar on scroll, which is a behaviour change nobody asked for.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior(rememberTopAppBarState())

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                scrollBehavior = scrollBehavior,
                title = {
                    Text(
                        text = stringResource(R.string.nav_settings),
                        // A hidden 5-tap gesture, not a control: clickable would announce
                        // the title to TalkBack as an unnamed button and claim a tap target.
                        modifier = Modifier.pointerInput(Unit) {
                            detectTapGestures {
                                titleTapCount++
                                if (titleTapCount >= 5) {
                                    showSeedDialog = true
                                    titleTapCount = 0
                                }
                            }
                        }
                    )
                }
            )
        },
        // enableEdgeToEdge() stops the window resizing for the keyboard, so the form has to
        // make room for it itself.
        modifier = Modifier
            .nestedScroll(scrollBehavior.nestedScrollConnection)
            .imePadding()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(innerPadding)
                .padding(horizontal = Defaults.ContentPadding, vertical = Defaults.ContentPadding),
            verticalArrangement = Arrangement.spacedBy(Defaults.ContentPadding)
        ) {
            SettingsGroup(title = stringResource(R.string.settings_language_section)) {
                LabeledDropdown(
                    selectedLabel = selectedLocaleName,
                    options = localeOptions,
                    onSelected = settingsViewModel::setLocale,
                    modifier = Modifier.fillMaxWidth().padding(Defaults.ItemSpacing),
                )
            }

            SettingsGroup(title = stringResource(R.string.settings_date_format_section)) {
                LabeledDropdown(
                    selectedLabel = selectedDateFormatName,
                    options = dateFormatOptions,
                    onSelected = settingsViewModel::setDateFormat,
                    modifier = Modifier.fillMaxWidth().padding(Defaults.ItemSpacing),
                )
            }

            SettingsGroup(title = stringResource(R.string.settings_currency_section)) {
                LabeledDropdown(
                    selectedLabel = selectedCurrencyName,
                    options = currencyOptions,
                    onSelected = settingsViewModel::setCurrency,
                    modifier = Modifier.fillMaxWidth().padding(Defaults.ItemSpacing),
                )
            }

            SectionTitle(stringResource(R.string.settings_color_section))
            ColorSeedSection(
                colorSeed = settings.colorSeed,
                onColorSeedSelected = settingsViewModel::setColorSeed,
            )

            BackupSection(
                urlInput = backupUrlInput,
                urlIsValid = urlIsValid,
                urlHasError = urlHasError,
                apiKeyInput = backupApiKeyInput,
                apiKeyHasError = apiKeyHasError,
                pingState = pingState,
                backupState = backupState,
                restoreState = restoreState,
                dashboardStatsState = dashboardStatsState,
                onUrlChange = { newValue ->
                    backupUrlInput = newValue
                    settingsViewModel.setBackupAgentUrl(newValue)
                },
                onClearUrl = {
                    backupUrlInput = ""
                    settingsViewModel.setBackupAgentUrl("")
                },
                onApiKeyChange = { newValue ->
                    backupApiKeyInput = newValue
                    settingsViewModel.setBackupApiKey(newValue)
                },
                onClearApiKey = {
                    backupApiKeyInput = ""
                    settingsViewModel.setBackupApiKey("")
                },
                onPing = settingsViewModel::pingBackupAgent,
                onBackup = settingsViewModel::performBackup,
                onRestoreRequested = { showRestoreConfirmDialog = true },
                onReloadDashboardStats = settingsViewModel::loadDashboardStats,
            )

            Text(
                text = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME, DB_SCHEMA_VERSION),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        }
    }
}
