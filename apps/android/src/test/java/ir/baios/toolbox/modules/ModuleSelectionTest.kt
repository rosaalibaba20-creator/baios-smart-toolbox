package ir.baios.toolbox.modules

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ModuleSelectionTest {
    @Test fun nothingIsOnByDefault() {
        assertTrue(ModuleSelection.decode(null).isEmpty())
        assertTrue(ModuleSelection.decode("").isEmpty())
        assertTrue(ModuleSelection.demoOffers(emptySet()).isEmpty())
    }

    @Test fun catalogHasTheSixBoardSectionsWithUniqueIds() {
        assertEquals(6, ModuleCatalog.modules.size)
        assertEquals(6, ModuleCatalog.modules.map { it.id }.toSet().size)
        assertEquals(
            listOf(
                "shop_discounts", "news", "auctions",
                "group_buying", "need_announce", "education",
            ),
            ModuleCatalog.modules.map { it.id },
        )
    }

    @Test fun eachSectionSwitchesSeparately() {
        var enabled = ModuleSelection.toggled(emptySet(), "news", true)
        enabled = ModuleSelection.toggled(enabled, "education", true)
        assertEquals(setOf("news", "education"), enabled)
        enabled = ModuleSelection.toggled(enabled, "news", false)
        assertEquals(setOf("education"), enabled)
        // An unknown id changes nothing.
        assertEquals(enabled, ModuleSelection.toggled(enabled, "nope", true))
    }

    @Test fun choicesSurviveEncodeDecodeAndDropUnknownIds() {
        val enabled = setOf("auctions", "shop_discounts")
        assertEquals(enabled, ModuleSelection.decode(ModuleSelection.encode(enabled)))
        assertEquals(setOf("news"), ModuleSelection.decode("news,unknown,"))
    }

    @Test fun demoOffersComeOnlyFromEnabledSectionsAndAreLabelled() {
        val offers = ModuleSelection.demoOffers(setOf("news"))
        assertEquals(1, offers.size)
        assertTrue(offers[0].contains("خبرها"))
        assertTrue(offers[0].contains("نمایشی"))
        assertFalse(offers[0].contains("حراج"))
        val all = ModuleSelection.demoOffers(ModuleCatalog.modules.map { it.id }.toSet())
        assertEquals(6, all.size)
        assertTrue(all.all { "نمایشی" in it })
    }

    @Test fun trustLedgerRecordsNewestFirstAndRoundTrips() {
        var entries = TrustLedger.appended(
            emptyList(), LedgerEntry(1000L, "news", true)
        )
        entries = TrustLedger.appended(entries, LedgerEntry(2000L, "news", false))
        assertEquals(2000L, entries[0].atMillis)
        assertFalse(entries[0].on)
        assertEquals(entries, TrustLedger.decode(TrustLedger.encode(entries)))
        assertTrue(entries[0].label("2026/12/24 09:30").contains("خبرها"))
        assertTrue(entries[0].label("2026/12/24 09:30").contains("خاموش شد"))
    }

    @Test fun trustLedgerIgnoresBrokenLinesAndCapsSize() {
        assertTrue(TrustLedger.decode("junk\n1|unknown|on\n2|news|maybe").isEmpty())
        var entries = emptyList<LedgerEntry>()
        repeat(TrustLedger.MAX_ENTRIES + 5) { i ->
            entries = TrustLedger.appended(entries, LedgerEntry(i.toLong(), "news", true))
        }
        assertEquals(TrustLedger.MAX_ENTRIES, entries.size)
    }
}
