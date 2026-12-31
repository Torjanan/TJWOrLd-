package com.torjanan.tjchatt.data.repository

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

/**
 * Content/user reports (post, video, reel, story, comment, profile).
 *
 * Same safety shape as the LIVE report + feedback inbox:
 * - deterministic id `rep_<type>_<targetId>_<reporterUid>`, so one
 *   reporter can never flood the same content with repeat reports;
 * - firestore.rules binds reportedUserId to the content's real author
 *   and requires the reporter to be able to view the content
 *   (framing lock — a modified client cannot frame an innocent user
 *   or report private content it cannot see);
 * - a daily cap ([ReportLogic.MAX_PER_DAY]) in `report_limits/{uid}`,
 *   bumped in the same transaction and tied to the exact report id,
 *   so one counter step cannot mint many reports;
 * - only the reporter or Abdul's verified admin email can read a
 *   report back; the admin triages status in the feedback inbox.
 */
data class ReportTarget(
    /** post | video | reel | story | comment | user */
    val targetType: String,
    /** Content id, comment id, or reported uid for a user report. */
    val targetId: String,
    /** For comments: post | video | reel. Empty otherwise. */
    val parentType: String = "",
    /** For comments: the parent content id. Empty otherwise. */
    val parentId: String = "",
    /** Real author uid (rules verify this against the content doc). */
    val reportedUserId: String,
    /** Short human label for the dialog title, e.g. the author name. */
    val label: String = ""
)

data class ContentReportItem(
    val id: String = "",
    val reporterId: String = "",
    val targetType: String = "",
    val targetId: String = "",
    val parentType: String = "",
    val parentId: String = "",
    val reportedUserId: String = "",
    val reason: String = "",
    val details: String = "",
    val status: String = "new",
    val day: String = "",
    val createdAt: Timestamp? = null
)

data class ReportPage(
    val items: List<ContentReportItem>,
    val lastDocument: DocumentSnapshot?,
    val hasMore: Boolean
)

object ReportLogic {
    const val MAX_PER_DAY = 20
    const val MAX_DETAILS_CHARS = 500

    val TARGET_TYPES = listOf("post", "video", "reel", "story", "comment", "user", "message", "live_comment")
    val PARENT_TYPES = listOf("post", "video", "reel", "conversation", "live")
    val REASONS = listOf("scam", "abuse", "fraud", "other")

    fun reasonLabel(reason: String): String = when (reason) {
        "scam" -> "Scam"
        "abuse" -> "Gandi zuban / badtameezi"
        "fraud" -> "Dhoka / fraud"
        else -> "Other"
    }

    fun targetLabel(targetType: String): String = when (targetType) {
        "post" -> "Post"
        "video" -> "Video"
        "reel" -> "Reel"
        "story" -> "Story"
        "comment" -> "Comment"
        "user" -> "User"
        "message" -> "Message"
        "live_comment" -> "LIVE comment"
        else -> "Content"
    }

    fun normalizedReason(raw: String?): String =
        raw?.trim()?.lowercase()?.takeIf { it in REASONS } ?: "other"

    /**
     * Deterministic report id. Rules require exactly this shape and
     * isValidId (<=128 chars, [A-Za-z0-9_-]); content ids in this app
     * are short generated ids and uids are 28 chars, so it fits.
     */
    fun reportId(targetType: String, targetId: String, reporterUid: String): String =
        "rep_${targetType}_${targetId}_$reporterUid"

    /** Client-side sanity only; rules re-check everything server-side. */
    fun validate(target: ReportTarget, reporterUid: String): String? = when {
        reporterUid.isBlank() -> "Report ke liye pehle login karo."
        target.targetType !in TARGET_TYPES -> "Ye report nahi ja sakti."
        target.targetId.isBlank() || target.targetId.length > 80 -> "Ye report nahi ja sakti."
        target.reportedUserId.isBlank() -> "Ye report nahi ja sakti."
        target.reportedUserId == reporterUid -> "Apni hi cheez report nahi hoti."
        target.targetType in listOf("comment", "message", "live_comment") &&
            (target.parentType !in PARENT_TYPES || target.parentId.isBlank()) ->
            "Ye report nahi ja sakti."
        reportId(target.targetType, target.targetId, reporterUid).length > 128 ->
            "Ye report nahi ja sakti."
        else -> null
    }
}

class ReportLimitException(message: String) : IllegalStateException(message)
class AlreadyReportedException(message: String) : IllegalStateException(message)

class ReportRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    fun isCurrentUserAdmin(): Boolean =
        FeedbackLogic.isAdminEmail(auth.currentUser?.email) &&
            auth.currentUser?.isEmailVerified == true

    /**
     * Submits one report. Throws [AlreadyReportedException] when this
     * reporter already reported the same target, and
     * [ReportLimitException] when today's cap is used up.
     */
    suspend fun submitReport(target: ReportTarget, reason: String, details: String): String {
        val user = auth.currentUser
            ?: throw IllegalStateException("Report ke liye pehle login karo.")
        ReportLogic.validate(target, user.uid)?.let { throw IllegalArgumentException(it) }
        val cleanReason = ReportLogic.normalizedReason(reason)
        val cleanDetails = details.trim().take(ReportLogic.MAX_DETAILS_CHARS)
        val day = FeedbackLogic.utcDayKey(System.currentTimeMillis())
        val reportId = ReportLogic.reportId(target.targetType, target.targetId, user.uid)
        val reportRef = db.collection("content_reports").document(reportId)
        val limitRef = db.collection("report_limits").document(user.uid)

        // Friendly already-reported answer without burning the cap.
        val existing = try {
            reportRef.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            null
        }
        if (existing?.exists() == true) {
            throw AlreadyReportedException(
                "Tum ye pehle hi report kar chuke ho. Admin dekh lega."
            )
        }

        db.runTransaction { tx ->
            val limitSnap = tx.get(limitRef)
            val sameDay = limitSnap.exists() && limitSnap.getString("day") == day
            val countToday = if (sameDay) (limitSnap.getLong("count") ?: 0L) else 0L
            if (countToday >= ReportLogic.MAX_PER_DAY) {
                throw ReportLimitException(
                    "Aaj ki ${ReportLogic.MAX_PER_DAY} reports ho gayi hain. Kal phir karna."
                )
            }
            tx.set(
                limitRef,
                mapOf(
                    "userId" to user.uid,
                    "day" to day,
                    "count" to countToday + 1,
                    "lastReportId" to reportId,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            tx.set(
                reportRef,
                mapOf(
                    "reporterId" to user.uid,
                    "targetType" to target.targetType,
                    "targetId" to target.targetId,
                    "parentType" to target.parentType,
                    "parentId" to target.parentId,
                    "reportedUserId" to target.reportedUserId,
                    "reason" to cleanReason,
                    "details" to cleanDetails,
                    "status" to "new",
                    "day" to day,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            reportId
        }.await()
        return reportId
    }

    /** Admin-only inbox page, newest first (same pattern as feedback). */
    suspend fun loadAdminReportPage(
        limit: Long = 50L,
        after: DocumentSnapshot? = null
    ): ReportPage {
        val pageSize = limit.coerceIn(1L, 200L)
        var query = db.collection("content_reports")
            .orderBy("createdAt", Query.Direction.DESCENDING)
        if (after != null) query = query.startAfter(after)
        val snap = query.limit(pageSize).get().await()
        return ReportPage(
            items = snap.documents.map { doc ->
                ContentReportItem(
                    id = doc.id,
                    reporterId = doc.getString("reporterId").orEmpty(),
                    targetType = doc.getString("targetType").orEmpty(),
                    targetId = doc.getString("targetId").orEmpty(),
                    parentType = doc.getString("parentType").orEmpty(),
                    parentId = doc.getString("parentId").orEmpty(),
                    reportedUserId = doc.getString("reportedUserId").orEmpty(),
                    reason = doc.getString("reason").orEmpty(),
                    details = doc.getString("details").orEmpty(),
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
    suspend fun updateStatus(reportId: String, status: String) {
        require(status in setOf("new", "read", "done")) { "Unknown report status" }
        check(isCurrentUserAdmin()) { "Sirf admin report badal sakta hai." }
        db.collection("content_reports").document(reportId)
            .update(
                mapOf(
                    "status" to status,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
    }

    /** Admin-only delete (inbox cleanup). UI confirms first. */
    suspend fun deleteReport(reportId: String) {
        require(reportId.isNotBlank()) { "Missing report id" }
        check(isCurrentUserAdmin()) { "Sirf admin report delete kar sakta hai." }
        db.collection("content_reports").document(reportId).delete().await()
    }
}
