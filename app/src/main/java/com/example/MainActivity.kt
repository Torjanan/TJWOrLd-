package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.example.core.CrashReporter
import com.example.core.PreferencesManager
import com.example.core.configureAppCheck
import com.example.ui.navigation.TjChattRoot

/**
 * Main entry point for TJ CHATT.
 * Installs CrashReporter, initializes Firebase App Check, and configures edge-to-edge rendering.
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        CrashReporter.install(applicationContext)

        // Configure Firebase App Check before Compose UI or any Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        val preferencesManager = PreferencesManager(applicationContext)

        setContent {
            TjChattRoot(preferencesManager = preferencesManager)
        }
    }
}
