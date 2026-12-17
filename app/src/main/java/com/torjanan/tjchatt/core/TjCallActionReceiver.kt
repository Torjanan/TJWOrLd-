package com.torjanan.tjchatt.core

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.torjanan.tjchatt.R
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Handles inline call notification actions (Decline) directly in the background
 * without forcing the user to unlock or open the full call UI.
 */
class TjCallActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != ACTION_DECLINE_CALL) return
        val callId = intent.getStringExtra(EXTRA_CALL_ID)?.trim().orEmpty()
        val recipientId = intent.getStringExtra(EXTRA_RECIPIENT_ID)?.trim().orEmpty()

        TjNotificationHelper.cancelIncomingCallNotification(context, callId)
        if (callId.isBlank()) return

        val signedInUid = Firebase.auth.currentUser?.uid ?: return
        if (recipientId.isNotBlank() && recipientId != signedInUid) return

        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val dbId = context.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(dbId)
                withTimeoutOrNull(4000L) {
                    db.collection("calls").document(callId)
                        .update(
                            mapOf(
                                "status" to "declined",
                                "updatedAt" to FieldValue.serverTimestamp()
                            )
                        )
                        .await()
                }
            } catch (_: Throwable) {
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_DECLINE_CALL = "com.torjanan.tjchatt.core.ACTION_DECLINE_CALL"
        const val EXTRA_CALL_ID = "extra_call_id"
        const val EXTRA_RECIPIENT_ID = "extra_recipient_id"
    }
}
