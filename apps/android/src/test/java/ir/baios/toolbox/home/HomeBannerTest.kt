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
        // room and toolbox all use rosa's «نوا» indigo + gold shell.
        val glass = listOf(0xFF232044L, 0xFF342D60L, 0xFFD9F875L, 0xFFFFD580L, 0xFFFFB445L)
        assertEquals(glass, bottomPanelPaletteHex(showTools = true))
        assertEquals(glass, bottomPanelPaletteHex(showTools = false))
        assertEquals(glass, bottomPanelPaletteHex(showTools = false, businessActive = true))
    }
}
