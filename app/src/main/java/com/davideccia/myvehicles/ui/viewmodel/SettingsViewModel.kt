package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.preferences.AppSettingsDataStore
import com.davideccia.myvehicles.data.local.AppDatabase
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

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = AppSettingsDataStore(application)
    private val db = AppDatabase.getInstance(application)
    private val backupRepository = BackupRepository(
        vehicleDao = db.vehicleDao(),
        vehicleRefuelDao = db.vehicleRefuelDao(),
        vehicleServiceDao = db.vehicleServiceDao(),
        vehicleServiceTypeDao = db.vehicleServiceTypeDao(),
        vehicleServiceReminderDao = db.vehicleServiceReminderDao()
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

    fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
    fun setColorSeed(seed: Int?) { viewModelScope.launch { dataStore.setColorSeed(seed) } }
    fun setDateFormat(format: String) { viewModelScope.launch { dataStore.setDateFormat(format) } }
    fun setCurrency(currency: String) { viewModelScope.launch { dataStore.setCurrency(currency) } }

    fun setBackupAgentUrl(url: String) {
        _pingState.value = PingState.Idle
        _backupState.value = BackupState.Idle
        viewModelScope.launch { dataStore.setBackupAgentUrl(url) }
    }

    fun resetPingState() {
        _pingState.value = PingState.Idle
    }

    fun resetBackupState() {
        _backupState.value = BackupState.Idle
    }

    fun pingBackupAgent() {
        val url = settings.value.backupAgentUrl
        if (url.isBlank()) return
        _pingState.value = PingState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            _pingState.value = backupRepository.ping(url).fold(
                onSuccess = { PingState.Success(it.timestamp) },
                onFailure = { PingState.Error(it.message ?: "Errore sconosciuto") }
            )
        }
    }

    fun performBackup() {
        val url = settings.value.backupAgentUrl
        if (url.isBlank()) return
        _backupState.value = BackupState.Progress(
            steps = listOf(BackupStep(BackupStepKey.PING, BackupStepStatus.Running)),
            isFinished = false
        )
        viewModelScope.launch(Dispatchers.IO) {
            backupRepository.ping(url).fold(
                onSuccess = {
                    _backupState.value = BackupState.Progress(
                        steps = listOf(
                            BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                            BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Running)
                        ),
                        isFinished = false
                    )
                    backupRepository.backup(url).fold(
                        onSuccess = { result ->
                            _backupState.value = BackupState.Progress(
                                steps = listOf(
                                    BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                                    BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Success, result.upsertedCount.toString())
                                ),
                                isFinished = true
                            )
                        },
                        onFailure = { err ->
                            _backupState.value = BackupState.Progress(
                                steps = listOf(
                                    BackupStep(BackupStepKey.PING, BackupStepStatus.Success),
                                    BackupStep(BackupStepKey.UPLOAD, BackupStepStatus.Error(err.message ?: "Errore sconosciuto"))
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

    fun seedDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabase(AppDatabase.getInstance(getApplication()))
        }
    }
}
