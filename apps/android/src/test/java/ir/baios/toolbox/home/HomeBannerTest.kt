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

    @Test fun toolboxBottomPanelUsesOriginalPurple() {
        assertEquals(
            listOf(0xFF261D39L, 0xFF46385CL, 0xFF483566L, 0xFF543974L, 0xFF342648L),
            bottomPanelPaletteHex(showTools = true)
        )
        // Life home uses rosa's «نوا» plum + lime shell; the business room
        // keeps its approved navy/teal shell.
        assertEquals(
            listOf(0xFF271D21L, 0xFF444935L, 0xFFB8E933L, 0xFFE5FFA4L, 0xFFB8E933L),
            bottomPanelPaletteHex(showTools = false)
        )
        assertEquals(
            0xFF0F172AL,
            bottomPanelPaletteHex(showTools = false, businessActive = true).first()
        )
    }
}
