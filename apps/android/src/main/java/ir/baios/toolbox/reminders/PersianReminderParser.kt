package ir.baios.toolbox.reminders

import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.calendar.JalaliMonthCalendar

/** A reminder understood from one natural Persian sentence. */
data class ParsedReminder(
    val title: String,
    val startDate: JalaliDate,
    val timeLabel: String,
    /** 0 = once, 1 = daily, 2 = every other day, 7 = weekly, n = every n days. */
    val intervalDays: Int,
    val endDate: JalaliDate? = null
) {
    val repeatLabelFa: String
        get() = when (intervalDays) {
            0 -> "یک‌بار"
            1 -> "هر روز"
            2 -> "یک روز در میان"
            7 -> "هر هفته"
            else -> RoomReminderOps.toPersianDigits("هر $intervalDays روز")
        }

    fun summaryFa(): String {
        val end = endDate?.let { " تا ${it.formatLongFa()}" } ?: ""
        return "«$title» — $repeatLabelFa، از ${startDate.formatLongFa()} ساعت $timeLabel$end"
    }
}

/**
 * Understands the reminder sentences rosa used with the smart assistant:
 * «یک روز در میان ساعت ۸ صبح ورزش کنم», «هر روز ساعت هفت صبح دارو بخورم»,
 * «فردا ساعت ۵ عصر به مادرم زنگ بزنم», «هر شنبه ساعت ۹ جلسه تیم»,
 * «۱۵ دی ساعت ۱۰ صبح چکاپ», «هر روز ساعت ۸ صبح به مدت دو هفته پیاده‌روی».
 * Pure logic, no side effects; the caller stores and schedules the result.
 */
object PersianReminderParser {
    private val numberWords = mapOf(
        "یک" to 1, "یه" to 1, "دو" to 2, "سه" to 3, "چهار" to 4, "پنج" to 5,
        "شش" to 6, "هفت" to 7, "هشت" to 8, "نه" to 9, "ده" to 10,
        "یازده" to 11, "دوازده" to 12, "سیزده" to 13, "چهارده" to 14,
        "پانزده" to 15, "شانزده" to 16, "هفده" to 17, "هجده" to 18,
        "نوزده" to 19, "بیست" to 20, "بیست و یک" to 21, "بیست و دو" to 22,
        "بیست و سه" to 23, "بیست و چهار" to 24, "بیست و پنج" to 25,
        "بیست و شش" to 26, "بیست و هفت" to 27, "بیست و هشت" to 28,
        "بیست و نه" to 29, "سی" to 30, "سی و یک" to 31
    )

    private val weekdayNames = JalaliMonthCalendar.weekdayNamesFa

    fun normalize(raw: String): String {
        var t = raw.replace('ي', 'ی').replace('ك', 'ک').replace('‌', ' ')
            .replace(Regex("[«»\"'.،!؟?]"), " ").replace(Regex("\\s+"), " ").trim()
        t = RoomReminderOps.toLatinDigits(t)
        var stripped = t
        while (true) {
            val next = stripped.removePrefix("امید ")
                .removePrefix("بایوس ").removePrefix("دستیار ")
            if (next == stripped) break
            stripped = next
        }
        return stripped
    }

    private fun numberOf(token: String): Int? =
        token.toIntOrNull() ?: numberWords[token]

    /** True when the sentence really asks for a scheduled reminder. */
    fun looksLikeReminder(raw: String): Boolean {
        val t = normalize(raw)
        if (t.isEmpty()) return false
        val asks = listOf(
            "یادم بنداز", "یادآوری کن", "یادآور بذار", "یادآور بگذار",
            "یادآور تنظیم", "خبرم کن", "تنظیم کن"
        ).any { it in t }
        val repeats = repeatInterval(t) != null
        val hasTime = timeOf(t) != null
        val hasDate = listOf("امروز", "فردا", "پس فردا", "پسفردا").any { it in t } ||
            weekdayNames.any { it in t } ||
            JalaliCalendar.monthNamesFa.any { it in t }
        return asks && (hasTime || hasDate || repeats) ||
            repeats && hasTime ||
            hasDate && hasTime && ("کنم" in t || "بکنم" in t || "بشه" in t)
    }

    private fun repeatInterval(t: String): Int? {
        if (listOf("یک روز در میان", "یه روز در میان", "یک روز در میون", "یه روز در میون", "روز در میان").any { it in t }) return 2
        if ("هر روز" in t || "روزانه" in t || "هرروز" in t) return 1
        if ("هر هفته" in t || "هفتگی" in t) return 7
        Regex("هر\\s+(\\d+|${numberWords.keys.joinToString("|")})\\s+روز").find(t)?.let {
            return numberOf(it.groupValues[1])?.takeIf { n -> n in 2..366 }
        }
        // «هر شنبه …» repeats weekly on that weekday.
        if (weekdayNames.any { "هر $it" in t }) return 7
        return null
    }

    /** (hour, minute) from «ساعت ۸ صبح», «هشت شب», «۲۰:۳۰», «ظهر» … */
    private fun timeOf(t: String): Pair<Int, Int>? {
        Regex("(\\d{1,2})[:٫](\\d{2})").find(t)?.let {
            val h = it.groupValues[1].toInt()
            val m = it.groupValues[2].toInt()
            if (h in 0..23 && m in 0..59) return h to m
        }
        val words = numberWords.keys.sortedByDescending { it.length }.joinToString("|")
        Regex("(?:ساعت\\s+)?(\\d{1,2}|$words)(?:\\s+و\\s+(نیم|ربع|\\d{1,2}))?\\s*(صبح|ظهر|عصر|غروب|شب|نیمه شب)?")
            .findAll(t).forEach { match ->
                val hasClockWord = "ساعت" in match.value
                val dayPart = match.groupValues[3]
                if (!hasClockWord && dayPart.isEmpty()) return@forEach
                var hour = numberOf(match.groupValues[1]) ?: return@forEach
                if (hour !in 0..24) return@forEach
                val minute = when (match.groupValues[2]) {
                    "نیم" -> 30
                    "ربع" -> 15
                    "" -> 0
                    else -> match.groupValues[2].toIntOrNull() ?: 0
                }
                when (dayPart) {
                    "ظهر" -> if (hour < 12) hour += 12
                    "عصر", "غروب", "شب" -> if (hour < 12) hour += 12
                    "نیمه شب" -> hour = 0
                }
                if (hour == 24) hour = 0
                return hour to minute
            }
        if ("ظهر" in t) return 12 to 0
        return null
    }

    private fun explicitDate(t: String, today: JalaliDate): JalaliDate? {
        Regex("(\\d{4})/(\\d{1,2})/(\\d{1,2})").find(t)?.let {
            val d = JalaliDate(
                it.groupValues[1].toInt(), it.groupValues[2].toInt(), it.groupValues[3].toInt()
            )
            if (d.isValid()) return d
        }
        val words = numberWords.keys.sortedByDescending { it.length }.joinToString("|")
        JalaliCalendar.monthNamesFa.forEachIndexed { index, monthName ->
            Regex("(\\d{1,2}|$words)\\s+$monthName(?:\\s+(\\d{4}))?").find(t)?.let {
                val day = numberOf(it.groupValues[1]) ?: return@let
                var year = it.groupValues[2].toIntOrNull() ?: today.year
                var candidate = JalaliDate(year, index + 1, day)
                if (!candidate.isValid()) return@let
                if (it.groupValues[2].isEmpty() && candidate < today) {
                    year += 1
                    candidate = JalaliDate(year, index + 1, day)
                }
                if (candidate.isValid()) return candidate
            }
        }
        return null
    }

    private fun startDate(t: String, today: JalaliDate, interval: Int): JalaliDate {
        explicitDate(t, today)?.let { return it }
        return when {
            "پس فردا" in t || "پسفردا" in t -> today.plusDays(2)
            "فردا" in t -> today.plusDays(1)
            "هفته آینده" in t || "هفته بعد" in t -> today.plusDays(7)
            else -> {
                val weekday = weekdayNames.indexOfFirst { it in t }
                if (weekday >= 0) {
                    val todayIndex = JalaliMonthCalendar.weekdayIndex(today)
                    var delta = (weekday - todayIndex + 7) % 7
                    // A repeating «هر شنبه» said on Saturday starts today;
                    // a one-off weekday already passed today means next week
                    // only when it is not today.
                    if (delta == 0 && interval == 0 && "امروز" !in t) delta = 0
                    today.plusDays(delta)
                } else {
                    today
                }
            }
        }
    }

    /** End of the range: «تا ۲۰ دی» or «به مدت دو هفته / ۱۰ روز / یک ماه». */
    private fun endDate(t: String, start: JalaliDate, today: JalaliDate): JalaliDate? {
        Regex("تا\\s+(.+)$").find(t)?.let { match ->
            explicitDate(match.groupValues[1], today)?.let { end ->
                if (end >= start) return end
            }
        }
        val words = numberWords.keys.sortedByDescending { it.length }.joinToString("|")
        Regex("(?:به مدت|برای)\\s+(\\d+|$words)\\s+(روز|هفته|ماه)").find(t)?.let {
            val n = numberOf(it.groupValues[1]) ?: return@let
            val days = when (it.groupValues[2]) {
                "هفته" -> n * 7
                "ماه" -> n * 30
                else -> n
            }
            if (days in 1..3660) return start.plusDays(days - 1)
        }
        return null
    }

    private fun cleanTitle(t: String): String {
        var title = t
        val removals = listOf(
            "یادم بنداز", "یادآوری کن", "یادآور بذار", "یادآور بگذار",
            "یادآور تنظیم کن", "یادآور", "خبرم کن", "تنظیم کن", "لطفا", "لطفاً",
            "یک روز در میان", "یه روز در میان", "یک روز در میون", "یه روز در میون",
            "روز در میان", "هر روز", "روزانه", "هرروز", "هر هفته", "هفتگی",
            "پس فردا", "پسفردا", "فردا", "امروز", "هفته آینده", "هفته بعد"
        )
        removals.forEach { title = title.replace(it, " ") }
        weekdayNames.forEach { title = title.replace("هر $it", " ").replace(it, " ") }
        val words = numberWords.keys.sortedByDescending { it.length }.joinToString("|")
        title = title.replace(Regex("هر\\s+(\\d+|$words)\\s+روز"), " ")
        title = title.replace(Regex("(?:به مدت|برای)\\s+(\\d+|$words)\\s+(روز|هفته|ماه)"), " ")
        title = title.replace(Regex("تا\\s+(\\d{1,2}|$words)\\s+(${JalaliCalendar.monthNamesFa.joinToString("|")})(?:\\s+\\d{4})?"), " ")
        title = title.replace(Regex("\\d{4}/\\d{1,2}/\\d{1,2}"), " ")
        title = title.replace(
            Regex("(\\d{1,2}|$words)\\s+(${JalaliCalendar.monthNamesFa.joinToString("|")})(?:\\s+\\d{4})?"), " "
        )
        title = title.replace(Regex("\\d{1,2}[:٫]\\d{2}"), " ")
        title = title.replace(
            Regex("(?:ساعت\\s+)?(\\d{1,2}|$words)(?:\\s+و\\s+(?:نیم|ربع|\\d{1,2}))?\\s*(?:صبح|ظهر|عصر|غروب|شب|نیمه شب)"),
            " "
        )
        title = title.replace(Regex("ساعت\\s+(\\d{1,2}|$words)(?:\\s+و\\s+(?:نیم|ربع|\\d{1,2}))?"), " ")
        title = title.replace(Regex("\\s+"), " ").trim()
        title = title.removePrefix("که ").removePrefix("تا ").trim()
        for (suffix in listOf(" انجام بدم", " انجام بدهم", " بکنم", " کنم", " بشه", " شود")) {
            if (title.endsWith(suffix)) title = title.removeSuffix(suffix).trim()
        }
        return title
    }

    fun parse(raw: String, today: JalaliDate = JalaliCalendar.today()): ParsedReminder? {
        val t = normalize(raw)
        if (!looksLikeReminder(t)) return null
        val interval = repeatInterval(t) ?: 0
        val start = startDate(t, today, interval)
        val (hour, minute) = timeOf(t) ?: (9 to 0)
        val title = cleanTitle(t)
        if (title.isBlank()) return null
        return ParsedReminder(
            title = title,
            startDate = start,
            timeLabel = RoomReminderOps.toPersianDigits(
                "%02d:%02d".format(hour, minute)
            ),
            intervalDays = interval,
            endDate = endDate(t, start, today)
        )
    }
}
