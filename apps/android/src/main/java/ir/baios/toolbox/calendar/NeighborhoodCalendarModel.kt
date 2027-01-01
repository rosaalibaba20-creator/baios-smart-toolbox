package ir.baios.toolbox.calendar

import android.content.Context
import java.util.Calendar

const val CALENDAR_DEMO_LABEL = "نمایشی"
const val CALENDAR_ALL_CATEGORY = "همه"

/** Pure Solar Hijri (Jalali / Shamsi) date value with Persian formatting. */
data class JalaliDate(
    val year: Int,
    val month: Int,
    val day: Int
) : Comparable<JalaliDate> {
    override fun compareTo(other: JalaliDate): Int =
        compareValuesBy(this, other, JalaliDate::year, JalaliDate::month, JalaliDate::day)

    fun isValid(): Boolean {
        if (year !in 1200..1600 || month !in 1..12) return false
        val maxDay = JalaliCalendar.daysInMonth(year, month)
        return day in 1..maxDay
    }

    fun monthNameFa(): String = JalaliCalendar.monthNamesFa.getOrElse(month - 1) { "" }

    fun formatNumericFa(): String {
        val raw = "%04d/%02d/%02d".format(year, month, day)
        return NeighborhoodCalendarOps.toPersianDigits(raw)
    }

    fun formatLongFa(): String =
        NeighborhoodCalendarOps.toPersianDigits("$day ${monthNameFa()} $year")

    /** Days since the Unix epoch (UTC), for exact day arithmetic. */
    fun epochDay(): Long {
        val (gy, gm, gd) = JalaliMonthCalendar.toGregorian(this)
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.set(gy, gm - 1, gd)
        return cal.timeInMillis / 86_400_000L
    }

    fun plusDays(days: Int): JalaliDate {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.clear()
        cal.timeInMillis = (epochDay() + days) * 86_400_000L
        return JalaliCalendar.fromGregorian(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Signed distance in days from this date to [other]. */
    fun daysUntil(other: JalaliDate): Long = other.epochDay() - epochDay()
}

/**
 * Pure Kotlin Gregorian-to-Solar-Hijri (Jalali / Shamsi) conversion helper.
 * Uses the standard 33-year astronomical/civil cycle (Birashk / Kazimierz Borkowski
 * integer arithmetic) so it runs identically on Android and plain JVM unit tests
 * without relying on ICU locale quirks.
 */
object JalaliCalendar {
    val monthNamesFa: List<String> = listOf(
        "فروردین", "اردیبهشت", "خرداد",
        "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر",
        "دی", "بهمن", "اسفند"
    )

    private val gregorianMonthDays = intArrayOf(
        0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334
    )

    fun isLeapYear(jy: Int): Boolean {
        val breaks = intArrayOf(
            -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181,
            1210, 1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
        )
        var jp = breaks[0]
        var jump = 0
        for (i in 1 until breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
        }
        var n = jy - jp
        if (jump - n < 6) {
            n = n - jump + ((jump + 4) / 33) * 33
        }
        var leap = (((n + 1) % 33) - 1) % 4
        if (leap == -1) leap = 4
        return leap == 0
    }

    fun daysInMonth(jy: Int, jm: Int): Int = when {
        jm in 1..6 -> 31
        jm in 7..11 -> 30
        jm == 12 -> if (isLeapYear(jy)) 30 else 29
        else -> 0
    }

    fun fromGregorian(gy: Int, gm: Int, gd: Int): JalaliDate {
        val gy2 = if (gm > 2) gy + 1 else gy
        var days = 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) +
            ((gy2 + 399) / 400) + gd + gregorianMonthDays[gm - 1]
        var jy = -1595 + (33 * (days / 12053))
        days %= 12053
        jy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            jy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val jm: Int
        val jd: Int
        if (days < 186) {
            jm = 1 + (days / 31)
            jd = 1 + (days % 31)
        } else {
            jm = 7 + ((days - 186) / 30)
            jd = 1 + ((days - 186) % 30)
        }
        return JalaliDate(jy, jm, jd)
    }

    fun today(): JalaliDate {
        val cal = Calendar.getInstance()
        return fromGregorian(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}

/** One occasion of a Jalali month; [isHoliday] marks official holidays. */
data class CalendarOccasion(
    val day: Int,
    val titleFa: String,
    val isHoliday: Boolean
)

/**
 * Month view helpers for the شمسی calendar page: Gregorian equivalent,
 * weekday, official holidays (red) and occasions listed under the grid.
 * Fixed solar holidays are exact; lunar occasions use the arithmetic
 * Islamic calendar, so they may differ by one day from the official
 * moon-sighting calendar — the page says so honestly.
 */
object JalaliMonthCalendar {
    val weekdayNamesFa: List<String> = listOf(
        "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
    )

    private val gregorianMonthNamesFa = listOf(
        "ژانویه", "فوریه", "مارس", "آوریل", "مه", "ژوئن",
        "ژوئیه", "اوت", "سپتامبر", "اکتبر", "نوامبر", "دسامبر"
    )

    /** Jalali -> Gregorian (year, month, day), inverse of [JalaliCalendar.fromGregorian]. */
    fun toGregorian(date: JalaliDate): Triple<Int, Int, Int> {
        val jy = date.year + 1595
        var days = -355668 + (365 * jy) + ((jy / 33) * 8) + (((jy % 33) + 3) / 4) +
            date.day + if (date.month < 7) (date.month - 1) * 31 else (date.month - 7) * 30 + 186
        var gy = 400 * (days / 146097)
        days %= 146097
        if (days > 36524) {
            gy += 100 * (--days / 36524)
            days %= 36524
            if (days >= 365) days++
        }
        gy += 4 * (days / 1461)
        days %= 1461
        if (days > 365) {
            gy += (days - 1) / 365
            days = (days - 1) % 365
        }
        val leap = (gy % 4 == 0 && gy % 100 != 0) || gy % 400 == 0
        val monthDays = intArrayOf(31, if (leap) 29 else 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
        var gm = 0
        while (gm < 12 && days >= monthDays[gm]) {
            days -= monthDays[gm]
            gm++
        }
        return Triple(gy, gm + 1, days + 1)
    }

    /** 0 = شنبه ... 6 = جمعه, matching [weekdayNamesFa]. */
    fun weekdayIndex(date: JalaliDate): Int {
        val (gy, gm, gd) = toGregorian(date)
        val cal = Calendar.getInstance()
        cal.clear()
        cal.set(gy, gm - 1, gd)
        // Calendar: SUNDAY=1 .. SATURDAY=7 -> شنبه=0 .. جمعه=6
        return cal.get(Calendar.DAY_OF_WEEK) % 7
    }

    fun weekdayNameFa(date: JalaliDate): String = weekdayNamesFa[weekdayIndex(date)]

    fun isFriday(date: JalaliDate): Boolean = weekdayIndex(date) == 6

    /** «۲۵ دسامبر ۲۰۲۶» for the Gregorian equivalent of a Jalali date. */
    fun gregorianLabelFa(date: JalaliDate): String {
        val (gy, gm, gd) = toGregorian(date)
        return NeighborhoodCalendarOps.toPersianDigits(
            "$gd ${gregorianMonthNamesFa[gm - 1]} $gy"
        )
    }

    /** Arithmetic Islamic (Hijri) date: (year, month, day). */
    fun toHijri(date: JalaliDate): Triple<Int, Int, Int> {
        val (gy, gm, gd) = toGregorian(date)
        val a = (14 - gm) / 12
        val y2 = gy + 4800 - a
        val m2 = gm + 12 * a - 3
        val jdn = gd + (153 * m2 + 2) / 5 + 365 * y2 + y2 / 4 - y2 / 100 + y2 / 400 - 32045
        var l = jdn - 1948440 + 10632
        val n = (l - 1) / 10631
        l = l - 10631 * n + 354
        val j = ((10985 - l) / 5316) * ((50 * l) / 17719) + (l / 5670) * ((43 * l) / 15238)
        l = l - ((30 - j) / 15) * ((17719 * j) / 50) - (j / 16) * ((15238 * j) / 43) + 29
        val month = (24 * l) / 709
        val day = l - (709 * month) / 24
        val year = 30 * n + j - 30
        return Triple(year, month, day)
    }

    // Fixed solar (Jalali) official holidays: (month, day) -> title
    private val solarHolidays: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "جشن نوروز، آغاز سال نو",
        (1 to 2) to "عید نوروز",
        (1 to 3) to "عید نوروز",
        (1 to 4) to "عید نوروز",
        (1 to 12) to "روز جمهوری اسلامی ایران",
        (1 to 13) to "روز طبیعت",
        (3 to 14) to "رحلت امام خمینی (ره)",
        (3 to 15) to "قیام ۱۵ خرداد",
        (11 to 22) to "پیروزی انقلاب اسلامی ایران",
        (12 to 29) to "روز ملی شدن صنعت نفت ایران"
    )

    // Fixed solar occasions (not official holidays)
    private val solarOccasions: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "آغاز بهار",
        (2 to 1) to "روز بزرگداشت سعدی",
        (2 to 10) to "روز ملی خلیج فارس",
        (3 to 3) to "فتح خرمشهر",
        (4 to 7) to "شهادت آیت‌الله بهشتی و روز قوه قضائیه",
        (5 to 14) to "صدور فرمان مشروطیت",
        (5 to 26) to "بازگشت آزادگان به میهن",
        (6 to 1) to "روز بزرگداشت ابوعلی سینا و روز پزشک",
        (7 to 8) to "روز بزرگداشت مولوی",
        (7 to 20) to "روز بزرگداشت حافظ",
        (8 to 13) to "روز دانش‌آموز",
        (9 to 16) to "روز دانشجو",
        (9 to 30) to "شب یلدا",
        (10 to 1) to "آغاز زمستان، جشن خرم‌روز",
        (10 to 13) to "شهادت سردار حاج قاسم سلیمانی",
        (10 to 19) to "قیام خونین مردم قم",
        (11 to 12) to "بازگشت امام خمینی (ره) به ایران",
        (12 to 25) to "روز بزرگداشت پروین اعتصامی"
    )

    // Lunar official holidays: (Hijri month, day) -> title
    private val lunarHolidays: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 9) to "تاسوعای حسینی",
        (1 to 10) to "عاشورای حسینی",
        (2 to 20) to "اربعین حسینی",
        (2 to 28) to "رحلت رسول اکرم (ص) و شهادت امام حسن مجتبی (ع)",
        (2 to 29) to "شهادت امام رضا (ع)",
        (3 to 8) to "شهادت امام حسن عسکری (ع)",
        (3 to 17) to "ولادت رسول اکرم (ص) و امام جعفر صادق (ع)",
        (6 to 3) to "شهادت حضرت فاطمه زهرا (س)",
        (7 to 13) to "ولادت امام علی (ع) و روز پدر",
        (7 to 27) to "مبعث رسول اکرم (ص)",
        (8 to 15) to "ولادت حضرت قائم (عج) و روز جهانی مستضعفان",
        (9 to 21) to "شهادت امام علی (ع)",
        (10 to 1) to "عید سعید فطر",
        (10 to 2) to "تعطیل به مناسبت عید سعید فطر",
        (10 to 25) to "شهادت امام جعفر صادق (ع)",
        (12 to 10) to "عید سعید قربان",
        (12 to 18) to "عید سعید غدیر خم"
    )

    // Lunar occasions (not official holidays)
    private val lunarOccasions: Map<Pair<Int, Int>, String> = mapOf(
        (1 to 1) to "آغاز سال هجری قمری",
        (7 to 15) to "وفات حضرت زینب (س)",
        (7 to 25) to "شهادت امام موسی کاظم (ع)",
        (8 to 3) to "ولادت امام حسین (ع) و روز پاسدار",
        (8 to 4) to "ولادت حضرت ابوالفضل العباس (ع) و روز جانباز",
        (8 to 5) to "ولادت امام زین‌العابدین (ع)",
        (8 to 11) to "ولادت حضرت علی‌اکبر (ع) و روز جوان",
        (9 to 19) to "ضربت خوردن امام علی (ع)",
        (12 to 9) to "روز عرفه"
    )

    /** All occasions of one Jalali month, sorted by day; holidays flagged. */
    fun occasionsOfMonth(year: Int, month: Int): List<CalendarOccasion> {
        val result = mutableListOf<CalendarOccasion>()
        val days = JalaliCalendar.daysInMonth(year, month)
        for (day in 1..days) {
            val date = JalaliDate(year, month, day)
            solarHolidays[month to day]?.let {
                result += CalendarOccasion(day, it, isHoliday = true)
            }
            solarOccasions[month to day]?.let {
                if (solarHolidays[month to day] == null) {
                    result += CalendarOccasion(day, it, isHoliday = false)
                }
            }
            val (_, hm, hd) = toHijri(date)
            lunarHolidays[hm to hd]?.let {
                result += CalendarOccasion(day, it, isHoliday = true)
            }
            lunarOccasions[hm to hd]?.let {
                result += CalendarOccasion(day, it, isHoliday = false)
            }
            val (_, gm, gd) = toGregorian(date)
            if (gm == 12 && gd == 25) {
                result += CalendarOccasion(day, "ولادت حضرت عیسی مسیح (ع) و کریسمس", false)
            }
            if (gm == 1 && gd == 1) {
                result += CalendarOccasion(day, "آغاز سال نو میلادی", false)
            }
        }
        return result.sortedWith(compareBy({ it.day }, { !it.isHoliday }))
    }

    fun isHoliday(date: JalaliDate): Boolean =
        isFriday(date) || occasionsOfMonth(date.year, date.month)
            .any { it.day == date.day && it.isHoliday }
}

data class NeighborhoodEvent(
    val id: String,
    val title: String,
    val category: String,
    val weekdayFa: String,
    val date: JalaliDate,
    val timeRange: String,
    val generalLocation: String,
    val conditions: String,
    val isDemo: Boolean = true
) {
    fun fullDateLabelFa(): String = "$weekdayFa ${date.formatLongFa()}"
}

/**
 * 100% synthetic demo catalog for «تقویم زنده محله» (Solar Hijri / شمسی).
 * Zero network calls, zero exact addresses or GPS, zero data sent to any shop.
 */
object NeighborhoodCalendarCatalog {
    val events: List<NeighborhoodEvent> = listOf(
        NeighborhoodEvent(
            id = "evt-farmers-market",
            title = "بازارچه محلی محصولات خانگی و فصلی",
            category = "بازارچه",
            weekdayFa = "شنبه",
            date = JalaliDate(1405, 10, 5),
            timeRange = "۰۹:۰۰ تا ۱۳:۰۰",
            generalLocation = "میدان نمونه شمالی (نمایشی)",
            conditions = "ورود آزاد و بدون پرداخت؛ خرید اختیاری و مستقیم از غرفه‌های محلی است (نمایشی)."
        ),
        NeighborhoodEvent(
            id = "evt-morning-walk",
            title = "پیاده‌روی صبحگاهی همسایه‌ها",
            category = "ورزش",
            weekdayFa = "یکشنبه",
            date = JalaliDate(1405, 10, 6),
            timeRange = "۰۷:۳۰ تا ۰۸:۳۰",
            generalLocation = "بوستان نمونه محله (نمایشی)",
            conditions = "حضور آزاد و رایگان برای همه سنین؛ نیازی به ثبت‌نام یا ارسال اطلاعات نیست (نمایشی)."
        ),
        NeighborhoodEvent(
            id = "evt-book-swap",
            title = "دورهمی و تبادل کتاب همسایگی",
            category = "فرهنگی",
            weekdayFa = "سه‌شنبه",
            date = JalaliDate(1405, 10, 8),
            timeRange = "۱۷:۰۰ تا ۱۹:۰۰",
            generalLocation = "گذر کتاب‌فروشان نمونه (نمایشی)",
            conditions = "همراه داشتن یک کتاب سالم اختیاری است؛ صرفاً برای نمایش و بدون ثبت داده (نمایشی)."
        ),
        NeighborhoodEvent(
            id = "evt-bread-workshop",
            title = "کارگاه کوتاه آشنایی با نان خانگی سالم",
            category = "کارگاه",
            weekdayFa = "پنجشنبه",
            date = JalaliDate(1405, 10, 10),
            timeRange = "۱۶:۰۰ تا ۱۷:۳۰",
            generalLocation = "فرهنگ‌سرای نمونه محله (نمایشی)",
            conditions = "ظرفیت نمایشی ۱۵ نفر؛ بدون رزرو واقعی، بدون پرداخت و بدون ارسال مشخصات به مغازه (نمایشی)."
        ),
        NeighborhoodEvent(
            id = "evt-handicraft-expo",
            title = "نمایشگاه عصرانه صنایع دستی محله",
            category = "بازارچه",
            weekdayFa = "جمعه",
            date = JalaliDate(1405, 10, 11),
            timeRange = "۱۵:۰۰ تا ۲۰:۰۰",
            generalLocation = "حیاط مرکز نمونه محله (نمایشی)",
            conditions = "بازدید رایگان و آزاد؛ هیچ خرید یا تعهدی در این برنامه ثبت نمی‌شود (نمایشی)."
        ),
        NeighborhoodEvent(
            id = "evt-tea-circle",
            title = "گفت‌وگوی دوستانه مدیریت هزینه خانه",
            category = "فرهنگی",
            weekdayFa = "دوشنبه",
            date = JalaliDate(1405, 10, 14),
            timeRange = "۱۸:۰۰ تا ۱۹:۳۰",
            generalLocation = "سالن اجتماعات نمونه محله (نمایشی)",
            conditions = "شرکت آزاد برای ساکنان محله؛ ذخیره علاقه‌مندی فقط روی گوشی خودتان انجام می‌شود (نمایشی)."
        )
    )

    val categories: List<String> = listOf(CALENDAR_ALL_CATEGORY) +
        events.map { it.category }.distinct()

    fun eventById(id: String): NeighborhoodEvent? = events.firstOrNull { it.id == id }
}

/** Pure local logic for filtering Solar Hijri neighborhood events and managing favorites. */
object NeighborhoodCalendarOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun filterEvents(
        events: List<NeighborhoodEvent>,
        selectedCategory: String = CALENDAR_ALL_CATEGORY,
        favoritesOnly: Boolean = false,
        favoriteIds: Set<String> = emptySet()
    ): List<NeighborhoodEvent> = events
        .filter { event ->
            val catOk = selectedCategory == CALENDAR_ALL_CATEGORY || event.category == selectedCategory
            val favOk = !favoritesOnly || event.id in favoriteIds
            catOk && favOk
        }
        .sortedBy { it.date }

    fun addFavorite(favoriteIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (NeighborhoodCalendarCatalog.eventById(eventId) == null) return favoriteIds to false
        if (eventId in favoriteIds) return favoriteIds to false
        return (favoriteIds + eventId) to true
    }

    fun removeFavorite(favoriteIds: Set<String>, eventId: String): Pair<Set<String>, Boolean> {
        if (eventId !in favoriteIds) return favoriteIds to false
        return (favoriteIds - eventId) to true
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads favorites to any shop or server. */
object LocalNeighborhoodCalendarStore {
    private const val PREFS = "baios-neighborhood-calendar"
    private const val KEY_FAVORITES = "favorite-event-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun favoriteIds(context: Context): Set<String> =
        NeighborhoodCalendarOps.decodeIds(prefs(context).getString(KEY_FAVORITES, null))
            .filter { NeighborhoodCalendarCatalog.eventById(it) != null }
            .toSet()

    fun addFavorite(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodCalendarOps.addFavorite(favoriteIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodCalendarOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun removeFavorite(context: Context, eventId: String): Boolean {
        val (updated, changed) = NeighborhoodCalendarOps.removeFavorite(favoriteIds(context), eventId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_FAVORITES, NeighborhoodCalendarOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}
