package ir.baios.toolbox.repair

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodRepairTest {
    @Test
    fun allDemoSamplesHaveKindScheduleAreaConditionsAndDemoLabel() {
        val samples = NeighborhoodRepairDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodRepairDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(REPAIR_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(REPAIR_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(REPAIR_DEMO_LABEL))
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one plumbing sample", samples.any { it.kind == REPAIR_KIND_PLUMBING })
        assertTrue("At least one electric sample", samples.any { it.kind == REPAIR_KIND_ELECTRIC })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodRepairDemoCatalog.samples
        assertEquals(all.size, NeighborhoodRepairOps.filterSamples(all).size)

        val child = NeighborhoodRepairOps.filterSamples(all, selectedKind = REPAIR_KIND_PLUMBING)
        assertTrue(child.isNotEmpty())
        assertTrue(child.all { it.kind == REPAIR_KIND_PLUMBING })

        val elder = NeighborhoodRepairOps.filterSamples(all, selectedKind = REPAIR_KIND_ELECTRIC)
        assertTrue(elder.isNotEmpty())
        assertTrue(elder.all { it.kind == REPAIR_KIND_ELECTRIC })

        val favs = NeighborhoodRepairOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("repair-plumbing-leak", "repair-electric-light")
        )
        assertEquals(setOf("repair-plumbing-leak", "repair-electric-light"), favs.map { it.id }.toSet())

        val rems = NeighborhoodRepairOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("repair-electric-fuse")
        )
        assertEquals(listOf("repair-electric-fuse"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodRepairOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodRepairOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodRepairOps.addFavorite(emptySet(), "repair-plumbing-leak")
        assertTrue(favAdded)
        assertFalse(NeighborhoodRepairOps.addFavorite(favs, "repair-plumbing-leak").second)
        assertEquals(favs, NeighborhoodRepairOps.decodeIds(NeighborhoodRepairOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodRepairOps.removeFavorite(favs, "repair-plumbing-leak")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodRepairOps.addReminder(emptySet(), "repair-electric-light")
        assertTrue(remAdded)
        assertFalse(NeighborhoodRepairOps.addReminder(rems, "repair-electric-light").second)
        assertEquals(rems, NeighborhoodRepairOps.decodeIds(NeighborhoodRepairOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodRepairOps.removeReminder(rems, "repair-electric-light")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
