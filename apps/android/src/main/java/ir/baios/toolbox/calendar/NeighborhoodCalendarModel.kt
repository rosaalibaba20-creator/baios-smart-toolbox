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
