package ir.baios.toolbox.flowers

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodFlowersTest {
    @Test
    fun hasSixDemoSamplesCoveringAllFourCategoriesWithDemoLabel() {
        val samples = NeighborhoodFlowersDemoCatalog.samples
        assertEquals(6, samples.size)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodFlowersDemoCatalog.kinds)
            assertTrue("Sample ${item.id} title must mention نمایشی", item.title.contains(FLOWERS_DEMO_LABEL))
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(FLOWERS_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(FLOWERS_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(FLOWERS_DEMO_LABEL))
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(samples.any { it.kind == FLOWERS_KIND_FLOWER })
        assertTrue(samples.any { it.kind == FLOWERS_KIND_HOUSEPLANT })
        assertTrue(samples.any { it.kind == FLOWERS_KIND_GARDEN })
        assertTrue(samples.any { it.kind == FLOWERS_KIND_CARE })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodFlowersDemoCatalog.samples
        assertEquals(6, NeighborhoodFlowersOps.filterSamples(all).size)

        listOf(FLOWERS_KIND_FLOWER, FLOWERS_KIND_HOUSEPLANT, FLOWERS_KIND_GARDEN, FLOWERS_KIND_CARE).forEach { kind ->
            val filtered = NeighborhoodFlowersOps.filterSamples(all, selectedKind = kind)
            assertTrue("Expected non-empty for $kind", filtered.isNotEmpty())
            assertTrue(filtered.all { it.kind == kind })
        }

        val favs = NeighborhoodFlowersOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("flower-seasonal-bouquet", "garden-yard-bed")
        )
        assertEquals(setOf("flower-seasonal-bouquet", "garden-yard-bed"), favs.map { it.id }.toSet())

        val rems = NeighborhoodFlowersOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("care-repotting-trim")
        )
        assertEquals(listOf("care-repotting-trim"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodFlowersOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodFlowersOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodFlowersOps.addFavorite(emptySet(), "flower-seasonal-bouquet")
        assertTrue(favAdded)
        assertFalse(NeighborhoodFlowersOps.addFavorite(favs, "flower-seasonal-bouquet").second)
        assertEquals(favs, NeighborhoodFlowersOps.decodeIds(NeighborhoodFlowersOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodFlowersOps.removeFavorite(favs, "flower-seasonal-bouquet")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodFlowersOps.addReminder(emptySet(), "houseplant-pothos")
        assertTrue(remAdded)
        assertFalse(NeighborhoodFlowersOps.addReminder(rems, "houseplant-pothos").second)
        assertEquals(rems, NeighborhoodFlowersOps.decodeIds(NeighborhoodFlowersOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodFlowersOps.removeReminder(rems, "houseplant-pothos")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
