package ir.baios.toolbox.accessibility

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccessibilityModelTest {
    @Test fun roundTripAndDefaults() {
        val s = AccessibilitySettings(true, true, true)
        assertEquals(s, AccessibilityOps.decode(AccessibilityOps.encode(s)))
        assertEquals(AccessibilitySettings(), AccessibilityOps.decode("bad"))
        assertTrue(s.fontScale > 1f)
        assertTrue(s.minTouchDp >= 56)
    }
}
