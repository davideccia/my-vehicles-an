package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import com.davideccia.myvehicles.R
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.preferences.AppSettingsDataStore
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.remote.DashboardStatsData
import com.davideccia.myvehicles.data.repository.BackupRepository
import com.davideccia.myvehicles.data.seedDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PingState {
    object Idle : PingState
    object Loading : PingState
    data class Success(val timestamp: String) : PingState
    data class Error(val message: String) : PingState
}

enum class BackupStepKey { PING, UPLOAD }
enum class RestoreStepKey { PING, IMPORT }

sealed interface BackupStepStatus {
    object Running : BackupStepStatus
    object Success : BackupStepStatus
    data class Error(val message: String) : BackupStepStatus
}

data class BackupStep(
    val key: BackupStepKey,
    val status: BackupStepStatus,
    val detail: String = ""
)

sealed interface BackupState {
    object Idle : BackupState
    data class Progress(
        val steps: List<BackupStep>,
        val isFinished: Boolean
    ) : BackupState
}

data class RestoreStep(
    val key: RestoreStepKey,
    val status: BackupStepStatus,
    val detail: String = ""
)

sealed interface RestoreState {
    object Idle : RestoreState
    data class Progress(
        val steps: List<RestoreStep>,
        val isFinished: Boolean
    ) : RestoreState
}

sealed interface DashboardStatsState {
    object Idle : DashboardStatsState
    object Loading : DashboardStatsState
    data class Success(val data: DashboardStatsData) : DashboardStatsState
    data class Error(val message: String) : DashboardStatsState
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val unknownError: String = application.getString(R.string.error_unknown)
    private val dataStore = AppSettingsDataStore(application)
    private val db = AppDatabase.getInstance(application)
    private val backupRepository = BackupRepository(
        context = application,
        db = db,
        vehicleDao = db.vehicleDao(),
        vehicleRefuelDao = db.vehicleRefuelDao(),
        vehicleServiceDao = db.vehicleServiceDao(),
        vehicleServiceTypeDao = db.vehicleServiceTypeDao(),
        vehicleServiceReminderDao = db.vehicleServiceReminderDao(),
        attachmentDao = db.attachmentDao()
    )

    val settings: StateFlow<AppSettings> = dataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    init {
        viewModelScope.launch {
            val saved = dataStore.settings.first()
            if (saved.locale.isEmpty()) {
                val lang = java.util.Locale.getDefault().language
                dataStore.setLocale(if (lang == "it") "it" else "en")
            }
        }
    }

    private val _pingState = MutableStateFlow<PingState>(PingState.Idle)
    val pingState: StateFlow<PingState> = _pingState.asStateFlow()

    private val _backupState = MutableStateFlow<BackupState>(BackupState.Idle)
    val backupState: StateFlow<BackupState> = _backupState.asStateFlow()

    private val _restoreState = MutableStateFlow<RestoreState>(RestoreState.Idle)
    val restoreState: StateFlow<RestoreState> = _restoreState.asStateFlow()

    private val _dashboardStatsState = MutableStateFlow<DashboardStatsState>(DashboardStatsState.Idle)
    val dashboardStatsState: StateFlow<DashboardStatsState> = _dashboardStatsState.asStateFlow()

    fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
    fun setColorSeed(seed: Int?) { viewModelScope.launch { dataStore.setColorSeed(seed) } }
    fun setDateFormat(format: String) { viewModelScope.launch { dataStore.setDateFormat(format) } }
    fun setCurrency(currency: String) { viewModelScope.launch { dataStore.setCurrency(currency) } }

    fun setBackupAgentUrl(url: String) {
        _pingState.value = PingState.Idle
        _backupState.value = BackupState.Idle
        _dashboardStatsState.value = DashboardStatsState.Idle
        viewModelScope.launch { dataStore.setBackupAgentUrl(url) }
    }

    fun setBackupApiKey(key: String) {
        _pingState.value = PingState.Idle
        _backupState.value = BackupState.Idle
        _restoreState.value = RestoreState.Idle
        _dashboardStatsState.value = DashboardStatsState.Idle
        viewModelScope.launch { dataStore.setBackupApiKey(key) }
    }

    fun resetPingState() {
        _pingState.value = PingState.Idle
    }

    fun resetBackupState() {
        _backupState.value = BackupState.Idle
    }

    fun resetRestoreState() {
        _restoreState.value = RestoreState.Idle
    }

    fun loadDashboardStats() {
        val url = settings.value.backupAgentUrl
        val apiKey = settings.value.backupApiKey
        if (url.isBlank()) return
        _dashboardStatsState.value = DashboardStatsState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            _dashboardStatsState.value = backupRepository.dashboardStats(url, apiKey).fold(
                onSuccess = { DashboardStatsState.Success(it.data) },
                onFailure = { DashboardStatsState.Error(it.message ?: unknownError) }
            )
        }
    }

    fun pingBackupAgent() {
        val url = settings.value.backupAgentUrl
        val apiKey = settings.value.backupApiKey
        if (url.isBlank()) return
        _pingState.value = PingState.Loading
        _dashboardStatsState.value = DashboardStatsState.Idle
        viewModelScope.launch(Dispatchers.IO) {
            backupRepository.ping(url, apiKey).fold(
                onSuccess = {
                    _pingState.value = PingState.Success(it.timestamp)
                    loadDashboardStats()
                },
                onFailure = {
                    _pingState.value = PingState.Error(it.message ?: unknownError)
                }
            )
        }
    }

    fun performBackup() {
        val url = settings.value.backupAgentUrl
        val apiKey = settings.value.backupApiKey
        if (url.isBlank()) return
        _backupState.value = BackupState.Progress(
            steps = listOf(BackupStep(BackupStepKey.PING, BackupStepStatus.Running)),
            isFinished = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            backupRepository.ping(url, apiKey).fold(
                onSuccess = {
                    _backupState.value = BackupState.Progress(
                        steps = listOf(
                            BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                            BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Running)
                        ),
                        isFinished = false
                    )
                    backupRepository.backup(url, apiKey).fold(
                        onSuccess = { result ->
                            _backupState.value = BackupState.Progress(
                                steps = listOf(
                                    BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                                    BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Success, result.upsertedCount.toString())
                                ),
                                isFinished = true
                            )
                            loadDashboardStats()
                        },
                        onFailure = { err ->
                            _backupState.value = BackupState.Progress(
                                steps = listOf(
                                    BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                                    BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Error(err.message ?: unknownError))
                                ),
                                isFinished = true
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _backupState.value = BackupState.Progress(
                        steps = listOf(
                            BackupStep(BackupStepKey.PING, BackupStepStatus.Error(err.message ?: "Server non raggiungibile"))
                        ),
                        isFinished = true
                    )
                }
            )
        }
    }

    fun performRestore() {
        val url = settings.value.backupAgentUrl
        val apiKey = settings.value.backupApiKey
        if (url.isBlank()) return
        _restoreState.value = RestoreState.Progress(
            steps = listOf(RestoreStep(RestoreStepKey.PING, BackupStepStatus.Running)),
            isFinished = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            backupRepository.ping(url, apiKey).fold(
                onSuccess = {
                    _restoreState.value = RestoreState.Progress(
                        steps = listOf(
                            RestoreStep(RestoreStepKey.PING, BackupStepStatus.Success),
                            RestoreStep(RestoreStepKey.IMPORT, BackupStepStatus.Running)
                        ),
                        isFinished = false
                    )
                    backupRepository.restore(url, apiKey).fold(
                        onSuccess = { count ->
                            _restoreState.value = RestoreState.Progress(
                                steps = listOf(
                                    RestoreStep(RestoreStepKey.PING, BackupStepStatus.Success),
                                    RestoreStep(RestoreStepKey.IMPORT, BackupStepStatus.Success, count.toString())
                                ),
                                isFinished = true
                            )
                        },
                        onFailure = { err ->
                            _restoreState.value = RestoreState.Progress(
                                steps = listOf(
                                    RestoreStep(RestoreStepKey.PING, BackupStepStatus.Success),
                                    RestoreStep(RestoreStepKey.IMPORT, BackupStepStatus.Error(err.message ?: unknownError))
                                ),
                                isFinished = true
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _restoreState.value = RestoreState.Progress(
                        steps = listOf(
                            RestoreStep(RestoreStepKey.PING, BackupStepStatus.Error(err.message ?: "Server non raggiungibile"))
                        ),
                        isFinished = true
                    )
                }
            )
        }
    }

    fun seedDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabase(AppDatabase.getInstance(getApplication()))
        }
    }
}
