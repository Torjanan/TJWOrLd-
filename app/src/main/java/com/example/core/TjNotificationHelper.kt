package com.example.core

import android.Manifest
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
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.model.AppNotification
import com.example.data.model.CallSession

data class NotificationDeepLink(
    val type: String,
    val targetId: String = "",
    val conversationId: String = "",
    val callId: String = "",
    val recipientId: String = ""
)

/**
 * Displays Android OS status-bar & heads-up notifications for incoming calls,
 * chat messages, friend requests, and request acceptances, and parses notification tap intents.
 */
object TjNotificationHelper {
    const val CHANNEL_ALERTS = "tj_alerts_channel"
    const val CHANNEL_CALLS = "tj_calls_channel"
    private const val CALL_NOTIFICATION_ID = 7001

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
            setSound(ringtoneUri, audioAttrs)
        }

        manager.createNotificationChannel(alertsChannel)
        manager.createNotificationChannel(callsChannel)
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

        return NotificationDeepLink(
            type = type,
            targetId = targetId,
            conversationId = conversationId,
            callId = callId,
            recipientId = recipientId
        )
    }

    fun showActivityNotification(context: Context, notif: AppNotification) {
        val tag = when (notif.type) {
            "message" -> "msg_${notif.targetId.ifBlank { notif.id }}"
            "friend_request" -> "fr_${notif.targetId.ifBlank { notif.id }}"
            "friend_accepted" -> "fra_${notif.targetId.ifBlank { notif.id }}"
            else -> "notif_${notif.id}"
        }
        showAlertNotification(
            context = context,
            type = notif.type,
            title = notif.title.ifBlank { "TJ CHATT" },
            body = notif.body,
            targetId = notif.targetId,
            conversationId = if (notif.type == "message") notif.targetId else "",
            recipientId = notif.recipientId,
            tag = tag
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
        tag: String = "${type}_${targetId.ifBlank { title }}"
    ) {
        if (!canPostNotifications(context)) return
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
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "TJ CHATT" })
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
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
        val body = "${call.callerName} is calling you on TJ CHATT"
        showCallNotification(
            context = context,
            callId = call.id,
            title = title,
            body = body,
            callerId = call.callerId,
            recipientId = call.calleeId
        )
    }

    fun showCallNotification(
        context: Context,
        callId: String,
        title: String,
        body: String,
        callerId: String = "",
        recipientId: String = ""
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notif_type", "call")
            putExtra("call_id", callId)
            if (callerId.isNotBlank()) putExtra("notif_target", callerId)
            if (recipientId.isNotBlank()) putExtra("recipient_id", recipientId)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            CALL_NOTIFICATION_ID,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val tag = if (callId.isNotBlank()) "call_$callId" else "call_active"
        val builder = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title.ifBlank { "Incoming Call" })
            .setContentText(body.ifBlank { "Tap to answer on TJ CHATT" })
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setOngoing(true)
            .setAutoCancel(true)
            .setFullScreenIntent(pendingIntent, true)
            .setContentIntent(pendingIntent)

        try {
            NotificationManagerCompat.from(context).notify(tag, CALL_NOTIFICATION_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun cancelIncomingCallNotification(context: Context, callId: String = "") {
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
