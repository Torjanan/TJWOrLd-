package com.torjanan.tjchatt

import android.app.Application
import com.torjanan.tjchatt.core.configureAppCheck

/**
 * Process entry point. App Check must be installed here, not only in
 * MainActivity: a killed app can be woken by a push, a notification
 * action (call answer/decline, message reply, mark-read) or the
 * realtime notification service without any activity ever opening,
 * and those paths touch Firestore. If App Check enforcement is ever
 * turned on, background work without the provider installed would
 * fail closed and break calls/replies. configureAppCheck is
 * idempotent, so MainActivity calling it again is harmless.
 * Security: no intent is available here, so no debug secret can be
 * supplied from outside; the debug provider generates its own.
 */
class TjChattApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        configureAppCheck(this, null)
    }
}
