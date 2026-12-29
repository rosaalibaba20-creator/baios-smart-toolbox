package ir.baios.toolbox.returning

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReturningCustomersTest {
    @Test
    fun starterDemoCustomersAreBusinessOnlyAndLabeledDemo() {
        val items = ReturningCustomersOps.starterCustomers()
        assertEquals(4, items.size)
        items.forEach { item ->
            assertEquals(AppRoom.BUSINESS, item.room)
            assertTrue(item.isDemo)
            assertTrue(item.nameFa.contains(RETURNING_DEMO_LABEL))
            assertTrue(item.lastVisitFa.contains(RETURNING_DEMO_LABEL))
            assertTrue(item.suggestionFa.contains(RETURNING_DEMO_LABEL))
            assertTrue(item.draftMessageFa.isNotBlank())
            assertEquals(ReturningFollowUpStatus.PENDING, item.status)
        }
        assertEquals(items.size, items.map { it.id }.toSet().size)
    }

    @Test
    fun approveSkipResetAndDraftEditWorkflowWorksLocally() {
        val initial = ReturningCustomersOps.starterCustomers()
        val targetId = initial.first().id

        val approved = ReturningCustomersOps.approveLocal(initial, targetId)
        assertEquals(ReturningFollowUpStatus.APPROVED, approved.first().status)

        // Editing an approved draft returns it to PENDING so owner re-confirms.
        val edited = ReturningCustomersOps.updateDraft(approved, targetId, "متن تازه نمایشی")
        assertEquals("متن تازه نمایشی", edited.first().draftMessageFa)
        assertEquals(ReturningFollowUpStatus.PENDING, edited.first().status)

        val skipped = ReturningCustomersOps.skipLocal(edited, targetId)
        assertEquals(ReturningFollowUpStatus.SKIPPED, skipped.first().status)

        val reset = ReturningCustomersOps.resetPending(skipped, targetId)
        assertEquals(ReturningFollowUpStatus.PENDING, reset.first().status)
    }

    @Test
    fun codecRoundTripsBusinessOnlyAndRejectsLifeOrCorruptRecords() {
        val business = ReturningCustomersOps.starterCustomers()
        val encoded = ReturningCustomersOps.encode(business)
        assertEquals(business, ReturningCustomersOps.decode(encoded))

        val lifeRecord = business.first().copy(room = AppRoom.LIFE)
        assertTrue(ReturningCustomersOps.encode(listOf(lifeRecord)).isEmpty())
        assertTrue(ReturningCustomersOps.decode("corrupt|data\tline").isEmpty())
    }
}
