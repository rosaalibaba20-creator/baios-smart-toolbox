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
    fun homeGearOpensSettingsWhereSpeechModelLives() {
        assertEquals(LifeRoute.SETTINGS, homeGearRoute)
        assertEquals("تنظیمات و حالت شب", LifeOrbitCatalog.routeLabelFa(homeGearRoute))
    }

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
    fun homePersonalTenBusinessSevenSharedLayerOneSeparateLayerTwo() {
        val personal = LifeOrbitCatalog.domainsFor(AppRoom.LIFE)
        val business = LifeOrbitCatalog.domainsFor(AppRoom.BUSINESS)
        assertEquals(
            listOf("روزمره", "نوآوری", "مالی", "سلامت", "خانواده", "آموزش", "شغل", "خانه", "هوش مصنوعی", "جامعه"),
            personal.map { it.titleFa }
        )
        assertEquals(
            listOf("روزمره", "شغل", "مالی", "نوآوری", "آموزش", "هوش مصنوعی", "جامعه"),
            business.map { it.titleFa }
        )
        assertEquals(
            setOf("health", "family", "home"),
            personal.map { it.id }.toSet() - business.map { it.id }.toSet()
        )
        // Shared concept, separate layer two: same icon/route, business wording.
        val personalDaily = LifeOrbitCatalog.subcategoriesFor("daily", AppRoom.LIFE)
        val businessDaily = LifeOrbitCatalog.subcategoriesFor("daily", AppRoom.BUSINESS)
        assertEquals(10, personalDaily.size)
        assertEquals(10, businessDaily.size)
        assertEquals("حافظه دوم انسان", personalDaily.first { it.id == 3 }.titleFa)
        assertEquals("حافظه کسب‌وکار", businessDaily.first { it.id == 3 }.titleFa)
        assertEquals(personalDaily.first { it.id == 3 }.iconName, businessDaily.first { it.id == 3 }.iconName)
        assertEquals(personalDaily.first { it.id == 3 }.route, businessDaily.first { it.id == 3 }.route)
        assertEquals("مدیر مالی شخصی", LifeOrbitCatalog.subcategoriesFor("money", AppRoom.LIFE).first { it.id == 21 }.titleFa)
        assertEquals("مدیر مالی مغازه", LifeOrbitCatalog.subcategoriesFor("money", AppRoom.BUSINESS).first { it.id == 21 }.titleFa)
        // Work layer two is filtered by room.
        assertEquals(listOf(61, 62, 63, 64, 67, 69),
            LifeOrbitCatalog.subcategoriesFor("work", AppRoom.LIFE).map { it.id })
        assertEquals(listOf(65, 66, 67, 68, 69, 70),
            LifeOrbitCatalog.subcategoriesFor("work", AppRoom.BUSINESS).map { it.id })
        // Personal-only domains have no business layer two.
        listOf("health", "family", "home").forEach { domainId ->
            assertTrue(LifeOrbitCatalog.subcategoriesFor(domainId, AppRoom.BUSINESS).isEmpty())
            assertEquals(10, LifeOrbitCatalog.subcategoriesFor(domainId, AppRoom.LIFE).size)
        }
        assertEquals(36.0, orbitAngleDegrees(1, 0f, 10) - orbitAngleDegrees(0, 0f, 10), 0.001)
        assertEquals(360.0 / 7, orbitAngleDegrees(1, 0f, 7) - orbitAngleDegrees(0, 0f, 7), 0.001)
        assertEquals(-(360f / 7), orbitRotationToFront(1, 0f, 7), 0.001f)
    }

    @Test
    fun secondLayerHasHundredSubcategoriesWithRosaIcons() {
        assertEquals(100, LifeOrbitCatalog.subcategories.size)
        LifeOrbitCatalog.domains.forEach { domain ->
            assertEquals(10, LifeOrbitCatalog.subcategoriesOf(domain.id).size)
            assertTrue(OrbitIcons.byName.containsKey(domain.iconName))
            val (b, p, s) = LifeOrbitCatalog.statusCountsOf(domain.id)
            assertEquals(10, b + p + s)
        }
        val (tb, tp, ts) = LifeOrbitCatalog.totalStatusCounts
        assertEquals(100, tb + tp + ts)
        assertTrue(LifeOrbitCatalog.subcategories.all {
            OrbitIcons.byName.containsKey(it.iconName) && it.routeFa.isNotBlank()
        })
        assertTrue(LifeOrbitCatalog.subcategories
            .filter { it.status == LifeOrbitCatalog.SubStatus.BUILT || it.status == LifeOrbitCatalog.SubStatus.PARTIAL }
            .all { it.route != null })
        assertTrue(LifeOrbitCatalog.subcategories
            .filter { it.status == LifeOrbitCatalog.SubStatus.SOON }
            .all { it.route == null && it.routeFa.contains("به‌زودی") })
        val financeManager = LifeOrbitCatalog.subcategoryById(21)
        assertEquals(LifeRoute.FINANCE, financeManager?.route)
        assertEquals(LifeOrbitCatalog.SubStatus.BUILT, financeManager?.status)
        val garden = LifeOrbitCatalog.subcategoryById(49)
        assertEquals("family", garden?.domainId)
        assertEquals(LifeRoute.GARDEN, garden?.route)
        assertEquals(LifeOrbitCatalog.SubStatus.BUILT, garden?.status)
    }

    @Test
    fun voiceMatcherResolvesDomainsAndSubcategoriesAccurately() {
        val domainMatch = LifeOrbitVoiceMatcher.matchGlobal("بایوس سلامت")
        assertTrue(domainMatch is LifeOrbitVoiceMatcher.Match.DomainMatch)
        assertEquals("health", (domainMatch as LifeOrbitVoiceMatcher.Match.DomainMatch).domain.id)

        val arabicDomain = LifeOrbitVoiceMatcher.matchGlobal("مالي را باز کن")
        assertTrue(arabicDomain is LifeOrbitVoiceMatcher.Match.DomainMatch)
        assertEquals("money", (arabicDomain as LifeOrbitVoiceMatcher.Match.DomainMatch).domain.id)

        val subMatch = LifeOrbitVoiceMatcher.matchGlobal("مدیر مالی شخصی")
        assertTrue(subMatch is LifeOrbitVoiceMatcher.Match.SubcategoryMatch)
        assertEquals(21, (subMatch as LifeOrbitVoiceMatcher.Match.SubcategoryMatch).subcategory.id)

        val soonSub = LifeOrbitVoiceMatcher.matchGlobal("بایوس دوقلوی دیجیتال انسان")
        assertTrue(soonSub is LifeOrbitVoiceMatcher.Match.SubcategoryMatch)
        assertNull((soonSub as LifeOrbitVoiceMatcher.Match.SubcategoryMatch).subcategory.route)

        val radarSub = LifeOrbitVoiceMatcher.match("حوزه نوآوری رادار فرصت های زندگی")
        assertTrue(radarSub is LifeOrbitVoiceMatcher.Match.SubcategoryMatch)
        assertEquals(15, (radarSub as LifeOrbitVoiceMatcher.Match.SubcategoryMatch).subcategory.id)

        assertNull(LifeOrbitVoiceMatcher.matchGlobal("یک چیز کاملاً نامربوط"))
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
