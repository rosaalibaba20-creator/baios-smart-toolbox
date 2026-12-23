package ir.baios.toolbox.productivity

import org.junit.Assert.*
import org.junit.Test

class ProductivitySuiteTest {
    @Test fun registryContainsActualEntries() { val entries = ProductivitySuite.entries; assertEquals(10, entries.size); assertEquals(10, entries.map { it.id }.toSet().size); assertTrue(entries.all { it.instructionsFa.isNotBlank() }) }
}
