package com.policysnap.app.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "policysnap_settings")

data class AppSettings(
    val sheetsWebhookUrl: String = "",
    val sheetTabName: String = "Customers",
    val autoSyncOnSave: Boolean = true,
    val lastSyncedAt: Long? = null
) {
    val isSheetConfigured: Boolean
        get() = sheetsWebhookUrl.trim().startsWith("https://")
}

class SettingsRepository(private val context: Context) {
    private object Keys {
        val WEBHOOK_URL = stringPreferencesKey("sheets_webhook_url")
        val TAB_NAME = stringPreferencesKey("sheet_tab_name")
        val AUTO_SYNC = booleanPreferencesKey("auto_sync_on_save")
        val LAST_SYNCED_AT = longPreferencesKey("last_synced_at")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            sheetsWebhookUrl = prefs[Keys.WEBHOOK_URL].orEmpty(),
            sheetTabName = prefs[Keys.TAB_NAME].orEmpty().ifBlank { "Customers" },
            autoSyncOnSave = prefs[Keys.AUTO_SYNC] ?: true,
            lastSyncedAt = prefs[Keys.LAST_SYNCED_AT]
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun saveSheetsConfig(url: String, tabName: String, autoSync: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[Keys.WEBHOOK_URL] = url.trim()
            prefs[Keys.TAB_NAME] = tabName.trim().ifBlank { "Customers" }
            prefs[Keys.AUTO_SYNC] = autoSync
        }
    }

    suspend fun updateLastSyncedAt(timestamp: Long) {
        context.dataStore.edit { prefs ->
            prefs[Keys.LAST_SYNCED_AT] = timestamp
        }
    }
}
