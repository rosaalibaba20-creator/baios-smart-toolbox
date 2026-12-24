package ir.baios.toolbox.privacy

import ir.baios.toolbox.modules.MessageSilenceRule
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WhyThisMessageTest {
    @Test
    fun allDemoMessagesHaveReasonsAndDemoLabelAndReuseSilenceRule() {
        assertTrue(WhyMessageDemoCatalog.messages.isNotEmpty())
        WhyMessageDemoCatalog.messages.forEach { msg ->
            assertTrue("Message ${msg.id} must be demo", msg.isDemo)
            assertTrue("Message ${msg.id} must explain interest", msg.reasonInterest.isNotBlank())
            assertTrue("Message ${msg.id} must explain followed shop", msg.reasonShop.isNotBlank())
            assertTrue("Message ${msg.id} title must mention نمایشی", msg.title.contains(PRIVACY_DEMO_LABEL))
        }
        val defaultState = SilenceControlsState()
        assertEquals(MessageSilenceRule.QUIET_FROM_HOUR, defaultState.quietFromHour)
        assertEquals(MessageSilenceRule.QUIET_TO_HOUR, defaultState.quietToHour)
        assertEquals(MessageSilenceRule.MAX_PER_DAY, defaultState.dailyCap)
        assertEquals(MessageSilenceRule.demoLines, WhyMessageDemoCatalog.sharedSilenceRuleLines())
    }

    @Test
    fun muteCategoryUnfollowShopAndHideMessageFilterImmediately() {
        val all = WhyMessageDemoCatalog.messages
        val initial = SilenceControlsState()
        assertEquals(all.size, WhyMessageOps.visibleMessages(all, initial).size)

        val mutedCat = WhyMessageOps.muteCategory(initial, "cat-bakery")
        assertTrue(WhyMessageOps.visibleMessages(all, mutedCat).none { it.categoryId == "cat-bakery" })

        val unmutedCat = WhyMessageOps.unmuteCategory(mutedCat, "cat-bakery")
        assertEquals(all.size, WhyMessageOps.visibleMessages(all, unmutedCat).size)

        val unfollowed = WhyMessageOps.unfollowShop(initial, "shop-cafe")
        assertTrue(WhyMessageOps.visibleMessages(all, unfollowed).none { it.shopId == "shop-cafe" })

        val hidden = WhyMessageOps.hideMessage(initial, "msg-books-weekend")
        assertFalse(WhyMessageOps.visibleMessages(all, hidden).any { it.id == "msg-books-weekend" })

        val unhidden = WhyMessageOps.unhideMessage(hidden, "msg-books-weekend")
        assertTrue(WhyMessageOps.visibleMessages(all, unhidden).any { it.id == "msg-books-weekend" })
    }

    @Test
    fun quietHoursAndDailyCapRespectBoundsAndWrapAround() {
        assertTrue(WhyMessageOps.isInQuietHours(22, 21, 9))
        assertTrue(WhyMessageOps.isInQuietHours(3, 21, 9))
        assertFalse(WhyMessageOps.isInQuietHours(12, 21, 9))

        assertTrue(WhyMessageOps.isInQuietHours(14, 13, 15))
        assertFalse(WhyMessageOps.isInQuietHours(16, 13, 15))

        val custom = WhyMessageOps.setQuietHours(SilenceControlsState(), 23, 7)
        assertEquals(23, custom.quietFromHour)
        assertEquals(7, custom.quietToHour)
        assertTrue(WhyMessageOps.isInQuietHours(23, custom.quietFromHour, custom.quietToHour))
        assertFalse(WhyMessageOps.isInQuietHours(22, custom.quietFromHour, custom.quietToHour))

        assertEquals(0, WhyMessageOps.setDailyCap(custom, -2).dailyCap)
        assertEquals(10, WhyMessageOps.setDailyCap(custom, 99).dailyCap)
        assertEquals(3, WhyMessageOps.setDailyCap(custom, 3).dailyCap)
    }

    @Test
    fun setCodecRoundTripsCleanly() {
        val values = setOf("shop-cafe", "shop-bakery")
        val encoded = WhyMessageOps.encodeSet(values)
        assertEquals(values, WhyMessageOps.decodeSet(encoded))
        assertTrue(WhyMessageOps.decodeSet("  | | ").isEmpty())
    }
}
