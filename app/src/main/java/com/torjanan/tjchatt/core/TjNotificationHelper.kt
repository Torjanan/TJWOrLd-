package com.torjanan.tjchatt.core

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.app.Person
import androidx.core.app.RemoteInput
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.IconCompat
import com.torjanan.tjchatt.MainActivity
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.data.model.AppNotification
import com.torjanan.tjchatt.data.model.CallSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class NotificationDeepLink(
    val type: String,
    val targetId: String = "",
    val conversationId: String = "",
    val callId: String = "",
    val recipientId: String = "",
    val action: String = ""
)

/**
 * WhatsApp-standard Android notifications for TJ CHATT.
 *
 * One display path for every source (data-only FCM push, the realtime
 * Firestore listener, and the in-app notification stream), so the same
 * event can never alert twice: every source derives the SAME canonical
 * dedup key for an event (see [canonicalDedupKey]) and shown keys are
 * persisted across process death.
 *
 * Messages: per-conversation MessagingStyle notification (last messages,
 * sender Person + avatar large icon, Reply + Mark as read actions),
 * grouped under a summary ("N messages from M chats"). Social activity
 * (likes/comments/friend requests/live/follow) groups separately.
 * Separate channels: Messages (high, heads-up), Social, Calls, Downloads.
 * A message for the chat that is open in the foreground never alerts;
 * opening a chat cancels its tray notification and summary count.
 * Lockscreen preview hidden by default (Settings toggle to show).
 */
object TjNotificationHelper {
    const val CHANNEL_MESSAGES = "tj_messages_channel"
    const val CHANNEL_SOCIAL = "tj_social_channel"
    const val CHANNEL_CALLS = "tj_calls_channel"
    const val CHANNEL_DOWNLOADS = "tj_downloads_channel"
    const val CHANNEL_BACKGROUND_SYNC = "tj_background_sync_channel"

    /** Legacy single channel from before the Messages/Social split. */
    private const val CHANNEL_LEGACY_ALERTS = "tj_alerts_channel"

    private const val GROUP_MESSAGES = "tj_group_messages"
    private const val GROUP_SOCIAL = "tj_group_social"
    private const val CALL_NOTIFICATION_ID = 7001
    private const val MESSAGE_SUMMARY_ID = 7101
    private const val SOCIAL_SUMMARY_ID = 7102
    private const val MESSAGE_SUMMARY_TAG = "msg_summary"
    private const val SOCIAL_SUMMARY_TAG = "social_summary"
    private const val NOTIFICATION_ACCENT_COLOR = 0xFF0A6836.toInt()
    private const val MAX_DEDUP_KEYS = 300
    private const val MAX_LINES_PER_THREAD = 5
    private val ENGLISH_CALL_TITLES = setOf("Incoming Video Call", "Incoming Voice Call", "Incoming Call")
    private const val MAX_SOCIAL_LINES = 5
    private const val MAX_AVATAR_BYTES = 512 * 1024
    private const val PREFS_NAME = "tj_notification_state"
    private const val PREFS_TOKEN_KEY = "intent_token"
    private const val EXTRA_INTENT_TOKEN = "tj_intent_token"

    /** Unforgeable per-install token stamped into our own notification
     *  PendingIntents. MainActivity is exported, so without this any
     *  other app could forge call_action=accept / feedback extras. */
    private fun intentToken(context: Context): String {
        val prefs = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getString(PREFS_TOKEN_KEY, null)?.takeIf { it.length >= 32 }?.let { return it }
        val token = java.util.UUID.randomUUID().toString() +
            java.util.UUID.randomUUID().toString()
        prefs.edit().putString(PREFS_TOKEN_KEY, token).apply()
        return token
    }


    /** Privacy: hide sender/message on lockscreen unless user opted to show. */
    private fun NotificationCompat.Builder.lockscreenPrivacy(
        context: Context, channel: String
    ): NotificationCompat.Builder {
        val hide = context.applicationContext
            .getSharedPreferences("tj_notif_privacy", Context.MODE_PRIVATE)
            .getBoolean("hide_lockscreen_preview", true)
        if (!hide) return setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
        val publicVersion = NotificationCompat.Builder(context, channel)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setContentTitle("TJ CHATT")
            .setContentText(stringsForContext(context).newNotification)
            .build()
        return setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPublicVersion(publicVersion)
    }

    private fun hasValidIntentToken(context: Context, extras: Map<String, String>): Boolean {
        val given = extras[EXTRA_INTENT_TOKEN].orEmpty()
        if (given.isBlank()) return false
        val expected = context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(PREFS_TOKEN_KEY, null).orEmpty()
        return expected.isNotBlank() &&
            java.security.MessageDigest.isEqual(
                given.toByteArray(Charsets.UTF_8),
                expected.toByteArray(Charsets.UTF_8)
            )
    }
    private const val PREFS_STATE_KEY = "state_v1"

    private data class ChatLine(val sender: String, val text: String, val timestampMs: Long)

    private data class MessageThread(
        val conversationId: String,
        var title: String,
        var isGroup: Boolean,
        var recipientId: String,
        var senderId: String,
        var senderName: String,
        var avatarUrl: String,
        var unreadCount: Int,
        val lines: MutableList<ChatLine>
    )

    private val lock = Any()
    private var stateLoaded = false
    private val shownKeys = LinkedHashSet<String>()
    private val threads = LinkedHashMap<String, MessageThread>()
    private var socialCount = 0
    private val socialLines = mutableListOf<String>()
    private val socialTags = LinkedHashSet<String>()
    private var activeCallAlertId: String? = null

    @Volatile
    private var appInForeground = false

    @Volatile
    private var openConversationId: String? = null

    private val avatarScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val avatarCache = mutableMapOf<String, Bitmap>()
    private val avatarHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(8, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            .followRedirects(false)
            .build()
    }

    // ------------------------------------------------------------------
    // Canonical dedup key: ONE key per real event, every source.
    // In-app notification docs are n_<type>_<eventId>; the Worker sends
    // the same string as data.dedupKey. Likes need the sender in the key
    // because the doc id alone (n_like_<postId>) is shared by every liker.
    // ------------------------------------------------------------------
    internal fun canonicalDedupKey(
        type: String,
        eventId: String,
        senderId: String,
        fallbackId: String = ""
    ): String {
        val cleanType = type.trim().lowercase()
        val cleanEvent = eventId.trim()
        return when {
            cleanEvent.isBlank() -> fallbackId.trim()
            cleanType in LIKE_TYPES && senderId.isNotBlank() ->
                "n_${cleanType}_${cleanEvent}_${senderId.trim()}"
            else -> "n_${cleanType}_$cleanEvent"
        }
    }

    private val LIKE_TYPES = setOf("like", "video_like", "reel_like", "reaction")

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

        val strings = stringsForContext(context)
        val notificationSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notificationAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val msgVibrationPattern = longArrayOf(0, 250, 150, 250)

        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            strings.notifChannelMessages,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = strings.notifChannelMessagesDesc
            enableVibration(true)
            vibrationPattern = msgVibrationPattern
            enableLights(true)
            setShowBadge(true)
            setSound(notificationSound, notificationAudio)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val socialChannel = NotificationChannel(
            CHANNEL_SOCIAL,
            strings.notifChannelSocial,
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = strings.notifChannelSocialDesc
            enableVibration(true)
            vibrationPattern = msgVibrationPattern
            enableLights(true)
            setShowBadge(true)
            setSound(notificationSound, notificationAudio)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val ringtoneUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val ringtoneAudio = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_RINGTONE)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        val callsChannel = NotificationChannel(
            CHANNEL_CALLS,
            strings.notifChannelCalls,
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = strings.notifChannelCallsDesc
            enableVibration(true)
            setVibrationPattern(longArrayOf(0, 500, 300, 500))
            enableLights(true)
            setShowBadge(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            setSound(ringtoneUri, ringtoneAudio)
        }

        val downloadsChannel = NotificationChannel(
            CHANNEL_DOWNLOADS,
            strings.notifChannelDownloads,
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = strings.notifChannelDownloadsDesc
            enableVibration(false)
            enableLights(false)
            setShowBadge(false)
            setSound(null, null)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }

        val syncChannel = NotificationChannel(
            CHANNEL_BACKGROUND_SYNC,
            strings.notifChannelSync,
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = strings.notifChannelSyncDesc
            setShowBadge(false)
            enableVibration(false)
            enableLights(false)
            setSound(null, null)
        }

        manager.createNotificationChannel(messagesChannel)
        manager.createNotificationChannel(socialChannel)
        manager.createNotificationChannel(callsChannel)
        manager.createNotificationChannel(downloadsChannel)
        manager.createNotificationChannel(syncChannel)
        // Retire the pre-split single channel so Settings shows the
        // WhatsApp-style set and nothing posts to the old bucket again.
        try {
            manager.deleteNotificationChannel(CHANNEL_LEGACY_ALERTS)
        } catch (_: Throwable) {
        }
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
            .setContentTitle(stringsForContext(context).tjChattActive)
            .setContentText(stringsForContext(context).readyIncoming)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(false)
            .setContentIntent(pendingIntent)
            .build()
    }

    // ------------------------------------------------------------------
    // Open-chat suppression state (set by MainActivity + chat screen)
    // ------------------------------------------------------------------

    fun setAppInForeground(foreground: Boolean) {
        appInForeground = foreground
    }

    fun setOpenConversation(conversationId: String?) {
        openConversationId = conversationId?.takeIf { it.isNotBlank() }
    }

    fun isConversationOpenInForeground(conversationId: String): Boolean =
        appInForeground &&
            conversationId.isNotBlank() &&
            openConversationId == conversationId

    // ------------------------------------------------------------------
    // Deep-link parsing (notification tap)
    // ------------------------------------------------------------------

    fun parseNotificationIntent(intent: Intent?, context: Context? = null): NotificationDeepLink? {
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
        return parseNotificationExtras(map, context)
    }

    internal fun parseNotificationExtras(extras: Map<String, String>, context: Context? = null): NotificationDeepLink? {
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
        val trusted = context != null && hasValidIntentToken(context, extras)
        // Forged-intent lock: MainActivity is exported, so any other
        // app could send nakli notif extras (message/call/live) and
        // force navigation, mark-read, or DM creation. Every real
        // notification PendingIntent we build stamps the per-install
        // token (message/social/call/feedback alike; FCM pushes are
        // data-only and re-shown by us with the token), so a deep
        // link without a valid token is ignored entirely: the app
        // just opens, no route/mark-read/create happens. Context is
        // always passed by MainActivity; null is unit tests only.
        if (context != null && !trusted) return null
        val action = if (trusted) {
            extras["call_action"] ?: extras["action"] ?: ""
        } else {
            ""
        }

        return NotificationDeepLink(
            type = type,
            targetId = targetId,
            conversationId = conversationId,
            callId = callId,
            recipientId = recipientId,
            action = action
        )
    }

    // ------------------------------------------------------------------
    // Persisted dedup + thread state
    // ------------------------------------------------------------------

    private fun loadStateLocked(context: Context) {
        if (stateLoaded) return
        stateLoaded = true
        try {
            val raw = context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(PREFS_STATE_KEY, null) ?: return
            val root = JSONObject(raw)
            val keys = root.optJSONArray("shownKeys") ?: JSONArray()
            for (i in 0 until keys.length()) {
                keys.optString(i).takeIf { it.isNotBlank() }?.let { shownKeys.add(it) }
            }
            val threadsJson = root.optJSONObject("threads") ?: JSONObject()
            val threadIds = threadsJson.keys()
            while (threadIds.hasNext()) {
                val convId = threadIds.next()
                val item = threadsJson.optJSONObject(convId) ?: continue
                val lines = mutableListOf<ChatLine>()
                val linesJson = item.optJSONArray("lines") ?: JSONArray()
                for (i in 0 until linesJson.length()) {
                    val line = linesJson.optJSONObject(i) ?: continue
                    lines.add(
                        ChatLine(
                            sender = line.optString("sender"),
                            text = line.optString("text"),
                            timestampMs = line.optLong("ts")
                        )
                    )
                }
                threads[convId] = MessageThread(
                    conversationId = convId,
                    title = item.optString("title"),
                    isGroup = item.optBoolean("isGroup"),
                    recipientId = item.optString("recipientId"),
                    senderId = item.optString("senderId"),
                    senderName = item.optString("senderName"),
                    avatarUrl = item.optString("avatarUrl"),
                    unreadCount = item.optInt("unreadCount"),
                    lines = lines
                )
            }
            socialCount = root.optInt("socialCount")
            val socialJson = root.optJSONArray("socialLines") ?: JSONArray()
            for (i in 0 until socialJson.length()) {
                socialJson.optString(i).takeIf { it.isNotBlank() }?.let { socialLines.add(it) }
            }
            val tagsJson = root.optJSONArray("socialTags") ?: JSONArray()
            for (i in 0 until tagsJson.length()) {
                tagsJson.optString(i).takeIf { it.isNotBlank() }?.let { socialTags.add(it) }
            }
        } catch (_: Throwable) {
            // Corrupt state must never break notifications; start fresh.
            shownKeys.clear()
            threads.clear()
            socialCount = 0
            socialLines.clear()
            socialTags.clear()
        }
    }

    private fun saveStateLocked(context: Context) {
        try {
            val threadsJson = JSONObject()
            for ((convId, thread) in threads) {
                val linesJson = JSONArray()
                for (line in thread.lines) {
                    linesJson.put(
                        JSONObject()
                            .put("sender", line.sender)
                            .put("text", line.text.take(200))
                            .put("ts", line.timestampMs)
                    )
                }
                threadsJson.put(
                    convId,
                    JSONObject()
                        .put("title", thread.title)
                        .put("isGroup", thread.isGroup)
                        .put("recipientId", thread.recipientId)
                        .put("senderId", thread.senderId)
                        .put("senderName", thread.senderName)
                        .put("avatarUrl", thread.avatarUrl)
                        .put("unreadCount", thread.unreadCount)
                        .put("lines", linesJson)
                )
            }
            val root = JSONObject()
                .put("shownKeys", JSONArray(shownKeys.toList()))
                .put("threads", threadsJson)
                .put("socialCount", socialCount)
                .put("socialLines", JSONArray(socialLines.toList()))
                .put("socialTags", JSONArray(socialTags.toList()))
            context.applicationContext
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(PREFS_STATE_KEY, root.toString())
                .apply()
        } catch (_: Throwable) {
        }
    }

    /** True (and records the key) when this event has not alerted before. */
    private fun markShownIfNewLocked(context: Context, dedupKey: String?): Boolean {
        loadStateLocked(context)
        if (dedupKey.isNullOrBlank()) return true
        if (!shownKeys.add(dedupKey)) return false
        while (shownKeys.size > MAX_DEDUP_KEYS) {
            val iterator = shownKeys.iterator()
            if (!iterator.hasNext()) break
            iterator.next()
            iterator.remove()
        }
        saveStateLocked(context)
        return true
    }

    /**
     * Logout/account switch: tray, dedup and thread history belong to the
     * old account and must never surface for the next one.
     */
    fun clearSessionNotificationState(context: Context) {
        synchronized(lock) {
            loadStateLocked(context)
            val nm = NotificationManagerCompat.from(context)
            for (convId in threads.keys) {
                try {
                    nm.cancel(messageTag(convId), messageNotificationId(convId))
                } catch (_: Throwable) {
                }
            }
            for (tag in socialTags) {
                try {
                    nm.cancel(tag, tag.hashCode())
                } catch (_: Throwable) {
                }
            }
            try {
                nm.cancel(MESSAGE_SUMMARY_TAG, MESSAGE_SUMMARY_ID)
                nm.cancel(SOCIAL_SUMMARY_TAG, SOCIAL_SUMMARY_ID)
                nm.cancel(CALL_NOTIFICATION_ID)
            } catch (_: Throwable) {
            }
            shownKeys.clear()
            threads.clear()
            socialCount = 0
            socialLines.clear()
            socialTags.clear()
            activeCallAlertId = null
            openConversationId = null
            saveStateLocked(context)
        }
    }

    // ------------------------------------------------------------------
    // Entry points: in-app notification doc + FCM/realtime alert
    // ------------------------------------------------------------------

    fun showActivityNotification(context: Context, notif: AppNotification) {
        if (notif.type == "call") return
        val dedupKey = canonicalDedupKey(
            type = notif.type,
            eventId = notif.eventId,
            senderId = notif.senderId,
            fallbackId = notif.id
        )
        if (notif.type == "message") {
            val sender = notif.senderName.ifBlank { stringsForContext(context).tjFriendFallback }
            // Stored body is the fixed English code "<sender> sent you a
            // message" (older docs: "<sender>: <preview>"). Render the
            // code in the receiver's language; a real preview passes as-is.
            val rawPreview = notif.body.removePrefix("$sender: ").trim()
            val preview = if (rawPreview.isBlank() ||
                rawPreview == "$sender sent you a message" ||
                rawPreview == "sent you a message"
            ) {
                stringsForContext(context).sentYouMessage
            } else {
                rawPreview
            }
            showAlertNotification(
                context = context,
                type = "message",
                title = sender,
                body = preview,
                targetId = notif.targetId,
                conversationId = notif.targetId,
                recipientId = notif.recipientId,
                senderId = notif.senderId,
                senderName = sender,
                dedupKey = dedupKey,
                sentAtMs = notif.createdAt?.toDate()?.time ?: 0L
            )
        } else {
            showAlertNotification(
                context = context,
                type = notif.type,
                title = notif.title.ifBlank { "TJ CHATT" },
                body = notif.body,
                targetId = notif.targetId,
                recipientId = notif.recipientId,
                senderId = notif.senderId,
                senderName = notif.senderName,
                dedupKey = dedupKey,
                sentAtMs = notif.createdAt?.toDate()?.time ?: 0L
            )
        }
    }

    fun showAlertNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        targetId: String = "",
        conversationId: String = "",
        recipientId: String = "",
        senderId: String = "",
        senderName: String = "",
        senderAvatarUrl: String = "",
        conversationTitle: String = "",
        isGroup: Boolean = false,
        eventId: String = "",
        dedupKey: String? = null,
        sentAtMs: Long = 0L
    ) {
        val cleanType = type.trim().lowercase().ifBlank { "message" }
        val effectiveDedupKey = dedupKey?.takeIf { it.isNotBlank() }
            ?: canonicalDedupKey(cleanType, eventId, senderId)
                .takeIf { it.isNotBlank() }
        synchronized(lock) {
            if (!markShownIfNewLocked(context, effectiveDedupKey)) return
        }
        ensureChannels(context)
        if (cleanType == "message") {
            showMessageNotification(
                context = context,
                conversationId = conversationId.ifBlank { targetId },
                recipientId = recipientId,
                senderId = senderId,
                senderName = senderName.ifBlank { title },
                preview = body.ifBlank { stringsForContext(context).sentYouMessage },
                senderAvatarUrl = senderAvatarUrl,
                conversationTitle = conversationTitle,
                isGroup = isGroup,
                sentAtMs = if (sentAtMs > 0) sentAtMs else System.currentTimeMillis()
            )
        } else {
            showSocialNotification(
                context = context,
                type = cleanType,
                title = title.ifBlank { senderName.ifBlank { "TJ CHATT" } },
                body = body,
                targetId = targetId,
                recipientId = recipientId,
                senderId = senderId,
                senderAvatarUrl = senderAvatarUrl,
                dedupKey = effectiveDedupKey,
                sentAtMs = if (sentAtMs > 0) sentAtMs else System.currentTimeMillis()
            )
        }
    }

    // ------------------------------------------------------------------
    // Messages: MessagingStyle per chat + grouped summary
    // ------------------------------------------------------------------

    private fun messageTag(conversationId: String): String = "msg_$conversationId"

    private fun messageNotificationId(conversationId: String): Int =
        messageTag(conversationId).hashCode()

    private fun showMessageNotification(
        context: Context,
        conversationId: String,
        recipientId: String,
        senderId: String,
        senderName: String,
        preview: String,
        senderAvatarUrl: String,
        conversationTitle: String,
        isGroup: Boolean,
        sentAtMs: Long
    ) {
        if (conversationId.isBlank()) return
        // WhatsApp rule: the chat on screen never alerts. The dedup key was
        // already recorded, so leaving the chat cannot resurrect it.
        if (isConversationOpenInForeground(conversationId)) return
        if (!canPostNotifications(context)) return

        val thread: MessageThread
        synchronized(lock) {
            loadStateLocked(context)
            thread = threads.getOrPut(conversationId) {
                MessageThread(
                    conversationId = conversationId,
                    title = "",
                    isGroup = false,
                    recipientId = "",
                    senderId = "",
                    senderName = "",
                    avatarUrl = "",
                    unreadCount = 0,
                    lines = mutableListOf()
                )
            }
            if (conversationTitle.isNotBlank()) thread.title = conversationTitle
            if (isGroup) thread.isGroup = true
            if (recipientId.isNotBlank()) thread.recipientId = recipientId
            if (senderId.isNotBlank()) thread.senderId = senderId
            thread.senderName = senderName.ifBlank { stringsForContext(context).tjFriendFallback }
            if (senderAvatarUrl.isNotBlank()) thread.avatarUrl = senderAvatarUrl
            thread.unreadCount += 1
            thread.lines.add(ChatLine(thread.senderName, preview.take(500), sentAtMs))
            while (thread.lines.size > MAX_LINES_PER_THREAD) thread.lines.removeAt(0)
            saveStateLocked(context)
        }

        postMessageThread(context, thread, alert = true)
        postMessageSummary(context)
        maybeFetchAvatar(context, thread)
    }

    private fun postMessageThread(context: Context, thread: MessageThread, alert: Boolean) {
        val strings = stringsForContext(context)
        val conversationId = thread.conversationId
        val displayTitle = when {
            thread.isGroup && thread.title.isNotBlank() -> thread.title
            thread.isGroup -> strings.groupChatLabel
            else -> thread.senderName.ifBlank { strings.tjFriendFallback }
        }
        val avatar = synchronized(lock) { avatarCache[thread.senderId] }
        val senderPerson = Person.Builder()
            .setName(thread.senderName.ifBlank { strings.tjFriendFallback })
            .setKey(thread.senderId.ifBlank { conversationId })
            .apply {
                if (avatar != null && !thread.isGroup) {
                    setIcon(IconCompat.createWithBitmap(avatar))
                }
            }
            .build()
        val style = NotificationCompat.MessagingStyle(senderPerson)
            .setGroupConversation(thread.isGroup)
        if (thread.isGroup) style.setConversationTitle(displayTitle)
        for (line in thread.lines) {
            val linePerson = if (line.sender == thread.senderName) {
                senderPerson
            } else {
                Person.Builder().setName(line.sender).build()
            }
            style.addMessage(line.text, line.timestampMs, linePerson)
        }
        val lastLine = thread.lines.lastOrNull()
        val contentText = when {
            lastLine == null -> strings.sentYouMessage
            thread.isGroup -> "${lastLine.sender}: ${lastLine.text}"
            else -> lastLine.text
        }

        val contentIntent = mainActivityIntent(
            context = context,
            requestCode = messageNotificationId(conversationId),
            extras = mapOf(
                "notif_type" to "message",
                "notif_target" to conversationId,
                "conversation_id" to conversationId,
                "recipient_id" to thread.recipientId
            )
        )

        val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(displayTitle)
            .setContentText(contentText)
            .setStyle(style)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .lockscreenPrivacy(context, CHANNEL_MESSAGES)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(!alert)
            .setNumber(thread.unreadCount)
            .setWhen(lastLine?.timestampMs ?: System.currentTimeMillis())
            .setShowWhen(true)
            .setGroup(GROUP_MESSAGES)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(contentIntent)
            .setDeleteIntent(
                messageActionPendingIntent(
                    context, TjMessageActionReceiver.ACTION_DISMISSED, thread
                )
            )

        if (avatar != null && !thread.isGroup) {
            builder.setLargeIcon(avatar)
        }

        // Reply + Mark as read need a known own-account id so the receiver
        // can refuse actions after an account switch.
        if (thread.recipientId.isNotBlank()) {
            val remoteInput = RemoteInput.Builder(TjMessageActionReceiver.KEY_REPLY_TEXT)
                .setLabel(strings.replyAction)
                .build()
            val replyAction = NotificationCompat.Action.Builder(
                R.drawable.ic_tj_notification,
                strings.replyAction,
                messageActionPendingIntent(context, TjMessageActionReceiver.ACTION_REPLY, thread)
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(false)
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_REPLY)
                .setShowsUserInterface(false)
                .build()
            val markReadAction = NotificationCompat.Action.Builder(
                R.drawable.ic_tj_notification,
                strings.markAsReadAction,
                messageActionPendingIntent(context, TjMessageActionReceiver.ACTION_MARK_READ, thread)
            )
                .setSemanticAction(NotificationCompat.Action.SEMANTIC_ACTION_MARK_AS_READ)
                .setShowsUserInterface(false)
                .build()
            builder.addAction(replyAction)
            builder.addAction(markReadAction)
        }

        try {
            NotificationManagerCompat.from(context).notify(
                messageTag(conversationId),
                messageNotificationId(conversationId),
                builder.build()
            )
        } catch (_: SecurityException) {
        }
    }

    private fun postMessageSummary(context: Context) {
        val snapshot: List<MessageThread>
        synchronized(lock) {
            loadStateLocked(context)
            snapshot = threads.values.filter { it.unreadCount > 0 }
        }
        val nm = NotificationManagerCompat.from(context)
        if (snapshot.isEmpty()) {
            try {
                nm.cancel(MESSAGE_SUMMARY_TAG, MESSAGE_SUMMARY_ID)
            } catch (_: Throwable) {
            }
            return
        }
        val totalMessages = snapshot.sumOf { it.unreadCount }
        val chatCount = snapshot.size
        val strings = stringsForContext(context)
        val summaryText = when {
            totalMessages == 1 && chatCount == 1 -> strings.summaryOneNewMessage
            chatCount == 1 -> strings.summaryMessagesCount.format(totalMessages)
            else -> strings.summaryMessagesFromChats.format(totalMessages, chatCount)
        }
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("TJ CHATT")
            .setSummaryText(summaryText)
        for (thread in snapshot.take(MAX_LINES_PER_THREAD)) {
            val last = thread.lines.lastOrNull() ?: continue
            val name = when {
                thread.isGroup && thread.title.isNotBlank() -> thread.title
                thread.isGroup -> last.sender
                else -> thread.senderName
            }
            inbox.addLine("$name: ${last.text}")
        }
        val contentIntent = mainActivityIntent(
            context = context,
            requestCode = MESSAGE_SUMMARY_ID,
            extras = mapOf("notif_type" to "message")
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_MESSAGES)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("TJ CHATT")
            .setContentText(summaryText)
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .lockscreenPrivacy(context, CHANNEL_MESSAGES)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setNumber(totalMessages)
            .setGroup(GROUP_MESSAGES)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(contentIntent)
        try {
            nm.notify(MESSAGE_SUMMARY_TAG, MESSAGE_SUMMARY_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    /**
     * Opening (or replying in / marking read) a chat clears its tray
     * notification, thread history and summary count — badge stays honest.
     */
    fun cancelConversationNotification(context: Context, conversationId: String) {
        if (conversationId.isBlank()) return
        synchronized(lock) {
            loadStateLocked(context)
            threads.remove(conversationId)
            saveStateLocked(context)
        }
        try {
            NotificationManagerCompat.from(context).cancel(
                messageTag(conversationId),
                messageNotificationId(conversationId)
            )
        } catch (_: Throwable) {
        }
        postMessageSummary(context)
    }

    /** Mark-all-read from the notifications list clears the message tray. */
    fun cancelAllMessageNotifications(context: Context) {
        val convIds: List<String>
        synchronized(lock) {
            loadStateLocked(context)
            convIds = threads.keys.toList()
            threads.clear()
            saveStateLocked(context)
        }
        val nm = NotificationManagerCompat.from(context)
        for (convId in convIds) {
            try {
                nm.cancel(messageTag(convId), messageNotificationId(convId))
            } catch (_: Throwable) {
            }
        }
        try {
            nm.cancel(MESSAGE_SUMMARY_TAG, MESSAGE_SUMMARY_ID)
        } catch (_: Throwable) {
        }
    }

    // ------------------------------------------------------------------
    // Social: grouped likes/comments/friend requests/live/follow
    // ------------------------------------------------------------------

    private fun showSocialNotification(
        context: Context,
        type: String,
        title: String,
        body: String,
        targetId: String,
        recipientId: String,
        senderId: String,
        senderAvatarUrl: String,
        dedupKey: String?,
        sentAtMs: Long
    ) {
        if (!canPostNotifications(context)) return
        val tag = "social_${(dedupKey ?: "${type}_$targetId").take(80)}"
        synchronized(lock) {
            loadStateLocked(context)
            socialCount += 1
            val line = if (body.isNotBlank()) "$title: $body" else title
            socialLines.add(line.take(200))
            while (socialLines.size > MAX_SOCIAL_LINES) socialLines.removeAt(0)
            socialTags.add(tag)
            saveStateLocked(context)
        }
        val contentIntent = mainActivityIntent(
            context = context,
            requestCode = tag.hashCode(),
            extras = mapOf(
                "notif_type" to type,
                "notif_target" to targetId,
                "recipient_id" to recipientId
            )
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_SOCIAL)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .lockscreenPrivacy(context, CHANNEL_SOCIAL)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setCategory(
                when (type) {
                    "friend_request", "friend_accepted", "follow" ->
                        NotificationCompat.CATEGORY_SOCIAL
                    else -> NotificationCompat.CATEGORY_EVENT
                }
            )
            .setAutoCancel(true)
            .setWhen(sentAtMs)
            .setShowWhen(true)
            .setGroup(GROUP_SOCIAL)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(contentIntent)
            .setDeleteIntent(socialDismissPendingIntent(context, tag))
        val avatar = synchronized(lock) { avatarCache[senderId] }
        if (avatar != null) builder.setLargeIcon(avatar)
        try {
            NotificationManagerCompat.from(context).notify(tag, tag.hashCode(), builder.build())
        } catch (_: SecurityException) {
        }
        postSocialSummary(context)
        if (avatar == null && senderAvatarUrl.isNotBlank() && senderId.isNotBlank()) {
            fetchAvatar(senderId, senderAvatarUrl) { bitmap ->
                if (bitmap != null && isNotificationActive(context, tag)) {
                    builder.setLargeIcon(bitmap).setOnlyAlertOnce(true)
                    try {
                        NotificationManagerCompat.from(context)
                            .notify(tag, tag.hashCode(), builder.build())
                    } catch (_: SecurityException) {
                    }
                }
            }
        }
    }

    private fun postSocialSummary(context: Context) {
        val count: Int
        val lines: List<String>
        synchronized(lock) {
            loadStateLocked(context)
            count = socialCount
            lines = socialLines.toList()
        }
        val nm = NotificationManagerCompat.from(context)
        if (count <= 0) {
            try {
                nm.cancel(SOCIAL_SUMMARY_TAG, SOCIAL_SUMMARY_ID)
            } catch (_: Throwable) {
            }
            return
        }
        val strings = stringsForContext(context)
        val summaryText = if (count == 1) strings.summaryOneNewNotification else strings.summaryNotificationsCount.format(count)
        val inbox = NotificationCompat.InboxStyle()
            .setBigContentTitle("TJ CHATT")
            .setSummaryText(summaryText)
        for (line in lines) inbox.addLine(line)
        val contentIntent = mainActivityIntent(
            context = context,
            requestCode = SOCIAL_SUMMARY_ID,
            extras = mapOf("notif_type" to "social")
        )
        val builder = NotificationCompat.Builder(context, CHANNEL_SOCIAL)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle("TJ CHATT")
            .setContentText(summaryText)
            .setStyle(inbox)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .lockscreenPrivacy(context, CHANNEL_SOCIAL)
            .setAutoCancel(true)
            .setOnlyAlertOnce(true)
            .setNumber(count)
            .setGroup(GROUP_SOCIAL)
            .setGroupSummary(true)
            .setGroupAlertBehavior(NotificationCompat.GROUP_ALERT_CHILDREN)
            .setContentIntent(contentIntent)
        try {
            nm.notify(SOCIAL_SUMMARY_TAG, SOCIAL_SUMMARY_ID, builder.build())
        } catch (_: SecurityException) {
        }
    }

    /** Called by the receiver when a social notification is swiped away. */
    fun onSocialNotificationDismissed(context: Context, tag: String) {
        synchronized(lock) {
            loadStateLocked(context)
            if (socialTags.remove(tag)) {
                socialCount = (socialCount - 1).coerceAtLeast(0)
                if (socialCount == 0) socialLines.clear()
                saveStateLocked(context)
            }
        }
        postSocialSummary(context)
    }

    /** Notifications screen opened / mark-all-read: clear the social tray. */
    fun cancelSocialNotifications(context: Context) {
        val tags: List<String>
        synchronized(lock) {
            loadStateLocked(context)
            tags = socialTags.toList()
            socialTags.clear()
            socialCount = 0
            socialLines.clear()
            saveStateLocked(context)
        }
        val nm = NotificationManagerCompat.from(context)
        for (tag in tags) {
            try {
                nm.cancel(tag, tag.hashCode())
            } catch (_: Throwable) {
            }
        }
        try {
            nm.cancel(SOCIAL_SUMMARY_TAG, SOCIAL_SUMMARY_ID)
        } catch (_: Throwable) {
        }
    }

    // ------------------------------------------------------------------
    // Downloads channel
    // ------------------------------------------------------------------

    fun showDownloadProgress(
        context: Context,
        notificationId: Int,
        kind: TjDownloadKind,
        percent: Int?
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val strings = stringsForContext(context)
        val label = when (kind) {
            TjDownloadKind.IMAGE -> strings.downloadingPhoto
            TjDownloadKind.VIDEO -> strings.downloadingVideo
            TjDownloadKind.AUDIO -> strings.downloadingVoiceNote
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(label)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_PROGRESS)
            .lockscreenPrivacy(context, CHANNEL_DOWNLOADS)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
        if (percent != null) {
            builder.setProgress(100, percent.coerceIn(0, 100), false)
            builder.setContentText("$percent%")
        } else {
            builder.setProgress(0, 0, true)
        }
        try {
            NotificationManagerCompat.from(context)
                .notify("download_$notificationId", notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showDownloadComplete(
        context: Context,
        notificationId: Int,
        displayName: String,
        uri: Uri?,
        mimeType: String
    ) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(stringsForContext(context).downloadCompleteTitle)
            .setContentText(displayName)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .lockscreenPrivacy(context, CHANNEL_DOWNLOADS)
            .setAutoCancel(true)
            .setShowWhen(true)
        if (uri != null && MediaDownloadHelper.isSafeViewUri(uri)) {
            val viewIntent = MediaDownloadHelper.viewIntent(uri, mimeType)
            builder.setContentIntent(
                PendingIntent.getActivity(
                    context,
                    notificationId,
                    viewIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
        }
        try {
            NotificationManagerCompat.from(context)
                .notify("download_$notificationId", notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    fun showDownloadFailed(context: Context, notificationId: Int, message: String) {
        if (!canPostNotifications(context)) return
        ensureChannels(context)
        val builder = NotificationCompat.Builder(context, CHANNEL_DOWNLOADS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(stringsForContext(context).downloadFailedTitle)
            .setContentText(message.ifBlank { stringsForContext(context).tryAgainLabel })
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_ERROR)
            .lockscreenPrivacy(context, CHANNEL_DOWNLOADS)
            .setAutoCancel(true)
        try {
            NotificationManagerCompat.from(context)
                .notify("download_$notificationId", notificationId, builder.build())
        } catch (_: SecurityException) {
        }
    }

    // ------------------------------------------------------------------
    // Incoming calls (style only; call logic untouched)
    // ------------------------------------------------------------------

    fun showIncomingCallNotification(context: Context, call: CallSession) {
        val strings = stringsForContext(context)
        val title = if (call.callType == "video") strings.incomingVideoCall else strings.incomingVoiceCall
        val body = strings.callingYouOnTj.format(call.callerName.ifBlank { strings.tjFriendFallback })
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
        synchronized(lock) {
            if (activeCallAlertId == normalizedCallId) return
            // Same canonical key as every other source: a call already
            // alerted via FCM never re-rings from the Firestore listener.
            if (!markShownIfNewLocked(
                    context,
                    canonicalDedupKey("call", callId, callerId)
                        .takeIf { it.isNotBlank() }
                )
            ) {
                return
            }
            activeCallAlertId = normalizedCallId
        }
        ensureChannels(context)

        val contentIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra("notif_type", "call")
            putExtra("call_id", callId)
            // Stamp the token here too: body/full-screen tap is a real
            // notification route and must pass the forged-intent lock.
            putExtra(EXTRA_INTENT_TOKEN, intentToken(context))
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
            putExtra(EXTRA_INTENT_TOKEN, intentToken(context))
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

        val strings = stringsForContext(context)
        val displayCaller = callerName.ifBlank {
            body.substringBefore(" is calling").ifBlank {
                if (title in ENGLISH_CALL_TITLES) strings.tjFriendFallback
                else title.ifBlank { strings.tjFriendFallback }
            }
        }
        // FCM/stored call text arrives as fixed English; render it in the
        // receiver's language. Unknown custom text passes through.
        val displayTitle = when {
            title.isBlank() || title in ENGLISH_CALL_TITLES ->
                if (isVideoCall || title == "Incoming Video Call") {
                    strings.incomingVideoCall
                } else {
                    strings.incomingVoiceCall
                }
            else -> title
        }
        val displayBody = when {
            body.isBlank() -> strings.tapToAnswerTj
            body == "$displayCaller is calling you" ||
                body == "$displayCaller is calling you on TJ CHATT" ->
                strings.callingYouOnTj.format(displayCaller)
            else -> body
        }
        val callerPerson = Person.Builder()
            .setName(displayCaller)
            .setKey(callerId.ifBlank { normalizedCallId })
            .setImportant(true)
            .build()

        val tag = if (callId.isNotBlank()) "call_$callId" else "call_active"
        val builder = NotificationCompat.Builder(context, CHANNEL_CALLS)
            .setSmallIcon(R.drawable.ic_tj_notification)
            .setColor(NOTIFICATION_ACCENT_COLOR)
            .setContentTitle(displayTitle)
            .setContentText(displayBody)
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
        synchronized(lock) {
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

    // ------------------------------------------------------------------
    // PendingIntent + avatar helpers
    // ------------------------------------------------------------------

    private fun mainActivityIntent(
        context: Context,
        requestCode: Int,
        extras: Map<String, String>
    ): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            // Unique data URI per destination so PendingIntents for
            // different chats never overwrite each other's extras.
            data = Uri.parse(
                "tjchatt://notification/${extras["notif_type"].orEmpty()}/" +
                    extras["conversation_id"].orEmpty()
                        .ifBlank { extras["notif_target"].orEmpty() }
            )
            for ((key, value) in extras) {
                if (value.isNotBlank()) putExtra(key, value)
            }
            putExtra(EXTRA_INTENT_TOKEN, intentToken(context))
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun messageActionPendingIntent(
        context: Context,
        action: String,
        thread: MessageThread
    ): PendingIntent {
        val intent = Intent(context, TjMessageActionReceiver::class.java).apply {
            this.action = action
            data = Uri.parse("tjchatt://message-action/${thread.conversationId}/$action")
            putExtra(TjMessageActionReceiver.EXTRA_CONVERSATION_ID, thread.conversationId)
            putExtra(TjMessageActionReceiver.EXTRA_RECIPIENT_ID, thread.recipientId)
        }
        // RemoteInput fill-in requires a mutable PendingIntent on S+.
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or
            if (action == TjMessageActionReceiver.ACTION_REPLY) {
                PendingIntent.FLAG_MUTABLE
            } else {
                PendingIntent.FLAG_IMMUTABLE
            }
        return PendingIntent.getBroadcast(
            context,
            "${thread.conversationId}_$action".hashCode(),
            intent,
            flags
        )
    }

    private fun socialDismissPendingIntent(context: Context, tag: String): PendingIntent {
        val intent = Intent(context, TjMessageActionReceiver::class.java).apply {
            action = TjMessageActionReceiver.ACTION_SOCIAL_DISMISSED
            data = Uri.parse("tjchatt://social-dismissed/$tag")
            putExtra(TjMessageActionReceiver.EXTRA_SOCIAL_TAG, tag)
        }
        return PendingIntent.getBroadcast(
            context,
            "dismiss_$tag".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun isNotificationActive(context: Context, tag: String): Boolean = try {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE)
            as? NotificationManager
        manager?.activeNotifications?.any { it.tag == tag } == true
    } catch (_: Throwable) {
        false
    }

    /**
     * Sender avatar as large icon / Person icon. Fetched only from the
     * same CDN allowlist as downloads, size-capped, and applied as a
     * silent repost so the first alert is never delayed by the network.
     * If the user already dismissed the notification it stays dismissed.
     */
    private fun maybeFetchAvatar(context: Context, thread: MessageThread) {
        if (thread.isGroup || thread.senderId.isBlank() || thread.avatarUrl.isBlank()) return
        synchronized(lock) {
            if (avatarCache.containsKey(thread.senderId)) return
        }
        val conversationId = thread.conversationId
        fetchAvatar(thread.senderId, thread.avatarUrl) { bitmap ->
            if (bitmap == null) return@fetchAvatar
            val current: MessageThread?
            synchronized(lock) {
                loadStateLocked(context)
                current = threads[conversationId]
            }
            if (current != null && isNotificationActive(context, messageTag(conversationId))) {
                postMessageThread(context, current, alert = false)
            }
        }
    }

    private fun fetchAvatar(senderId: String, avatarUrl: String, onDone: (Bitmap?) -> Unit) {
        if (!MediaDownloadHelper.isAllowedDownloadUrl(avatarUrl)) {
            onDone(null)
            return
        }
        avatarScope.launch {
            val bitmap = try {
                val request = Request.Builder()
                    .url(avatarUrl)
                    .header("User-Agent", "TJ CHATT Android")
                    .build()
                avatarHttpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val bytes = response.body?.byteStream()?.use { input ->
                        val buffer = ByteArray(MAX_AVATAR_BYTES + 1)
                        var total = 0
                        while (total < buffer.size) {
                            val read = input.read(buffer, total, buffer.size - total)
                            if (read < 0) break
                            total += read
                        }
                        if (total > MAX_AVATAR_BYTES) null else buffer.copyOf(total)
                    } ?: return@use null
                    // Bitmap-bomb lock: chhoti file mein bari tasveer
                    // (16000x16000) poori decode karne se OOM crash hota
                    // tha. Pehle size parho, phir sampled chhota decode.
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@use null
                    val decodeOpts = BitmapFactory.Options().apply {
                        inSampleSize = avatarSampleSize(bounds.outWidth, bounds.outHeight)
                        inPreferredConfig = Bitmap.Config.ARGB_8888
                    }
                    val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, decodeOpts)
                        ?: return@use null
                    circleCrop(decoded)
                }
            } catch (_: Throwable) {
                null
            }
            if (bitmap != null) {
                synchronized(lock) {
                    if (avatarCache.size > 50) avatarCache.clear()
                    avatarCache[senderId] = bitmap
                }
            }
            onDone(bitmap)
        }
    }

    /** 512px se bari tasveer kitni chhoti decode ho (power of two). */
    internal fun avatarSampleSize(width: Int, height: Int, maxDim: Int = 512): Int {
        var sample = 1
        while (width / (sample * 2) >= maxDim && height / (sample * 2) >= maxDim ||
            maxOf(width, height) / (sample * 2) >= maxDim * 2
        ) {
            sample *= 2
            if (sample >= 64) break
        }
        return sample
    }

    private fun circleCrop(source: Bitmap): Bitmap {
        val size = minOf(source.width, source.height).coerceAtMost(256)
        if (size <= 0) return source
        val squared = Bitmap.createBitmap(
            source,
            (source.width - size) / 2,
            (source.height - size) / 2,
            size,
            size
        )
        val output = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val rect = Rect(0, 0, size, size)
        canvas.drawOval(RectF(rect), paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(squared, rect, rect, paint)
        return output
    }
}
