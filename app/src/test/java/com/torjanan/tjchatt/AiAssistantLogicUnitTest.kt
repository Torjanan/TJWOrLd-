package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.AiAssistantRepository
import com.torjanan.tjchatt.ui.viewmodel.AiWorkspaceMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiAssistantLogicUnitTest {

    @Test
    fun modelNames_useSupportedPrimaryAndFastFallback() {
        assertEquals("gemini-4-hydrogen", AiAssistantRepository.PRIMARY_MODEL_NAME)
        assertEquals("gemini-3.5-flash-lite", AiAssistantRepository.FALLBACK_MODEL_NAME)
        assertEquals("gemini-nano-banana-2.1", AiAssistantRepository.IMAGE_MODEL_NAME)
    }

    @Test
    fun aiWorkspaceModes_coverAllEightStudioTools() {
        assertEquals(8, AiWorkspaceMode.entries.size)
        assertTrue(AiWorkspaceMode.IMAGE_GEN in AiWorkspaceMode.entries)
        assertTrue(AiWorkspaceMode.TRANSLATE in AiWorkspaceMode.entries)
        assertTrue(AiWorkspaceMode.CODING in AiWorkspaceMode.entries)
        assertTrue(AiWorkspaceMode.LIVE in AiWorkspaceMode.entries)
        assertTrue(AiWorkspaceMode.DOCS in AiWorkspaceMode.entries)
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
