package ir.baios.toolbox.media

import org.junit.Assert.*
import org.junit.Test

class MediaSuiteTest {
    @Test fun registryContainsActualEntries() { val entries = MediaSuite.entries; assertEquals(55, entries.size); assertEquals(55, entries.map { it.id }.toSet().size); assertTrue(entries.all { it.instructionsFa.isNotBlank() }) }
    @Test fun waveRoundTripAndTransforms() {
        val input=PcmWave(8000,2,shortArrayOf(100,-100,200,300,400,-400,500,500))
        val decoded=decodeWave(encodeWave(input))
        assertEquals(input.rate,decoded.rate);assertEquals(input.channels,decoded.channels);assertArrayEquals(input.samples,decoded.samples)
        assertEquals(8,repeatWave(input,2).frames)
        assertEquals(4,monoWave(input).samples.size)
        assertEquals(2,speedWave(input,2.0).frames)
        assertTrue(runCatching { decodeWave(byteArrayOf(1,2,3)) }.isFailure)
    }
    @Test fun parsePersianAndArabicDigits() { assertEquals(123, whole("۱۲۳", 1, 200)); assertEquals(45, whole("٤٥", 1, 100)); assertTrue(runCatching { whole("۲۰۱", 1, 200) }.isFailure) }
}
