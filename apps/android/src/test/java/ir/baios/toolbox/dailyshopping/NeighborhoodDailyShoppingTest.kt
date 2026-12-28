package ir.baios.toolbox.dailyshopping

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodDailyShoppingTest {
    @Test
    fun allDemoSamplesHaveAllFourKindsScheduleAreaCapacityConditionsAndDemoLabel() {
        val samples = NeighborhoodDailyShoppingDemoCatalog.samples
        assertTrue(samples.size >= 4)
        samples.forEach { item ->
            assertTrue("Sample ${item.id} must be demo", item.isDemo)
            assertTrue("Sample ${item.id} kind valid", item.kind in NeighborhoodDailyShoppingDemoCatalog.kinds)
            assertTrue("Sample ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(DAILY_SHOPPING_DEMO_LABEL))
            assertTrue("Sample ${item.id} area must mention نمایشی", item.areaLabel.contains(DAILY_SHOPPING_DEMO_LABEL))
            assertTrue("Sample ${item.id} capacity must mention نمایشی", item.capacityLabel.contains(DAILY_SHOPPING_DEMO_LABEL))
            assertTrue("Sample ${item.id} conditions must mention نمایشی", item.conditions.contains(DAILY_SHOPPING_DEMO_LABEL))
            assertFalse("Sample ${item.id} conditions must not carry a phone-like number", item.conditions.any { it.isDigit() })
            assertFalse("Sample ${item.id} area must not carry a phone-like number", item.areaLabel.any { it.isDigit() })
        }
        val ids = samples.map { it.id }
        assertEquals("Sample IDs must be unique", ids.size, ids.toSet().size)
        assertTrue("At least one bread sample", samples.any { it.kind == SHOPPING_KIND_BREAD })
        assertTrue("At least one fruit sample", samples.any { it.kind == SHOPPING_KIND_FRUIT })
        assertTrue("At least one dairy sample", samples.any { it.kind == SHOPPING_KIND_DAIRY })
        assertTrue("At least one essentials sample", samples.any { it.kind == SHOPPING_KIND_ESSENTIALS })
    }

    @Test
    fun filterSamplesByKindFavoritesAndRemindersWorks() {
        val all = NeighborhoodDailyShoppingDemoCatalog.samples
        assertEquals(all.size, NeighborhoodDailyShoppingOps.filterSamples(all).size)

        NeighborhoodDailyShoppingDemoCatalog.kinds.forEach { kind ->
            val filtered = NeighborhoodDailyShoppingOps.filterSamples(all, selectedKind = kind)
            assertTrue("Kind $kind should have samples", filtered.isNotEmpty())
            assertTrue(filtered.all { it.kind == kind })
        }

        val favs = NeighborhoodDailyShoppingOps.filterSamples(
            samples = all,
            favoritesOnly = true,
            favoriteIds = setOf("daily-bread-morning", "daily-dairy-fresh")
        )
        assertEquals(setOf("daily-bread-morning", "daily-dairy-fresh"), favs.map { it.id }.toSet())

        val rems = NeighborhoodDailyShoppingOps.filterSamples(
            samples = all,
            remindersOnly = true,
            reminderIds = setOf("daily-fruit-basket")
        )
        assertEquals(listOf("daily-fruit-basket"), rems.map { it.id })

        val both = NeighborhoodDailyShoppingOps.filterSamples(
            samples = all,
            selectedKind = SHOPPING_KIND_ESSENTIALS,
            favoritesOnly = true,
            remindersOnly = true,
            favoriteIds = setOf("daily-essentials-bundle", "daily-bread-morning"),
            reminderIds = setOf("daily-essentials-bundle")
        )
        assertEquals(listOf("daily-essentials-bundle"), both.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        assertFalse(NeighborhoodDailyShoppingOps.addFavorite(emptySet(), "unknown-sample").second)
        assertFalse(NeighborhoodDailyShoppingOps.addReminder(emptySet(), "unknown-sample").second)

        val (favs, favAdded) = NeighborhoodDailyShoppingOps.addFavorite(emptySet(), "daily-bread-morning")
        assertTrue(favAdded)
        assertFalse(NeighborhoodDailyShoppingOps.addFavorite(favs, "daily-bread-morning").second)
        assertEquals(favs, NeighborhoodDailyShoppingOps.decodeIds(NeighborhoodDailyShoppingOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodDailyShoppingOps.removeFavorite(favs, "daily-bread-morning")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodDailyShoppingOps.addReminder(emptySet(), "daily-dairy-fresh")
        assertTrue(remAdded)
        assertFalse(NeighborhoodDailyShoppingOps.addReminder(rems, "daily-dairy-fresh").second)
        assertEquals(rems, NeighborhoodDailyShoppingOps.decodeIds(NeighborhoodDailyShoppingOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodDailyShoppingOps.removeReminder(rems, "daily-dairy-fresh")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
