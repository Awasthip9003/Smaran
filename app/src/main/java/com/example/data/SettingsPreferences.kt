package com.example.data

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

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "smaran_prefs")

data class SyncSettings(
  val sheetWebAppUrl: String = "",
  val lastSyncMillis: Long = 0L,
  val lastSyncStatus: String = "Not configured",
  val autoSyncEnabled: Boolean = true,
)

class SettingsPreferences(private val context: Context) {

  private object Keys {
    val SHEET_WEB_APP_URL = stringPreferencesKey("sheet_web_app_url")
    val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
    val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
  }

  val settingsFlow: Flow<SyncSettings> =
    context.dataStore.data.map { prefs ->
      SyncSettings(
        sheetWebAppUrl = prefs[Keys.SHEET_WEB_APP_URL] ?: "",
        lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
        lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "Not configured",
        autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
      )
    }

  suspend fun getCurrentSettings(): SyncSettings = settingsFlow.first()

  suspend fun saveSheetWebAppUrl(url: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SHEET_WEB_APP_URL] = url.trim()
      if (url.isBlank()) {
        prefs[Keys.LAST_SYNC_STATUS] = "Not configured"
      }
    }
  }

  suspend fun setAutoSyncEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.AUTO_SYNC_ENABLED] = enabled }
  }

  suspend fun saveSyncResult(timestampMillis: Long, statusMessage: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_SYNC_MILLIS] = timestampMillis
      prefs[Keys.LAST_SYNC_STATUS] = statusMessage
    }
  }
}
