package ir.baios.toolbox.home

import ir.baios.toolbox.bottomPanelPaletteHex
import ir.baios.toolbox.nextBannerIndex
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeBannerTest {
    @Test fun bannerRotatesAndWraps() {
        assertEquals(1, nextBannerIndex(0, 4))
        assertEquals(3, nextBannerIndex(2, 4))
        assertEquals(0, nextBannerIndex(3, 4))
        assertEquals(0, nextBannerIndex(0, 0))
    }

    @Test fun bottomPanelUsesGlassShellOnEveryScreen() {
        // Glass redesign batch three (2026-12-26): life home, business
        // room and toolbox all use rosa's «نوا» plum + phosphor-lime shell.
        val glass = listOf(0xFF392832L, 0xFF493642L, 0xFFC8F45AL, 0xFFF7CB82L, 0xFFC8F45AL)
        assertEquals(glass, bottomPanelPaletteHex(showTools = true))
        assertEquals(glass, bottomPanelPaletteHex(showTools = false))
        assertEquals(glass, bottomPanelPaletteHex(showTools = false, businessActive = true))
    }
}
