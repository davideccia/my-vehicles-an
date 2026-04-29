package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import android.icu.util.TimeUnit
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.preferences.AppSettingsDataStore
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.repository.BackupRepository
import com.davideccia.myvehicles.data.seedDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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

sealed interface BackupState {
    object Idle : BackupState
    object Loading : BackupState
    data class Success(val upsertedCount: Int) : BackupState
    data class Error(val message: String) : BackupState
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
        _backupState.value = BackupState.Loading
        viewModelScope.launch(Dispatchers.IO) {
            backupRepository.ping(url).fold(
                onSuccess = {
                    delay(java.util.concurrent.TimeUnit.MINUTES.toMillis(2))
                    _backupState.value = backupRepository.backup(url).fold(
                        onSuccess = { BackupState.Success(it.upsertedCount) },
                        onFailure = { BackupState.Error(it.message ?: "Errore sconosciuto") }
                    )
                },
                onFailure = { _backupState.value = BackupState.Error(it.message ?: "Server non raggiungibile") }
            )
        }
    }

    fun seedDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabase(AppDatabase.getInstance(getApplication()))
        }
    }
}
