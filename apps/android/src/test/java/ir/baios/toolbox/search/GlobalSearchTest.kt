package ir.baios.toolbox.search

import ir.baios.toolbox.baiospage.BaiosCategory
import ir.baios.toolbox.baiospage.BaiosItem
import ir.baios.toolbox.baiospage.BaiosStatus
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.catalog.CatalogDescriptor
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomEntry
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.secondmemory.SecondMemoryNote
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlobalSearchTest {
    private val tools = listOf(
        CatalogDescriptor("length", "مبدل طول", "تبدیل متر و سانتی‌متر", listOf("اندازه", "واحد")),
        CatalogDescriptor("qr-gen", "ساخت کد QR", "تولید کد تصویری روی گوشی", listOf("بارکد"))
    )

    private val categories = listOf(
        BaiosCategory(
            "حساب و تنظیمات",
            listOf(
                BaiosItem("backup", "پشتیبان‌گیری و بازیابی", BaiosStatus.BUILT, "محلی روی گوشی", "backup"),
                BaiosItem("global-search", "جستجوی سراسری برنامه", BaiosStatus.BUILT, "محلی روی گوشی", "global_search")
            )
        )
    )

    private val roomNotes = listOf(
        RoomEntry("life-1", AppRoom.LIFE, "خرید نان سنگک برای صبحانه"),
        RoomEntry("business-1", AppRoom.BUSINESS, "فاکتور خرید برنج عمده برای مغازه")
    )

    private val memoryNotes = listOf(
        SecondMemoryNote(
            id = "mem-life-1",
            room = AppRoom.LIFE,
            text = "یادداشت شخصی درباره ورزش صبحگاهی",
            tags = listOf("سلامت", "صبح"),
            jalaliDate = JalaliDate(1405, 10, 8)
        ),
        SecondMemoryNote(
            id = "mem-business-1",
            room = AppRoom.BUSINESS,
            text = "یادداشت کاری درباره سفارش مشتری ویژه",
            tags = listOf("فروش", "مغازه"),
            jalaliDate = JalaliDate(1405, 10, 8)
        )
    )

    private val reminders = listOf(
        RoomReminder(
            id = "rem-life-1",
            room = AppRoom.LIFE,
            title = "مصرف ویتامین دی",
            jalaliDate = JalaliDate(1405, 10, 9),
            timeLabel = "۰۸:۳۰"
        ),
        RoomReminder(
            id = "rem-business-1",
            room = AppRoom.BUSINESS,
            title = "تحویل سفارش برنج مشتری",
            jalaliDate = JalaliDate(1405, 10, 9),
            timeLabel = "۱۷:۰۰"
        )
    )

    @Test fun searchesAllFourSourcesInLifeRoomOnly() {
        val snap = GlobalSearchEngine.search(
            query = "",
            room = AppRoom.LIFE,
            filter = SearchFilter.ALL,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertEquals(2, snap.countFor(SearchFilter.TOOLS))
        assertEquals(2, snap.countFor(SearchFilter.BAIOS))
        assertEquals(2, snap.countFor(SearchFilter.NOTES))
        assertEquals(1, snap.countFor(SearchFilter.REMINDERS))
        assertTrue(snap.allMatches.any { it.id == "room-note:life-1" })
        assertTrue(snap.allMatches.any { it.id == "memory:mem-life-1" })
        assertTrue(snap.allMatches.any { it.id == "reminder:rem-life-1" })
        // Strict room isolation: zero business records may appear in LIFE results.
        assertFalse(snap.allMatches.any { it.room == AppRoom.BUSINESS })
    }

    @Test fun crossRoomLeakageIsBlockedForMatchingQueries() {
        val lifeSnap = GlobalSearchEngine.search(
            query = "سفارش",
            room = AppRoom.LIFE,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertTrue(lifeSnap.filtered.isEmpty())

        val bizSnap = GlobalSearchEngine.search(
            query = "سفارش",
            room = AppRoom.BUSINESS,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertEquals(2, bizSnap.filtered.size)
        assertTrue(bizSnap.filtered.all { it.room == AppRoom.BUSINESS })

        val lifeOnlyInBiz = GlobalSearchEngine.search(
            query = "ویتامین",
            room = AppRoom.BUSINESS,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertTrue(lifeOnlyInBiz.filtered.isEmpty())
    }

    @Test fun persianNormalizationHandlesArabicLettersZwnjAndDigits() {
        val snap = GlobalSearchEngine.search(
            query = "پشتيبان گيري",
            room = AppRoom.LIFE,
            filter = SearchFilter.BAIOS,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertEquals(1, snap.filtered.size)
        assertEquals("baios:backup", snap.filtered.first().id)

        val dateSnap = GlobalSearchEngine.search(
            query = "1405/10/09",
            room = AppRoom.LIFE,
            filter = SearchFilter.REMINDERS,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertEquals(1, dateSnap.filtered.size)
        assertEquals("reminder:rem-life-1", dateSnap.filtered.first().id)
    }

    @Test fun businessRoomRemainsHiddenUntilActivated() {
        val locked = RoomState(activeRoom = AppRoom.BUSINESS, businessActivated = false)
        assertEquals(AppRoom.LIFE, GlobalSearchEngine.resolveVisibleRoom(locked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, GlobalSearchEngine.resolveVisibleRoom(locked, null))

        val unlocked = RoomState(activeRoom = AppRoom.LIFE, businessActivated = true)
        assertEquals(AppRoom.BUSINESS, GlobalSearchEngine.resolveVisibleRoom(unlocked, AppRoom.BUSINESS))
        assertEquals(AppRoom.LIFE, GlobalSearchEngine.resolveVisibleRoom(unlocked, AppRoom.LIFE))
    }

    @Test fun filterChipsRestrictReturnedKinds() {
        val toolSnap = GlobalSearchEngine.search(
            query = "",
            room = AppRoom.LIFE,
            filter = SearchFilter.TOOLS,
            tools = tools,
            baiosCategories = categories,
            roomEntries = roomNotes,
            secondMemoryNotes = memoryNotes,
            reminders = reminders
        )
        assertEquals(2, toolSnap.filtered.size)
        assertTrue(toolSnap.filtered.all { it.kind == SearchResultKind.TOOL })
    }

    @Test fun realBaiosCatalogIncludesGlobalSearchSection() {
        val snap = GlobalSearchEngine.search(
            query = "جستجوی سراسری",
            room = AppRoom.LIFE,
            filter = SearchFilter.BAIOS,
            tools = emptyList(),
            baiosCategories = baiosCatalog(),
            roomEntries = emptyList(),
            secondMemoryNotes = emptyList(),
            reminders = emptyList()
        )
        assertTrue(snap.filtered.any { it.id == "baios:global-search" && it.targetId == "global_search" })
    }
}
