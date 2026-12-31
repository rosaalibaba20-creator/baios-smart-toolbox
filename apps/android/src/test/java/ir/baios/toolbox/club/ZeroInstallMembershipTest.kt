package ir.baios.toolbox.club

import org.junit.Assert.*
import org.junit.Test

class ZeroInstallMembershipTest {
    @Test fun fourHamedanDemoShopsHaveUniqueLinksAndQrPayloads() {
        assertEquals(4, ZeroInstallMembershipOps.shops.size)
        assertEquals(4, ZeroInstallMembershipOps.shops.map { it.id }.toSet().size)
        assertTrue(ZeroInstallMembershipOps.shops.all { it.membershipPath.startsWith("/join/") && it.qrPayload.contains(it.id) })
    }

    @Test fun consentIsSeparateAndRequired() {
        val (_, noConsent) = ZeroInstallMembershipOps.join(emptyList(), "hamedan-cafe", "09120000000", false, true)
        assertTrue(noConsent.isFailure)
        val (_, joined) = ZeroInstallMembershipOps.join(emptyList(), "hamedan-cafe", "09120000000", true, false)
        assertTrue(joined.isSuccess)
        assertFalse(joined.getOrThrow().marketingConsent)
    }

    @Test fun duplicateInvalidExpiredAndCrossShopAreBlocked() {
        val (members, joined) = ZeroInstallMembershipOps.join(emptyList(), "hamedan-market", "09120000000", true, false)
        assertTrue(joined.isSuccess)
        assertTrue(ZeroInstallMembershipOps.join(members, "hamedan-market", "۰۹۱۲۰۰۰۰۰۰۰", true, false).second.isFailure)
        assertEquals(ZeroInstallFailure.INVALID_TOKEN, ZeroInstallMembershipOps.validateEntry("hamedan-market", "bad", 2000, 1000))
        assertEquals(ZeroInstallFailure.EXPIRED_LINK, ZeroInstallMembershipOps.validateEntry("hamedan-market", "demo-hamedan-market", 999, 1000))
        assertNull(ZeroInstallMembershipOps.memberForShop(members, "hamedan-cafe", joined.getOrThrow().memberId))
    }

    @Test fun deleteAndRecoverStayInsideSameShop() {
        val (members, joined) = ZeroInstallMembershipOps.join(emptyList(), "hamedan-clothing", "09120000001", true, true)
        val member = joined.getOrThrow()
        assertEquals(member, ZeroInstallMembershipOps.recover(members, "hamedan-clothing", "09120000001"))
        assertNull(ZeroInstallMembershipOps.recover(members, "hamedan-home", "09120000001"))
        val deleted = ZeroInstallMembershipOps.delete(members, "hamedan-clothing", member.memberId)
        assertNull(ZeroInstallMembershipOps.recover(deleted, "hamedan-clothing", "09120000001"))
    }
}
