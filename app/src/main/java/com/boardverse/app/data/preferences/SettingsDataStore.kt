package com.boardverse.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.boardVerseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "boardverse_settings"
)

data class UserSettings(
    val soundEffectsEnabled: Boolean = true,
    val backgroundMusicEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val darkThemeEnabled: Boolean = false,
    val languageCode: String = "en", // "en" or "hi"
    val aiDelayMs: Int = 650 // 350 fast, 650 normal, 1050 relaxed
)

class SettingsDataStore(private val context: Context) {

    private object Keys {
        val SFX = booleanPreferencesKey("sfx_enabled")
        val MUSIC = booleanPreferencesKey("music_enabled")
        val VIBRATION = booleanPreferencesKey("vibration_enabled")
        val DARK_THEME = booleanPreferencesKey("dark_theme_enabled")
        val LANGUAGE = stringPreferencesKey("language_code")
        val AI_DELAY = intPreferencesKey("ai_delay_ms")
    }

    val settingsFlow: Flow<UserSettings> = context.boardVerseDataStore.data.map { prefs ->
        UserSettings(
            soundEffectsEnabled = prefs[Keys.SFX] ?: true,
            backgroundMusicEnabled = prefs[Keys.MUSIC] ?: false,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            darkThemeEnabled = prefs[Keys.DARK_THEME] ?: false,
            languageCode = prefs[Keys.LANGUAGE] ?: "en",
            aiDelayMs = prefs[Keys.AI_DELAY] ?: 650
        )
    }

    suspend fun setSoundEffects(enabled: Boolean) {
        context.boardVerseDataStore.edit { it[Keys.SFX] = enabled }
    }

    suspend fun setBackgroundMusic(enabled: Boolean) {
        context.boardVerseDataStore.edit { it[Keys.MUSIC] = enabled }
    }

    suspend fun setVibration(enabled: Boolean) {
        context.boardVerseDataStore.edit { it[Keys.VIBRATION] = enabled }
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.boardVerseDataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setLanguage(code: String) {
        context.boardVerseDataStore.edit { it[Keys.LANGUAGE] = code }
    }

    suspend fun setAiDelayMs(delayMs: Int) {
        context.boardVerseDataStore.edit { it[Keys.AI_DELAY] = delayMs }
    }
}
