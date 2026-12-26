package com.torjanan.tjchatt.core

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.tjDataStore by preferencesDataStore(name = "tj_chatt_prefs")

data class LocalAppPreferences(
    // Creamy light is the default everywhere (matches the server-side
    // PrivateAccount default false). A stored user choice always wins;
    // only the no-choice default changed, so no flash between the two.
    val darkMode: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: String = "English",
    val turnRelayOnlyTest: Boolean = false,
    val universeLiteMode: Boolean = false,
    val savedPostIds: Set<String> = emptySet()
)

/**
 * Persists client UI preferences locally via DataStore strictly scoped per Firebase UID
 * so switching Gmail accounts never leaks settings, bookmarks, or theme state between accounts.
 */
class PreferencesManager(private val context: Context) {
    private fun darkModeKey(uid: String) = booleanPreferencesKey("${uid}_dark_mode")
    private fun creamyDefaultKey(uid: String) = booleanPreferencesKey("${uid}_creamy_default_v2")
    private fun notificationsKey(uid: String) = booleanPreferencesKey("${uid}_notifications_enabled")
    private fun languageKey(uid: String) = stringPreferencesKey("${uid}_language")
    private fun turnRelayOnlyKey(uid: String) = booleanPreferencesKey("${uid}_turn_relay_only_test")
    private fun universeLiteKey(uid: String) = booleanPreferencesKey("${uid}_universe_lite_mode")
    private fun savedPostsKey(uid: String) = stringSetPreferencesKey("${uid}_saved_post_ids")

    private val defaultLanguageKey = stringPreferencesKey("default_language")

    val preferences: Flow<LocalAppPreferences> = context.tjDataStore.data.map { prefs ->
        LocalAppPreferences(
            darkMode = false,
            language = prefs[defaultLanguageKey] ?: "English"
        )
    }

    fun preferencesFor(uid: String): Flow<LocalAppPreferences> = context.tjDataStore.data.map { prefs ->
        LocalAppPreferences(
            // One-time reset: old builds stored dark=true as default, so
            // existing users were stuck dark. Creamy opens first; dark
            // only when the user chooses it after this reset.
            darkMode = if (prefs[creamyDefaultKey(uid)] == true) prefs[darkModeKey(uid)] ?: false else false,
            notificationsEnabled = prefs[notificationsKey(uid)] ?: true,
            language = prefs[languageKey(uid)] ?: "English",
            turnRelayOnlyTest = prefs[turnRelayOnlyKey(uid)] ?: false,
            universeLiteMode = prefs[universeLiteKey(uid)] ?: false,
            savedPostIds = prefs[savedPostsKey(uid)] ?: emptySet()
        )
    }

    suspend fun isNotificationsEnabledNow(uid: String): Boolean = try {
        context.tjDataStore.data.first()[notificationsKey(uid)] ?: true
    } catch (_: Throwable) {
        true
    }

    suspend fun setDarkMode(uid: String, enabled: Boolean) {
        context.tjDataStore.edit {
            it[darkModeKey(uid)] = enabled
            it[creamyDefaultKey(uid)] = true
        }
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

    suspend fun setUniverseLiteMode(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[universeLiteKey(uid)] = enabled }
    }

    suspend fun toggleSavedPost(uid: String, postId: String): Boolean {
        var nowSaved = false
        context.tjDataStore.edit { prefs ->
            val current = prefs[savedPostsKey(uid)] ?: emptySet()
            val updated = if (current.contains(postId)) {
                nowSaved = false
                current - postId
            } else {
                nowSaved = true
                current + postId
            }
            prefs[savedPostsKey(uid)] = updated
        }
        return nowSaved
    }

    suspend fun syncFromPrivateAccount(
        uid: String,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        language: String
    ) {
        context.tjDataStore.edit { prefs ->
            // Server may still hold the old dark default; do not let it
            // override the creamy reset until the user chooses dark here.
            if (prefs[creamyDefaultKey(uid)] == true) {
                prefs[darkModeKey(uid)] = darkMode
            } else {
                prefs[darkModeKey(uid)] = false
                prefs[creamyDefaultKey(uid)] = true
            }
            prefs[notificationsKey(uid)] = notificationsEnabled
            if (language.isNotBlank()) {
                prefs[languageKey(uid)] = language
            }
        }
    }
}
