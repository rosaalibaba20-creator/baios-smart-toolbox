package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandsGuideTest {
    @Test
    fun catalogIncludesGreenYellowAndRedWithUniqueIdsAndClearBoundaries() {
        val entries = VoiceCommandsGuideCatalog.entries
        assertEquals(entries.size, entries.map { it.id }.toSet().size)
        val (green, yellow, red) = VoiceCommandsGuideOps.counts(entries)
        assertTrue("Expected green commands", green > 0)
        assertTrue("Expected yellow commands", yellow > 0)
        assertTrue("Expected red commands", red > 0)
        entries.forEach { entry ->
            assertTrue(entry.titleFa.isNotBlank())
            assertTrue(entry.samplePhraseFa.isNotBlank())
            assertTrue(entry.boundaryFa.isNotBlank())
        }
    }

    @Test
    fun filterByRiskAndPersianSearchWorks() {
        val entries = VoiceCommandsGuideCatalog.entries
        val redOnly = VoiceCommandsGuideOps.filter(entries, selectedRisk = VoiceRisk.RED)
        assertTrue(redOnly.isNotEmpty())
        assertTrue(redOnly.all { it.risk == VoiceRisk.RED })

        val yellowCall = VoiceCommandsGuideOps.filter(entries, selectedRisk = VoiceRisk.YELLOW, query = "تماس")
        assertTrue(yellowCall.isNotEmpty())
        assertTrue(yellowCall.all { it.risk == VoiceRisk.YELLOW })

        val guideSearch = VoiceCommandsGuideOps.filter(entries, query = "راهنماي فرمان")
        assertTrue(guideSearch.any { it.id == "g-guide" })
    }
}
