package com.davideccia.myvehicles.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.davideccia.myvehicles.data.AppSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(name = "app_settings")

class AppSettingsDataStore(private val context: Context) {
    private object Keys {
        val LOCALE = stringPreferencesKey("locale_key")
        val COLOR_SEED = intPreferencesKey("color_seed_key")
        val DATE_FORMAT = stringPreferencesKey("date_format_key")
        val CURRENCY = stringPreferencesKey("currency_key")
        val BACKUP_AGENT_URL = stringPreferencesKey("backup_agent_url_key")
        val BACKUP_API_KEY = stringPreferencesKey("backup_api_key_key")
    }

    val settings: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        AppSettings(
            locale = prefs[Keys.LOCALE] ?: "",
            colorSeed = prefs[Keys.COLOR_SEED],
            dateFormat = prefs[Keys.DATE_FORMAT] ?: "d/m/Y",
            currency = prefs[Keys.CURRENCY] ?: "EUR",
            backupAgentUrl = prefs[Keys.BACKUP_AGENT_URL] ?: "",
            backupApiKey = prefs[Keys.BACKUP_API_KEY] ?: ""
        )
    }

    suspend fun setLocale(tag: String) {
        context.settingsDataStore.edit { it[Keys.LOCALE] = tag }
    }

    suspend fun setColorSeed(seed: Int?) {
        context.settingsDataStore.edit {
            if (seed != null) it[Keys.COLOR_SEED] = seed
            else it.remove(Keys.COLOR_SEED)
        }
    }

    suspend fun setDateFormat(format: String) {
        context.settingsDataStore.edit { it[Keys.DATE_FORMAT] = format }
    }

    suspend fun setCurrency(currency: String) {
        context.settingsDataStore.edit { it[Keys.CURRENCY] = currency }
    }

    suspend fun setBackupAgentUrl(url: String) {
        context.settingsDataStore.edit { it[Keys.BACKUP_AGENT_URL] = url }
    }

    suspend fun setBackupApiKey(key: String) {
        context.settingsDataStore.edit { it[Keys.BACKUP_API_KEY] = key }
    }
}
