package ir.baios.toolbox.local

import ir.baios.toolbox.club.ClubMembership
import ir.baios.toolbox.club.ClubOffer
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WalletMembershipTest {
    @Test
    fun summaryKeepsOnlyLifeRoomDemoMembershipsPointsAndActiveOffers() {
        val members = listOf(
            ClubMembership("l1", "نانوایی آزمایشی", "DEMO-L1", 80, "نمایشی", AppRoom.LIFE, isDemo = true),
            ClubMembership("l2", "کتاب‌فروشی نمایشی", "DEMO-L2", 140, "نمایشی", AppRoom.LIFE, isDemo = true),
            ClubMembership("b1", "عضو تجاری", "DEMO-B1", 500, "نمایشی", AppRoom.BUSINESS, isDemo = true)
        )
        val offers = listOf(
            ClubOffer("lo1", "پیشنهاد نمایشی ۱", "شرایط نمایشی", 50, active = true, room = AppRoom.LIFE, isDemo = true),
            ClubOffer("lo2", "پیشنهاد غیرفعال", "شرایط نمایشی", 100, active = false, room = AppRoom.LIFE, isDemo = true),
            ClubOffer("bo1", "پیشنهاد تجاری", "شرایط نمایشی", 100, active = true, room = AppRoom.BUSINESS, isDemo = true)
        )

        val summary = WalletMembershipOps.summarizeLifeRoom(members, offers)

        assertEquals(2, summary.membershipCount)
        assertEquals(220, summary.totalPoints)
        assertTrue(summary.memberships.all { it.room == AppRoom.LIFE && it.isDemo })
        assertEquals(1, summary.offerCount)
        assertEquals("lo1", summary.activeOffers.single().id)
        assertTrue(summary.activeOffers.all { it.room == AppRoom.LIFE && it.isDemo })
    }

    @Test
    fun emptyInputsProduceZeroSummary() {
        val summary = WalletMembershipOps.summarizeLifeRoom(emptyList(), emptyList())
        assertEquals(0, summary.membershipCount)
        assertEquals(0, summary.offerCount)
        assertEquals(0, summary.totalPoints)
        assertTrue(summary.memberships.isEmpty())
        assertTrue(summary.activeOffers.isEmpty())
    }

    @Test
    fun persianDigitsHelperFormatsNumbers() {
        assertEquals("۲۲۰", WalletMembershipOps.numberFa(220))
        assertEquals("نمایشی", WalletMembershipOps.DEMO_BADGE_FA)
    }
}
