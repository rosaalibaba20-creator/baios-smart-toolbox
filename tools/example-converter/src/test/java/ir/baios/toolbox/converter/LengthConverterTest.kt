package ir.baios.toolbox.converter

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LengthConverterTest {
    @Test fun convertsMeters() {
        assertEquals(250.0, LengthConverter.metersToCentimeters(2.5)!!, 0.0)
        assertEquals(0.0, LengthConverter.metersToCentimeters(0.0)!!, 0.0)
    }
    @Test fun rejectsInvalidOrOverflowNumbers() {
        assertNull(LengthConverter.metersToCentimeters(Double.NaN))
        assertNull(LengthConverter.metersToCentimeters(Double.POSITIVE_INFINITY))
        assertNull(LengthConverter.metersToCentimeters(Double.MAX_VALUE))
    }
}
