package ir.baios.toolbox.pets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodPetsTest {
    @Test
    fun allDemoSamplesHaveAllFourKindsScheduleAreaConditionsAndDemoLabel() {
        val samples = NeighborhoodPetsDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodPetsDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(PETS_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(PETS_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(PETS_DEMO_LABEL))
            assertFalse("Sample ${item.id} must not carry a phone-like number", item.conditions.any { it.isDigit() })
            assertFalse("Sample ${item.id} area must not carry a phone-like number", item.areaLabel.any { it.isDigit() })
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one temporary care sample", samples.any { it.kind == PET_KIND_CARE })
        assertTrue("At least one walk sample", samples.any { it.kind == PET_KIND_WALK })
        assertTrue("At least one food sample", samples.any { it.kind == PET_KIND_FOOD })
        assertTrue("At least one help sample", samples.any { it.kind == PET_KIND_HELP })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodPetsDemoCatalog.samples
        assertEquals(all.size, NeighborhoodPetsOps.filterSamples(all).size)

        NeighborhoodPetsDemoCatalog.kinds.forEach { kind ->
            val filtered = NeighborhoodPetsOps.filterSamples(all, selectedKind = kind)
            assertTrue("Kind $kind should have samples", filtered.isNotEmpty())
            assertTrue(filtered.all { it.kind == kind })
        }

        val favs = NeighborhoodPetsOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("pet-care-weekend", "pet-food-station")
        )
        assertEquals(setOf("pet-care-weekend", "pet-food-station"), favs.map { it.id }.toSet())

        val rems = NeighborhoodPetsOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("pet-walk-morning")
        )
        assertEquals(listOf("pet-walk-morning"), rems.map { it.id })

        val both = NeighborhoodPetsOps.filterSamples(
            samples = all,
            selectedKind = PET_KIND_HELP,
            favoritesOnly = true,
            remindersOnly = true,
            favoriteIds = setOf("pet-help-vet-companion", "pet-food-station"),
            reminderIds = setOf("pet-help-vet-companion")
        )
        assertEquals(listOf("pet-help-vet-companion"), both.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodPetsOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodPetsOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodPetsOps.addFavorite(emptySet(), "pet-care-weekend")
        assertTrue(favAdded)
        assertFalse(NeighborhoodPetsOps.addFavorite(favs, "pet-care-weekend").second)
        assertEquals(favs, NeighborhoodPetsOps.decodeIds(NeighborhoodPetsOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodPetsOps.removeFavorite(favs, "pet-care-weekend")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodPetsOps.addReminder(emptySet(), "pet-help-vet-companion")
        assertTrue(remAdded)
        assertFalse(NeighborhoodPetsOps.addReminder(rems, "pet-help-vet-companion").second)
        assertEquals(rems, NeighborhoodPetsOps.decodeIds(NeighborhoodPetsOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodPetsOps.removeReminder(rems, "pet-help-vet-companion")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
