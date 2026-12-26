package ir.baios.toolbox.lifeorbit

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LifeOrbitTest {

    @Test
    fun tenDomainsAndModulesRestored() {
        assertEquals(10, LifeOrbitCatalog.domains.size)
        assertEquals(
            listOf("روزمره", "نوآوری", "مالی", "سلامت", "خانواده", "آموزش", "شغل", "خانه", "هوش مصنوعی", "جامعه"),
            LifeOrbitCatalog.domains.map { it.titleFa }
        )
        assertEquals(13, LifeOrbitCatalog.activeModuleCount)
        assertEquals(1, LifeOrbitCatalog.soonModuleCount)
        assertTrue(LifeOrbitCatalog.modules.filter { it.active }.all { it.route != null })
    }

    @Test
    fun secondLayerHasHundredSubcategoriesWithRosaIcons() {
        assertEquals(100, LifeOrbitCatalog.subcategories.size)
        LifeOrbitCatalog.domains.forEach { domain ->
            assertEquals(10, LifeOrbitCatalog.subcategoriesOf(domain.id).size)
            assertTrue(OrbitIcons.byName.containsKey(domain.iconName))
        }
        assertTrue(LifeOrbitCatalog.subcategories.all {
            OrbitIcons.byName.containsKey(it.iconName)
        })
        assertTrue(LifeOrbitCatalog.subcategories.any {
            it.status == LifeOrbitCatalog.SubStatus.BUILT && it.route != null
        })
        assertTrue(LifeOrbitCatalog.subcategories
            .filter { it.status == LifeOrbitCatalog.SubStatus.SOON }
            .all { it.route == null })
    }

    @Test
    fun subcategoryPaletteMatchesAuroraGlassTilesAndOrbit() {
        // Orbit, tiles and layer two share one Aurora Glass palette.
        assertEquals(0xFF232044L to 0xFF13132EL, subcategoryPaletteHex(fromOrbit = false))
        assertEquals(0xFF232044L to 0xFF13132EL, subcategoryPaletteHex(fromOrbit = true))
    }

    @Test
    fun orbitRotationMatchesOriginalDesign() {
        assertEquals(63_000, ORBIT_ROTATION_MS)
        assertEquals(-90.0, orbitAngleDegrees(0, 0f), 0.001)
        // Shortest turn brings the spoken planet to the front.
        assertEquals(-36f, orbitRotationToFront(1, 0f), 0.001f)
        assertEquals(36f, orbitRotationToFront(9, 0f), 0.001f)
    }

    @Test
    fun greetingMatchesRosasPhone() {
        assertEquals("شب بخیر", lifeGreetingFa(20))
        assertEquals("صبح بخیر", lifeGreetingFa(8))
    }

    @Test
    fun prayerTimesHamedanMatchRosasPhone() {
        // ۴ دی ۱۴۰۵ = 25 Dec 2026, Hamedan, as shown on rosa's phone.
        val day = PrayerTimes.compute(2026, 12, 25, PrayerTimes.cities.first())
        assertEquals("همدان", PrayerTimes.cities.first().nameFa)
        assertEquals(
            listOf("۵:۵۲", "۷:۲۱", "۱۲:۱۶", "۱۴:۵۳", "۱۷:۳۱", "۱۸:۲۱"),
            day.rowsFa().map { it.second }
        )
    }

    @Test
    fun prayerTimesAreOrdered() {
        val day = PrayerTimes.compute(2026, 6, 21, PrayerTimes.cities.first())
        assertTrue(day.fajr < day.sunrise)
        assertTrue(day.sunrise < day.dhuhr)
        assertTrue(day.dhuhr < day.asr)
        assertTrue(day.asr < day.maghrib)
        assertTrue(day.maghrib < day.isha)
    }

    @Test
    fun annualReminderNextOccurrenceAndIsolation() {
        val today = JalaliDate(1405, 10, 4)
        val (life, created) = AnnualReminderOps.add(
            emptyList(), AppRoom.LIFE, AnnualKind.BIRTHDAY, "رزا",
            month = 10, day = 10, year = null, remindDaysBefore = 1, nextId = 1
        )
        assertNotNull(created)
        assertEquals(6, AnnualReminderOps.daysUntil(created!!, today))
        assertEquals(JalaliDate(1405, 10, 10), AnnualReminderOps.nextOccurrence(created, today))
        // Passed this year -> next year.
        val passed = created.copy(month = 1, day = 1)
        assertEquals(JalaliDate(1406, 1, 1), AnnualReminderOps.nextOccurrence(passed, today))
        // Encoded for life, never decoded as business.
        val raw = AnnualReminderOps.encode(life, AppRoom.LIFE)
        assertEquals(1, AnnualReminderOps.decode(raw, AppRoom.LIFE).size)
        assertTrue(AnnualReminderOps.decode(raw, AppRoom.BUSINESS).isEmpty())
        // Invalid input is refused.
        assertNull(
            AnnualReminderOps.add(
                emptyList(), AppRoom.LIFE, AnnualKind.CUSTOM, "",
                month = 13, day = 40, year = null, remindDaysBefore = 2, nextId = 1
            ).second
        )
    }

    @Test
    fun annualStoreKeepsRoomsSeparate() {
        val stores = AppRoom.entries.associateWith { FakeStore() }
        val store = AnnualReminderStore { room -> stores.getValue(room) }
        store.add(AppRoom.LIFE, AnnualKind.ANNIVERSARY, "سالگرد", 5, 12, 1390, 7)
        assertEquals(1, store.items(AppRoom.LIFE).size)
        assertTrue(store.items(AppRoom.BUSINESS).isEmpty())
    }

    @Test
    fun nightlyReportUsesOnlyRealCounts() {
        val empty = NightlyReport.build(0, 0, 0, 0, emptyList())
        assertTrue(empty[0].contains("ثبت نشده"))
        assertTrue(empty[1].contains("آفرین"))
        val busy = NightlyReport.build(2, 1, 3, 4, listOf("روز تولد رزا، فردا"))
        assertTrue(busy[0].contains("۲"))
        assertTrue(busy[1].contains("۳"))
        assertTrue(busy.any { it.contains("روز تولد رزا") })
    }

    private class FakeStore : RoomKeyValueStore {
        private val strings = mutableMapOf<String, String>()
        private val ints = mutableMapOf<String, Int>()
        override fun getString(key: String): String? = strings[key]
        override fun putString(key: String, value: String) { strings[key] = value }
        override fun getInt(key: String, default: Int): Int = ints[key] ?: default
        override fun putInt(key: String, value: Int) { ints[key] = value }
        override fun remove(key: String) { strings.remove(key); ints.remove(key) }
    }
}
