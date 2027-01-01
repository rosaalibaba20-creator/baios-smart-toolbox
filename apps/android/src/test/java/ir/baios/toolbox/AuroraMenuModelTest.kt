package ir.baios.toolbox

import ir.baios.toolbox.nava.auroraMenuItems
import ir.baios.toolbox.nava.auroraFilter
import org.junit.Assert.*
import org.junit.Test

class AuroraMenuModelTest {
    @Test fun primaryRoutesAreExactlyExistingFive() {
        assertEquals(listOf("home","voice","neighborhood","wallet","tools"),
            auroraMenuItems(false).filter { it.section=="اصلی" }.map { it.id })
    }
    @Test fun businessIsHiddenBeforeActivation() {
        assertFalse(auroraMenuItems(false).any { it.id=="business" })
        assertTrue(auroraFilter(auroraMenuItems(false),"کسب و کار").isEmpty())
        assertTrue(auroraMenuItems(true).any { it.id=="business" })
    }
    @Test fun searchNormalizesPersianLetters() {
        assertEquals(listOf("wallet"),auroraFilter(auroraMenuItems(false),"كيف").map { it.id })
    }
    @Test fun queryAcrossExistingSynonym() {
        assertEquals(listOf("voice"),auroraFilter(auroraMenuItems(false),"فرمان صوتي").map { it.id })
    }
    @Test fun unknownAndBlankAreHandled() {
        assertTrue(auroraFilter(auroraMenuItems(false),"وجود ندارد").isEmpty())
        assertEquals(auroraMenuItems(false),auroraFilter(auroraMenuItems(false),"  "))
    }
}
