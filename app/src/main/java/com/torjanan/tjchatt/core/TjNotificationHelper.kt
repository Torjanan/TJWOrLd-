package com.torjanan.tjchatt.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.content.ContextCompat
import com.torjanan.tjchatt.MainActivity
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.CallSession

data class NotificationDeepLink(
    val type: String,
    val targetId: String = "",
    val conversationId: String = "",
    val callId: String = "",
    val recipientId: String = "",
    val action: String = ""
)

/**
 * Displays Android OS status-bar & heads-up notifications for incoming calls,
 * chat messages, friend requests, and request acceptances, and parses notification tap intents.
 */
object TjNotificationHelper {
    const val CHANNEL_ALERTS = "tj_alerts_channel"
    const val CHANNEL_CALLS = "tj_calls_channel"
    const val CHANNEL_BACKGROUND_SYNC = "tj_background_sync_channel"
    private const val CALL_NOTIFICATION_ID = 7001
    private const val NOTIFICATION_ACCENT_COLOR = 0xFF0A6836.toInt()
    private const val MAX_DEDUP_KEYS = 250

    private val dedupLock = Any()
    private val shownAlertKeys = LinkedHashSet<String>()
    private var activeCallAlertId: String? = null

    fun canPostNotifications(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return

        val alertsChannel = NotificationChannel(
            CHANNEL_ALERTS,
            "Messages & Friend Requests",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts for new chat messages, friend requests, likes, and comments."
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val callsChannel = NotificationChannel(
            CHANNEL_CALLS,
            "Incoming Voice & Video Calls",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "High-priority alerts for incoming TJ CHATT calls."
            enableVibration(true)
            enableLights(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(ringtoneUri, audioAttrs)
        }

        val syncChannel = NotificationChannel(
            CHANNEL_BACKGROUND_SYNC,
            "Real-Time Calls & Messages",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Keeps incoming call and chat message alerts active when TJ CHATT is minimized."
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(alertsChannel)
        manager.createNotificationChannel(callsChannel)
        manager.createNotificationChannel(syncChannel)
    }

    fun buildBackgroundSyncNotification(context: Context): Notification {
        ensureChannels(context)
        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            8801,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(context, CHANNEL_BACKGROUND_SYNC)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("TJ CHATT Active")
            .setContentText("Ready for incoming calls & messages")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(pendingIntent)
            .build()
    }

    fun parseNotificationIntent(intent: Intent?): NotificationDeepLink? {
        if (intent == null) return null
        val extras = intent.extras ?: return null
        val map = buildMap {
            for (key in extras.keySet()) {
                val value = extras.getString(key)
                if (!value.isNullOrBlank()) {
                    put(key, value)
                }
            }
        }
        return parseNotificationExtras(map)
    }

    internal fun parseNotificationExtras(extras: Map<String, String>): NotificationDeepLink? {
        if (extras.isEmpty()) return null
        val type = extras["notif_type"]?.takeIf { it.isNotBlank() }
            ?: extras["type"]?.takeIf { it.isNotBlank() }
            ?: if (!extras["call_id"].isNullOrBlank() || !extras["callId"].isNullOrBlank()) {
                "call"
            } else if (!extras["conversation_id"].isNullOrBlank() || !extras["conversationId"].isNullOrBlank()) {
                "message"
            } else {
                null
            }
        if (type.isNullOrBlank()) return null

        val targetId = extras["notif_target"]
            ?: extras["targetId"]
            ?: ""
        val conversationId = extras["conversation_id"]
            ?: extras["conversationId"]
            ?: if (type == "message") targetId else ""
        val callId = extras["call_id"]
            ?: extras["callId"]
            ?: ""
        val recipientId = extras["recipient_id"]
            ?: extras["recipientId"]
            ?: ""
        val action = extras["call_action"]
            ?: extras["action"]
            ?: ""

        return NotificationDeepLink(
            type = type,
            targetId = targetId,
            conversationId = conversationId,
            callId = callId,
            recipientId = recipientId,
            action = action
        )
    }

    private fun markAlertShownIfNew(dedupKey: String?): Boolean {
        if (dedupKey.isNullOrBlank()) return true
        synchronized(dedupLock) {
            if (!shownAlertKeys.add(dedupKey)) {
                return false
            }
            if (shownAlertKeys.size > MAX_DEDUP_KEYS) {
                val it = shownAlertKeys.iterator()
                if (it.hasNext()) {
                    it.next()
                    it.remove()
                }
            }
            return true
        }
    }

    fun clearSessionNotificationState() {
        synchronized(dedupLock) {
            shownAlertKeys.clear()
            activeCallAlertId = null
        }
    }

    fun showActivityNotification(context: Context, notif: AppNotification) {
        if (notif.type == "call") return
        val tag = when (notif.type) {
            "message" -> "msg_${notif.targetId.ifBlank { notif.id }}"
            "friend_request" -> "fr_${notif.targetId.ifBlank { notif.id }}"
            "friend_accepted" -> "fra_${notif.targetId.ifBlank { notif.id }}"
            else -> "notif_${notif.id}"
        }
        val dedupKey = notif.id.takeIf { it.isNotBlank() }?.let { "doc_$it" }
        showAlertNotification(
            context = context,
            type = notif.type,
            title = notif.title.ifBlank { "TJ CHATT" },
            body = notif.body,
            targetId = notif.targetId,
            conversationId = if (notif.type == "message") notif.targetId else "",
            recipientId = notif.recipientId,
            tag = tag,
            dedupKey = dedupKey
        )
    }

    fun showAlertNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        targetId: String = "",
        conversationId: String = "",
        recipientId: String = "",
        tag: String = "${type}_${targetId.ifBlank { title }}",
        dedupKey: String? = null
    ) {
        if (!canPostNotifications(context)) return
        if (!markAlertShownIfNew(dedupKey)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notif_type", type)
            putExtra("notif_target", targetId)
            if (conversationId.isNotBlank()) putExtra("conversation_id", conversationId)
            if (recipientId.isNotBlank()) putExtra("recipient_id", recipientId)
        }
        val notifId = tag.hashCode()
        val pendingIntent = PendingIntent.getActivity(
            context,
            notifId,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title.ifBlank { "TJ CHATT" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(
                when (type) {
                    "message" -> NotificationCompat.CATEGORY_MESSAGE
                    "friend_request", "friend_accepted" -> NotificationCompat.CATEGORY_SOCIAL
                    else -> NotificationCompat.CATEGORY_EVENT
                }
            )
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(tag, notifId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showIncomingCallNotification(context: Context, call: CallSession) {
        val title = if (call.callType == "video") "Incoming Video Call" else "Incoming Voice Call"
        val body = "${call.callerName.ifBlank { "TJ Friend" }} is calling you on TJ CHATT"
        showCallNotification(
            context = context,
            callId = call.id,
            title = title,
            body = body,
            callerName = call.callerName,
            callerId = call.callerId,
            recipientId = call.calleeId,
            isVideoCall = call.callType == "video"
        )
    }

    fun showCallNotification(
        context: Context,
        callId: String,
        title: String,
        body: String,
        callerName: String = "",
        callerId: String = "",
        recipientId: String = "",
        isVideoCall: Boolean = false
    ) {
        if (!canPostNotifications(context)) return
        val normalizedCallId = callId.ifBlank { "active" }
        synchronized(dedupLock) {
            if (activeCallAlertId == normalizedCallId) return
            activeCallAlertId = normalizedCallId
        }
        ensureChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notif_type", "call")
            putExtra("call_id", callId)
            if (callerId.isNotBlank()) putExtra("notif_target", callerId)
            if (recipientId.isNotBlank()) putExtra("recipient_id", recipientId)
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            CALL_NOTIFICATION_ID,
            contentIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val answerIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notif_type", "call")
            putExtra("call_id", callId)
            putExtra("call_action", "accept")
            if (callerId.isNotBlank()) putExtra("notif_target", callerId)
            if (recipientId.isNotBlank()) putExtra("recipient_id", recipientId)
        }
        val answerPendingIntent = PendingIntent.getActivity(
            context,
            CALL_NOTIFICATION_ID + 1,
            answerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val declineIntent = Intent(context, TjCallActionReceiver::class.java).apply {
            action = TjCallActionReceiver.ACTION_DECLINE_CALL
            putExtra(TjCallActionReceiver.EXTRA_CALL_ID, callId)
            putExtra(TjCallActionReceiver.EXTRA_RECIPIENT_ID, recipientId)
        }
        val declinePendingIntent = PendingIntent.getBroadcast(
            context,
            CALL_NOTIFICATION_ID + 2,
            declineIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val displayCaller = callerName.ifBlank {
            body.substringBefore(" is calling").ifBlank { title.ifBlank { "TJ Friend" } }
        }
        val callerPerson = Person.Builder()
            .setName(displayCaller)
            .setImportant(true)
            .build()

        val tag = if (callId.isNotBlank()) "call_$callId" else "call_active"
        val builder = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title.ifBlank { "Incoming Call" })
            .setContentText(body.ifBlank { "Tap to answer on TJ CHATT" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(true)
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setContentIntent(fullScreenPendingIntent)
            .setStyle(
                NotificationCompat.CallStyle.forIncomingCall(
                    callerPerson,
                    declinePendingIntent,
                    answerPendingIntent
                ).setIsVideo(isVideoCall)
            )

        try {
            NotificationManagerCompat.from(context).notify(tag, CALL_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelIncomingCallNotification(context: Context, callId: String = "") {
        synchronized(dedupLock) {
            activeCallAlertId = null
        }
        try {
            val nm = NotificationManagerCompat.from(context)
            if (callId.isNotBlank()) {
                nm.cancel("call_$callId", CALL_NOTIFICATION_ID)
            }
            nm.cancel("call_active", CALL_NOTIFICATION_ID)
            nm.cancel(CALL_NOTIFICATION_ID)
        } catch (_: Throwable) {
        }
    }
}
