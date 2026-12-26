package ir.baios.toolbox

import org.junit.Assert.assertEquals
import org.junit.Test

class AppVersionTest {
    @Test
    fun formatShowsVersionNumber() {
        assertEquals("نسخه 0.10.79", AppVersion.format("0.10.79"))
    }

    @Test
    fun formatTrimsWhitespace() {
        assertEquals("نسخه 0.10.80", AppVersion.format("  0.10.80  "))
    }

    @Test
    fun formatFallsBackWhenUnknown() {
        assertEquals("نسخه نامشخص", AppVersion.format(null))
        assertEquals("نسخه نامشخص", AppVersion.format(""))
        assertEquals("نسخه نامشخص", AppVersion.format("   "))
    }
}
