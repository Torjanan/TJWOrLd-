package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.CrashReporter
import com.example.core.NotificationDeepLink
import com.example.core.PreferencesManager
import com.example.core.TjNotificationHelper
import com.example.core.configureAppCheck
import com.example.ui.navigation.TjChattRoot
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
        pendingDeepLink.value = TjNotificationHelper.parseNotificationIntent(intent)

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
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        configureAppCheck(this, intent)
        TjNotificationHelper.parseNotificationIntent(intent)?.let { link ->
            pendingDeepLink.value = link
        }
    }
}
