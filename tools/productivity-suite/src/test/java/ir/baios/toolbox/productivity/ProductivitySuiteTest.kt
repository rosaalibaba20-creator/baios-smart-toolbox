package ir.baios.toolbox.productivity

import org.junit.Assert.*
import org.junit.Test

class ProductivitySuiteTest {
    @Test fun registryContainsActualEntries() { val entries = ProductivitySuite.entries; assertEquals(24, entries.size); assertEquals(24, entries.map { it.id }.toSet().size); assertTrue(entries.all { it.instructionsFa.isNotBlank() }) }
}
