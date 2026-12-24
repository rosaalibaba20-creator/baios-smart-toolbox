package ir.baios.toolbox.visibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopVisibilityTest {
    @Test
    fun smallCountsAreMaskedAndAggregateCountsAreLabeledDemo() {
        assertEquals("— ($VISIBILITY_DEMO_LABEL)", ShopVisibilityOps.formatAggregateCount(0))
        assertEquals("کمتر از ۵ نفر ($VISIBILITY_DEMO_LABEL)", ShopVisibilityOps.formatAggregateCount(1))
        assertEquals("کمتر از ۵ نفر ($VISIBILITY_DEMO_LABEL)", ShopVisibilityOps.formatAggregateCount(4))
        assertEquals("حدود 5 نفر ($VISIBILITY_DEMO_LABEL)", ShopVisibilityOps.formatAggregateCount(5))
        assertEquals("حدود 24 نفر ($VISIBILITY_DEMO_LABEL)", ShopVisibilityOps.formatAggregateCount(24))
    }

    @Test
    fun bothColumnsContainRequiredItemsAndDemoLabels() {
        assertTrue(ShopVisibilityOps.visibleToShop.isNotEmpty())
        assertTrue(ShopVisibilityOps.visibleToShop.all { it.isDemo })
        assertTrue(ShopVisibilityOps.visibleToShop.any { it.title.contains("مشتری‌های راضی") })
        assertTrue(ShopVisibilityOps.visibleToShop.any { it.rawCount < SMALL_COUNT_THRESHOLD })

        val hiddenTitles = ShopVisibilityOps.hiddenFromShop.map { it.title }
        assertTrue(hiddenTitles.contains("علاقه‌های شخصی"))
        assertTrue(hiddenTitles.contains("پیام‌های خصوصی"))
        assertTrue(hiddenTitles.contains("مکان دقیق"))
        assertTrue(hiddenTitles.contains("کارهای روزانه کاربر"))
        assertTrue(ShopVisibilityOps.hiddenFromShop.all { it.isDemo })
    }

    @Test
    fun consentGateAllowsNewCustomerOnlyAfterExplicitConsent() {
        val initial = ConsentGateSample()
        assertFalse(initial.reachedShop)
        assertTrue(initial.statusText.contains("هنوز رضایت نداده"))

        val consented = ShopVisibilityOps.toggleConsent(initial)
        assertTrue(consented.reachedShop)
        assertTrue(consented.statusText.contains("رضایت داده"))

        val revoked = ShopVisibilityOps.toggleConsent(consented)
        assertFalse(revoked.reachedShop)
    }
}
