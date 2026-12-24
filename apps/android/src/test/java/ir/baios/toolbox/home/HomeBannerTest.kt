package ir.baios.toolbox.home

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
}
