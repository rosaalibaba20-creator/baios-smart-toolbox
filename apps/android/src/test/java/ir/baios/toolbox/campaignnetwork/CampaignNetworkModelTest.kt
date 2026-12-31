package ir.baios.toolbox.campaignnetwork

import org.junit.Assert.*
import org.junit.Test

class CampaignNetworkModelTest {
    private fun ok(result: CampaignResult): LocalCampaign =
        (result as CampaignResult.Ok).campaign
    private fun active(): LocalCampaign {
        var c = ok(CampaignNetworkModel.createCampaign("همکاری", "هدف", "clothing", 14,
            200_000, "شرایط"))
        c = ok(CampaignNetworkModel.decidePartner(c, "bag", true, 30, "هدیه", 2, 120_000, 14))
        return ok(CampaignNetworkModel.activate(c))
    }

    @Test fun complementarySuggestionsUseCategoryAndArea() {
        assertEquals(listOf("bag", "perfume"),
            CampaignNetworkModel.suggestPartners("clothing").map { it.id })
        assertEquals(listOf("book"), CampaignNetworkModel.suggestPartners("cafe").map { it.id })
        assertEquals(listOf("fruit"), CampaignNetworkModel.suggestPartners("market").map { it.id })
    }
    @Test fun eachPartnerMustAcceptOwnTerms() {
        var c = ok(CampaignNetworkModel.createCampaign("همکاری", "هدف", "clothing", 14,
            200_000, "شرایط"))
        assertTrue(CampaignNetworkModel.activate(c) is CampaignResult.Rejected)
        c = ok(CampaignNetworkModel.decidePartner(c, "bag", true, 30, "هدیه", 2, 120_000, 14))
        assertEquals(PartnerStatus.INVITED, c.partners.first { it.shopId == "perfume" }.status)
        assertTrue(CampaignNetworkModel.activate(c) is CampaignResult.Ok)
    }
    @Test fun customerPathAndDuplicateFraudControl() {
        var c = active()
        c = ok(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 50_000, 14))
        val code = c.referrals.single().code
        c = ok(CampaignNetworkModel.redeem(c, code, 450_000))
        assertTrue(CampaignNetworkModel.redeem(c, code, 1) is CampaignResult.Rejected)
        assertTrue(CampaignNetworkModel.redeem(c, "unknown", 1) is CampaignResult.Rejected)
        val d = CampaignNetworkModel.dashboard(c, "bag")
        assertEquals(1, d.received); assertEquals(1, d.successful)
        assertEquals(450_000L, d.attributedSalesToman); assertEquals(100.0, d.conversionPercent!!, 0.01)
    }
    @Test fun expiryRevocationAndCaps() {
        var c = active()
        c = ok(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 50_000, 2))
        val code = c.referrals.single().code
        val expired = CampaignNetworkModel.advanceDay(c, 3)
        assertEquals(ReferralStatus.EXPIRED, expired.referrals.single().status)
        assertTrue(CampaignNetworkModel.redeem(expired, code, 1) is CampaignResult.Rejected)
        assertTrue(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 80_000, 14)
            is CampaignResult.Rejected) // سقف تعهد شریک
        val revoked = ok(CampaignNetworkModel.revoke(c, code))
        assertTrue(CampaignNetworkModel.redeem(revoked, code, 1) is CampaignResult.Rejected)
    }
    @Test fun pauseLeaveFinishAndControlledResume() {
        var c = active()
        c = ok(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 50_000, 14))
        c = ok(CampaignNetworkModel.pause(c))
        assertTrue(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 1, 14)
            is CampaignResult.Rejected)
        c = ok(CampaignNetworkModel.resume(c))
        c = ok(CampaignNetworkModel.leavePartner(c, "bag"))
        assertEquals(ReferralStatus.REVOKED, c.referrals.single().status)
        assertTrue(CampaignNetworkModel.issueReferral(c, "clothing", "bag", 1, 14)
            is CampaignResult.Rejected)
        assertEquals(CampaignStatus.FINISHED, ok(CampaignNetworkModel.finish(c)).status)
    }
    @Test fun threeHamedanScenariosAndAggregateOnly() {
        val scenarios = CampaignNetworkModel.demoScenarios()
        assertEquals(3, scenarios.size)
        scenarios.forEach { (_, c) ->
            assertEquals(CampaignStatus.ACTIVE, c.status)
            assertEquals(1, CampaignNetworkModel.aggregate(c).successful)
            assertFalse(CampaignNetworkModel.encode(c).contains("customerName"))
            assertFalse(CampaignNetworkModel.encode(c).contains("phone"))
        }
    }
    @Test fun encodeDecodeRoundTrip() {
        val c = active()
        assertEquals(c, CampaignNetworkModel.decode(CampaignNetworkModel.encode(c)))
    }
}
