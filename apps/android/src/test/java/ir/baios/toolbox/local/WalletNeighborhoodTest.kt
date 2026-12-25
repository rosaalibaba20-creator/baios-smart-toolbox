package ir.baios.toolbox.local

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletNeighborhoodTest {
    @Test
    fun allDemoDataAreExplicitlyLabeledAndHaveExpiryDates() {
        assertTrue(DemoCatalog.neighborhoods.isNotEmpty())
        assertTrue(DemoCatalog.shops.isNotEmpty())
        assertTrue(DemoCatalog.offers.isNotEmpty())

        DemoCatalog.neighborhoods.forEach { n ->
            assertTrue("Neighborhood ${n.id} must be labeled demo", n.note.contains(DEMO_LABEL) || n.name.contains("نمونه"))
        }
        DemoCatalog.shops.forEach { shop ->
            assertTrue("Shop ${shop.id} must be marked demo", shop.isDemo)
            assertTrue("Shop ${shop.id} distance must say نمایشی", shop.distanceLabel.contains(DEMO_LABEL))
            assertTrue("Shop ${shop.id} rating must be 1..5", shop.rating in 1.0..5.0)
            assertTrue("Shop ${shop.id} must have sample reviews", shop.sampleReviews.isNotEmpty())
            shop.sampleReviews.forEach { review ->
                assertTrue("Review must be marked demo", review.isDemo)
                assertTrue("Review comment must mention نمایشی", review.comment.contains(DEMO_LABEL))
            }
        }
        DemoCatalog.offers.forEach { offer ->
            assertTrue("Offer ${offer.id} must be marked demo", offer.isDemo)
            assertTrue("Offer ${offer.id} title must mention نمایشی", offer.title.contains(DEMO_LABEL))
            assertTrue("Offer ${offer.id} must have an expiry date", offer.expiresAt.isNotBlank())
        }
    }

    @Test
    fun neighborhoodFilterReturnsOnlyShopsInThatNeighborhood() {
        val central = DemoCatalog.shopsInNeighborhood("n-central")
        assertTrue(central.isNotEmpty())
        assertTrue(central.all { it.neighborhoodId == "n-central" })

        val park = DemoCatalog.shopsInNeighborhood("n-park")
        assertTrue(park.isNotEmpty())
        assertTrue(park.all { it.neighborhoodId == "n-park" })

        val fallback = DemoCatalog.neighborhoodById("unknown-id")
        assertEquals(DemoCatalog.neighborhoods.first().id, fallback.id)
    }

    @Test
    fun saveAndRemoveOfferOperationsPreserveLocalIntegrity() {
        val initial = listOf("offer-bakery-10")

        val (afterDup, dupAdded) = WalletStateOps.saveOffer(initial, "offer-bakery-10")
        assertFalse(dupAdded)
        assertEquals(initial, afterDup)

        val (afterUnknown, unknownAdded) = WalletStateOps.saveOffer(initial, "non-existent")
        assertFalse(unknownAdded)
        assertEquals(initial, afterUnknown)

        val (afterAdd, added) = WalletStateOps.saveOffer(initial, "offer-cafe-20")
        assertTrue(added)
        assertEquals(listOf("offer-bakery-10", "offer-cafe-20"), afterAdd)

        val (afterRemove, removed) = WalletStateOps.removeOffer(afterAdd, "offer-bakery-10")
        assertTrue(removed)
        assertEquals(listOf("offer-cafe-20"), afterRemove)

        val (afterMissingRemove, missingRemoved) = WalletStateOps.removeOffer(afterRemove, "offer-bakery-10")
        assertFalse(missingRemoved)
        assertEquals(afterRemove, afterMissingRemove)
    }

    @Test
    fun followShopToggleAndListCodecRoundTrip() {
        val start = setOf("shop-bakery")
        val added = WalletStateOps.toggleFollowShop(start, "shop-cafe")
        assertEquals(setOf("shop-bakery", "shop-cafe"), added)
        val removed = WalletStateOps.toggleFollowShop(added, "shop-bakery")
        assertEquals(setOf("shop-cafe"), removed)
        val ignored = WalletStateOps.toggleFollowShop(removed, "unknown-shop")
        assertEquals(setOf("shop-cafe"), ignored)

        val encoded = WalletStateOps.encodeList(listOf("offer-bakery-10", "offer-cafe-20", "offer-bakery-10", " "))
        assertEquals(listOf("offer-bakery-10", "offer-cafe-20"), WalletStateOps.decodeList(encoded))
    }
}
