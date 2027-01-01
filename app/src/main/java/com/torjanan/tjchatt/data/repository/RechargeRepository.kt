package com.torjanan.tjchatt.data.repository

import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * SadaPay coin recharge (manual verify).
 *
 * Flow: user pays Abdul's SadaPay/Raast receiving account, submits the
 * transaction id here, and coins are credited ONLY when the admin has
 * seen the real payment in the SadaPay app and approved the request.
 * A screenshot never credits coins. One transaction id can be used
 * once (deterministic doc id from its hash). Gift coins are an
 * in-app appreciation unit only — never a cash promise.
 */
object SadaPayRechargeConfig {
    /**
     * Public receiving detail shown in the app (SadaBiz/Raast QR text,
     * Raast ID or IBAN + receiving name). Empty until Abdul confirms
     * the exact public detail — the UI then honestly says recharge is
     * being set up and never shows a guessed account.
     */
    const val RECEIVING_DETAIL = ""
    const val RECEIVING_NAME = ""

    /** Default packs: chhota sasta pack pehle (10 coins = 10 PKR), bare pack par asal bonus coins (550/500, 1200/1000), nakli discount nahi. Abdul can change later. */
    val PACKS = listOf(10 to 10, 50 to 50, 100 to 100, 550 to 500, 1200 to 1000)

    fun isConfigured(): Boolean = RECEIVING_DETAIL.isNotBlank()
}

data class RechargeRequest(
    val id: String = "",
    val userId: String = "",
    val coins: Long = 0L,
    val pkr: Long = 0L,
    val txnId: String = "",
    val payerName: String = "",
    val status: String = "pending",
    val createdAt: Timestamp? = null
)

data class RechargePage(
    val items: List<RechargeRequest>,
    val lastDocument: DocumentSnapshot?,
    val hasMore: Boolean
)

object RechargeLogic {
    const val ADMIN_PAGE_SIZE = 50

    fun pageHasMore(pageSize: Int, limit: Int): Boolean =
        limit > 0 && pageSize >= limit

    /** Load-more merge: purani tartib barqarar, duplicate id dobara nahi. */
    fun mergePages(
        existing: List<RechargeRequest>,
        next: List<RechargeRequest>
    ): List<RechargeRequest> {
        val seen = existing.mapTo(HashSet()) { it.id }
        return existing + next.filter { seen.add(it.id) }
    }

    fun normalizeTxn(raw: String): String =
        raw.trim().uppercase().replace(Regex("[^A-Z0-9]"), "")

    fun validateTxn(raw: String): String? {
        val txn = normalizeTxn(raw)
        return when {
            txn.length < 6 -> "Transaction ID likho jo SadaPay payment par aya hai."
            txn.length > 64 -> "Transaction ID bohat lamba hai, dobara check karo."
            else -> null
        }
    }

    /**
     * Admin approve pehle wallet-update batch chalata hai (admin doosre
     * ka wallet parh nahi sakta, privacy lock). Sirf NOT_FOUND ka matlab
     * hai wallet abhi bana hi nahi — tabhi wallet-create batch chalega.
     * Baqi har error (PERMISSION_DENIED waghera) par ruk jao, dobara
     * koshish nahi, warna dobara-approve jaisi ghalti chhup sakti hai.
     */
    fun shouldRetryApproveWithWalletCreate(errorCodeName: String?): Boolean =
        errorCodeName == "NOT_FOUND"

    fun requestId(txn: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
            .digest(normalizeTxn(txn).toByteArray(Charsets.UTF_8))
        return "rc_" + digest.joinToString("") { "%02x".format(it) }.take(40)
    }
}

class RechargeRepository(private val db: FirebaseFirestore) {
    private val auth get() = Firebase.auth

    suspend fun submitRequest(coins: Int, pkr: Int, txnRaw: String, payerNameRaw: String): Result<Unit> {
        val uid = auth.currentUser?.uid
            ?: return Result.failure(IllegalStateException("Pehle login karo."))
        RechargeLogic.validateTxn(txnRaw)?.let {
            return Result.failure(IllegalStateException(it))
        }
        if ((coins to pkr) !in SadaPayRechargeConfig.PACKS) {
            return Result.failure(IllegalStateException("Ye pack mojood nahi hai."))
        }
        val txn = RechargeLogic.normalizeTxn(txnRaw)
        val payerName = payerNameRaw.trim().take(80)
        if (payerName.length < 2) {
            return Result.failure(IllegalStateException("Payment karne wale ka naam likho jo SadaPay par hai."))
        }
        val requestId = RechargeLogic.requestId(txn)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { timeZone = TimeZone.getTimeZone("UTC") }.format(Date())
        return try {
            db.runTransaction { tx ->
                val limitRef = db.collection("recharge_limits").document(uid)
                val limitSnap = tx.get(limitRef)
                val oldCount = if (limitSnap.exists() && limitSnap.getString("day") == today) {
                    (limitSnap.getLong("count") ?: 0L).toInt()
                } else 0
                if (oldCount >= 5) throw IllegalStateException("Aaj ki recharge had khatam hai, kal dobara try karo.")
                // Marker doc id is the normalized txn itself: server rules
                // make it permanent, so one payment claims coins once.
                tx.set(db.collection("recharge_txn_marks").document(txn), mapOf(
                    "userId" to uid, "requestId" to requestId,
                    "createdAt" to FieldValue.serverTimestamp()))
                tx.set(db.collection("recharge_requests").document(requestId), mapOf(
                    "userId" to uid, "coins" to coins.toLong(), "pkr" to pkr.toLong(),
                    "txnId" to txn, "payerName" to payerName, "status" to "pending",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()))
                tx.set(limitRef, mapOf(
                    "userId" to uid, "day" to today, "count" to (oldCount + 1).toLong(),
                    "lastRequestId" to requestId,
                    "updatedAt" to FieldValue.serverTimestamp()))
                null
            }.await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(IllegalStateException(
                e.message?.takeIf { it.contains("had") }
                    ?: "Request nahi gayi. Ye transaction ID pehle istemal ho chuki ho sakti hai."))
        }
    }

    suspend fun loadMyRequests(): List<RechargeRequest> {
        val uid = auth.currentUser?.uid ?: return emptyList()
        val snap = db.collection("recharge_requests")
            .whereEqualTo("userId", uid)
            .limit(20)
            .get().await()
        return snap.documents.map { doc ->
            RechargeRequest(
                id = doc.id,
                userId = doc.getString("userId") ?: "",
                coins = doc.getLong("coins") ?: 0L,
                pkr = doc.getLong("pkr") ?: 0L,
                txnId = doc.getString("txnId") ?: "",
                payerName = doc.getString("payerName") ?: "",
                status = doc.getString("status") ?: "pending",
                createdAt = doc.getTimestamp("createdAt")
            )
        }.sortedByDescending { it.createdAt?.seconds ?: 0L }
    }

    private fun requestFromDoc(doc: DocumentSnapshot): RechargeRequest =
        RechargeRequest(
            id = doc.id,
            userId = doc.getString("userId") ?: "",
            coins = doc.getLong("coins") ?: 0L,
            pkr = doc.getLong("pkr") ?: 0L,
            txnId = doc.getString("txnId") ?: "",
            payerName = doc.getString("payerName") ?: "",
            status = doc.getString("status") ?: "pending",
            createdAt = doc.getTimestamp("createdAt")
        )

    /**
     * Admin pending list, SAB SE PURANI pehle (createdAt ASC) +
     * cursor load-more. Pehle naye 50 hi dikhte thay, is liye spam
     * bhej kar asal purani payer request 50 se bahar dabayi ja sakti
     * thi. Ab purani pehle aati hai aur baqi page by page milti hai.
     * Needs status+createdAt index (firestore.indexes.json).
     */
    suspend fun loadPendingAdminPage(
        limit: Long = RechargeLogic.ADMIN_PAGE_SIZE.toLong(),
        after: DocumentSnapshot? = null
    ): RechargePage = loadAdminPage("pending", limit, after)

    /** Admin rejected list, purani pehle + load-more (txn release ke liye). */
    suspend fun loadRejectedAdminPage(
        limit: Long = RechargeLogic.ADMIN_PAGE_SIZE.toLong(),
        after: DocumentSnapshot? = null
    ): RechargePage = loadAdminPage("rejected", limit, after)

    private suspend fun loadAdminPage(
        status: String,
        limit: Long,
        after: DocumentSnapshot?
    ): RechargePage {
        val pageSize = limit.coerceIn(1L, 200L)
        var query = db.collection("recharge_requests")
            .whereEqualTo("status", status)
            .orderBy("createdAt", Query.Direction.ASCENDING)
        if (after != null) query = query.startAfter(after)
        val snap = query.limit(pageSize).get().await()
        return RechargePage(
            items = snap.documents.map { requestFromDoc(it) },
            lastDocument = snap.documents.lastOrNull(),
            hasMore = RechargeLogic.pageHasMore(snap.size(), pageSize.toInt())
        )
    }

    /**
     * Admin approve: request pending -> approved AND wallet credited by
     * exactly the pack coins in one atomic batch. Rules tie both writes
     * together, so coins can never be credited without an approved
     * request, and a request can never be approved twice.
     */
    suspend fun approve(request: RechargeRequest): Result<Unit> {
        val walletRef = db.collection("users").document(request.userId)
            .collection("wallet").document("main")
        val requestRef = db.collection("recharge_requests").document(request.id)
        // Wallet-read lock: admin kisi aur ka wallet parh nahi sakta
        // (rules get sirf owner), is liye pehle wallet-update batch.
        // Wallet na ho to NOT_FOUND ayega, tab wallet-create batch.
        // Wallet get admin ke liye kholna privacy kamzori hoti, nahi kiya.
        return try {
            val batch = db.batch()
            batch.update(requestRef, mapOf(
                "status" to "approved",
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.update(walletRef, mapOf(
                "balance" to FieldValue.increment(request.coins),
                "lastRechargeRequestId" to request.id,
                "updatedAt" to FieldValue.serverTimestamp()
            ))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: FirebaseFirestoreException) {
            if (!RechargeLogic.shouldRetryApproveWithWalletCreate(e.code.name)) {
                return Result.failure(e)
            }
            try {
                // Darmiyan wallet ban gaya ho to ye set update ban jayega
                // aur exact-delta rule phir bhi sahi credit karega.
                val batch = db.batch()
                batch.update(requestRef, mapOf(
                    "status" to "approved",
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                batch.set(walletRef, mapOf(
                    "userId" to request.userId,
                    "balance" to request.coins,
                    "lastGiftCommentId" to "",
                    "lastGiftStreamId" to "",
                    "lastRechargeRequestId" to request.id,
                    "updatedAt" to FieldValue.serverTimestamp()
                ))
                batch.commit().await()
                Result.success(Unit)
            } catch (e2: Exception) {
                Result.failure(e2)
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun reject(request: RechargeRequest): Result<Unit> {
        return try {
            db.collection("recharge_requests").document(request.id)
                .update(
                    mapOf(
                        "status" to "rejected",
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Admin-only txn release: sirf REJECTED request + us ka txn marker
     * ek hi batch mein delete, taake asal payer wohi payment dobara
     * claim kar sake (ghalat pack / ghalti se reject / kisi aur ka
     * squat). Rules approved/pending delete band rakhte hain, is liye
     * ek payment do dafa coins kabhi nahi de sakti. Had: release ke
     * baad hamla-awar dobara squat kar sakta hai — sirf tab release
     * karo jab asal payer foran dobara submit karne ko tayyar ho.
     */
    suspend fun releaseTxn(request: RechargeRequest): Result<Unit> {
        return try {
            val batch = db.batch()
            batch.delete(db.collection("recharge_requests").document(request.id))
            batch.delete(db.collection("recharge_txn_marks").document(request.txnId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
