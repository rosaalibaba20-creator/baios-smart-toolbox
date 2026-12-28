package ir.baios.toolbox.reminders

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.voice.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PersianReminderParserTest {
    // دوشنبه ۷ دی ۱۴۰۵
    private val today = JalaliDate(1405, 10, 7)

    @Test
    fun rosaExampleEveryOtherDayEightMorningExercise() {
        val parsed = PersianReminderParser.parse(
            "یک روز در میان ساعت ۸ صبح ورزش کنم", today
        )
        assertNotNull(parsed)
        assertEquals("ورزش", parsed!!.title)
        assertEquals(2, parsed.intervalDays)
        assertEquals("۰۸:۰۰", parsed.timeLabel)
        assertEquals(today, parsed.startDate)
        assertEquals("یک روز در میان", parsed.repeatLabelFa)
    }

    @Test
    fun dailyWeeklyAndEveryNDays() {
        val daily = PersianReminderParser.parse("هر روز ساعت هفت صبح دارو بخورم", today)!!
        assertEquals(1, daily.intervalDays)
        assertEquals("۰۷:۰۰", daily.timeLabel)
        assertEquals("دارو بخورم", daily.title)

        val weekly = PersianReminderParser.parse("هر هفته ساعت ۹ صبح جلسه تیم", today)!!
        assertEquals(7, weekly.intervalDays)

        val everyThree = PersianReminderParser.parse("هر سه روز ساعت ۶ عصر پیاده روی کنم", today)!!
        assertEquals(3, everyThree.intervalDays)
        assertEquals("۱۸:۰۰", everyThree.timeLabel)
        assertEquals("پیاده روی", everyThree.title)
    }

    @Test
    fun weekdayDateAndExplicitJalaliDate() {
        // امروز دوشنبه است؛ شنبه آینده ۱۲ دی می‌شود و هر هفته تکرار می‌شود.
        val saturday = PersianReminderParser.parse("هر شنبه ساعت ۹ صبح جلسه تیم", today)!!
        assertEquals(JalaliDate(1405, 10, 12), saturday.startDate)
        assertEquals(7, saturday.intervalDays)

        val tomorrow = PersianReminderParser.parse(
            "فردا ساعت ۵ عصر یادم بنداز به مادرم زنگ بزنم", today
        )!!
        assertEquals(JalaliDate(1405, 10, 8), tomorrow.startDate)
        assertEquals("۱۷:۰۰", tomorrow.timeLabel)
        assertEquals(0, tomorrow.intervalDays)

        val explicit = PersianReminderParser.parse("۱۵ دی ساعت ۱۰ صبح چکاپ کنم", today)!!
        assertEquals(JalaliDate(1405, 10, 15), explicit.startDate)
        assertEquals("چکاپ", explicit.title)
    }

    @Test
    fun rangeByDurationAndUntilDate() {
        val twoWeeks = PersianReminderParser.parse(
            "هر روز ساعت ۸ صبح به مدت دو هفته پیاده روی کنم", today
        )!!
        assertEquals(today.plusDays(13), twoWeeks.endDate)

        val until = PersianReminderParser.parse(
            "یک روز در میان ساعت ۸ صبح ورزش کنم تا ۲۰ دی", today
        )!!
        assertEquals(JalaliDate(1405, 10, 20), until.endDate)
        assertEquals("ورزش", until.title)
    }

    @Test
    fun nonRemindersAreNotStolen() {
        assertNull(PersianReminderParser.parse("یادآور", today))
        assertNull(PersianReminderParser.parse("ده دقیقه بعد یادم بنداز آب بخورم", today))
        assertNull(PersianReminderParser.parse("چراغ قوه را روشن کن", today))
        assertEquals(
            "room_reminders_open",
            VoiceCommandParser.parse("بایوس یادآور", today).action
        )
        assertEquals(
            "reminder_minutes",
            VoiceCommandParser.parse("ده دقیقه بعد یادم بنداز آب بخورم", today).action
        )
    }

    @Test
    fun voiceCommandCreatesSmartReminder() {
        val cmd = VoiceCommandParser.parse(
            "بایوس یک روز در میان ساعت ۸ صبح ورزش کنم", today
        )
        assertEquals("smart_reminder_create", cmd.action)
        assertEquals("ورزش", cmd.target)
    }

    @Test
    fun repeatingOccurrencesAndCalendarLookup() {
        val reminder = RoomReminder(
            id = "rem-life-1",
            room = AppRoom.LIFE,
            title = "ورزش",
            jalaliDate = today,
            timeLabel = "۰۸:۰۰",
            intervalDays = 2,
            endJalaliDate = JalaliDate(1405, 10, 13)
        )
        assertTrue(reminder.occursOn(today))
        assertFalse(reminder.occursOn(today.plusDays(1)))
        assertTrue(reminder.occursOn(today.plusDays(2)))
        assertTrue(reminder.occursOn(JalaliDate(1405, 10, 13)))
        assertFalse(reminder.occursOn(JalaliDate(1405, 10, 15)))
        assertEquals(today.plusDays(2), reminder.nextOccurrence(today.plusDays(1)))
        assertNull(reminder.nextOccurrence(JalaliDate(1405, 10, 14)))
        assertEquals(
            listOf("ورزش"),
            RoomReminderOps.remindersOn(
                listOf(reminder), AppRoom.LIFE, today.plusDays(4)
            ).map { it.title }
        )
        assertTrue(
            RoomReminderOps.remindersOn(
                listOf(reminder), AppRoom.BUSINESS, today
            ).isEmpty()
        )
    }

    @Test
    fun oldStoredRemindersStillDecodeAndNewOnesRoundTrip() {
        val old = "rem-life-1|life|خرید نان|1405/10/8|۰۸:۳۰|0"
        val decodedOld = RoomReminderOps.decodeReminders(old, AppRoom.LIFE)
        assertEquals(1, decodedOld.size)
        assertEquals(0, decodedOld[0].intervalDays)
        assertNull(decodedOld[0].endJalaliDate)

        val repeating = RoomReminder(
            id = "rem-life-2",
            room = AppRoom.LIFE,
            title = "ورزش",
            jalaliDate = today,
            timeLabel = "۰۸:۰۰",
            intervalDays = 2,
            endJalaliDate = JalaliDate(1405, 10, 20)
        )
        val roundTrip = RoomReminderOps.decodeReminders(
            RoomReminderOps.encodeReminders(listOf(repeating), AppRoom.LIFE),
            AppRoom.LIFE
        )
        assertEquals(listOf(repeating), roundTrip)
    }

    @Test
    fun jalaliDayArithmeticCrossesMonths() {
        assertEquals(JalaliDate(1405, 11, 1), JalaliDate(1405, 10, 30).plusDays(1))
        assertEquals(7L, today.daysUntil(today.plusDays(7)))
        assertEquals(today, today.plusDays(7).plusDays(-7))
    }
}
