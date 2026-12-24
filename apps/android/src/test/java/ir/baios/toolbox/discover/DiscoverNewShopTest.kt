package ir.baios.toolbox.discover

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DiscoverNewShopTest {
    @Test
    fun allWeeklyNewShopsHaveReasonIntroOfferAndDemoLabel() {
        assertTrue(DiscoverDemoCatalog.shops.size >= 2)
        DiscoverDemoCatalog.shops.forEach { shop ->
            assertTrue("Shop ${shop.id} must be demo", shop.isDemo)
            assertTrue("Shop ${shop.id} reason non-blank", shop.reason.isNotBlank())
            assertTrue("Shop ${shop.id} introOfferTitle must mention نمایشی", shop.introOfferTitle.contains(DISCOVER_DEMO_LABEL))
            assertTrue("Shop ${shop.id} expiresAt must mention نمایشی", shop.expiresAt.contains(DISCOVER_DEMO_LABEL))
            assertTrue("Shop ${shop.id} distanceLabel must mention نمایشی", shop.distanceLabel.contains(DISCOVER_DEMO_LABEL))
        }
    }

    @Test
    fun weeklyRotationReturnsOneShopPerWeekAndHandlesNegativeIndices() {
        val w0 = DiscoverShopOps.featuredShopForWeek(0)
        val w1 = DiscoverShopOps.featuredShopForWeek(1)
        val wNeg = DiscoverShopOps.featuredShopForWeek(-1)
        assertNotEquals(w0.id, w1.id)
        assertEquals(DiscoverDemoCatalog.shops.last().id, wNeg.id)
        assertEquals(w0.id, DiscoverShopOps.featuredShopForWeek(DiscoverDemoCatalog.shops.size).id)
    }

    @Test
    fun followUnfollowAndCodecWorkCleanly() {
        val (_, badAdded) = DiscoverShopOps.followShop(emptySet(), "unknown-shop")
        assertFalse(badAdded)

        val (followed, added) = DiscoverShopOps.followShop(emptySet(), "new-shop-spice")
        assertTrue(added)
        assertEquals(setOf("new-shop-spice"), followed)

        val (_, dupAdded) = DiscoverShopOps.followShop(followed, "new-shop-spice")
        assertFalse(dupAdded)

        val encoded = DiscoverShopOps.encodeIds(followed)
        assertEquals(followed, DiscoverShopOps.decodeIds(encoded))

        val (afterUnfollow, removed) = DiscoverShopOps.unfollowShop(followed, "new-shop-spice")
        assertTrue(removed)
        assertTrue(afterUnfollow.isEmpty())
    }
}
