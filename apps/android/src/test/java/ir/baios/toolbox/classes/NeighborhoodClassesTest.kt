package ir.baios.toolbox.classes

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NeighborhoodClassesTest {
    @Test
    fun allDemoClassesHaveTopicScheduleCapacityConditionsAndDemoLabel() {
        val classes = NeighborhoodClassesDemoCatalog.classes
        assertTrue(classes.size >= 4)
        classes.forEach { item ->
            assertTrue("Class ${item.id} must be demo", item.isDemo)
            assertTrue("Class ${item.id} topic valid", item.topic in NeighborhoodClassesDemoCatalog.topics)
            assertTrue("Class ${item.id} schedule must mention نمایشی", item.scheduleLabel.contains(CLASSES_DEMO_LABEL))
            assertTrue("Class ${item.id} conditions must mention نمایشی", item.conditions.contains(CLASSES_DEMO_LABEL))
            assertTrue("Class ${item.id} totalSeats positive", item.totalSeats > 0)
        }
        val ids = classes.map { it.id }
        assertEquals("Class IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(classes.any { it.isFull })
        assertTrue(classes.any { !it.isFull })
    }

    @Test
    fun capacityLabelFormatsAvailableAndFullClasses() {
        val openClass = NeighborhoodClassesDemoCatalog.classById("cls-persian-calligraphy")!! // 12 total, 8 taken
        assertEquals("۴ جای خالی از ۱۲ نفر (نمایشی)", NeighborhoodClassesOps.capacityLabel(openClass))

        val fullClass = NeighborhoodClassesDemoCatalog.classById("cls-english-speaking")!! // 12 total, 12 taken
        assertEquals("تکمیل ظرفیت از ۱۲ نفر (نمایشی)", NeighborhoodClassesOps.capacityLabel(fullClass))
    }

    @Test
    fun filterClassesByTopicFavoritesAndRemindersWorks() {
        val all = NeighborhoodClassesDemoCatalog.classes
        assertEquals(all.size, NeighborhoodClassesOps.filterClasses(all).size)

        val art = NeighborhoodClassesOps.filterClasses(all, selectedTopic = "هنر و خلاقیت")
        assertTrue(art.isNotEmpty())
        assertTrue(art.all { it.topic == "هنر و خلاقیت" })

        val favs = NeighborhoodClassesOps.filterClasses(
            classes = all,
            favoritesOnly = true,
            favoriteIds = setOf("cls-basic-smartphone", "cls-home-bread")
        )
        assertEquals(setOf("cls-basic-smartphone", "cls-home-bread"), favs.map { it.id }.toSet())

        val rems = NeighborhoodClassesOps.filterClasses(
            classes = all,
            remindersOnly = true,
            reminderIds = setOf("cls-stretching-morning")
        )
        assertEquals(listOf("cls-stretching-morning"), rems.map { it.id })
    }

    @Test
    fun favoritesRemindersAndCodecWorkCleanly() {
        val (_, unknownFav) = NeighborhoodClassesOps.addFavorite(emptySet(), "unknown-class")
        assertFalse(unknownFav)
        val (_, unknownRem) = NeighborhoodClassesOps.addReminder(emptySet(), "unknown-class")
        assertFalse(unknownRem)

        val (favs, favAdded) = NeighborhoodClassesOps.addFavorite(emptySet(), "cls-persian-calligraphy")
        assertTrue(favAdded)
        assertFalse(NeighborhoodClassesOps.addFavorite(favs, "cls-persian-calligraphy").second)
        assertEquals(favs, NeighborhoodClassesOps.decodeIds(NeighborhoodClassesOps.encodeIds(favs)))
        val (favsAfterRemove, favRemoved) = NeighborhoodClassesOps.removeFavorite(favs, "cls-persian-calligraphy")
        assertTrue(favRemoved)
        assertTrue(favsAfterRemove.isEmpty())

        val (rems, remAdded) = NeighborhoodClassesOps.addReminder(emptySet(), "cls-home-bread")
        assertTrue(remAdded)
        assertFalse(NeighborhoodClassesOps.addReminder(rems, "cls-home-bread").second)
        assertEquals(rems, NeighborhoodClassesOps.decodeIds(NeighborhoodClassesOps.encodeIds(rems)))
        val (remsAfterRemove, remRemoved) = NeighborhoodClassesOps.removeReminder(rems, "cls-home-bread")
        assertTrue(remRemoved)
        assertTrue(remsAfterRemove.isEmpty())
    }
}
