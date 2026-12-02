package com.example

import com.example.call.CallMediaPhase
import com.example.call.CallMediaStatus
import com.example.call.TurnCredentialProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TurnAndConfigUnitTest {

    @Test
    fun turnEndpointValidation_acceptsHttpsAndRejectsEmbeddedSecretsOrInvalidSchemes() {
        assertTrue(TurnCredentialProvider.isValidTurnEndpointUrl("https://turn-broker.example.com/turn-credentials"))
        assertTrue(TurnCredentialProvider.isValidTurnEndpointUrl("http://10.0.2.2:8080/turn-credentials"))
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
    fun buildConfig_hasNoHardcodedTurnCredentials() {
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("secret", ignoreCase = true))
        assertFalse(BuildConfig.TURN_CREDENTIALS_ENDPOINT.contains("password", ignoreCase = true))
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
}
