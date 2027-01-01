package ir.baios.toolbox.gatherings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodGatheringsTest {
    @Test
    fun allDemoSamplesHaveAllFourKindsSchedulePlaceCapacityConditionsAndDemoLabel() {
        val samples = NeighborhoodGatheringsDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodGatheringsDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(GATHERINGS_DEMO_LABEL))
            assertTrue("Sample ${item.id} place must mention نمایشی", item.placeLabel.contains(GATHERINGS_DEMO_LABEL))
            assertTrue("Sample ${item.id} capacity must mention نمایشی", item.capacityLabel.contains(GATHERINGS_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(GATHERINGS_DEMO_LABEL))
            assertFalse("Sample ${item.id} conditions must not carry a phone-like number", item.conditions.any { it.isDigit() })
            assertFalse("Sample ${item.id} place must not carry a phone-like number", item.placeLabel.any { it.isDigit() })
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one neighbors meeting", samples.any { it.kind == GATHERING_KIND_NEIGHBORS })
        assertTrue("At least one cultural gathering", samples.any { it.kind == GATHERING_KIND_CULTURAL })
        assertTrue("At least one sports gathering", samples.any { it.kind == GATHERING_KIND_SPORTS })
        assertTrue("At least one family gathering", samples.any { it.kind == GATHERING_KIND_FAMILY })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodGatheringsDemoCatalog.samples
        assertEquals(all.size, NeighborhoodGatheringsOps.filterSamples(all).size)

        NeighborhoodGatheringsDemoCatalog.kinds.forEach { kind ->
            val filtered = NeighborhoodGatheringsOps.filterSamples(all, selectedKind = kind)
            assertTrue("Kind $kind should have samples", filtered.isNotEmpty())
            assertTrue(filtered.all { it.kind == kind })
        }

        val favs = NeighborhoodGatheringsOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("gathering-neighbors-monthly", "gathering-family-picnic")
        )
        assertEquals(setOf("gathering-neighbors-monthly", "gathering-family-picnic"), favs.map { it.id }.toSet())

        val rems = NeighborhoodGatheringsOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("gathering-sports-walk")
        )
        assertEquals(listOf("gathering-sports-walk"), rems.map { it.id })

        val both = NeighborhoodGatheringsOps.filterSamples(
            samples = all,
            selectedKind = GATHERING_KIND_CULTURAL,
            favoritesOnly = true,
            remindersOnly = true,
            favoriteIds = setOf("gathering-cultural-books", "gathering-family-picnic"),
            reminderIds = setOf("gathering-cultural-books")
        )
        assertEquals(listOf("gathering-cultural-books"), both.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodGatheringsOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodGatheringsOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodGatheringsOps.addFavorite(emptySet(), "gathering-neighbors-monthly")
        assertTrue(favAdded)
        assertFalse(NeighborhoodGatheringsOps.addFavorite(favs, "gathering-neighbors-monthly").second)
        assertEquals(favs, NeighborhoodGatheringsOps.decodeIds(NeighborhoodGatheringsOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodGatheringsOps.removeFavorite(favs, "gathering-neighbors-monthly")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodGatheringsOps.addReminder(emptySet(), "gathering-cultural-books")
        assertTrue(remAdded)
        assertFalse(NeighborhoodGatheringsOps.addReminder(rems, "gathering-cultural-books").second)
        assertEquals(rems, NeighborhoodGatheringsOps.decodeIds(NeighborhoodGatheringsOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodGatheringsOps.removeReminder(rems, "gathering-cultural-books")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
