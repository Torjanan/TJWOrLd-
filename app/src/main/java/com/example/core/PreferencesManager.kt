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
 * Persists client UI preferences locally via DataStore strictly scoped per Firebase UID
 * so switching Gmail accounts never leaks settings or theme state between accounts.
 */
class PreferencesManager(private val context: Context) {
    private fun darkModeKey(uid: String) = booleanPreferencesKey("${uid}_dark_mode")
    private fun notificationsKey(uid: String) = booleanPreferencesKey("${uid}_notifications_enabled")
    private fun languageKey(uid: String) = stringPreferencesKey("${uid}_language")
    private fun turnRelayOnlyKey(uid: String) = booleanPreferencesKey("${uid}_turn_relay_only_test")

    private val defaultLanguageKey = stringPreferencesKey("default_language")

    val preferences: Flow<LocalAppPreferences> = context.tjDataStore.data.map { prefs ->
        LocalAppPreferences(
            language = prefs[defaultLanguageKey] ?: "English"
        )
    }

    fun preferencesFor(uid: String): Flow<LocalAppPreferences> = context.tjDataStore.data.map { prefs ->
        LocalAppPreferences(
            darkMode = prefs[darkModeKey(uid)] ?: false,
            notificationsEnabled = prefs[notificationsKey(uid)] ?: true,
            language = prefs[languageKey(uid)] ?: "English",
            turnRelayOnlyTest = prefs[turnRelayOnlyKey(uid)] ?: false
        )
    }

    suspend fun setDarkMode(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[darkModeKey(uid)] = enabled }
    }

    suspend fun setNotificationsEnabled(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[notificationsKey(uid)] = enabled }
    }

    suspend fun setLanguage(uid: String, language: String) {
        context.tjDataStore.edit {
            it[languageKey(uid)] = language
            it[defaultLanguageKey] = language
        }
    }

    suspend fun setTurnRelayOnlyTest(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[turnRelayOnlyKey(uid)] = enabled }
    }

    suspend fun syncFromPrivateAccount(
        uid: String,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        language: String
    ) {
        context.tjDataStore.edit { prefs ->
            prefs[darkModeKey(uid)] = darkMode
            prefs[notificationsKey(uid)] = notificationsEnabled
            if (language.isNotBlank()) {
                prefs[languageKey(uid)] = language
            }
        }
    }
}
