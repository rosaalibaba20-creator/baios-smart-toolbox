package ir.baios.toolbox.admin

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdminCenterOpsTest {
    @Test
    fun incompleteOrOutsideHamedanCannotBeApproved() {
        val fixtures = AdminCenterOps.fixtures()
        val incomplete = fixtures.first { !it.sourceComplete }
        val outside = fixtures.first { !it.insideHamedan }

        assertFalse(AdminCenterOps.canApprove(incomplete))
        assertFalse(AdminCenterOps.canApprove(outside))
        assertEquals(
            incomplete.status,
            AdminCenterOps.transition(
                fixtures,
                incomplete.id,
                AdminReviewStatus.APPROVED
            ).first { it.id == incomplete.id }.status
        )
    }

    @Test
    fun completeHamedanFixtureCanBeApprovedAndCounted() {
        val fixtures = AdminCenterOps.fixtures()
        val pending = fixtures.first {
            it.status == AdminReviewStatus.PENDING && AdminCenterOps.canApprove(it)
        }
        val next = AdminCenterOps.transition(
            fixtures,
            pending.id,
            AdminReviewStatus.APPROVED
        )

        assertTrue(next.first { it.id == pending.id }.status == AdminReviewStatus.APPROVED)
        assertEquals(
            AdminCenterOps.count(fixtures, AdminReviewStatus.APPROVED) + 1,
            AdminCenterOps.count(next, AdminReviewStatus.APPROVED)
        )
    }

    @Test
    fun auditRoundTripPreservesEvents() {
        val events = listOf(
            AdminAuditEvent("تأیید آزمایشگاهی", "کافه نمونه بوعلی", 123L),
            AdminAuditEvent("قرنطینه", "نمونه بیرون محدوده", 456L)
        )
        assertEquals(events, AdminCenterOps.decodeAudit(AdminCenterOps.encodeAudit(events)))
    }
}
