package com.torjanan.tjchatt.call

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.torjanan.tjchatt.MainActivity
import com.torjanan.tjchatt.R
import com.torjanan.tjchatt.core.stringsForContext
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Foreground service with `mediaProjection` type required by Android 14+ (API 34+)
 * before calling `MediaProjectionManager.getMediaProjection` / `ScreenCapturerAndroid.startCapture`.
 */
class ScreenShareForegroundService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopForegroundSafely()
            stopSelf()
            return START_NOT_STICKY
        }

        return try {
            ensureChannel(this)
            val notification = buildNotification(this)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            activeStartDeferred?.complete(true)
            START_NOT_STICKY
        } catch (t: Throwable) {
            Log.e(TAG, "Failed to enter mediaProjection foreground state", t)
            activeStartDeferred?.complete(false)
            stopSelf()
            START_NOT_STICKY
        }
    }

    override fun onDestroy() {
        stopForegroundSafely()
        super.onDestroy()
    }

    private fun stopForegroundSafely() {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                @Suppress("DEPRECATION")
                stopForeground(true)
            }
        } catch (_: Throwable) {
        }
    }

    companion object {
        private const val TAG = "ScreenShareFgs"
        private const val CHANNEL_ID = "tj_screen_share_channel"
        private const val NOTIFICATION_ID = 7002
        private const val ACTION_STOP = "com.torjanan.tjchatt.call.ACTION_STOP_SCREEN_SHARE_FGS"

        @Volatile
        private var activeStartDeferred: CompletableDeferred<Boolean>? = null

        suspend fun startAndAwait(context: Context): Boolean {
            val appCtx = context.applicationContext
            val deferred = CompletableDeferred<Boolean>()
            activeStartDeferred = deferred
            return try {
                val intent = Intent(appCtx, ScreenShareForegroundService::class.java)
                ContextCompat.startForegroundService(appCtx, intent)
                withTimeoutOrNull(4_000L) { deferred.await() } ?: false
            } catch (t: Throwable) {
                Log.e(TAG, "Unable to start ScreenShareForegroundService", t)
                false
            } finally {
                if (activeStartDeferred === deferred) {
                    activeStartDeferred = null
                }
            }
        }

        fun stop(context: Context) {
            val appCtx = context.applicationContext
            activeStartDeferred?.complete(false)
            activeStartDeferred = null
            try {
                appCtx.stopService(Intent(appCtx, ScreenShareForegroundService::class.java))
            } catch (_: Throwable) {
            }
        }

        private fun ensureChannel(context: Context) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            // Re-creating with the same id updates name/description to
            // the current language; importance/user settings stay.
            val strings = stringsForContext(context)
            val channel = NotificationChannel(
                CHANNEL_ID,
                strings.screenShareChannel,
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = strings.screenShareChannelDesc
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }

        private fun buildNotification(context: Context): Notification {
            val launchIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                NOTIFICATION_ID,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            return NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_tj_notification)
                .setColor(0xFF0A6836.toInt())
                .setContentTitle(stringsForContext(context).screenShareNotifTitle)
                .setContentText(stringsForContext(context).screenBeingShared)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setContentIntent(contentPendingIntent)
                .build()
        }
    }
}
