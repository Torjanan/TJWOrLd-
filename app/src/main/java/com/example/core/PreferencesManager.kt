package com.example.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.tjDataStore by preferencesDataStore(name = "tj_chatt_prefs")

data class LocalAppPreferences(
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = "English",
    val turnRelayOnlyTest: Boolean = false
)

/**
 * Persists client UI preferences locally via DataStore for offline instant startup.
 */
class PreferencesManager(private val context: Context) {
    private val darkModeKey = booleanPreferencesKey("dark_mode")
    private val notificationsKey = booleanPreferencesKey("notifications_enabled")
    private val languageKey = stringPreferencesKey("language")
    private val turnRelayOnlyKey = booleanPreferencesKey("turn_relay_only_test")

    val preferences: Flow<LocalAppPreferences> = context.tjDataStore.data.map { prefs ->
        LocalAppPreferences(
            darkMode = prefs[darkModeKey] ?: false,
            notificationsEnabled = prefs[notificationsKey] ?: true,
            language = prefs[languageKey] ?: "English",
            turnRelayOnlyTest = prefs[turnRelayOnlyKey] ?: false
        )
    }

    suspend fun setDarkMode(enabled: Boolean) {
        context.tjDataStore.edit { it[darkModeKey] = enabled }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.tjDataStore.edit { it[notificationsKey] = enabled }
    }

    suspend fun setLanguage(language: String) {
        context.tjDataStore.edit { it[languageKey] = language }
    }

    suspend fun setTurnRelayOnlyTest(enabled: Boolean) {
        context.tjDataStore.edit { it[turnRelayOnlyKey] = enabled }
    }
}
