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
        } catch (e: androidx.credentials.exceptions.NoCredentialException) {
            Log.d(TAG, "No authorized credential available for silent sign-in: ${e.message}")
            onUnauthenticated()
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
        } catch (e: androidx.credentials.exceptions.NoCredentialException) {
            Log.w(TAG, "No Google credential available on device: ${e.message}", e)
            onAuthError("No Google account found on this device. Please add one and try again.")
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
    } catch (e: androidx.credentials.exceptions.NoCredentialException) {
        Log.w(TAG, "No Google credential available during reauthentication: ${e.message}", e)
        Result.failure(IllegalStateException("Is device par koi Google account nahi mila."))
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

/** Email/password auth (Abdul 2026-12-31): create, login, forgot, reauth. */
internal object EmailAuthValidation {
    private val emailPattern = Regex("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$")
    fun emailError(email: String): String? =
        if (emailPattern.matches(email.trim())) null else "Sahi email likho."
    fun passwordError(password: String): String? = when {
        password.length < 8 -> "Password kam se kam 8 harf ka ho."
        password.none { it.isLetter() } -> "Password mein harf lazmi hai."
        password.none { it.isDigit() } -> "Password mein number lazmi hai."
        else -> null
    }
    /** Ek jaisa jawab: account hai ya nahi, pata na chale. */
    const val RESET_SENT_MESSAGE =
        "Agar is email par account hai to reset link bhej diya gaya hai. Inbox check karo."
    fun friendlyError(error: Throwable): String {
        val msg = error.message.orEmpty()
        return when {
            "TOO_MANY_ATTEMPTS" in msg || "too-many-requests" in msg ->
                "Bohat zyada koshish ho gayi. Thori dair baad dobara try karo."
            "OPERATION_NOT_ALLOWED" in msg || "operation-not-allowed" in msg ->
                "Email login abhi on nahi hai. Google se login karo."
            "EMAIL_EXISTS" in msg || "email-already-in-use" in msg ->
                "Is email par account pehle se hai. Login karo ya Forgot password use karo."
            "INVALID_LOGIN_CREDENTIALS" in msg || "wrong-password" in msg ||
                "user-not-found" in msg || "invalid-credential" in msg ->
                "Email ya password ghalat hai."
            "WEAK_PASSWORD" in msg || "weak-password" in msg ->
                "Password kamzor hai. 8+ harf aur number rakho."
            "network" in msg.lowercase() -> "Internet check karke dobara try karo."
            else -> "Login nahi hua. Dobara try karo."
        }
    }
}

/** Desired naam/handle jo profile create par asal flow istemal karega. */
object PendingProfileIdentity {
    private const val PREFS = "pending_profile_identity"
    fun save(context: Context, uid: String, name: String, handle: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("${uid}_name", name).putString("${uid}_handle", handle).apply()
    }
    fun read(context: Context, uid: String): Pair<String?, String?> {
        val p = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        return p.getString("${uid}_name", null) to p.getString("${uid}_handle", null)
    }
}

suspend fun createAccountWithEmail(
    context: Context, name: String, handle: String, email: String, password: String
): Result<Unit> = try {
    val result = Firebase.auth.createUserWithEmailAndPassword(email.trim(), password).await()
    val user = result.user ?: throw IllegalStateException("Account nahi bana.")
    PendingProfileIdentity.save(context, user.uid, name.trim(), handle)
    try {
        user.updateProfile(
            com.google.firebase.auth.UserProfileChangeRequest.Builder()
                .setDisplayName(name.trim()).build()
        ).await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Log.w(TAG, "Email signup display name update failed: ${e.javaClass.simpleName}")
    }
    try {
        user.sendEmailVerification().await()
    } catch (e: CancellationException) {
        throw e
    } catch (e: Throwable) {
        Log.w(TAG, "Email verification dispatch failed: ${e.javaClass.simpleName}")
    }
    Result.success(Unit)
} catch (e: CancellationException) { throw e }
catch (e: Throwable) { Result.failure(IllegalStateException(EmailAuthValidation.friendlyError(e))) }

suspend fun signInWithEmail(email: String, password: String): Result<Unit> = try {
    Firebase.auth.signInWithEmailAndPassword(email.trim(), password).await()
    Result.success(Unit)
} catch (e: CancellationException) { throw e }
catch (e: Throwable) { Result.failure(IllegalStateException(EmailAuthValidation.friendlyError(e))) }

suspend fun sendPasswordReset(email: String): Result<String> = try {
    Firebase.auth.sendPasswordResetEmail(email.trim()).await()
    Result.success(EmailAuthValidation.RESET_SENT_MESSAGE)
} catch (e: CancellationException) { throw e }
catch (_: Throwable) {
    // Jawab hamesha ek jaisa — account hai ya nahi, pata na chale.
    Result.success(EmailAuthValidation.RESET_SENT_MESSAGE)
}

suspend fun resendEmailVerification(): Result<Unit> = try {
    val user = Firebase.auth.currentUser ?: throw IllegalStateException("Pehle login karo.")
    user.sendEmailVerification().await(); Result.success(Unit)
} catch (e: CancellationException) { throw e }
catch (e: Throwable) { Result.failure(IllegalStateException(EmailAuthValidation.friendlyError(e))) }

/** Account delete reauth email/password par bhi (Google wala rasta waisa hi). */
suspend fun reauthenticateWithEmail(password: String): Result<Unit> {
    val user = Firebase.auth.currentUser
        ?: return Result.failure(IllegalStateException("Pehle login karo."))
    val email = user.email
        ?: return Result.failure(IllegalStateException("Is account par email nahi hai."))
    val uidBefore = user.uid
    return try {
        user.reauthenticate(
            com.google.firebase.auth.EmailAuthProvider.getCredential(email, password)
        ).await()
        if (Firebase.auth.currentUser?.uid != uidBefore)
            Result.failure(IllegalStateException("Account badal gaya. Kuch delete nahi hua."))
        else Result.success(Unit)
    } catch (e: CancellationException) { throw e }
    catch (e: Throwable) {
        Result.failure(IllegalStateException(EmailAuthValidation.friendlyError(e) + " Kuch delete nahi hua."))
    }
}
