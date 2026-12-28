package com.torjanan.tjchatt.core

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.CallFreshness
import com.torjanan.tjchatt.data.model.CallSession
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Keeps real-time Firestore notification and incoming call listeners alive even when TJ CHATT
 * is minimized or running in the background so call alerts and messages fire promptly.
 */
class TjRealtimeNotificationService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var activeUid: String? = null
    private var notificationsRegistration: ListenerRegistration? = null
    private var callsRegistration: ListenerRegistration? = null
    private var notificationsPrimed = false
    private val seenNotificationIds = HashSet<String>()
    private var lastCallId: String? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopEverything()
            return START_NOT_STICKY
        }

        val requestedUid = intent?.getStringExtra(EXTRA_USER_ID)?.trim().orEmpty()
        val signedInUid = Firebase.auth.currentUser?.uid.orEmpty()
        val uid = requestedUid.ifBlank { signedInUid }

        if (
            uid.isBlank() ||
            signedInUid.isBlank() ||
            uid != signedInUid ||
            !TjNotificationHelper.canPostNotifications(this)
        ) {
            stopEverything()
            return START_NOT_STICKY
        }

        val promoted = tryPromoteToForeground()
        if (!promoted) {
            stopEverything()
            return START_NOT_STICKY
        }

        if (activeUid != uid) {
            detachListeners()
            activeUid = uid
            notificationsPrimed = false
            seenNotificationIds.clear()
            lastCallId = null
            attachListeners(uid)
        }
        return START_STICKY
    }

    private fun tryPromoteToForeground(): Boolean {
        return try {
            val notification = TjNotificationHelper.buildBackgroundSyncNotification(this)
            val serviceType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_REMOTE_MESSAGING
            } else {
                0
            }
            ServiceCompat.startForeground(this, FOREGROUND_NOTIFICATION_ID, notification, serviceType)
            true
        } catch (_: Throwable) {
            false
        }
    }

    private fun attachListeners(uid: String) {
        val db = try {
            val dbId = getString(R.string.firestore_database_id)
            FirebaseFirestore.getInstance(dbId)
        } catch (_: Throwable) {
            return
        }

        notificationsRegistration = db.collection("users")
            .document(uid)
            .collection("notifications")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(50)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                if (Firebase.auth.currentUser?.uid != uid) {
                    stopEverything()
                    return@addSnapshotListener
                }
                val prefsEnabled = PreferencesManager(applicationContext)
                serviceScope.launch {
                    val items = snapshot.documents.mapNotNull { doc ->
                        try {
                            doc.toObject(
                                AppNotification::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } catch (_: Throwable) {
                            null
                        }
                    }.sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

                    if (!notificationsPrimed) {
                        notificationsPrimed = true
                        items.forEach { if (it.id.isNotBlank()) seenNotificationIds.add(it.id) }
                        return@launch
                    }

                    // Every new unread event alerts (oldest first so the
                    // grouped MessagingStyle lines stay chronological);
                    // the helper's canonical dedup key stops FCM/in-app
                    // duplicates of the same event.
                    val fresh = items
                        .filter { !it.read && it.type != "call" && it.id !in seenNotificationIds }
                        .sortedBy { it.createdAt ?: Timestamp(0, 0) }
                        .takeLast(50)
                    // Only alerted/read ids become seen; anything beyond
                    // the cap alerts on the next snapshot instead of
                    // vanishing forever.
                    val freshIds = fresh.map { it.id }.toSet()
                    items.forEach {
                        if (it.id.isNotBlank() && (it.read || it.id in freshIds)) {
                            seenNotificationIds.add(it.id)
                        }
                    }
                    if (seenNotificationIds.size > 200) {
                        val keep = items.map { it.id }.toSet()
                        seenNotificationIds.retainAll(keep)
                    }
                    if (fresh.isNotEmpty() && prefsEnabled.isNotificationsEnabledNow(uid)) {
                        fresh.forEach { notif ->
                            TjNotificationHelper.showActivityNotification(
                                applicationContext,
                                notif
                            )
                        }
                    }
                }
            }

        callsRegistration = db.collection("calls")
            .whereArrayContains("participantUids", uid)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(20)
            .addSnapshotListener { snapshot, error ->
                if (error != null || snapshot == null) return@addSnapshotListener
                if (Firebase.auth.currentUser?.uid != uid) {
                    stopEverything()
                    return@addSnapshotListener
                }
                val allCalls = snapshot.documents.mapNotNull { doc ->
                    try {
                        doc.toObject(
                            CallSession::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } catch (_: Throwable) {
                        null
                    }
                }
                val inAcceptedCall = allCalls.any { it.status == "accepted" }
                val incomingCall = allCalls
                    // Fresh ringing only: an old ghost ringing doc (caller
                    // app died / modified client) must not re-alert forever.
                    // While a call is accepted, a second ringing call is
                    // busy-declined instead of hijacking the live call.
                    .filter {
                        it.calleeId == uid &&
                            CallFreshness.isFreshRinging(it, System.currentTimeMillis())
                    }
                    .maxByOrNull { it.createdAt ?: Timestamp(0, 0) }
                if (inAcceptedCall && incomingCall != null) {
                    db.collection("calls").document(incomingCall.id)
                        .update(
                            mapOf(
                                "status" to "declined",
                                "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                            )
                        )
                        .addOnFailureListener { }
                }

                if (incomingCall != null && !inAcceptedCall) {
                    if (incomingCall.id != lastCallId) {
                        lastCallId = incomingCall.id
                        serviceScope.launch {
                            val prefsEnabled = PreferencesManager(applicationContext)
                                .isNotificationsEnabledNow(uid)
                            if (prefsEnabled) {
                                TjNotificationHelper.showIncomingCallNotification(
                                    applicationContext,
                                    incomingCall
                                )
                            }
                        }
                    }
                } else if (lastCallId != null) {
                    val prevId = lastCallId.orEmpty()
                    lastCallId = null
                    TjNotificationHelper.cancelIncomingCallNotification(applicationContext, prevId)
                }
            }
    }

    private fun detachListeners() {
        try {
            notificationsRegistration?.remove()
        } catch (_: Throwable) {
        }
        notificationsRegistration = null
        try {
            callsRegistration?.remove()
        } catch (_: Throwable) {
        }
        callsRegistration = null
    }

    private fun stopEverything() {
        detachListeners()
        activeUid = null
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Throwable) {
        }
        stopSelf()
    }

    override fun onDestroy() {
        detachListeners()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        private const val FOREGROUND_NOTIFICATION_ID = 7002
        private const val EXTRA_USER_ID = "extra_user_id"
        private const val ACTION_STOP = "com.torjanan.tjchatt.core.ACTION_STOP_REALTIME_NOTIFS"

        fun start(context: Context, userId: String) {
            if (userId.isBlank() || !TjNotificationHelper.canPostNotifications(context)) return
            val intent = Intent(context, TjRealtimeNotificationService::class.java).apply {
                putExtra(EXTRA_USER_ID, userId)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Throwable) {
            }
        }

        fun stop(context: Context) {
            val intent = Intent(context, TjRealtimeNotificationService::class.java).apply {
                action = ACTION_STOP
            }
            try {
                context.stopService(intent)
            } catch (_: Throwable) {
            }
        }
    }
}
