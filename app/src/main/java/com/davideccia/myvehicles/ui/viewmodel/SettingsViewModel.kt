package com.davideccia.myvehicles.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.preferences.AppSettingsDataStore
import com.davideccia.myvehicles.data.local.AppDatabase
import com.davideccia.myvehicles.data.seedDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    private val dataStore = AppSettingsDataStore(application)

    val settings: StateFlow<AppSettings> = dataStore.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    fun setLocale(tag: String) { viewModelScope.launch { dataStore.setLocale(tag) } }
    fun setColorSeed(seed: Int?) { viewModelScope.launch { dataStore.setColorSeed(seed) } }
    fun setDateFormat(format: String) { viewModelScope.launch { dataStore.setDateFormat(format) } }
    fun setCurrency(currency: String) { viewModelScope.launch { dataStore.setCurrency(currency) } }

    fun seedDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            seedDatabase(AppDatabase.getInstance(getApplication()))
        }
    }
}
