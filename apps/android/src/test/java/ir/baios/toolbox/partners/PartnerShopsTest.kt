package ir.baios.toolbox.partners

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PartnerShopsTest {
    @Test
    fun allDemoPairsHaveShopsReasonJointOfferExpiryAndDemoLabel() {
        assertTrue(PartnerShopsDemoCatalog.pairs.size >= 2)
        PartnerShopsDemoCatalog.pairs.forEach { pair ->
            assertTrue("Pair ${pair.id} must be demo", pair.isDemo)
            assertTrue("Pair ${pair.id} shopA non-blank", pair.shopA.isNotBlank())
            assertTrue("Pair ${pair.id} shopB non-blank", pair.shopB.isNotBlank())
            assertTrue("Pair ${pair.id} reason non-blank", pair.reason.isNotBlank())
            assertTrue("Pair ${pair.id} jointOfferTitle must mention نمایشی", pair.jointOfferTitle.contains(PARTNER_DEMO_LABEL))
            assertTrue("Pair ${pair.id} expiresAt must mention نمایشی", pair.expiresAt.contains(PARTNER_DEMO_LABEL))
            assertTrue("Pair ${pair.id} jointOfferTerms non-blank", pair.jointOfferTerms.isNotBlank())
        }
    }

    @Test
    fun saveAndRemovePreventDuplicatesAndRejectUnknownIds() {
        val (bad, badAdded) = PartnerShopsOps.savePair(emptySet(), "unknown-pair")
        assertFalse(badAdded)
        assertTrue(bad.isEmpty())

        val (saved, added) = PartnerShopsOps.savePair(emptySet(), "pair-bakery-cafe")
        assertTrue(added)
        assertEquals(setOf("pair-bakery-cafe"), saved)

        val (dup, dupAdded) = PartnerShopsOps.savePair(saved, "pair-bakery-cafe")
        assertFalse(dupAdded)
        assertEquals(saved, dup)

        val (afterRemove, removed) = PartnerShopsOps.removePair(saved, "pair-bakery-cafe")
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())

        val (missingRemove, wasMissingRemoved) = PartnerShopsOps.removePair(afterRemove, "pair-bakery-cafe")
        assertFalse(wasMissingRemoved)
        assertTrue(missingRemove.isEmpty())
    }

    @Test
    fun idCodecRoundTripsCleanly() {
        val ids = setOf("pair-bakery-cafe", "pair-books-cafe")
        val encoded = PartnerShopsOps.encodeIds(ids)
        assertEquals(ids, PartnerShopsOps.decodeIds(encoded))
        assertTrue(PartnerShopsOps.decodeIds(" | ").isEmpty())
    }
}
