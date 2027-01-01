package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.RechargeLogic
import com.torjanan.tjchatt.data.repository.RechargeRequest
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

    @Test
    fun adminPagination_puraniPehleMergeAurHasMore() {
        // Page 1 sab se purani, load-more us ke baad wali; duplicate nahi.
        val page1 = listOf(
            RechargeRequest(id = "old1"), RechargeRequest(id = "old2")
        )
        val page2 = listOf(
            RechargeRequest(id = "old2"), RechargeRequest(id = "new1")
        )
        assertEquals(
            listOf("old1", "old2", "new1"),
            RechargeLogic.mergePages(page1, page2).map { it.id }
        )
        assertTrue(RechargeLogic.pageHasMore(50, 50))
        assertFalse(RechargeLogic.pageHasMore(49, 50))
        assertFalse(RechargeLogic.pageHasMore(0, 50))
        assertEquals(50, RechargeLogic.ADMIN_PAGE_SIZE)
    }
}
