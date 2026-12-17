package com.torjanan.tjchatt

import com.torjanan.tjchatt.call.CallMediaPhase
import com.torjanan.tjchatt.call.CallMediaStatus
import com.torjanan.tjchatt.call.TurnCredentialProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnAndConfigUnitTest {

    @Test
    fun turnEndpointValidation_acceptsHttpsAndRejectsEmbeddedSecretsOrInvalidSchemes() {
        assertTrue(TurnCredentialProvider.isValidTurnEndpointUrl("https://turn-broker.example.com/turn-credentials"))
        assertTrue(TurnCredentialProvider.isValidTurnEndpointUrl("http://10.0.2.2:8080/turn-credentials"))
        assertTrue(TurnCredentialProvider.isValidTurnEndpointUrl("http://localhost:8080/turn-credentials"))
        // Plain HTTP to a public host would expose the Firebase bearer token.
        assertFalse(TurnCredentialProvider.isValidTurnEndpointUrl("http://turn-broker.example.com/turn-credentials"))
        assertFalse(TurnCredentialProvider.isValidTurnEndpointUrl(""))
        assertFalse(TurnCredentialProvider.isValidTurnEndpointUrl("turn:turn.example.com:3478"))
        assertFalse(TurnCredentialProvider.isValidTurnEndpointUrl("https://user:pass@turn-broker.example.com/turn"))
    }

    @Test
    fun authenticatedTurnEntry_requiresTurnSchemeAndNonBlankCredentials() {
        assertTrue(
            TurnCredentialProvider.isAuthenticatedTurnEntry(
                urls = listOf("turn:turn.example.com:3478?transport=udp", "turns:turn.example.com:443?transport=tcp"),
                username = "1799999999:user123",
                credential = "ephemeralTokenBase64=="
            )
        )
        assertFalse(
            TurnCredentialProvider.isAuthenticatedTurnEntry(
                urls = listOf("turn:turn.example.com:3478?transport=udp"),
                username = "",
                credential = ""
            )
        )
        assertFalse(
            TurnCredentialProvider.isAuthenticatedTurnEntry(
                urls = listOf("stun:stun.l.google.com:19302"),
                username = "user",
                credential = "pass"
            )
        )
    }

    @Test
    fun safeCacheTtl_clampsAndRefreshesBeforeExpiry() {
        assertEquals(3_480_000L, TurnCredentialProvider.computeSafeCacheTtlMs(3600L))
        assertEquals(60_000L, TurnCredentialProvider.computeSafeCacheTtlMs(60L))
        assertEquals(86_280_000L, TurnCredentialProvider.computeSafeCacheTtlMs(200_000L))
    }

    @Test
    fun buildConfig_exposesCloudflareWorkerUrlWithNoTurnSecrets() {
        assertEquals(
            "https://tj-chatt-turn-service.vikitj4.workers.dev/turn-credentials",
            BuildConfig.TURN_CREDENTIALS_ENDPOINT
        )
        assertTrue(TurnCredentialProvider.isTurnEndpointConfigured())
        assertEquals(
            "https://tj-chatt-turn-service.vikitj4.workers.dev/turn-credentials",
            TurnCredentialProvider.normalizeTurnEndpointUrl(BuildConfig.TURN_CREDENTIALS_ENDPOINT)
        )
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("secret", ignoreCase = true))
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("password", ignoreCase = true))
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("token", ignoreCase = true))
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("@"))
    }

    @Test
    fun callMediaStatus_tracksRelayOnlyAndFailureStates() {
        val status = CallMediaStatus(
            phase = CallMediaPhase.FAILED,
            hasTurnServer = false,
            relayOnlyMode = true,
            transportNote = "STUN only (no TURN endpoint configured)",
            errorMessage = "No TURN server configured"
        )
        assertEquals(CallMediaPhase.FAILED, status.phase)
        assertTrue(status.relayOnlyMode)
        assertFalse(status.hasTurnServer)
    }

    @Test
    fun parseTurnResponse_parsesCloudflareArrayAndSingleObjectIceServers() {
        val cloudflareArrayJson = """
            {
              "ttl": 3600,
              "iceServers": [
                {
                  "urls": ["stun:stun.cloudflare.com:3478"]
                },
                {
                  "urls": [
                    "turn:turn.cloudflare.com:3478?transport=udp",
                    "turns:turn.cloudflare.com:5349?transport=tcp"
                  ],
                  "username": "cf_ephemeral_user",
                  "credential": "cf_ephemeral_token"
                }
              ]
            }
        """.trimIndent()
        val parsedArray = TurnCredentialProvider.parseTurnResponse(cloudflareArrayJson)
        assertEquals(3600L, parsedArray.ttlSeconds)
        assertEquals(2, parsedArray.allServers.size)
        assertEquals(1, parsedArray.turnServers.size)

        val singleObjectJson = """
            {
              "iceServers": {
                "urls": ["turns:turn.cloudflare.com:5349?transport=tcp"],
                "username": "cf_ephemeral_user_2",
                "credential": "cf_ephemeral_token_2"
              }
            }
        """.trimIndent()
        val parsedObj = TurnCredentialProvider.parseTurnResponse(singleObjectJson)
        assertEquals(1, parsedObj.allServers.size)
        assertEquals(1, parsedObj.turnServers.size)
    }

    @Test
    fun normalizeTurnEndpointUrl_appendsTurnCredentialsPathForRootWorkerUrl() {
        assertEquals(
            "https://tj-chatt-turn-service.example.workers.dev/turn-credentials",
            TurnCredentialProvider.normalizeTurnEndpointUrl("https://tj-chatt-turn-service.example.workers.dev")
        )
        assertEquals(
            "https://tj-chatt-turn-service.example.workers.dev/turn-credentials",
            TurnCredentialProvider.normalizeTurnEndpointUrl("https://tj-chatt-turn-service.example.workers.dev/")
        )
        assertEquals(
            "https://tj-chatt-turn-service.example.workers.dev/turn-credentials",
            TurnCredentialProvider.normalizeTurnEndpointUrl("https://tj-chatt-turn-service.example.workers.dev/turn-credentials")
        )
    }

    @Test
    fun fcmTokenDocId_isDeterministicAndValidFirestoreId() {
        val id1 = com.torjanan.tjchatt.data.repository.fcmTokenDocId("token_device_alpha")
        val id1Again = com.torjanan.tjchatt.data.repository.fcmTokenDocId(" token_device_alpha ")
        val id2 = com.torjanan.tjchatt.data.repository.fcmTokenDocId("token_device_beta")
        assertEquals(id1, id1Again)
        assertTrue(id1 != id2)
        assertTrue(Regex("^tok_[0-9a-f]{32}$").matches(id1))
    }

    @Test
    fun buildDefaultProfile_isolatesDistinctGmailAccounts() {
        val alice = com.torjanan.tjchatt.data.repository.SocialRepository.buildDefaultProfile(
            uid = "uid_alice_1111",
            displayName = "Alice Janan",
            email = "alice@gmail.com",
            photoUrl = null
        )
        val bob = com.torjanan.tjchatt.data.repository.SocialRepository.buildDefaultProfile(
            uid = "uid_bob_2222",
            displayName = "Bob Khan",
            email = "bob@gmail.com",
            photoUrl = null
        )
        assertEquals("uid_alice_1111", alice.userId)
        assertEquals("uid_bob_2222", bob.userId)
        assertTrue(alice.handle != bob.handle)
        assertTrue(alice.displayName != bob.displayName)
    }

    @Test
    fun parseNotificationExtras_routesCallsMessagesAndFriendAcceptsSafely() {
        val callLink = com.torjanan.tjchatt.core.TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "type" to "call",
                "call_id" to "call_999",
                "targetId" to "caller_uid",
                "recipient_id" to "callee_uid"
            )
        )
        assertEquals("call", callLink?.type)
        assertEquals("call_999", callLink?.callId)
        assertEquals("caller_uid", callLink?.targetId)
        assertEquals("callee_uid", callLink?.recipientId)

        val msgLink = com.torjanan.tjchatt.core.TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "conversation_id" to "dm_a_b",
                "recipient_id" to "uid_b"
            )
        )
        assertEquals("message", msgLink?.type)
        assertEquals("dm_a_b", msgLink?.conversationId)

        val acceptedLink = com.torjanan.tjchatt.core.TjNotificationHelper.parseNotificationExtras(
            mapOf(
                "type" to "friend_accepted",
                "targetId" to "uid_accepter",
                "recipient_id" to "uid_requester"
            )
        )
        assertEquals("friend_accepted", acceptedLink?.type)
        assertEquals("uid_accepter", acceptedLink?.targetId)
    }
}
