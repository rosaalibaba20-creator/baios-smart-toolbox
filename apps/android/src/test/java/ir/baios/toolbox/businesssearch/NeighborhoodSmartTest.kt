package ir.baios.toolbox.businesssearch

import ir.baios.toolbox.club.LoyaltyState
import ir.baios.toolbox.club.SmartQrLoyaltyOps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodSmartTest {
    @Test fun sharedCatalogCounts() {
        assertEquals(5, SmartQrLoyaltyOps.pilotShops.size)
        assertEquals(20, SmartQrLoyaltyOps.pilotCustomers.size)
        assertEquals(50, NeighborhoodSmartOps.catalog.size)
        assertEquals(10, NeighborhoodSmartOps.offers(1_000).size)
        assertTrue(NeighborhoodSmartOps.offers(1_000).all { it.isActive(1_000) })
    }

    @Test fun synonymsAndBudget() {
        assertEquals(500_000L, NeighborhoodSmartOps.parseBudgetToman("قهوه‌خونه زیر ۵۰۰ هزار تومان"))
        assertEquals(2_000_000L, NeighborhoodSmartOps.parseBudgetToman("تا ۲ میلیون تومان"))
        val parsed = LocalBusinessSearchOps.parseQuery("قهوه‌خونه زیر ۵۰۰ هزار تومان")
        assertEquals(BusinessCategory.FOOD, parsed.matchedCategory)
        assertEquals(500_000L, parsed.maxBudgetToman)
        val hits = NeighborhoodSmartOps.searchCatalog("قهوه زیر ۵۰۰ هزار تومان", 1_000)
        assertTrue(hits.isNotEmpty())
        assertTrue(hits.all { it.item.priceToman <= 500_000L })
    }

    @Test fun vipDoesNotChangeScoreAndExpiredOfferDoesNotCount() {
        val base = HamedanDemoData.businesses.first()
        val vip = base.copy(isVip = true)
        val plain = base.copy(isVip = false)
        assertEquals(
            LocalBusinessSearchOps.scoreOf(plain, 1.0, 1_000),
            LocalBusinessSearchOps.scoreOf(vip, 1.0, 1_000), 0.0
        )
        val expired = base.copy(
            offers = listOf(DemoOffer("x", "منقضی", 50, "X", "تمام‌شده", validUntilEpochMs = 500))
        )
        assertTrue(expired.activeOffers(1_000).isEmpty())
        assertTrue(LocalBusinessSearchOps.scoreOf(expired, 1.0, 1_000) < LocalBusinessSearchOps.scoreOf(base, 1.0, 1_000))
    }

    @Test fun catalogCheckoutConnectsToQrLedger() {
        val item = NeighborhoodSmartOps.catalog.first()
        val customer = SmartQrLoyaltyOps.pilotCustomers.first().id
        val joined = SmartQrLoyaltyOps.join(LoyaltyState(), item.shopId, customer, "nb-join", 1_000).state
        val bought = NeighborhoodSmartOps.trialCheckout(joined, customer, item.id, "nb-buy", 2_000)
        assertTrue(bought.ok)
        assertTrue(bought.state.balance(item.shopId, customer) > 0)
        val replay = NeighborhoodSmartOps.trialCheckout(bought.state, customer, item.id, "nb-buy", 2_100)
        assertTrue(!replay.ok)
    }
}
