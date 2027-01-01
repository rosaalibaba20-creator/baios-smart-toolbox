package ir.baios.toolbox.clubbridge

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ClubChecklistTest {
    @Test
    fun defaultsAreAllDemoAndBridgePreviewReflectsProgress() {
        val defaults = ClubChecklistDemoSeed.defaultSteps
        assertEquals(6, defaults.size)
        assertTrue(defaults.all { it.isDemo && it.title.isNotBlank() && it.description.contains(CLUB_DEMO_LABEL) })
        assertEquals(defaults.size, defaults.map { it.id }.toSet().size)

        val preview = ClubChecklistOps.bridgePreview(defaults)
        assertEquals(1, preview.completedCount)
        assertEquals(6, preview.totalCount)
        assertEquals(16, preview.progressPercent)
        assertTrue(preview.statusTitleFa.contains(CLUB_DEMO_LABEL))
    }

    @Test
    fun toggleNoteCompletionAndCodecWorkCleanly() {
        var steps = ClubChecklistDemoSeed.defaultSteps
        val (toggled, changed) = ClubChecklistOps.setStepDone(steps, "club-step-name", true)
        assertTrue(changed)
        assertFalse(ClubChecklistOps.setStepDone(toggled, "club-step-name", true).second)
        steps = toggled

        val (noted, noteChanged) = ClubChecklistOps.setStepNote(steps, "club-step-name", "نام\tنمونه\\باشگاه")
        assertTrue(noteChanged)
        steps = noted

        val decoded = ClubChecklistOps.decodeStateInto(ClubChecklistOps.encodeState(steps))
        val target = decoded.first { it.id == "club-step-name" }
        assertTrue(target.done)
        assertEquals("نام نمونه\\باشگاه", target.note)

        // Mark all done and verify 100% bridge status.
        var allDone = decoded
        allDone.forEach { s ->
            allDone = ClubChecklistOps.setStepDone(allDone, s.id, true).first
        }
        val finalPreview = ClubChecklistOps.bridgePreview(allDone)
        assertEquals(100, finalPreview.progressPercent)
        assertEquals(finalPreview.totalCount, finalPreview.completedCount)
        assertTrue(finalPreview.statusTitleFa.contains("آماده مرور نهایی"))
    }
}
