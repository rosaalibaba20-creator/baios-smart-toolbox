package ir.baios.toolbox.reward

import ir.baios.toolbox.club.ClubMembership
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RewardArchitectTest {

    @Test fun threePlansWithinBudgetAndOrderedByRate() {
        val plans = RewardArchitect.designPlans(ShopRewardProfile.SAMPLE)
        assertEquals(3, plans.size)
        assertTrue(plans.all { it.withinBudget })
        assertTrue(plans.all { it.estimatedMonthlyCostToman <= ShopRewardProfile.SAMPLE.monthlyBudgetToman })
        assertTrue(plans[0].rewardRatePercent < plans[1].rewardRatePercent)
        assertTrue(plans[1].rewardRatePercent < plans[2].rewardRatePercent)
        assertTrue(plans.all { it.conditionsFa.isNotBlank() && it.risksFa.isNotBlank() })
        assertTrue(plans.all { it.customerViewFa.contains("پاداش واقعی فعال نیست") })
    }

    @Test fun zeroBudgetStillDesignsButFlagsUncapped() {
        val profile = ShopRewardProfile.SAMPLE.copy(monthlyBudgetToman = 0L)
        val plans = RewardArchitect.designPlans(profile)
        assertEquals(3, plans.size)
        assertTrue(plans.all { it.capPerCustomerMonthlyToman >= 1_000L })
    }

    @Test fun tinyBudgetScalesRateDown() {
        val profile = ShopRewardProfile.SAMPLE.copy(monthlyBudgetToman = 100_000L)
        val plans = RewardArchitect.designPlans(profile)
        assertTrue(plans.all { it.estimatedMonthlyCostToman <= 100_000L })
    }

    @Test fun validationRejectsZeroAndHugeValues() {
        assertNotNull(ShopRewardProfile.SAMPLE.copy(avgBasketToman = 0L).validateFa())
        assertNotNull(ShopRewardProfile.SAMPLE.copy(avgBasketToman = Long.MAX_VALUE).validateFa())
        assertNotNull(ShopRewardProfile.SAMPLE.copy(grossMarginPercent = 0).validateFa())
        assertNotNull(ShopRewardProfile.SAMPLE.copy(grossMarginPercent = 95).validateFa())
        assertNotNull(ShopRewardProfile.SAMPLE.copy(visitsPerMonth = 0).validateFa())
        assertNotNull(ShopRewardProfile.SAMPLE.copy(monthlyBudgetToman = -1L).validateFa())
        assertNull(ShopRewardProfile.SAMPLE.validateFa())
    }

    @Test fun simulatorScenariosAndBreakEven() {
        val profile = ShopRewardProfile.SAMPLE
        val plan = RewardArchitect.designPlans(profile)[1]
        val scenarios = RewardArchitect.simulate(profile, plan)
        assertEquals(listOf(30, 60, 90), scenarios.map { it.redemptionPercent })
        assertEquals(100_000_000L, scenarios[0].monthlyRevenueToman)
        assertEquals(35_000_000L, scenarios[0].grossProfitToman)
        assertTrue(scenarios[0].rewardCostToman < scenarios[1].rewardCostToman)
        assertTrue(scenarios[1].rewardCostToman < scenarios[2].rewardCostToman)
        assertTrue(scenarios.all { it.remainingProfitToman == it.grossProfitToman - it.rewardCostToman })
        assertTrue(scenarios.all { it.breakEvenExtraVisits > 0 })
        assertTrue(scenarios.all { it.noteFa.contains("پیش‌بینی قطعی نیست") })
    }

    @Test fun tiersConnectToClubMemberPoints() {
        fun member(points: Int) = ClubMembership("m", "عضو نمایشی", "DEMO", points, "", AppRoom.BUSINESS)
        assertEquals(RewardTier.BRONZE, RewardArchitect.tierForMember(member(0)))
        assertEquals(RewardTier.SILVER, RewardArchitect.tierForMember(member(100)))
        assertEquals(RewardTier.GOLD, RewardArchitect.tierForMember(member(300)))
        assertEquals(RewardTier.VIP, RewardArchitect.tierForMember(member(700)))
        assertEquals(7, RewardPattern.entries.size)
    }

    @Test fun ledgerRejectsDuplicateNegativeExpiredAndOverBudget() {
        val today = 20_000L
        var ledger = RewardLedger(monthlyBudgetToman = 50_000L)
        val earn = RewardEntry("tx-1", "member-1", 100, 10_000L, today, today + 90)
        val (afterEarn, msg1) = ledger.post(earn, today, today - 10, today + 20)
        assertEquals("ثبت شد.", msg1); ledger = afterEarn
        assertEquals(100, ledger.pointsOf("member-1", today))

        val (dup, msgDup) = ledger.post(earn, today, today - 10, today + 20)
        assertEquals(ledger, dup); assertTrue(msgDup.contains("مصرف دوباره"))

        val spendTooMuch = RewardEntry("tx-2", "member-1", -150, 0L, today, today + 90)
        val (neg, msgNeg) = ledger.post(spendTooMuch, today, today - 10, today + 20)
        assertEquals(ledger, neg); assertTrue(msgNeg.contains("منفی"))

        val expired = RewardEntry("tx-3", "member-1", 10, 0L, today - 100, today - 1)
        val (exp, msgExp) = ledger.post(expired, today, today - 10, today + 20)
        assertEquals(ledger, exp); assertTrue(msgExp.contains("منقضی"))

        val overBudget = RewardEntry("tx-4", "member-1", 10, 45_000L, today, today + 90)
        val (over, msgOver) = ledger.post(overBudget, today, today - 10, today + 20)
        assertEquals(ledger, over); assertTrue(msgOver.contains("سقف بودجه"))
    }

    @Test fun ledgerReverseAndExpiryAccounting() {
        val today = 20_000L
        var ledger = RewardLedger(monthlyBudgetToman = 1_000_000L)
        ledger = ledger.post(
            RewardEntry("tx-1", "member-1", 100, 10_000L, today, today + 30),
            today, today - 10, today + 20
        ).first
        assertEquals(100, ledger.pointsOf("member-1", today + 30))
        assertEquals(0, ledger.pointsOf("member-1", today + 31))
        assertEquals(100, ledger.expiredPoints("member-1", today + 31))

        val (reversed, msg) = ledger.reverse("tx-1")
        assertTrue(msg.contains("برگشت"))
        assertEquals(0, reversed.pointsOf("member-1", today))
        assertEquals(1, reversed.entries.size) // سابقه می‌ماند
        val (_, msgAgain) = reversed.reverse("tx-1")
        assertTrue(msgAgain.contains("قبلاً برگشته"))
    }
}
