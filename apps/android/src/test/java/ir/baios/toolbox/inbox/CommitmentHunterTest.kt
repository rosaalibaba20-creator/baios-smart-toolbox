package ir.baios.toolbox.inbox

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.reminders.RoomReminderOps
import ir.baios.toolbox.roomcalendar.RoomCalendarStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import org.junit.Assert.*
import org.junit.Test

class CommitmentHunterTest {
    private val today = JalaliDate(1405, 10, 8)
    private fun extract(text: String) = CommitmentHunter.extract(text, today)

    @Test fun sampleAmbiguousFourRequiresReview() {
        val draft = extract("فردا ساعت چهار به فلانی زنگ بزنم").single()
        assertEquals(today.plusDays(1).formatNumericFa(), draft.jalaliDate)
        assertEquals("", draft.time)
        assertTrue(draft.title.contains("زنگ بزنم"))
        assertNull(CommitmentHunter.plan(AppRoom.LIFE, draft.title, draft.jalaliDate, draft.time, CommitmentDestination.REMINDER))
    }

    @Test fun explicitAfternoonAndPersianNumbers() {
        val draft = extract("فردا ساعت چهار عصر به فلانی زنگ بزنم").single()
        assertEquals("۱۶:۰۰", draft.time)
        assertEquals("به فلانی زنگ بزنم", draft.title)
        assertEquals(today.plusDays(1).formatNumericFa(), draft.jalaliDate)
        assertEquals("۱۶:۰۰", CommitmentHunter.plan(AppRoom.LIFE, draft.title, draft.jalaliDate, draft.time, CommitmentDestination.REMINDER)!!.time)
    }

    @Test fun explicitJalaliDateAnd24HourTime() {
        val draft = extract("۱۴۰۵/۱۰/۱۰ ساعت ۱۶:۳۰ مدارک را بفرستم").single()
        assertEquals("۱۴۰۵/۱۰/۱۰", draft.jalaliDate)
        assertEquals("۱۶:۳۰", draft.time)
        assertEquals("مدارک را بفرستم", draft.title)
    }

    @Test fun nextDayAtYearBoundaryUsesSharedCalendar() {
        val date = JalaliDate(1404, 12, 29)
        val result = CommitmentHunter.extract("فردا ساعت ۰۸:۱۵ خرید کنم", date).single()
        assertEquals("۱۴۰۵/۰۱/۰۱", result.jalaliDate)
        assertEquals("۰۸:۱۵", result.time)
    }

    @Test fun noDefaultDateOrTimeForUnscheduledPromise() {
        val draft = extract("قول دادم گزارش را آماده کنم").single()
        assertEquals("", draft.jalaliDate)
        assertEquals("", draft.time)
        val plan = CommitmentHunter.plan(AppRoom.LIFE, draft.title, "", "", CommitmentDestination.INBOX)
        assertNotNull(plan)
        assertNull(plan!!.date)
        assertNull(plan.time)
    }

    @Test fun uncertainNegatedQuestionsAndQuotedSpeechAreNotProposals() {
        listOf("شاید فردا زنگ بزنم", "نباید فردا زنگ بزنم", "فردا زنگ بزنم؟", "علی گفت فردا تماس بگیرم", "«فردا ساعت چهار زنگ بزنم»", "اگر وقت شد خرید کنم", "سلام امروز هوا خوب است").forEach { assertTrue(it, extract(it).isEmpty()) }
    }

    @Test fun multipleClearSentencesDeduplicateAndBound() {
        val result = extract("فردا تماس بگیرم؛ پس فردا مدارک را بفرستم؛ فردا تماس بگیرم")
        assertEquals(2, result.size)
        assertEquals(2, extract("فردا تماس بگیرم و پس فردا مدارک را بفرستم").size)
        assertEquals(today.plusDays(2).formatNumericFa(), result[1].jalaliDate)
        assertEquals(6, extract((1..10).joinToString("؛") { "باید کار شماره $it را انجام دهم" }).size)
        assertTrue(extract("باید " + "الف".repeat(2001)).isEmpty())
    }

    @Test fun invalidOrConflictingTemporalDetailsStayUnresolved() {
        assertEquals("", extract("۱۴۰۵/۱۳/۱ ساعت ۱۶:۰۰ تماس بگیرم").single().jalaliDate)
        assertEquals("", extract("فردا ساعت ۲۵:۶۰ تماس بگیرم").single().time)
        assertEquals("", extract("فردا ساعت ۱۶:۵ تماس بگیرم").single().time)
        assertEquals("", extract("فردا یا پس فردا تماس بگیرم").single().jalaliDate)
        assertEquals("", extract("فردا ساعت ۸:۰۰ یا ۹:۰۰ تماس بگیرم").single().time)
        assertNull(CommitmentHunter.plan(AppRoom.LIFE, "تست", "۱۴۰۵/۱۳/۱", "16:00", CommitmentDestination.REMINDER))
        assertNull(CommitmentHunter.plan(AppRoom.LIFE, "تست", "۱۴۰۵/۱۰/۱۰", "24:00", CommitmentDestination.REMINDER))
        assertNull(CommitmentHunter.plan(AppRoom.LIFE, "تست", "", "16:00", CommitmentDestination.REMINDER))
    }

    @Test fun roomAndDestinationAndExplicitConfirmationModel() {
        val plan = CommitmentHunter.plan(AppRoom.BUSINESS, "پیگیری", "۱۴۰۵/۱۰/۱۰", "16:00", CommitmentDestination.INBOX)!!
        assertEquals(AppRoom.BUSINESS, plan.room)
        assertNull(plan.time)
        val (items, created) = LifeInboxOps.addItem(emptyList(), plan.room, InboxKind.TASK, plan.title, "عمومی", plan.date, today)
        assertNotNull(created)
        assertTrue(CommitmentHunter.existingInbox(plan, items))
        assertFalse(CommitmentHunter.existingInbox(plan.copy(room = AppRoom.LIFE), items))
        assertTrue(LifeInboxOps.decodeItems(LifeInboxOps.encodeItems(items), AppRoom.LIFE).isEmpty())
    }

    @Test fun existingCatalogRouteDiscoverableWithoutNewDestination() {
        val items = ir.baios.toolbox.baiospage.baiosCatalog().flatMap { it.items }
        val target = items.single { it.id == "inbox" }
        assertEquals("inbox", target.action)
        assertTrue(target.routeFa.contains("شکارچی تعهدات"))
        assertEquals(1, items.count { it.routeFa.contains("شکارچی تعهدات") })
    }

    private class MemoryKv : RoomKeyValueStore {
        private val values = mutableMapOf<String, String>()
        override fun getString(key: String) = values[key]
        override fun putString(key: String, value: String) { values[key] = value }
        override fun getInt(key: String, default: Int) = values[key]?.toIntOrNull() ?: default
        override fun putInt(key: String, value: Int) { values[key] = value.toString() }
        override fun remove(key: String) { values.remove(key) }
    }

    @Test fun sameRealReminderStoreFeedsCalendarAndInboxWithoutSecondEvent() {
        val data = AppRoom.entries.associateWith { MemoryKv() }
        val store = RoomReminderStore { data.getValue(it) }
        val plan = CommitmentHunter.plan(AppRoom.LIFE, "تماس نمونه", "۱۴۰۵/۱۰/۱۰", "16:00", CommitmentDestination.REMINDER)!!
        assertTrue(store.reminders(AppRoom.LIFE).isEmpty())
        assertFalse(CommitmentHunter.existingReminder(plan, store.reminders(plan.room)))
        val created = store.addReminder(plan.room, plan.title, plan.date!!, plan.time!!)!!
        assertEquals(0, created.intervalDays)
        assertTrue(CommitmentHunter.existingReminder(plan, store.reminders(plan.room)))
        assertFalse(CommitmentHunter.existingReminder(plan.copy(room = AppRoom.BUSINESS), store.reminders(AppRoom.BUSINESS)))
        assertTrue(store.reminders(AppRoom.BUSINESS).isEmpty())
        assertEquals(listOf(created), RoomReminderOps.remindersOn(store.reminders(plan.room), plan.room, created.jalaliDate))
        assertEquals(1, LifeInboxOps.findForgottenItems(plan.room, created.jalaliDate.plusDays(1), emptyList(), store.reminders(plan.room)).size)
        val calendarData = AppRoom.entries.associateWith { MemoryKv() }
        val calendar = RoomCalendarStore { calendarData.getValue(it) }
        assertTrue(calendar.events(plan.room).isEmpty()) // existing calendar already consumes reminders
        assertEquals(1, store.reminders(plan.room).size)
    }
}
