package com.torjanan.tjchatt.core

import android.content.Context
import android.content.Intent
import android.util.Log
import com.torjanan.tjchatt.BuildConfig
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.recaptcha.RecaptchaAppCheckProviderFactory
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private const val TAG = "AppCheckInit"
private const val DEBUG_TOKEN_EXTRA = "FIREBASE_APPCHECK_DEBUG_TOKEN"
private const val DEBUG_STORE_PREFIX = "com.google.firebase.appcheck.debug.store."
private const val DEBUG_SECRET_KEY = "com.google.firebase.appcheck.debug.DEBUG_SECRET"
private const val RECAPTCHA_SITE_KEY_RES = "recaptcha_site_key"
private const val FORCE_REFRESH_COOLDOWN_MS = 10_000L

@Volatile
private var appCheckFactoryInstalled: Boolean = false

data class AppCheckDiagnostic(
    val isDebugBuild: Boolean,
    val providerName: String,
    val tokenVerified: Boolean,
    val debugTokenUuid: String?,
    val firebaseProjectId: String,
    val firebaseAppId: String,
    val statusMessage: String
)

/**
 * Returns (projectId, applicationId) from the active FirebaseApp options.
 */
fun getFirebaseAppIdentity(context: Context): Pair<String, String> {
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val options = FirebaseApp.getInstance().options
        Pair(
            options.projectId.orEmpty().ifBlank { "unknown" },
            options.applicationId.orEmpty().ifBlank { "unknown" }
        )
    } catch (_: Throwable) {
        Pair("unknown", "unknown")
    }
}

/**
 * Configures Firebase App Check before Compose UI or Firebase requests run.
 * Uses synchronous .commit() in debug builds so the debug secret is persisted
 * before DebugAppCheckProviderFactory initializes.
 */
fun configureAppCheck(context: Context, intent: Intent?) {
    try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }

        if (BuildConfig.DEBUG) {
            val debugToken = intent?.getStringExtra(DEBUG_TOKEN_EXTRA)
            if (!debugToken.isNullOrEmpty()) {
                val persistenceKey = FirebaseApp.getInstance().persistenceKey
                val prefs = context.getSharedPreferences(
                    "$DEBUG_STORE_PREFIX$persistenceKey",
                    Context.MODE_PRIVATE
                )
                prefs.edit()
                    .putString(DEBUG_SECRET_KEY, debugToken)
                    .commit()
                Log.d(TAG, "App Check debug secret configured successfully.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckFactoryInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            } else if (!appCheckFactoryInstalled) {
                Log.w(TAG, "No debug token found in Intent extra; SDK will use/generate local device debug UUID.")
                FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                    DebugAppCheckProviderFactory.getInstance()
                )
                appCheckFactoryInstalled = true
                Log.d(TAG, "DebugAppCheckProviderFactory installed.")
            }
        } else if (!appCheckFactoryInstalled) {
            val resId = context.resources.getIdentifier(
                RECAPTCHA_SITE_KEY_RES,
                "string",
                context.packageName
            )
            if (resId != 0) {
                val siteKey = context.getString(resId)
                if (siteKey.isNotBlank()) {
                    FirebaseAppCheck.getInstance().installAppCheckProviderFactory(
                        RecaptchaAppCheckProviderFactory.getInstance(siteKey)
                    )
                    appCheckFactoryInstalled = true
                    Log.d(TAG, "RecaptchaAppCheckProviderFactory installed.")
                } else {
                    Log.e(TAG, "recaptcha_site_key resource string is blank.")
                }
            } else {
                Log.e(TAG, "recaptcha_site_key string resource not found in package.")
            }
        }
    } catch (e: Throwable) {
        Log.e(TAG, "Failed to initialize Firebase App Check", e)
    }
}

/**
 * Reads the device-local App Check debug secret UUID ONLY in debug builds so testers
 * on physical phones can register their device in Firebase Console without USB Logcat.
 */
fun getLocalAppCheckDebugTokenOrNull(context: Context): String? {
    if (!BuildConfig.DEBUG) return null
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val persistenceKey = FirebaseApp.getInstance().persistenceKey
        val prefs = context.getSharedPreferences(
            "$DEBUG_STORE_PREFIX$persistenceKey",
            Context.MODE_PRIVATE
        )
        prefs.getString(DEBUG_SECRET_KEY, null)?.takeIf { it.isNotBlank() }
    } catch (_: Throwable) {
        null
    }
}

@Volatile
private var lastForceRefreshMs: Long = Long.MIN_VALUE

/**
 * Verifies live Firebase App Check attestation without triggering rate-limit loops.
 */
suspend fun diagnoseAppCheck(
    context: Context,
    forceRefresh: Boolean = false
): AppCheckDiagnostic {
    val provider = if (BuildConfig.DEBUG) "DebugAppCheckProvider" else "reCAPTCHA Enterprise"
    val (projectId, appId) = getFirebaseAppIdentity(context)
    return try {
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val cooldownPassed = lastForceRefreshMs == Long.MIN_VALUE ||
            (now - lastForceRefreshMs) > FORCE_REFRESH_COOLDOWN_MS
        val shouldForce = if (forceRefresh && cooldownPassed) {
            lastForceRefreshMs = now
            true
        } else {
            false
        }
        val tokenResult = kotlinx.coroutines.withTimeout(12_000L) {
            FirebaseAppCheck.getInstance().getAppCheckToken(shouldForce).await()
        }
        val verified = tokenResult.token.isNotBlank()
        val localSecret = getLocalAppCheckDebugTokenOrNull(context)
        AppCheckDiagnostic(
            isDebugBuild = BuildConfig.DEBUG,
            providerName = provider,
            tokenVerified = verified,
            debugTokenUuid = localSecret,
            firebaseProjectId = projectId,
            firebaseAppId = appId,
            statusMessage = if (verified) {
                "App Check attestation verified ($provider)."
            } else {
                "App Check returned an empty token."
            }
        )
    } catch (e: CancellationException) {
        if (e is kotlinx.coroutines.TimeoutCancellationException) {
            val localSecret = getLocalAppCheckDebugTokenOrNull(context)
            AppCheckDiagnostic(
                isDebugBuild = BuildConfig.DEBUG,
                providerName = provider,
                tokenVerified = false,
                debugTokenUuid = localSecret,
                firebaseProjectId = projectId,
                firebaseAppId = appId,
                statusMessage = "App Check token request timed out. Check network connection and try again."
            )
        } else {
            throw e
        }
    } catch (e: Throwable) {
        val localSecret = getLocalAppCheckDebugTokenOrNull(context)
        val raw = e.localizedMessage ?: e.javaClass.simpleName
        val hint = if (raw.contains("too many attempts", ignoreCase = true)) {
            "App Check temporarily rate-limited token exchange. Wait 1 minute and ensure this device's debug token is registered under Project $projectId (App ID $appId)."
        } else if (BuildConfig.DEBUG) {
            "Register this Device Debug Token in Firebase Console ($projectId -> App Check -> Apps -> $appId -> Manage debug tokens), then tap Verify Token or Retry."
        } else {
            "Verify SHA-256 certificate & recaptcha_site_key in Firebase Console -> App Check ($projectId)."
        }
        AppCheckDiagnostic(
            isDebugBuild = BuildConfig.DEBUG,
            providerName = provider,
            tokenVerified = false,
            debugTokenUuid = localSecret,
            firebaseProjectId = projectId,
            firebaseAppId = appId,
            statusMessage = "$raw $hint"
        )
    }
}
