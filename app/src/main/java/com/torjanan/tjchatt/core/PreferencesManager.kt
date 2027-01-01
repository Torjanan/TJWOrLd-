package com.torjanan.tjchatt.core

import android.content.Context
import com.torjanan.tjchatt.ui.theme.Creamy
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
    val hideLockscreenPreview: Boolean = true,
    val hideOnlineStatus: Boolean = false,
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
    fun pendingProfileIdentity(uid: String): Pair<String?, String?> =
        com.torjanan.tjchatt.data.auth.PendingProfileIdentity.read(context, uid)
    private fun darkModeKey(uid: String) = booleanPreferencesKey("${uid}_dark_mode")
    private fun creamyDefaultKey(uid: String) = booleanPreferencesKey("${uid}_creamy_default_v2")
    private fun notificationsKey(uid: String) = booleanPreferencesKey("${uid}_notifications_enabled")
    private fun hideLockscreenKey(uid: String) = booleanPreferencesKey("${uid}_hide_lockscreen_preview")
    private fun hideOnlineKey(uid: String) = booleanPreferencesKey("${uid}_hide_online_status")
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
            hideLockscreenPreview = prefs[hideLockscreenKey(uid)] ?: true,
            hideOnlineStatus = prefs[hideOnlineKey(uid)] ?: false,
            language = prefs[languageKey(uid)] ?: "English",
            turnRelayOnlyTest = prefs[turnRelayOnlyKey(uid)] ?: false,
            universeLiteMode = prefs[universeLiteKey(uid)] ?: false,
            savedPostIds = prefs[savedPostsKey(uid)] ?: emptySet()
        )
    }

    suspend fun isNotificationsEnabledNow(uid: String): Boolean {
        // Fast synchronous mirror first: the FCM service must not block
        // on DataStore (runBlocking there risks ANR / dropped pushes).
        notificationsEnabledMirror(uid)?.let { return it }
        return try {
            val enabled = context.tjDataStore.data.first()[notificationsKey(uid)] ?: true
            mirrorNotificationsEnabled(uid, enabled)
            enabled
        } catch (_: Throwable) {
            true
        }
    }

    /** Mirrored toggle for synchronous readers (FCM service), or null
     *  when never mirrored yet (caller falls back to DataStore once). */
    fun notificationsEnabledMirror(uid: String): Boolean? = try {
        val prefs = context.getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
        val key = "notifications_enabled_$uid"
        if (prefs.contains(key)) prefs.getBoolean(key, true) else null
    } catch (_: Throwable) {
        null
    }

    private fun mirrorNotificationsEnabled(uid: String, enabled: Boolean) {
        try {
            context.getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
                .edit().putBoolean("notifications_enabled_$uid", enabled).apply()
        } catch (_: Throwable) {
        }
    }

    suspend fun setDarkMode(uid: String, enabled: Boolean) {
        context.tjDataStore.edit {
            it[darkModeKey(uid)] = enabled
            it[creamyDefaultKey(uid)] = true
        }
    }

    suspend fun setNotificationsEnabled(uid: String, enabled: Boolean) {
        mirrorNotificationsEnabled(uid, enabled)
        context.tjDataStore.edit { it[notificationsKey(uid)] = enabled }
    }

    suspend fun setHideLockscreenPreview(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[hideLockscreenKey(uid)] = enabled }
        // Mirror for TjNotificationHelper (synchronous, may run in FCM service).
        context.getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
            .edit().putBoolean("hide_lockscreen_preview", enabled).apply()
    }

    suspend fun setHideOnlineStatus(uid: String, enabled: Boolean) {
        context.tjDataStore.edit { it[hideOnlineKey(uid)] = enabled }
    }

    suspend fun setLanguage(uid: String, language: String) {
        // Mirror for notification/service code (synchronous readers).
        context.getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
            .edit().putString("ui_language", language).apply()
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

    /**
     * Returns true when the creamy reset overrode a server-side dark=true,
     * so the caller can push darkMode=false back to the server. The reset
     * flag is deliberately NOT set here: it is only set when the user
     * personally toggles dark mode on this device (setDarkMode). Setting
     * it during sync (the old behaviour) meant the still-dark server value
     * was applied on the next cold start and the app went dark again
     * after exactly one creamy launch.
     */
    suspend fun syncFromPrivateAccount(
        uid: String,
        darkMode: Boolean,
        notificationsEnabled: Boolean,
        language: String
    ): Boolean {
        var resetApplied = false
        context.tjDataStore.edit { prefs ->
            val resolved = resolveSyncedDarkMode(
                serverDarkMode = darkMode,
                userChoseThemeOnDevice = prefs[creamyDefaultKey(uid)] == true
            )
            prefs[darkModeKey(uid)] = resolved.darkMode
            resetApplied = resolved.resetApplied
            prefs[notificationsKey(uid)] = notificationsEnabled
            if (language.isNotBlank()) {
                prefs[languageKey(uid)] = language
                context.getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
                    .edit().putString("ui_language", language).apply()
            }
        }
        return resetApplied
    }
}

data class SyncedDarkMode(val darkMode: Boolean, val resetApplied: Boolean)

/**
 * Creamy-reset rule for server sync: until the user personally chooses a
 * theme on this device, the app opens creamy and a stale server-side
 * dark=true (old-build default) is overridden and reported for push-back.
 * Once the user has chosen, the server value (which their toggle wrote)
 * is honoured as-is, warm dark included.
 */
fun resolveSyncedDarkMode(serverDarkMode: Boolean, userChoseThemeOnDevice: Boolean): SyncedDarkMode =
    if (userChoseThemeOnDevice) {
        SyncedDarkMode(darkMode = serverDarkMode, resetApplied = false)
    } else {
        SyncedDarkMode(darkMode = false, resetApplied = serverDarkMode)
    }
