package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.RechargeLogic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RechargeLogicUnitTest {
    @Test
    fun hyphenVariantWohiTxnHai() {
        assertEquals("ABC123456", RechargeLogic.normalizeTxn(" abc-123456 "))
        assertEquals("ABC123456", RechargeLogic.normalizeTxn("AB-C123456"))
        assertEquals(
            RechargeLogic.requestId("ABC123456"),
            RechargeLogic.requestId("ABC-123456")
        )
    }

    @Test
    fun approveSirfNotFoundParWalletCreateRetryKare() {
        assertTrue(RechargeLogic.shouldRetryApproveWithWalletCreate("NOT_FOUND"))
        assertFalse(RechargeLogic.shouldRetryApproveWithWalletCreate("PERMISSION_DENIED"))
        assertFalse(RechargeLogic.shouldRetryApproveWithWalletCreate("UNAVAILABLE"))
        assertFalse(RechargeLogic.shouldRetryApproveWithWalletCreate(null))
    }
}
