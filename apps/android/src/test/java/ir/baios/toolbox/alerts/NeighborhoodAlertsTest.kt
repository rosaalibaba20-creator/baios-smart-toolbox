package ir.baios.toolbox.alerts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodAlertsTest {
    @Test
    fun allDemoSamplesHaveAllFourKindsScheduleAreaConditionsAndClearDemoLabel() {
        val samples = NeighborhoodAlertsDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} title must mention نمایشی", item.title.contains(ALERTS_DEMO_LABEL))
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodAlertsDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(ALERTS_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(ALERTS_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(ALERTS_DEMO_LABEL))
            assertFalse("Sample ${item.id} conditions must not carry a phone-like number", item.conditions.any { it.isDigit() })
            assertFalse("Sample ${item.id} area must not carry a phone-like number", item.areaLabel.any { it.isDigit() })
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one lost-item alert", samples.any { it.kind == ALERT_KIND_LOST })
        assertTrue("At least one utility outage alert", samples.any { it.kind == ALERT_KIND_UTILITY })
        assertTrue("At least one street repair alert", samples.any { it.kind == ALERT_KIND_ROADWORK })
        assertTrue("At least one neighborhood notice", samples.any { it.kind == ALERT_KIND_NOTICE })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodAlertsDemoCatalog.samples
        assertEquals(all.size, NeighborhoodAlertsOps.filterSamples(all).size)

        NeighborhoodAlertsDemoCatalog.kinds.forEach { kind ->
            val filtered = NeighborhoodAlertsOps.filterSamples(all, selectedKind = kind)
            assertTrue("Kind $kind should have samples", filtered.isNotEmpty())
            assertTrue(filtered.all { it.kind == kind })
        }

        val favs = NeighborhoodAlertsOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("alert-lost-keys", "alert-utility-water")
        )
        assertEquals(setOf("alert-lost-keys", "alert-utility-water"), favs.map { it.id }.toSet())

        val rems = NeighborhoodAlertsOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("alert-roadwork-asphalt")
        )
        assertEquals(listOf("alert-roadwork-asphalt"), rems.map { it.id })

        val both = NeighborhoodAlertsOps.filterSamples(
            samples = all,
            selectedKind = ALERT_KIND_NOTICE,
            favoritesOnly = true,
            remindersOnly = true,
            favoriteIds = setOf("alert-notice-lighting", "alert-lost-keys"),
            reminderIds = setOf("alert-notice-lighting")
        )
        assertEquals(listOf("alert-notice-lighting"), both.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodAlertsOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodAlertsOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodAlertsOps.addFavorite(emptySet(), "alert-lost-keys")
        assertTrue(favAdded)
        assertFalse(NeighborhoodAlertsOps.addFavorite(favs, "alert-lost-keys").second)
        assertEquals(favs, NeighborhoodAlertsOps.decodeIds(NeighborhoodAlertsOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodAlertsOps.removeFavorite(favs, "alert-lost-keys")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodAlertsOps.addReminder(emptySet(), "alert-utility-water")
        assertTrue(remAdded)
        assertFalse(NeighborhoodAlertsOps.addReminder(rems, "alert-utility-water").second)
        assertEquals(rems, NeighborhoodAlertsOps.decodeIds(NeighborhoodAlertsOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodAlertsOps.removeReminder(rems, "alert-utility-water")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
