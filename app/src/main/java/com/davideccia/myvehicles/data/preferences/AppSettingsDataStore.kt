package com.davideccia.myvehicles.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.davideccia.myvehicles.data.AppSettings
import com.davideccia.myvehicles.data.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsDataStore(private val context: Context) {
    private object Keys {
        val LOCALE = stringPreferencesKey("locale_key")
        val THEME_MODE = stringPreferencesKey("theme_mode_key")
        val BACKUP_AGENT_URL = stringPreferencesKey("backup_agent_url_key")
        val BACKUP_API_KEY = stringPreferencesKey("backup_api_key_key")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            locale = prefs[Keys.LOCALE] ?: "",
            themeMode = ThemeMode.entries.firstOrNull { it.name == prefs[Keys.THEME_MODE] } ?: ThemeMode.SYSTEM,
            backupAgentUrl = prefs[Keys.BACKUP_AGENT_URL] ?: "",
            backupApiKey = prefs[Keys.BACKUP_API_KEY] ?: ""
        )
    }

    suspend fun setLocale(tag: String) {
        context.settingsDataStore.edit { it[Keys.LOCALE] = tag }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.settingsDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setBackupAgentUrl(url: String) {
        context.settingsDataStore.edit { it[Keys.BACKUP_AGENT_URL] = url }
    }

    suspend fun setBackupApiKey(key: String) {
        context.settingsDataStore.edit { it[Keys.BACKUP_API_KEY] = key }
    }
}
