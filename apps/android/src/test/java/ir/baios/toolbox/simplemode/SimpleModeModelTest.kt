package ir.baios.toolbox.simplemode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SimpleModeModelTest {
    @Test fun defaultsShowFourCoreDailyActionsWithLargeButtons() {
        val defaults = SimpleModeSettings()
        val visible = SimpleModeOps.visibleActions(defaults)
        assertEquals(
            listOf(
                SimpleActionId.VOICE,
                SimpleActionId.PLAN_DAY,
                SimpleActionId.REMINDERS,
                SimpleActionId.CALENDAR
            ),
            visible
        )
        assertTrue(defaults.largeButtons)
        assertTrue(defaults.showBriefHints)
        assertEquals(78, defaults.buttonMinHeightDp)
        assertEquals(60, defaults.copy(largeButtons = false).buttonMinHeightDp)
    }

    @Test fun toggleActionAddsAndRemovesButNeverLeavesScreenEmpty() {
        var s = SimpleModeSettings(enabledIds = setOf(SimpleActionId.VOICE.id))
        // Cannot disable the very last action.
        s = SimpleModeOps.toggleAction(s, SimpleActionId.VOICE.id)
        assertEquals(setOf(SimpleActionId.VOICE.id), s.enabledIds)

        // Adding another action works.
        s = SimpleModeOps.toggleAction(s, SimpleActionId.FINANCE.id)
        assertEquals(setOf(SimpleActionId.VOICE.id, SimpleActionId.FINANCE.id), s.enabledIds)

        // Now disabling one of the two works.
        s = SimpleModeOps.toggleAction(s, SimpleActionId.VOICE.id)
        assertEquals(setOf(SimpleActionId.FINANCE.id), s.enabledIds)

        // Unknown IDs are ignored safely.
        val unchanged = SimpleModeOps.toggleAction(s, "does_not_exist")
        assertEquals(s, unchanged)
    }

    @Test fun encodeDecodeRoundTripAndInvalidFallback() {
        val custom = SimpleModeSettings(
            enabledIds = setOf(SimpleActionId.VOICE.id, SimpleActionId.MORNING.id, SimpleActionId.NIGHTLY.id),
            largeButtons = false,
            showBriefHints = false
        )
        val encoded = SimpleModeOps.encode(custom)
        assertEquals(custom, SimpleModeOps.decode(encoded))

        // Invalid version, malformed input, and empty IDs fall back to safe defaults.
        assertEquals(SimpleModeSettings(), SimpleModeOps.decode(null))
        assertEquals(SimpleModeSettings(), SimpleModeOps.decode("corrupt"))
        assertEquals(SimpleModeSettings(), SimpleModeOps.decode("v9|0|0|voice"))
        assertEquals(SimpleActionId.defaultIds, SimpleModeOps.decode("v1|1|1|unknown_only").enabledIds)
        // Mixed valid + unknown IDs drop only unknown ones.
        val mixed = SimpleModeOps.decode("v1|1|0|voice,fake,finance")
        assertEquals(setOf(SimpleActionId.VOICE.id, SimpleActionId.FINANCE.id), mixed.enabledIds)
        assertTrue(mixed.largeButtons)
        assertFalse(mixed.showBriefHints)
    }

    @Test fun resetDefaultsRestoresOriginalCalmState() {
        val modified = SimpleModeSettings(
            enabledIds = setOf(SimpleActionId.FINANCE.id),
            largeButtons = false,
            showBriefHints = false
        )
        assertFalse(modified == SimpleModeOps.resetDefaults())
        assertEquals(SimpleModeSettings(), SimpleModeOps.resetDefaults())
    }
}
