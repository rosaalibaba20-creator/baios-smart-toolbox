package ir.baios.toolbox.baskets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborBasketsTest {
    @Test
    fun allDemoBasketsHaveItemsPriceCapacityEndTimeAndDemoLabel() {
        assertTrue(NeighborBasketsDemoCatalog.baskets.size >= 2)
        NeighborBasketsDemoCatalog.baskets.forEach { basket ->
            assertTrue("Basket ${basket.id} must be demo", basket.isDemo)
            assertTrue("Basket ${basket.id} title must mention نمایشی", basket.title.contains(BASKET_DEMO_LABEL))
            assertTrue("Basket ${basket.id} must contain items", basket.items.isNotEmpty())
            assertTrue("Basket ${basket.id} price must mention نمایشی", basket.pricePerShareLabel.contains(BASKET_DEMO_LABEL))
            assertTrue("Basket ${basket.id} capacity must be > 0", basket.capacity > 0)
            assertTrue("Basket ${basket.id} baseJoined in 0..capacity", basket.baseJoined in 0..basket.capacity)
            assertTrue("Basket ${basket.id} endsAt must mention نمایشی", basket.endsAt.contains(BASKET_DEMO_LABEL))
        }
    }

    @Test
    fun joinAndLeaveRespectCapacityAndPreventDuplicates() {
        val openBasket = NeighborBasketsDemoCatalog.baskets.first { !NeighborBasketsOps.isFullForNewJoin(it, emptySet()) }
        val fullBasket = NeighborBasketsDemoCatalog.baskets.first { NeighborBasketsOps.isFullForNewJoin(it, emptySet()) }

        val (joinedFull, fullAdded) = NeighborBasketsOps.joinBasket(emptySet(), fullBasket.id)
        assertFalse(fullAdded)
        assertTrue(joinedFull.isEmpty())

        val (joinedBad, badAdded) = NeighborBasketsOps.joinBasket(emptySet(), "unknown-basket")
        assertFalse(badAdded)
        assertTrue(joinedBad.isEmpty())

        val (joinedOpen, openAdded) = NeighborBasketsOps.joinBasket(emptySet(), openBasket.id)
        assertTrue(openAdded)
        assertEquals(openBasket.baseJoined + 1, NeighborBasketsOps.effectiveJoined(openBasket, joinedOpen))

        val (dupJoined, dupAdded) = NeighborBasketsOps.joinBasket(joinedOpen, openBasket.id)
        assertFalse(dupAdded)
        assertEquals(joinedOpen, dupJoined)

        val (afterLeave, left) = NeighborBasketsOps.leaveBasket(joinedOpen, openBasket.id)
        assertTrue(left)
        assertEquals(openBasket.baseJoined, NeighborBasketsOps.effectiveJoined(openBasket, afterLeave))
    }

    @Test
    fun idCodecRoundTripsCleanly() {
        val ids = setOf("basket-breakfast", "basket-produce")
        val encoded = NeighborBasketsOps.encodeIds(ids)
        assertEquals(ids, NeighborBasketsOps.decodeIds(encoded))
        assertTrue(NeighborBasketsOps.decodeIds(" | ").isEmpty())
    }
}
