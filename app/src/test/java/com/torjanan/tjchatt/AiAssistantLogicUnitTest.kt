package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.AiAssistantRepository
import com.torjanan.tjchatt.data.repository.XkiroAiClient
import com.torjanan.tjchatt.ui.viewmodel.AiAssistantViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantLogicUnitTest {

    @Test
    fun modelNames_useSupportedPrimaryAndFastFallback() {
        assertEquals("gemini-4-hydrogen", AiAssistantRepository.PRIMARY_MODEL_NAME)
        assertEquals("gemini-3.5-flash-lite", AiAssistantRepository.FALLBACK_MODEL_NAME)
        // No in-app image model: images go through the Worker free route.
        assertEquals("gemini-4-live", AiAssistantRepository.LIVE_MODEL_NAME)
    }

    @Test
    fun liveVoice_capSessionAndPresets() {
        assertFalse(AiAssistantRepository.isLiveDailyCapReached(0))
        assertFalse(
            AiAssistantRepository.isLiveDailyCapReached(
                AiAssistantRepository.LIVE_DAILY_SESSION_CAP - 1
            )
        )
        assertTrue(
            AiAssistantRepository.isLiveDailyCapReached(
                AiAssistantRepository.LIVE_DAILY_SESSION_CAP
            )
        )
        assertEquals(10 * 60 * 1000L, AiAssistantRepository.LIVE_SESSION_MAX_MS)
        assertEquals(
            "live_sessions_uid1_2026-12-26",
            AiAssistantRepository.liveUsageKey("uid1", "2026-12-26")
        )
        // Voice presets: maloom naam waisa hi, ajnabi par pehla preset.
        AiAssistantRepository.LIVE_VOICE_PRESETS.forEach { preset ->
            assertEquals(
                preset.id,
                AiAssistantRepository.resolveLiveVoicePreset(preset.id)
            )
        }
        assertEquals(
            AiAssistantRepository.LIVE_VOICE_PRESETS.first().id,
            AiAssistantRepository.resolveLiveVoicePreset("NoSuchVoice")
        )
    }

    @Test
    fun isImageRequest_detectsEnglishAndRomanUrduImageAsksOnly() {
        assertTrue(AiAssistantViewModel.isImageRequest("image banao ek pahar ki"))
        assertTrue(AiAssistantViewModel.isImageRequest("ek tasveer bana do billi ki"))
        assertTrue(AiAssistantViewModel.isImageRequest("draw a photo of a city"))
        assertTrue(AiAssistantViewModel.isImageRequest("poster design karo mere liye"))
        // Plain chat / questions about images are not image requests.
        assertFalse(AiAssistantViewModel.isImageRequest("image kya hoti hai?"))
        assertFalse(AiAssistantViewModel.isImageRequest("meri photo achi hai"))
        assertFalse(AiAssistantViewModel.isImageRequest("ek post likho"))
        assertFalse(AiAssistantViewModel.isImageRequest("translate karo hello ko"))
    }

    @Test
    fun workerUrls_deriveChatAndImageFromTurnEndpoint() {
        val endpoint = "https://tj-chatt-turn-service.example.workers.dev/turn-credentials"
        assertEquals(
            "https://tj-chatt-turn-service.example.workers.dev/ai/chat",
            XkiroAiClient.deriveAiChatUrl(endpoint)
        )
        assertEquals(
            "https://tj-chatt-turn-service.example.workers.dev/ai/image",
            XkiroAiClient.deriveAiImageUrl(endpoint)
        )
    }

    @Test
    fun isTransientMessage_triggersFailoverOnOverloadAndQuotaButNotAppCheckOr400() {
        assertTrue(AiAssistantRepository.isTransientMessage("503 Service Unavailable: The model is overloaded."))
        assertTrue(AiAssistantRepository.isTransientMessage("This model is currently experiencing high demand. Please try again later."))
        assertTrue(AiAssistantRepository.isTransientMessage("429 Too Many Requests: RESOURCE_EXHAUSTED"))
        assertTrue(AiAssistantRepository.isTransientMessage("504 Deadline Exceeded"))

        assertFalse(AiAssistantRepository.isTransientMessage("HTTP 403 App Check token is invalid"))
        assertFalse(AiAssistantRepository.isTransientMessage("HTTP 400 Invalid thinkingLevel"))
        assertFalse(AiAssistantRepository.isTransientMessage("401 Unauthenticated"))
    }

    @Test
    fun isAppCheckFailureMessage_detectsTokenAndRateLimitErrors() {
        assertTrue(AiAssistantRepository.isAppCheckFailureMessage("HTTP 403 App attestation failed"))
        assertTrue(AiAssistantRepository.isAppCheckFailureMessage("Too many attempts"))
        assertTrue(AiAssistantRepository.isAppCheckFailureMessage("Invalid App Check debug token"))
        assertFalse(AiAssistantRepository.isAppCheckFailureMessage("503 Service Unavailable"))
        assertFalse(AiAssistantRepository.isAppCheckFailureMessage("PERMISSION_DENIED: 403 Firestore rule blocked"))
    }
}
