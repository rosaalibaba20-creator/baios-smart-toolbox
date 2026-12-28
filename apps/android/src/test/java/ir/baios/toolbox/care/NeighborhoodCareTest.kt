package ir.baios.toolbox.care

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodCareTest {
    @Test
    fun allDemoSamplesHaveKindScheduleAreaConditionsAndDemoLabel() {
        val samples = NeighborhoodCareDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodCareDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(CARE_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(CARE_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(CARE_DEMO_LABEL))
            assertFalse("Sample ${item.id} must not carry a phone-like number", item.conditions.any { it.isDigit() })
            assertFalse("Sample ${item.id} area must not carry a phone-like number", item.areaLabel.any { it.isDigit() })
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one child-care sample", samples.any { it.kind == CARE_KIND_CHILD })
        assertTrue("At least one elder-care sample", samples.any { it.kind == CARE_KIND_ELDER })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodCareDemoCatalog.samples
        assertEquals(all.size, NeighborhoodCareOps.filterSamples(all).size)

        val child = NeighborhoodCareOps.filterSamples(all, selectedKind = CARE_KIND_CHILD)
        assertTrue(child.isNotEmpty())
        assertTrue(child.all { it.kind == CARE_KIND_CHILD })

        val elder = NeighborhoodCareOps.filterSamples(all, selectedKind = CARE_KIND_ELDER)
        assertTrue(elder.isNotEmpty())
        assertTrue(elder.all { it.kind == CARE_KIND_ELDER })

        val favs = NeighborhoodCareOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("care-child-afternoon", "care-elder-walk")
        )
        assertEquals(setOf("care-child-afternoon", "care-elder-walk"), favs.map { it.id }.toSet())

        val rems = NeighborhoodCareOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("care-elder-visit")
        )
        assertEquals(listOf("care-elder-visit"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodCareOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodCareOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodCareOps.addFavorite(emptySet(), "care-child-afternoon")
        assertTrue(favAdded)
        assertFalse(NeighborhoodCareOps.addFavorite(favs, "care-child-afternoon").second)
        assertEquals(favs, NeighborhoodCareOps.decodeIds(NeighborhoodCareOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodCareOps.removeFavorite(favs, "care-child-afternoon")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodCareOps.addReminder(emptySet(), "care-elder-walk")
        assertTrue(remAdded)
        assertFalse(NeighborhoodCareOps.addReminder(rems, "care-elder-walk").second)
        assertEquals(rems, NeighborhoodCareOps.decodeIds(NeighborhoodCareOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodCareOps.removeReminder(rems, "care-elder-walk")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
