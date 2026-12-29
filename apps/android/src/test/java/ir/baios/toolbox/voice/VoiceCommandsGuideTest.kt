package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.assertNotEquals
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

    @Test
    fun executableListExcludesRedAndEveryTappedPhraseReallyParses() {
        val executable = VoiceCommandsGuideOps.executable()
        assertTrue(executable.isNotEmpty())
        assertTrue(executable.none { it.risk == VoiceRisk.RED })
        executable.forEach { entry ->
            val cmd = VoiceCommandParser.parse(entry.executablePhraseFa)
            assertNotEquals(
                "Tapped phrase must execute: ${entry.id} «${entry.executablePhraseFa}»",
                "unknown", cmd.action
            )
            assertEquals(
                "Risk mismatch for ${entry.id}",
                entry.risk, cmd.risk
            )
        }
    }

    @Test
    fun nearbyCommandsSurfaceClosestExecutableForNearMiss() {
        val torch = VoiceCommandsGuideOps.nearby("چراغ را روشن کن")
        assertTrue(torch.isNotEmpty())
        assertEquals("g-torch", torch.first().id)

        val time = VoiceCommandsGuideOps.nearby("ساعت چند است")
        assertTrue(time.any { it.id == "g-time" })

        val business = VoiceCommandsGuideOps.nearby("مغازه نزدیک خانه")
        assertTrue(business.any { it.id == "g-business-search" || it.id == "g-neighborhood" })

        // Nothing close: honest everyday fallback, never red.
        val fallback = VoiceCommandsGuideOps.nearby("زززز قققق")
        assertTrue(fallback.isNotEmpty())
        assertTrue(fallback.none { it.risk == VoiceRisk.RED })
    }
}
