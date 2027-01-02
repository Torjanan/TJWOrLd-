package com.torjanan.tjchatt

import com.torjanan.tjchatt.data.repository.AccountDeleteLogic
import com.torjanan.tjchatt.data.repository.ReportLogic
import com.torjanan.tjchatt.data.repository.ReportTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest

class ReportAndAccountDeleteUnitTest {

    @Test
    fun reportIdIsDeterministicPerReporterAndTarget() {
        assertEquals(
            "rep_post_post_1_bob_456",
            ReportLogic.reportId("post", "post_1", "bob_456")
        )
        assertEquals(
            ReportLogic.reportId("comment", "cmt_1", "bob_456"),
            ReportLogic.reportId("comment", "cmt_1", "bob_456")
        )
    }

    @Test
    fun reportValidationRejectsSelfAndBadTargets() {
        val ok = ReportTarget(
            targetType = "post", targetId = "post_1", reportedUserId = "alice_123"
        )
        assertNull(ReportLogic.validate(ok, "bob_456"))
        // Self-report
        assertNotNull(ReportLogic.validate(ok, "alice_123"))
        // Unknown type
        assertNotNull(
            ReportLogic.validate(ok.copy(targetType = "chat"), "bob_456")
        )
        // Comment without parent
        assertNotNull(
            ReportLogic.validate(
                ReportTarget(
                    targetType = "comment", targetId = "cmt_1",
                    reportedUserId = "alice_123"
                ),
                "bob_456"
            )
        )
        // Comment with parent is fine
        assertNull(
            ReportLogic.validate(
                ReportTarget(
                    targetType = "comment", targetId = "cmt_1",
                    parentType = "reel", parentId = "reel_1",
                    reportedUserId = "alice_123"
                ),
                "bob_456"
            )
        )
        // Blank reporter
        assertNotNull(ReportLogic.validate(ok, ""))
    }

    @Test
    fun reportReasonsNormalizeToKnownSet() {
        assertEquals("scam", ReportLogic.normalizedReason(" SCAM "))
        assertEquals("abuse", ReportLogic.normalizedReason("abuse"))
        assertEquals("other", ReportLogic.normalizedReason("spam"))
        assertEquals("other", ReportLogic.normalizedReason(null))
        assertTrue(ReportLogic.MAX_PER_DAY in 1..50)
    }

    @Test
    fun accountDeleteStepsEndWithLoginAccount() {
        assertTrue(AccountDeleteLogic.STEPS.isNotEmpty())
        assertEquals("Login account", AccountDeleteLogic.STEPS.last())
        assertEquals("Profile aur handle", AccountDeleteLogic.STEPS.first())
        // Tombstone collection name must match firestore.rules
        // deleted_accounts match (purge gate + recreate lock).
        assertEquals("deleted_accounts", AccountDeleteLogic.TOMBSTONE_COLLECTION)
    }

    @Test
    fun accountDeleteChunksRespectBatchLimit() {
        val items = (1..1000).toList()
        val chunks = AccountDeleteLogic.chunks(items)
        assertEquals(3, chunks.size)
        assertTrue(chunks.all { it.size <= AccountDeleteLogic.BATCH_LIMIT })
        assertEquals(items, chunks.flatten())
        assertTrue(AccountDeleteLogic.chunks(emptyList<Int>()).isEmpty())
    }

    @Test
    fun purgeWithFallbackPrimarySuccessSkipsFallback() = runTest {
        var fallbackRan = false
        val removed = AccountDeleteLogic.purgeWithFallback(
            primary = { },
            fallback = { fallbackRan = true }
        )
        assertTrue(removed)
        assertFalse(fallbackRan)
    }

    @Test
    fun purgeWithFallbackPrimaryFailureUsesPlainDelete() = runTest {
        var fallbackRan = false
        val removed = AccountDeleteLogic.purgeWithFallback(
            primary = { throw IllegalStateException("parent private") },
            fallback = { fallbackRan = true }
        )
        assertTrue(removed)
        assertTrue(fallbackRan)
    }

    @Test
    fun purgeWithFallbackBothFailReturnsFalse() = runTest {
        val removed = AccountDeleteLogic.purgeWithFallback(
            primary = { throw IllegalStateException("counter denied") },
            fallback = { throw IllegalStateException("plain denied") }
        )
        assertFalse(removed)
    }

    @Test
    fun purgeWithFallbackCancellationPropagates() = runTest {
        var fallbackRan = false
        try {
            AccountDeleteLogic.purgeWithFallback(
                primary = { throw CancellationException("cancelled") },
                fallback = { fallbackRan = true }
            )
            fail("CancellationException must propagate")
        } catch (_: CancellationException) {
            // Expected: purge stops, fallback must not run.
        }
        assertFalse(fallbackRan)
    }

    @Test
    fun ownImageIdOnlyFromOwnFolder() {
        val uid = "alice_123"
        assertEquals(
            "img_abc",
            AccountDeleteLogic.ownImageId(
                "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/$uid/img_abc.jpg",
                uid
            )
        )
        // Someone else's folder never matches.
        assertNull(
            AccountDeleteLogic.ownImageId(
                "https://res.cloudinary.com/demo/image/upload/v1/tj_chatt/images/bob_456/img_abc.jpg",
                uid
            )
        )
        assertNull(AccountDeleteLogic.ownImageId("", uid))
    }

    @Test
    fun ownVideoMediaDetection() {
        val uid = "alice_123"
        assertTrue(
            AccountDeleteLogic.hasOwnVideoMedia("tj_chatt/videos/$uid/v1", "", uid)
        )
        assertTrue(
            AccountDeleteLogic.hasOwnVideoMedia(
                "", "https://res.cloudinary.com/demo/video/upload/v1.mp4", uid
            )
        )
        assertFalse(
            AccountDeleteLogic.hasOwnVideoMedia("tj_chatt/videos/bob_456/v1", "", uid)
        )
    }
}
