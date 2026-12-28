package com.torjanan.tjchatt

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.torjanan.tjchatt.core.TjNotificationHelper
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Nakli notification intent lock: MainActivity exported hai, is liye
 * dusri app ke bheje hue message/call/live extras baghair per-install
 * token ke bilkul ignore hone chahiye (na navigation, na mark-read,
 * na DM create). Asli notification token ke saath route khulta hai.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ForgedNotificationIntentTest {

    private val context: Context
        get() = ApplicationProvider.getApplicationContext()

    @Test
    fun forgedMessageExtrasWithoutTokenAreIgnored() {
        val link = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "message",
                "conversation_id" to "alice_123_bob_456",
                "recipient_id" to "bob_456",
            ),
            context,
        )
        assertNull(link)
    }

    @Test
    fun forgedCallAcceptWithWrongTokenIsIgnored() {
        seedToken("real-token-value-that-is-long-enough-1234567890")
        val link = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "call",
                "call_id" to "call_1",
                "call_action" to "accept",
                "tj_intent_token" to "nakli-token",
            ),
            context,
        )
        assertNull(link)
    }

    @Test
    fun realNotificationWithValidTokenRoutes() {
        val token = "real-token-value-that-is-long-enough-1234567890"
        seedToken(token)
        val link = TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "notif_type" to "message",
                "conversation_id" to "alice_123_bob_456",
                "tj_intent_token" to token,
            ),
            context,
        )
        assertNotNull(link)
    }

    private fun seedToken(token: String) {
        context.getSharedPreferences("tj_notification_state", Context.MODE_PRIVATE)
            .edit().putString("intent_token", token).commit()
    }
}
