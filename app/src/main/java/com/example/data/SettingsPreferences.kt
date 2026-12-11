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

enum class AppLanguage(val code: String) {
  MARATHI("mr"),
  HINDI("hi"),
  ENGLISH("en");

  companion object {
    fun fromCode(code: String?): AppLanguage =
      entries.firstOrNull { it.code == code } ?: MARATHI
  }
}

enum class VoiceGender(val code: String) {
  FEMALE("female"),
  MALE("male");

  companion object {
    fun fromCode(code: String?): VoiceGender =
      entries.firstOrNull { it.code == code } ?: FEMALE
  }
}

enum class AppThemeMode(val code: String) {
  SYSTEM("system"),
  LIGHT("light"),
  DARK("dark");

  companion object {
    fun fromCode(code: String?): AppThemeMode =
      entries.firstOrNull { it.code == code } ?: SYSTEM
  }
}

data class SyncSettings(
  val userName: String = "",
  val sheetWebAppUrl: String = "",
  val lastSyncMillis: Long = 0L,
  val lastSyncStatus: String = "",
  val autoSyncEnabled: Boolean = true,
  val language: AppLanguage = AppLanguage.MARATHI,
  val voiceGender: VoiceGender = VoiceGender.FEMALE,
  val preferredVoiceName: String = "",
  val themeMode: AppThemeMode = AppThemeMode.SYSTEM,
)

class SettingsPreferences(private val context: Context) {

  private object Keys {
    val USER_NAME = stringPreferencesKey("user_name")
    val SHEET_WEB_APP_URL = stringPreferencesKey("sheet_web_app_url")
    val LAST_SYNC_MILLIS = longPreferencesKey("last_sync_millis")
    val LAST_SYNC_STATUS = stringPreferencesKey("last_sync_status")
    val AUTO_SYNC_ENABLED = booleanPreferencesKey("auto_sync_enabled")
    val APP_LANGUAGE = stringPreferencesKey("app_language")
    val VOICE_GENDER = stringPreferencesKey("voice_gender")
    val PREFERRED_VOICE_NAME = stringPreferencesKey("preferred_voice_name")
    val THEME_MODE = stringPreferencesKey("theme_mode")
  }

  val settingsFlow: Flow<SyncSettings> =
    context.dataStore.data.map { prefs ->
      SyncSettings(
        userName = prefs[Keys.USER_NAME] ?: "",
        sheetWebAppUrl = prefs[Keys.SHEET_WEB_APP_URL] ?: "",
        lastSyncMillis = prefs[Keys.LAST_SYNC_MILLIS] ?: 0L,
        lastSyncStatus = prefs[Keys.LAST_SYNC_STATUS] ?: "",
        autoSyncEnabled = prefs[Keys.AUTO_SYNC_ENABLED] ?: true,
        language = AppLanguage.fromCode(prefs[Keys.APP_LANGUAGE]),
        voiceGender = VoiceGender.fromCode(prefs[Keys.VOICE_GENDER]),
        preferredVoiceName = prefs[Keys.PREFERRED_VOICE_NAME] ?: "",
        themeMode = AppThemeMode.fromCode(prefs[Keys.THEME_MODE]),
      )
    }

  suspend fun getCurrentSettings(): SyncSettings = settingsFlow.first()

  suspend fun saveUserName(name: String) {
    context.dataStore.edit { prefs -> prefs[Keys.USER_NAME] = name.trim() }
  }

  suspend fun saveSheetWebAppUrl(url: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SHEET_WEB_APP_URL] = url.trim()
      if (url.isBlank()) {
        prefs[Keys.LAST_SYNC_STATUS] = ""
      }
    }
  }

  suspend fun setAutoSyncEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.AUTO_SYNC_ENABLED] = enabled }
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { prefs -> prefs[Keys.APP_LANGUAGE] = language.code }
  }

  suspend fun setVoicePreference(gender: VoiceGender, preferredVoiceName: String = "") {
    context.dataStore.edit { prefs ->
      prefs[Keys.VOICE_GENDER] = gender.code
      prefs[Keys.PREFERRED_VOICE_NAME] = preferredVoiceName.trim()
    }
  }

  suspend fun setThemeMode(themeMode: AppThemeMode) {
    context.dataStore.edit { prefs -> prefs[Keys.THEME_MODE] = themeMode.code }
  }

  suspend fun saveSyncResult(timestampMillis: Long, statusMessage: String) {
    context.dataStore.edit { prefs ->
      prefs[Keys.LAST_SYNC_MILLIS] = timestampMillis
      prefs[Keys.LAST_SYNC_STATUS] = statusMessage
    }
  }
}
