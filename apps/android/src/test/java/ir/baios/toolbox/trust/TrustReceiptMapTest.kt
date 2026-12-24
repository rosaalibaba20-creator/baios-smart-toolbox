package ir.baios.toolbox.trust

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TrustReceiptMapTest {
    @Test
    fun allDemoReceiptsAndMapPinsAreExplicitlyLabeledDemo() {
        assertTrue(TrustDemoCatalog.defaultReceipts.isNotEmpty())
        assertTrue(TrustDemoCatalog.knownQuoteReceipts.isNotEmpty())
        assertTrue(TrustDemoCatalog.mapPins.isNotEmpty())

        (TrustDemoCatalog.defaultReceipts + TrustDemoCatalog.knownQuoteReceipts.values).forEach { r ->
            assertTrue("Receipt ${r.id} must be marked demo", r.isDemo)
            assertTrue("Receipt ${r.id} must have shop name", r.shopName.isNotBlank())
            assertTrue("Receipt ${r.id} price must say نمایشی", r.priceLabel.contains(TRUST_DEMO_LABEL))
            assertTrue("Receipt ${r.id} must have expiry date", r.expiresAt.isNotBlank())
            assertTrue("Receipt ${r.id} must have terms", r.terms.isNotBlank())
        }

        TrustDemoCatalog.mapPins.forEach { pin ->
            assertTrue("Pin ${pin.id} must be marked demo", pin.isDemo)
            assertTrue("Pin ${pin.id} relativeX must be in 0..1", pin.relativeX in 0f..1f)
            assertTrue("Pin ${pin.id} relativeY must be in 0..1", pin.relativeY in 0f..1f)
            assertTrue("Pin ${pin.id} distanceHint must mention نمایشی", pin.distanceHint.contains(TRUST_DEMO_LABEL))
        }
    }

    @Test
    fun syncingAcceptedQuotesAndGroupsGeneratesUniqueReceipts() {
        val synced = TrustReceiptMapOps.syncReceipts(
            existing = TrustDemoCatalog.defaultReceipts,
            acceptedQuoteIds = setOf("quote-rice-demo", "unknown-id"),
            acceptedGroupIds = setOf("gb-oil-demo")
        )
        assertEquals(3, synced.size)
        assertTrue(synced.any { it.id == "rcpt-bakery-demo" })
        assertTrue(synced.any { it.id == "rcpt-quote-rice-demo" })
        assertTrue(synced.any { it.id == "rcpt-gb-oil-demo" })

        val (dupList, addedDup) = TrustReceiptMapOps.addReceiptIfAbsent(synced, synced.first())
        assertFalse(addedDup)
        assertEquals(synced.size, dupList.size)
    }

    @Test
    fun zoneFilterAndReceiptCodecRoundTripCleanly() {
        assertEquals(TrustDemoCatalog.mapPins.size, TrustReceiptMapOps.pinsForZone("همه").size)
        val south = TrustReceiptMapOps.pinsForZone("جنوب")
        assertTrue(south.isNotEmpty())
        assertTrue(south.all { it.zone == "جنوب" })

        val receipts = TrustDemoCatalog.defaultReceipts + TrustDemoCatalog.knownQuoteReceipts.getValue("quote-rice-demo")
        val encoded = TrustReceiptMapOps.encodeReceipts(receipts)
        val decoded = TrustReceiptMapOps.decodeReceipts(encoded)
        assertEquals(receipts, decoded)
    }
}
