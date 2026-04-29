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
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface PingState {
    object Idle : PingState
    object Loading : PingState
    data class Success(val timestamp: String) : PingState
    data class Error(val message: String) : PingState
}

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = AppSettingsDataStore(application)
    private val backupRepository = BackupRepository()

    val settings: StateFlow<AppSettings> = dataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    private val _pingState = MutableStateFlow<PingState>(PingState.Idle)
    val pingState: StateFlow<PingState> = _pingState.asStateFlow()

    fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
    fun setColorSeed(seed: Int?) { viewModelScope.launch { dataStore.setColorSeed(seed) } }
    fun setDateFormat(format: String) { viewModelScope.launch { dataStore.setDateFormat(format) } }
    fun setCurrency(currency: String) { viewModelScope.launch { dataStore.setCurrency(currency) } }

    fun setBackupAgentUrl(url: String) {
        _pingState.value = PingState.Idle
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

    fun seedDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabase(AppDatabase.getInstance(getApplication()))
        }
    }
}
