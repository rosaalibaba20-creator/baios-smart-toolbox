package ir.baios.toolbox.sports

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodSportsTest {
    @Test
    fun allDemoEventsHaveTimeGeneralLocationCapacityConditionsAndDemoLabel() {
        val events = NeighborhoodSportsDemoCatalog.events
        assertTrue(events.size >= 4)
        events.forEach { item ->
            assertTrue("Event ${item.id} must be demo", item.isDemo)
            assertTrue("Event ${item.id} category valid", item.category in NeighborhoodSportsDemoCatalog.categories)
            assertTrue("Event ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(SPORTS_DEMO_LABEL))
            assertTrue("Event ${item.id} generalLocation must mention نمایشی", item.generalLocation.contains(SPORTS_DEMO_LABEL))
            assertTrue("Event ${item.id} conditions must mention نمایشی", item.conditions.contains(SPORTS_DEMO_LABEL))
            assertTrue("Event ${item.id} totalSeats positive", item.totalSeats > 0)
        }
        val ids = events.map { it.id }
        assertEquals("Event IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(events.any { it.isFull })
        assertTrue(events.any { !it.isFull })
    }

    @Test
    fun capacityLabelFormatsAvailableAndFullEvents() {
        val openEvent = NeighborhoodSportsDemoCatalog.eventById("spt-morning-jog")!! // 20 total, 12 taken
        assertEquals("۸ جای خالی از ۲۰ نفر (نمایشی)", NeighborhoodSportsOps.capacityLabel(openEvent))

        val fullEvent = NeighborhoodSportsDemoCatalog.eventById("spt-chess-evening")!! // 12 total, 12 taken
        assertEquals("تکمیل ظرفیت از ۱۲ نفر (نمایشی)", NeighborhoodSportsOps.capacityLabel(fullEvent))
    }

    @Test
    fun filterEventsByCategoryFavoritesAndRemindersWorks() {
        val all = NeighborhoodSportsDemoCatalog.events
        assertEquals(all.size, NeighborhoodSportsOps.filterEvents(all).size)

        val ballGames = NeighborhoodSportsOps.filterEvents(all, selectedCategory = "بازی‌های توپی")
        assertTrue(ballGames.isNotEmpty())
        assertTrue(ballGames.all { it.category == "بازی‌های توپی" })

        val favs = NeighborhoodSportsOps.filterEvents(
            events = all,
            favoritesOnly = true,
            favoriteIds = setOf("spt-ping-pong", "spt-volleyball")
        )
        assertEquals(setOf("spt-ping-pong", "spt-volleyball"), favs.map { it.id }.toSet())

        val rems = NeighborhoodSportsOps.filterEvents(
            events = all,
            remindersOnly = true,
            reminderIds = setOf("spt-stretching")
        )
        assertEquals(listOf("spt-stretching"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        val (_, unknownFav) = NeighborhoodSportsOps.addFavorite(emptySet(), "unknown-event")
        assertFalse(unknownFav)
        val (_, unknownRem) = NeighborhoodSportsOps.addReminder(emptySet(), "unknown-event")
        assertFalse(unknownRem)

        val (favs, favAdded) = NeighborhoodSportsOps.addFavorite(emptySet(), "spt-morning-jog")
        assertTrue(favAdded)
        assertFalse(NeighborhoodSportsOps.addFavorite(favs, "spt-morning-jog").second)
        assertEquals(favs, NeighborhoodSportsOps.decodeIds(NeighborhoodSportsOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodSportsOps.removeFavorite(favs, "spt-morning-jog")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodSportsOps.addReminder(emptySet(), "spt-chess-evening")
        assertTrue(remAdded)
        assertFalse(NeighborhoodSportsOps.addReminder(rems, "spt-chess-evening").second)
        assertEquals(rems, NeighborhoodSportsOps.decodeIds(NeighborhoodSportsOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodSportsOps.removeReminder(rems, "spt-chess-evening")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
