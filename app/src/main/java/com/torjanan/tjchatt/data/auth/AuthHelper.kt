package com.torjanan.tjchatt.data.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.util.Log
import androidx.credentials.ClearCredentialStateRequest
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import com.torjanan.tjchatt.R
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.Companion.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.security.MessageDigest
import java.security.SecureRandom

private const val TAG = "Auth"

/**
 * Google ID-token nonce lock: every sign-in attempt (auto, button,
 * account-delete reauth) mints a fresh random raw nonce. Google gets
 * only its SHA-256 hash via setNonce, Firebase gets the raw nonce, so
 * a leaked ID token cannot be replayed in a later attempt (the token
 * is bound to this one attempt's nonce).
 */
internal object GoogleNonce {
    fun newRawNonce(): String {
        val bytes = ByteArray(32)
        SecureRandom().nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashedNonce(rawNonce: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(rawNonce.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Observes Firebase Authentication state reactively as a cold Flow.
 */
fun FirebaseAuth.authStateFlow(): Flow<FirebaseUser?> = callbackFlow {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    awaitClose { removeAuthStateListener(listener) }
}

/**
 * Attempts silent Google Sign-In on startup using GetGoogleIdOption (one option per request).
 */
fun attemptAutoSignIn(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onUnauthenticated: () -> Unit,
    scope: CoroutineScope
) {
    if (Firebase.auth.currentUser != null) {
        onAuthSuccess()
        return
    }
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Throwable) {
        onUnauthenticated()
        return
    }
    val rawNonce = GoogleNonce.newRawNonce()
    val googleIdOption = GetGoogleIdOption.Builder()
        .setFilterByAuthorizedAccounts(true)
        .setServerClientId(clientId)
        .setAutoSelectEnabled(true)
        .setNonce(GoogleNonce.hashedNonce(rawNonce))
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(googleIdOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, rawNonce)).await()
                onAuthSuccess()
            } else {
                onUnauthenticated()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Throwable) {
            onUnauthenticated()
        }
    }
}

/**
 * Launches interactive Google Sign-In using GetSignInWithGoogleOption (one option per request).
 */
fun onGoogleSignInClicked(
    context: Context,
    credentialManager: CredentialManager,
    onAuthSuccess: () -> Unit,
    onAuthError: (String) -> Unit,
    scope: CoroutineScope,
    onAuthCancelled: () -> Unit = {}
) {
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Throwable) {
        onAuthError("Google Sign-In configuration missing: default_web_client_id not found")
        return
    }
    val rawNonce = GoogleNonce.newRawNonce()
    val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId)
        .setNonce(GoogleNonce.hashedNonce(rawNonce))
        .build()
    val request = GetCredentialRequest.Builder()
        .addCredentialOption(signInOption)
        .build()
    scope.launch {
        try {
            val activityContext = context.findActivity() ?: context
            val cred = credentialManager.getCredential(activityContext, request).credential
            if (cred is CustomCredential && cred.type == TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
                Firebase.auth.signInWithCredential(GoogleAuthProvider.getCredential(token, rawNonce)).await()
                onAuthSuccess()
            } else {
                onAuthError("Unexpected credential type received.")
            }
        } catch (e: GetCredentialCancellationException) {
            Log.w(TAG, "Google Sign-In flow cancelled or dismissed: ${e.message}", e)
            onAuthCancelled()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.e(TAG, "Google Sign-In failed", e)
            onAuthError(e.localizedMessage ?: "Sign in failed. Please try again.")
        }
    }
}

/**
 * Clears Credential Manager state and signs out of Firebase safely without hanging on offline writes.
 */
fun signOut(
    credentialManager: CredentialManager,
    scope: CoroutineScope,
    onBeforeFirebaseSignOut: suspend () -> Unit = {},
    onSignOutComplete: suspend () -> Unit = {}
) {
    scope.launch {
        withContext(NonCancellable) {
            try {
                withTimeoutOrNull(1800L) {
                    onBeforeFirebaseSignOut()
                }
                withTimeoutOrNull(1500L) {
                    credentialManager.clearCredentialState(ClearCredentialStateRequest())
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Failed during sign-out cleanup: ${e.message}")
            } finally {
                try {
                    Firebase.auth.signOut()
                } catch (e: Throwable) {
                    Log.w(TAG, "Firebase signOut error: ${e.message}")
                }
                try {
                    onSignOutComplete()
                } catch (e: Throwable) {
                    Log.w(TAG, "Post sign-out cleanup error: ${e.message}")
                }
            }
        }
    }
}

/**
 * Recent-login proof for account deletion: interactive Google
 * sign-in again, then Firebase reauthenticate. The uid must stay
 * exactly the same — choosing a different Google account fails
 * here and nothing is deleted.
 */
suspend fun reauthenticateWithGoogle(
    context: Context,
    credentialManager: CredentialManager
): Result<Unit> {
    val currentUser = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Pehle login karo."))
    val uidBefore = currentUser.uid
    val clientId = try {
        context.getString(R.string.default_web_client_id)
    } catch (_: Throwable) {
        return Result.failure(
            IllegalStateException("Google Sign-In configuration missing hai.")
        )
    }
    return try {
        val rawNonce = GoogleNonce.newRawNonce()
        val signInOption = GetSignInWithGoogleOption.Builder(serverClientId = clientId)
            .setNonce(GoogleNonce.hashedNonce(rawNonce))
            .build()
        val request = GetCredentialRequest.Builder()
            .addCredentialOption(signInOption)
            .build()
        val activityContext = context.findActivity() ?: context
        val cred = credentialManager.getCredential(activityContext, request).credential
        if (cred !is CustomCredential || cred.type != TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
            return Result.failure(IllegalStateException("Google account verify nahi hua."))
        }
        val token = GoogleIdTokenCredential.createFrom(cred.data).idToken
        currentUser.reauthenticate(GoogleAuthProvider.getCredential(token, rawNonce)).await()
        if (Firebase.auth.currentUser?.uid != uidBefore) {
            Result.failure(
                IllegalStateException(
                    "Ye dusra Google account hai. Wahi account chuno jis se login ho."
                )
            )
        } else {
            Result.success(Unit)
        }
    } catch (e: GetCredentialCancellationException) {
        Result.failure(IllegalStateException("Google sign-in cancel ho gaya. Kuch delete nahi hua."))
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Log.e(TAG, "Reauthenticate failed", e)
        Result.failure(
            IllegalStateException(
                "Google sign-in verify nahi hua. Wahi account chuno jis se login ho, " +
                    "phir dobara try karo. Kuch delete nahi hua."
            )
        )
    }
}
