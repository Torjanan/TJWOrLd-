package com.torjanan.tjchatt

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.torjanan.tjchatt.core.CrashReporter
import com.torjanan.tjchatt.core.NotificationDeepLink
import com.torjanan.tjchatt.core.PreferencesManager
import com.torjanan.tjchatt.core.TjNotificationHelper
import com.torjanan.tjchatt.core.configureAppCheck
import com.torjanan.tjchatt.ui.navigation.TjChattRoot
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * Main entry point for TJ CHATT.
 * Installs CrashReporter, initializes Firebase App Check, handles notification tap deep links,
 * and configures edge-to-edge rendering.
 */
class MainActivity : ComponentActivity() {
    private val pendingDeepLink = MutableStateFlow<NotificationDeepLink?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        CrashReporter.install(applicationContext)

        // Configure Firebase App Check before Compose UI or any Firebase calls
        configureAppCheck(this, intent)
        TjNotificationHelper.ensureChannels(applicationContext)
        pendingDeepLink.value = TjNotificationHelper.parseNotificationIntent(intent, this)

        enableEdgeToEdge()
        val preferencesManager = PreferencesManager(applicationContext)

        setContent {
            val deepLink = pendingDeepLink.collectAsStateWithLifecycle().value
            TjChattRoot(
                preferencesManager = preferencesManager,
                pendingDeepLink = deepLink,
                onDeepLinkConsumed = { pendingDeepLink.value = null }
            )
        }

        // The theme window background is the creamy rose splash that covers
        // cold start (no blank white frame). Once Compose content is set,
        // drop back to plain cream so the rose never shows through behind
        // a transparent screen. The system starting window keeps showing
        // the splash until Compose draws its first frame, so this swap
        // cannot reopen a blank gap.
        window.setBackgroundDrawableResource(R.color.tj_cream)
    }

    override fun onResume() {
        super.onResume()
        // Open-chat notification suppression only applies in foreground.
        TjNotificationHelper.setAppInForeground(true)
    }

    override fun onPause() {
        TjNotificationHelper.setAppInForeground(false)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        TjNotificationHelper.parseNotificationIntent(intent, this)?.let { link ->
            pendingDeepLink.value = link
        }
    }
}
