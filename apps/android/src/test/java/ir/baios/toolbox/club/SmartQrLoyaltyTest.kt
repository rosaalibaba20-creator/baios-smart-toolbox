package ir.baios.toolbox.club

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartQrLoyaltyTest {
    private val shop = SmartQrLoyaltyOps.pilotShops[0].id
    private val otherShop = SmartQrLoyaltyOps.pilotShops[1].id
    private val customer = SmartQrLoyaltyOps.pilotCustomers[0].id

    private fun joined(): LoyaltyState =
        SmartQrLoyaltyOps.join(LoyaltyState(), shop, customer, "join-1", 1_000).state

    private fun funded(): LoyaltyState =
        SmartQrLoyaltyOps.earn(joined(), shop, customer, 1_000_000, "earn-1", 2_000).state

    @Test fun pilotHasFiveShopsAndTwentySyntheticCustomers() {
        assertEquals(5, SmartQrLoyaltyOps.pilotShops.size)
        assertEquals(20, SmartQrLoyaltyOps.pilotCustomers.size)
        assertTrue(SmartQrLoyaltyOps.pilotShops.all { it.joinQrPayload.startsWith("baios://club/join?shop=") })
    }

    @Test fun joinDuplicateAndUnknownRejected() {
        val state = joined()
        assertTrue(state.isMember(shop, customer))
        assertEquals(
            LoyaltyFailure.DUPLICATE_REQUEST,
            SmartQrLoyaltyOps.join(state, shop, customer, "join-2", 1_100).failure
        )
        assertEquals(
            LoyaltyFailure.UNKNOWN_SHOP,
            SmartQrLoyaltyOps.join(state, "nope", customer, "join-3", 1_100).failure
        )
    }

    @Test fun earnIsIdempotentAndShopSeparated() {
        val state = funded()
        assertEquals(100, state.balance(shop, customer))
        assertEquals(0, state.balance(otherShop, customer))
        val replay = SmartQrLoyaltyOps.earn(state, shop, customer, 1_000_000, "earn-1", 2_100)
        assertEquals(LoyaltyFailure.DUPLICATE_REQUEST, replay.failure)
        assertEquals(100, replay.state.balance(shop, customer))
        assertEquals(
            LoyaltyFailure.NOT_MEMBER,
            SmartQrLoyaltyOps.earn(state, otherShop, customer, 100_000, "earn-2", 2_200).failure
        )
        assertEquals(
            LoyaltyFailure.INVALID_AMOUNT,
            SmartQrLoyaltyOps.earn(state, shop, customer, 0, "earn-3", 2_300).failure
        )
    }

    @Test fun redeemOnceOnlyWithExpiryRevocationAndCrossShopGuard() {
        val issued = SmartQrLoyaltyOps.issueToken(funded(), shop, customer, "پاداش", "tok-1", 3_000)
        assertTrue(issued.ok)
        assertEquals(
            LoyaltyFailure.CROSS_SHOP,
            SmartQrLoyaltyOps.redeem(issued.state, otherShop, "tok-1", "red-x", 3_100).failure
        )
        val redeemed = SmartQrLoyaltyOps.redeem(issued.state, shop, "tok-1", "red-1", 3_200)
        assertTrue(redeemed.ok)
        assertEquals(0, redeemed.state.balance(shop, customer))
        assertEquals(
            LoyaltyFailure.TOKEN_USED,
            SmartQrLoyaltyOps.redeem(redeemed.state, shop, "tok-1", "red-2", 3_300).failure
        )

        val expired = SmartQrLoyaltyOps.issueToken(funded(), shop, customer, "پاداش", "tok-2", 3_000)
        assertEquals(
            LoyaltyFailure.EXPIRED_TOKEN,
            SmartQrLoyaltyOps.redeem(
                expired.state, shop, "tok-2", "red-3", 3_000 + SmartQrLoyaltyOps.TOKEN_TTL_MS + 1
            ).failure
        )
        val revoked = SmartQrLoyaltyOps.revokeToken(expired.state, "tok-2", "rev-1", 3_100)
        assertTrue(revoked.ok)
        assertEquals(
            LoyaltyFailure.TOKEN_REVOKED,
            SmartQrLoyaltyOps.redeem(revoked.state, shop, "tok-2", "red-4", 3_200).failure
        )
        assertEquals(
            LoyaltyFailure.INVALID_TOKEN,
            SmartQrLoyaltyOps.redeem(revoked.state, shop, "missing", "red-5", 3_200).failure
        )
    }

    @Test fun insufficientPointsAndLeaveAndProgress() {
        val state = SmartQrLoyaltyOps.earn(joined(), shop, customer, 500_000, "earn-9", 2_000).state
        assertEquals(50, state.balance(shop, customer))
        assertEquals(50, SmartQrLoyaltyOps.pointsToNextReward(50))
        assertEquals(50, SmartQrLoyaltyOps.progressPercent(50))
        assertEquals(
            LoyaltyFailure.INSUFFICIENT_POINTS,
            SmartQrLoyaltyOps.issueToken(state, shop, customer, "پاداش", "tok-9", 3_000).failure
        )
        val left = SmartQrLoyaltyOps.leave(state, shop, customer, "leave-1", 4_000)
        assertTrue(left.ok)
        assertFalse(left.state.isMember(shop, customer))
        assertEquals(50, left.state.balance(shop, customer)) // audit ledger retained
    }

    @Test fun suggestionsNeverAutoExecute() {
        val text = SmartQrLoyaltyOps.suggestions(joined(), shop).joinToString(" ")
        assertTrue("تأیید فروشنده" in text)
    }

    @Test fun consentBonusesReferralQrAndReport() {
        val noConsent = SmartQrLoyaltyOps.join(
            LoyaltyState(), shop, customer, "join-no", 1_000, consent = false
        )
        assertEquals(LoyaltyFailure.CONSENT_REQUIRED, noConsent.failure)
        var state = SmartQrLoyaltyOps.join(
            LoyaltyState(), shop, customer, "join-yes", 1_000,
            consent = true, birthdayConsent = true
        ).state
        state = SmartQrLoyaltyOps.earn(state, shop, customer, 500_000, "earn-bonus", 2_000).state
        val first = SmartQrLoyaltyOps.firstPurchaseBonus(state, shop, customer, "first-1", 3_000)
        assertTrue(first.ok)
        assertEquals(
            LoyaltyFailure.BONUS_ALREADY_CLAIMED,
            SmartQrLoyaltyOps.firstPurchaseBonus(first.state, shop, customer, "first-2", 4_000).failure
        )
        val birthday = SmartQrLoyaltyOps.birthdayBonus(first.state, shop, customer, "01-01", "birth-1", 5_000)
        assertTrue(birthday.ok)
        val invited = SmartQrLoyaltyOps.pilotCustomers[1].id
        val withInvited = SmartQrLoyaltyOps.join(birthday.state, shop, invited, "join-invited", 6_000).state
        val referral = SmartQrLoyaltyOps.referralBonus(withInvited, shop, customer, invited, "ref-1", 7_000)
        assertTrue(referral.ok)
        assertEquals(
            LoyaltyFailure.REFERRAL_NOT_ALLOWED,
            SmartQrLoyaltyOps.referralBonus(referral.state, shop, customer, invited, "ref-2", 8_000).failure
        )
        val parsed = SmartQrLoyaltyOps.parseQr("baios://club/join?shop=$shop")
        assertEquals("join", parsed?.kind)
        assertEquals(shop, parsed?.shopId)
        assertEquals(null, SmartQrLoyaltyOps.parseQr("https://example.invalid"))
        val report = SmartQrLoyaltyOps.sellerReport(referral.state, shop, 9_000)
        assertEquals(2, report.members)
        assertEquals(1, report.visits)
        assertTrue(report.pointsIssued > 0)
    }

    @Test fun leaveRevokesTokenAndRejoinDoesNotReviveIt() {
        val issued = SmartQrLoyaltyOps.issueToken(funded(), shop, customer, "پاداش", "tok-leave", 3_000)
        assertTrue(issued.ok)
        val left = SmartQrLoyaltyOps.leave(issued.state, shop, customer, "leave-token", 3_100)
        assertTrue(left.ok)
        assertTrue(left.state.tokens.first { it.token == "tok-leave" }.revoked)
        assertEquals(
            LoyaltyFailure.NOT_MEMBER,
            SmartQrLoyaltyOps.redeem(left.state, shop, "tok-leave", "red-left", 3_200).failure
        )
        val rejoined = SmartQrLoyaltyOps.join(left.state, shop, customer, "join-again", 3_300)
        assertTrue(rejoined.ok)
        assertEquals(
            LoyaltyFailure.TOKEN_REVOKED,
            SmartQrLoyaltyOps.redeem(rejoined.state, shop, "tok-leave", "red-rejoined", 3_400).failure
        )
        assertEquals(100, rejoined.state.balance(shop, customer))
    }
}
