package ir.baios.toolbox.modules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConsentProfileTest {
    @Test fun profileStartsEmptyAndRoundTrips() {
        assertTrue(ConsentProfile().isEmpty)
        assertEquals(ConsentProfile(), ConsentProfile.decode(null))
        val profile = ConsentProfile("محله الف", setOf("پوشاک", "خوراک و نان"))
        assertEquals(profile, ConsentProfile.decode(profile.encode()))
    }

    @Test fun unknownAreaAndInterestsAreDropped() {
        val decoded = ConsentProfile.decode("محله واقعی\nخوراک و نان,چیز ناشناخته")
        assertEquals("", decoded.area)
        assertEquals(setOf("خوراک و نان"), decoded.interests)
    }

    @Test fun fourConsentKeysAreIndependentSections() {
        assertEquals(
            listOf("shop_discounts", "news", "auctions", "group_buying"),
            ConsentCatalog.fourKeys,
        )
        var enabled = emptySet<String>()
        for (key in ConsentCatalog.fourKeys) {
            enabled = ModuleSelection.toggled(enabled, key, true)
        }
        enabled = ModuleSelection.toggled(enabled, "news", false)
        assertEquals(setOf("shop_discounts", "auctions", "group_buying"), enabled)
    }

    @Test fun matchingNeedsSwitchedOnSectionAndProfileFit() {
        val all = ModuleCatalog.modules.map { it.id }.toSet()
        assertEquals(6, DemoOffers.matching(all, ConsentProfile()).size)
        assertTrue(DemoOffers.matching(emptySet(), ConsentProfile()).isEmpty())
        val profile = ConsentProfile("محله الف", setOf("خوراک و نان"))
        val matched = DemoOffers.matching(all, profile)
        assertEquals(listOf("D-101", "G-401"), matched.map { it.id })
        // A switched-off section never matches, even when the profile fits.
        assertTrue(
            DemoOffers.matching(setOf("news"), profile).isEmpty()
        )
    }

    @Test fun shopPayloadContainsOnlyTheConfirmedRequest() {
        val request = ShopRequest("D-101", "نان خوب (مغازه فرضی)")
        val payload = request.shopPayload()
        assertTrue(payload.contains("D-101"))
        for (secret in listOf("محله", "علاقه", "DNA", "شماره", "سابقه")) {
            assertFalse(payload.contains(secret))
        }
        assertEquals(request, ShopRequest.decode(request.encode()))
        assertNull(ShopRequest.decode("X-999|مغازه"))
        assertNull(ShopRequest.decode(""))
    }

    @Test fun consentEventsAreRecordedInTrustLedger() {
        val entries = listOf(
            LedgerEntry(1000L, "profile_saved", true),
            LedgerEntry(2000L, "request_sent", true),
            LedgerEntry(3000L, "request_revoked", false),
            LedgerEntry(4000L, "profile_deleted", false),
        )
        assertEquals(entries, TrustLedger.decode(TrustLedger.encode(entries)))
        assertTrue(entries[0].label("2026/12/24 10:00").contains("ذخیره شد"))
        assertTrue(entries[3].label("2026/12/24 10:00").contains("حذف شد"))
    }

    @Test fun offerCardShowsClearPriceReasonAndAdLabel() {
        val offer = DemoOffers.all.first { it.id == "D-101" }
        assertTrue(offer.isAd)
        assertTrue(offer.originalPrice.isNotEmpty())
        assertTrue(offer.finalPrice.isNotEmpty())
        assertTrue(offer.deadline.isNotEmpty())
        assertTrue(offer.capacity.isNotEmpty())
        assertTrue(offer.conditions.isNotEmpty())
        val reason = offer.reasonShown(
            ConsentProfile("محله الف", setOf("خوراک و نان"))
        )
        assertTrue(reason.contains("روشن کرده‌ای"))
        assertTrue(reason.contains("محله الف"))
    }

    @Test fun saveRejectUndoAndSeeLessStayLocalChoices() {
        var actions = OfferActions()
        actions = actions.toggledSaved("D-101")
        assertEquals(setOf("D-101"), actions.saved)
        actions = actions.rejectedOffer("D-101")
        assertTrue(actions.visible(DemoOffers.all).none { it.id == "D-101" })
        actions = actions.undoReject()
        assertTrue(actions.visible(DemoOffers.all).any { it.id == "D-101" })
        actions = actions.seeLess("news")
        assertTrue(actions.visible(DemoOffers.all).none { it.moduleId == "news" })
        actions = actions.cancelSeeLess()
        assertTrue(actions.visible(DemoOffers.all).any { it.moduleId == "news" })
        assertEquals(actions, OfferActions.decode(actions.encode()))
    }

    @Test fun messageSilenceDemoRuleCapsAndQuietHours() {
        assertTrue(MessageSilenceRule.isQuietHour(21))
        assertTrue(MessageSilenceRule.isQuietHour(8))
        assertFalse(MessageSilenceRule.isQuietHour(12))
        assertFalse(
            MessageSilenceRule.maySend(12, 2, 2, 0, 0, allOff = false)
        )
        assertFalse(
            MessageSilenceRule.maySend(12, 0, 5, 0, 0, allOff = false)
        )
        assertFalse(
            MessageSilenceRule.maySend(22, 0, 0, 0, 0, allOff = false)
        )
        assertFalse(
            MessageSilenceRule.maySend(12, 0, 0, 0, 0, allOff = true)
        )
        assertTrue(
            MessageSilenceRule.maySend(12, 1, 4, 0, 0, allOff = false)
        )
        // Three different rejects cut that type to one message a week.
        assertEquals(1, MessageSilenceRule.weeklyCapForType(3))
        assertFalse(
            MessageSilenceRule.maySend(12, 0, 1, 1, 3, allOff = false)
        )
    }
}
