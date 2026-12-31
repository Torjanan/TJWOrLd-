package com.torjanan.tjchatt.data.repository

import android.util.Log
import com.torjanan.tjchatt.BuildConfig
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.net.URLEncoder
import java.util.Calendar
import java.util.TimeZone
import java.util.UUID
import java.util.concurrent.TimeUnit

/** One feedback document (top-level `feedback` collection). */
data class FeedbackItem(
    val id: String = "",
    val authorId: String = "",
    val authorName: String = "",
    val authorEmail: String = "",
    val category: String = "general",
    val text: String = "",
    val status: String = "new",
    val day: String = "",
    val createdAt: Timestamp? = null
)

/** One admin inbox page; [lastDocument] is the startAfter cursor. */
data class FeedbackPage(
    val items: List<FeedbackItem>,
    val lastDocument: DocumentSnapshot?,
    /** True when the page came back full, so older feedback may exist. */
    val hasMore: Boolean
)

/**
 * Pure feedback rules shared by the UI, the repository and unit tests.
 * firestore.rules enforces the same caps server-side; these checks only
 * give the user a clear message before the write is attempted.
 */
object FeedbackLogic {
    /** Abdul's admin inbox. Only this verified account can read feedback. */
    const val ADMIN_EMAIL = "bazygrbazigar@gmail.com"
    const val MAX_TEXT_CHARS = 2000
    const val MIN_TEXT_CHARS = 3
    const val MAX_PER_DAY = 5
    const val MAX_NAME_CHARS = 80
    const val MAX_EMAIL_CHARS = 160

    val CATEGORIES = listOf("bug", "idea", "ai", "general")

    fun categoryLabel(category: String): String = when (category) {
        "bug" -> "Bug / Masla"
        "idea" -> "Naya Idea"
        "ai" -> "TJ AI"
        else -> "General"
    }

    fun isAdminEmail(email: String?): Boolean =
        email?.trim()?.lowercase() == ADMIN_EMAIL

    /** Returns a user-facing error, or null when the text may be sent. */
    fun validateText(raw: String): String? {
        val text = raw.trim()
        return when {
            text.length < MIN_TEXT_CHARS -> "Thora sa likho pehle — feedback khali nahi ja sakta."
            text.length > MAX_TEXT_CHARS ->
                "Feedback zyada lamba hai (max $MAX_TEXT_CHARS characters)."
            else -> null
        }
    }

    fun normalizedCategory(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in CATEGORIES } ?: "general"

    /**
     * UTC day key "yyyy-MM-dd". Rules build the same string from
     * request.time (UTC), so the daily counter cannot be reset by
     * faking a day value or changing the phone clock/timezone.
     */
    fun utcDayKey(epochMs: Long): String {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochMs
        }
        val year = cal.get(Calendar.YEAR)
        val month = cal.get(Calendar.MONTH) + 1
        val day = cal.get(Calendar.DAY_OF_MONTH)
        fun pad(value: Int) = if (value < 10) "0$value" else value.toString()
        return "$year-${pad(month)}-${pad(day)}"
    }

    fun remainingToday(countToday: Long): Int =
        (MAX_PER_DAY - countToday).coerceIn(0L, MAX_PER_DAY.toLong()).toInt()

    /** A full page means older feedback may exist beyond the cursor. */
    fun pageHasMore(fetchedCount: Int, pageSize: Int): Boolean =
        pageSize > 0 && fetchedCount >= pageSize

    /** Append a fetched page, de-duplicated by id, order preserved. */
    fun mergePages(
        existing: List<FeedbackItem>,
        next: List<FeedbackItem>
    ): List<FeedbackItem> {
        if (next.isEmpty()) return existing
        val seen = existing.mapTo(HashSet()) { it.id }
        return existing + next.filter { it.id.isBlank() || seen.add(it.id) }
    }

    /** Local removal after a successful admin delete. */
    fun withoutItem(items: List<FeedbackItem>, feedbackId: String): List<FeedbackItem> =
        items.filterNot { it.id == feedbackId }

    /** Local status change after a successful admin triage update. */
    fun withStatus(
        items: List<FeedbackItem>,
        feedbackId: String,
        status: String
    ): List<FeedbackItem> = items.map {
        if (it.id == feedbackId) it.copy(status = status) else it
    }

    /** mailto fallback (no secret, no server): user's own mail app sends it. */
    fun mailtoUri(category: String, text: String): String {
        val subject = URLEncoder.encode(
            "TJ CHATT Feedback (${categoryLabel(normalizedCategory(category))})",
            "UTF-8"
        ).replace("+", "%20")
        val body = URLEncoder.encode(text.trim().take(MAX_TEXT_CHARS), "UTF-8")
            .replace("+", "%20")
        return "mailto:$ADMIN_EMAIL?subject=$subject&body=$body"
    }
}

class FeedbackLimitException(message: String) : IllegalStateException(message)

/**
 * TJ AI Feedback assistant backend — deliberately separate from the TJ
 * AI chat path (AiAssistantRepository / XkiroAiClient are untouched).
 *
 * Flow: signed-in user writes one `feedback/{id}` doc plus a bump of
 * `feedback_limits/{uid}` in a single Firestore transaction. Rules cap
 * it at [FeedbackLogic.MAX_PER_DAY] per UTC day, cap the text length,
 * and only let the author or Abdul's admin email read it back. After
 * the doc lands, the Worker `/feedback` route is pinged best-effort so
 * it can push-notify Abdul when FEEDBACK_ADMIN_UID is configured there;
 * if the route is not deployed yet the feedback is still safely stored
 * and visible in the in-app admin list. Email is never sent from the
 * app/Worker without a secret — the UI offers a mailto fallback.
 */
class FeedbackRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val endpointProvider: () -> String = { BuildConfig.TURN_CREDENTIALS_ENDPOINT }
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            // Redirect lock: 307/308 par body (prompt/feedback/
            // signed upload) ajnabi host ko replay na ho; 3xx
            // fail-closed hai, asal route redirect par nahi chalta.
            .followRedirects(false)
            .followSslRedirects(false)
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(10, TimeUnit.SECONDS)
            .callTimeout(12, TimeUnit.SECONDS)
            .build()
    }

    fun currentUserEmail(): String? = auth.currentUser?.email

    fun isCurrentUserAdmin(): Boolean =
        FeedbackLogic.isAdminEmail(auth.currentUser?.email) &&
            auth.currentUser?.isEmailVerified == true

    /** How many feedback docs the signed-in user already sent today (UTC). */
    suspend fun sentTodayCount(): Int {
        val uid = auth.currentUser?.uid ?: return 0
        val snap = db.collection("feedback_limits").document(uid).get().await()
        if (!snap.exists()) return 0
        val day = snap.getString("day").orEmpty()
        if (day != FeedbackLogic.utcDayKey(System.currentTimeMillis())) return 0
        return (snap.getLong("count") ?: 0L).toInt()
    }

    /**
     * Submits feedback. Returns the new doc id. Throws
     * [FeedbackLimitException] when today's quota is used up.
     */
    suspend fun submitFeedback(category: String, rawText: String): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Feedback ke liye pehle login karo.")
        FeedbackLogic.validateText(rawText)?.let { throw IllegalArgumentException(it) }
        val text = rawText.trim()
        val cleanCategory = FeedbackLogic.normalizedCategory(category)
        val day = FeedbackLogic.utcDayKey(System.currentTimeMillis())
        val limitRef = db.collection("feedback_limits").document(user.uid)

        val profileName = runCatching {
            db.collection("public_profiles").document(user.uid).get().await()
                .getString("displayName").orEmpty()
        }.getOrDefault("")
        // Rules bind authorName to the real public_profiles displayName;
        // a Google-name fallback would always be denied. Fail clearly.
        if (profileName.isBlank()) {
            throw IllegalStateException(
                "Profile load nahi hua, feedback nahi gaya. App dobara khol kar try karo."
            )
        }
        val authorName = profileName.take(FeedbackLogic.MAX_NAME_CHARS)
        if (user.email.orEmpty().length > FeedbackLogic.MAX_EMAIL_CHARS) {
            throw IllegalStateException("Email bohat lamba hai, feedback nahi gaya.")
        }

        val feedbackId = db.runTransaction { tx ->
            val limitSnap = tx.get(limitRef)
            val sameDay = limitSnap.exists() && limitSnap.getString("day") == day
            val countToday = if (sameDay) (limitSnap.getLong("count") ?: 0L) else 0L
            if (countToday >= FeedbackLogic.MAX_PER_DAY) {
                throw FeedbackLimitException(
                    "Aaj ke ${FeedbackLogic.MAX_PER_DAY} feedback ho gaye hain. Kal phir bhejna."
                )
            }
            tx.set(
                limitRef,
                mapOf(
                    "userId" to user.uid,
                    "day" to day,
                    "count" to countToday + 1,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val feedbackId = "fb_${user.uid}_${day}_${countToday + 1}"
            val feedbackRef = db.collection("feedback").document(feedbackId)
            tx.set(
                feedbackRef,
                mapOf(
                    "authorId" to user.uid,
                    "authorName" to authorName,
                    "authorEmail" to user.email.orEmpty(),
                    "category" to cleanCategory,
                    "text" to text,
                    "status" to "new",
                    "day" to day,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            feedbackId
        }.await()

        notifyWorker(feedbackId, cleanCategory)
        return feedbackId
    }

    /**
     * Admin-only inbox page, newest first. Cursor pagination with
     * startAfter([after]) so feedback older than the first page is
     * reachable instead of silently capped. Rules deny this list
     * for everyone except the verified admin email.
     */
    suspend fun loadAdminFeedbackPage(
        limit: Long = PageSizes.FEEDBACK_ADMIN_PAGE.toLong(),
        after: DocumentSnapshot? = null
    ): FeedbackPage {
        val pageSize = limit.coerceIn(1L, 200L)
        var query = db.collection("feedback")
            .orderBy("createdAt", Query.Direction.DESCENDING)
        if (after != null) query = query.startAfter(after)
        val snap = query.limit(pageSize).get().await()
        return FeedbackPage(
            items = snap.documents.map { doc ->
                FeedbackItem(
                    id = doc.id,
                    authorId = doc.getString("authorId").orEmpty(),
                    authorName = doc.getString("authorName").orEmpty(),
                    authorEmail = doc.getString("authorEmail").orEmpty(),
                    category = doc.getString("category").orEmpty(),
                    text = doc.getString("text").orEmpty(),
                    status = doc.getString("status").orEmpty().ifBlank { "new" },
                    day = doc.getString("day").orEmpty(),
                    createdAt = doc.getTimestamp("createdAt")
                )
            },
            lastDocument = snap.documents.lastOrNull(),
            hasMore = FeedbackLogic.pageHasMore(snap.size(), pageSize.toInt())
        )
    }

    /** Admin-only status change ("new" / "read" / "done"). */
    suspend fun updateStatus(feedbackId: String, status: String) {
        require(status in setOf("new", "read", "done")) { "Unknown feedback status" }
        db.collection("feedback").document(feedbackId)
            .update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }

    /**
     * Admin-only delete (inbox cleanup). firestore.rules already
     * allows delete for the author or the verified admin email; the
     * client guard keeps this entry point admin-only so a normal
     * user can never reach it from the app. Irreversible — the UI
     * confirms first.
     */
    suspend fun deleteFeedback(feedbackId: String) {
        require(feedbackId.isNotBlank()) { "Missing feedback id" }
        check(isCurrentUserAdmin()) { "Sirf admin feedback delete kar sakta hai." }
        db.collection("feedback").document(feedbackId).delete().await()
    }

    /**
     * Best-effort Worker ping (POST /feedback). Never fails the submit:
     * the Firestore doc is the source of truth, the Worker only adds a
     * push notification to Abdul when it is configured to do so.
     */
    private suspend fun notifyWorker(feedbackId: String, category: String) {
        try {
            val user = auth.currentUser ?: return
            val base = CloudinaryUploadClient.deriveWorkerBaseUrl(endpointProvider())
            if (base.isEmpty()) return
            val token = user.getIdToken(false).await()?.token
                ?.takeIf { it.isNotBlank() } ?: return
            val payload = JSONObject()
                .put("feedbackId", feedbackId)
                .put("category", category)
                .toString()
            val request = Request.Builder()
                .url("$base/feedback")
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .header("Authorization", "Bearer $token")
                .header("Accept", "application/json")
                .build()
            withContext(Dispatchers.IO) {
                httpClient.newCall(request).execute().use { response ->
                    Log.d(TAG, "feedback notify -> HTTP ${response.code}")
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            Log.d(TAG, "feedback notify skipped: ${e.message}")
        }
    }

    companion object {
        private const val TAG = "FeedbackRepository"
    }
}
