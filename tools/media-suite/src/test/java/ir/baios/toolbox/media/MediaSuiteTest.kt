package ir.baios.toolbox.media

import org.junit.Assert.*
import org.junit.Test

class MediaSuiteTest {
    @Test fun registryContainsActualEntries() { val entries = MediaSuite.entries; assertEquals(21, entries.size); assertEquals(21, entries.map { it.id }.toSet().size); assertTrue(entries.all { it.instructionsFa.isNotBlank() }) }
    @Test fun parsePersianAndArabicDigits() { assertEquals(123, whole("۱۲۳", 1, 200)); assertEquals(45, whole("٤٥", 1, 100)); assertTrue(runCatching { whole("۲۰۱", 1, 200) }.isFailure) }
}
