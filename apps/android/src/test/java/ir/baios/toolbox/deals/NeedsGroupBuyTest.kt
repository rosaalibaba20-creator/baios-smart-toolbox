package ir.baios.toolbox.deals

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeedsGroupBuyTest {
    @Test
    fun allDemoQuotesAndGroupBuysAreLabeledWithPriceExpiryAndTerms() {
        assertTrue(DealsDemoCatalog.quotes.isNotEmpty())
        assertTrue(DealsDemoCatalog.groupBuys.isNotEmpty())

        DealsDemoCatalog.quotes.forEach { quote ->
            assertTrue("Quote ${quote.id} must be marked demo", quote.isDemo)
            assertTrue("Quote ${quote.id} title must mention نمایشی", quote.title.contains(DEALS_DEMO_LABEL))
            assertTrue("Quote ${quote.id} price must mention نمایشی", quote.priceLabel.contains(DEALS_DEMO_LABEL))
            assertTrue("Quote ${quote.id} must have expiry date", quote.expiresAt.isNotBlank())
            assertTrue("Quote ${quote.id} must have clear terms", quote.terms.isNotBlank())
        }

        DealsDemoCatalog.groupBuys.forEach { group ->
            assertTrue("GroupBuy ${group.id} must be marked demo", group.isDemo)
            assertTrue("GroupBuy ${group.id} title must mention نمایشی", group.title.contains(DEALS_DEMO_LABEL))
            assertTrue("GroupBuy ${group.id} must have valid capacity", group.capacity > 0)
            assertTrue("GroupBuy ${group.id} baseParticipants within 0..capacity", group.baseParticipants in 0..group.capacity)
            assertTrue("GroupBuy ${group.id} must have end time", group.endsAt.isNotBlank())
            assertTrue("GroupBuy ${group.id} must have clear terms", group.terms.isNotBlank())
        }
    }

    @Test
    fun localNeedAddRemoveAndCodecWorkWithoutDataLoss() {
        val (emptyRejected, addedEmpty) = NeedsGroupBuyStateOps.addNeed(emptyList(), "   ", "خواربار و نان", "")
        assertFalse(addedEmpty)
        assertTrue(emptyRejected.isEmpty())

        val (list1, added1) = NeedsGroupBuyStateOps.addNeed(emptyList(), "برنج ۵ کیلویی", "خواربار و نان", "حداکثر ۵۰۰ هزار")
        assertTrue(added1)
        assertEquals(1, list1.size)
        assertTrue(list1.first().isLocalOnly)

        val encoded = NeedsGroupBuyStateOps.encodeNeeds(list1)
        val decoded = NeedsGroupBuyStateOps.decodeNeeds(encoded)
        assertEquals(list1, decoded)

        val (afterRemove, removed) = NeedsGroupBuyStateOps.removeNeed(list1, list1.first().id)
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())
    }

    @Test
    fun quoteAcceptAndRevokeRequireValidIdsAndPreventDuplicates() {
        val (bad, badAdded) = NeedsGroupBuyStateOps.acceptQuote(emptySet(), "unknown-quote")
        assertFalse(badAdded)
        assertTrue(bad.isEmpty())

        val (accepted, added) = NeedsGroupBuyStateOps.acceptQuote(emptySet(), "quote-rice-demo")
        assertTrue(added)
        assertEquals(setOf("quote-rice-demo"), accepted)

        val (dup, dupAdded) = NeedsGroupBuyStateOps.acceptQuote(accepted, "quote-rice-demo")
        assertFalse(dupAdded)
        assertEquals(accepted, dup)

        val (revoked, wasRevoked) = NeedsGroupBuyStateOps.revokeQuote(accepted, "quote-rice-demo")
        assertTrue(wasRevoked)
        assertTrue(revoked.isEmpty())
    }

    @Test
    fun groupBuyJoinRespectsCapacityAndUpdatesFakeParticipantCount() {
        val openGroup = DealsDemoCatalog.groupBuyById("gb-oil-demo")!!
        val fullGroup = DealsDemoCatalog.groupBuyById("gb-books-demo")!!

        assertEquals(openGroup.baseParticipants, NeedsGroupBuyStateOps.effectiveParticipants(openGroup, emptySet()))
        assertFalse(NeedsGroupBuyStateOps.isFullForNewJoin(openGroup, emptySet()))
        assertTrue(NeedsGroupBuyStateOps.isFullForNewJoin(fullGroup, emptySet()))

        val (joinedFull, fullAdded) = NeedsGroupBuyStateOps.joinGroupBuy(emptySet(), fullGroup.id)
        assertFalse(fullAdded)
        assertTrue(joinedFull.isEmpty())

        val (joinedOpen, openAdded) = NeedsGroupBuyStateOps.joinGroupBuy(emptySet(), openGroup.id)
        assertTrue(openAdded)
        assertEquals(openGroup.baseParticipants + 1, NeedsGroupBuyStateOps.effectiveParticipants(openGroup, joinedOpen))

        val (afterLeave, left) = NeedsGroupBuyStateOps.leaveGroupBuy(joinedOpen, openGroup.id)
        assertTrue(left)
        assertEquals(openGroup.baseParticipants, NeedsGroupBuyStateOps.effectiveParticipants(openGroup, afterLeave))
    }
}
