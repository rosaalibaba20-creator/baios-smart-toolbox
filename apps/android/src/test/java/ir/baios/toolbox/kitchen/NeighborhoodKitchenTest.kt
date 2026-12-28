package ir.baios.toolbox.kitchen

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodKitchenTest {
    @Test
    fun allDemoDishesHaveCategorySchedulePortionsConditionsAndDemoLabel() {
        val dishes = NeighborhoodKitchenDemoCatalog.dishes
        assertTrue(dishes.size >= 4)
        dishes.forEach { item ->
            assertTrue("Dish ${item.id} must be demo", item.isDemo)
            assertTrue("Dish ${item.id} category valid", item.category in NeighborhoodKitchenDemoCatalog.categories)
            assertTrue("Dish ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(KITCHEN_DEMO_LABEL))
            assertTrue("Dish ${item.id} conditions must mention نمایشی", item.conditions.contains(KITCHEN_DEMO_LABEL))
            assertTrue("Dish ${item.id} totalPortions positive", item.totalPortions > 0)
            assertFalse("Dish ${item.id} must not carry a phone-like number", item.conditions.any { it.isDigit() })
        }
        val ids = dishes.map { it.id }
        assertEquals("Dish IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(dishes.any { it.isFull })
        assertTrue(dishes.any { !it.isFull })
    }

    @Test
    fun portionsLabelFormatsAvailableAndFullDishes() {
        val openDish = NeighborhoodKitchenDemoCatalog.dishById("kit-ash-reshteh")!! // 10 total, 6 taken
        assertEquals("۴ پرس مانده از ۱۰ پرس (نمایشی)", NeighborhoodKitchenOps.portionsLabel(openDish))

        val fullDish = NeighborhoodKitchenDemoCatalog.dishById("kit-home-bread")!! // 12 total, 12 taken
        assertEquals("تکمیل ظرفیت از ۱۲ پرس (نمایشی)", NeighborhoodKitchenOps.portionsLabel(fullDish))
    }

    @Test
    fun filterDishesByCategoryFavoritesAndRemindersWorks() {
        val all = NeighborhoodKitchenDemoCatalog.dishes
        assertEquals(all.size, NeighborhoodKitchenOps.filterDishes(all).size)

        val soups = NeighborhoodKitchenOps.filterDishes(all, selectedCategory = "آش و سوپ")
        assertTrue(soups.isNotEmpty())
        assertTrue(soups.all { it.category == "آش و سوپ" })

        val favs = NeighborhoodKitchenOps.filterDishes(
            dishes = all,
            favoritesOnly = true,
            favoriteIds = setOf("kit-gheymeh", "kit-sholeh-zard")
        )
        assertEquals(setOf("kit-gheymeh", "kit-sholeh-zard"), favs.map { it.id }.toSet())

        val rems = NeighborhoodKitchenOps.filterDishes(
            dishes = all,
            remindersOnly = true,
            reminderIds = setOf("kit-shirazi-salad")
        )
        assertEquals(listOf("kit-shirazi-salad"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        val (_, unknownFav) = NeighborhoodKitchenOps.addFavorite(emptySet(), "unknown-dish")
        assertFalse(unknownFav)
        val (_, unknownRem) = NeighborhoodKitchenOps.addReminder(emptySet(), "unknown-dish")
        assertFalse(unknownRem)

        val (favs, favAdded) = NeighborhoodKitchenOps.addFavorite(emptySet(), "kit-ash-reshteh")
        assertTrue(favAdded)
        assertFalse(NeighborhoodKitchenOps.addFavorite(favs, "kit-ash-reshteh").second)
        assertEquals(favs, NeighborhoodKitchenOps.decodeIds(NeighborhoodKitchenOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodKitchenOps.removeFavorite(favs, "kit-ash-reshteh")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodKitchenOps.addReminder(emptySet(), "kit-home-bread")
        assertTrue(remAdded)
        assertFalse(NeighborhoodKitchenOps.addReminder(rems, "kit-home-bread").second)
        assertEquals(rems, NeighborhoodKitchenOps.decodeIds(NeighborhoodKitchenOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodKitchenOps.removeReminder(rems, "kit-home-bread")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
