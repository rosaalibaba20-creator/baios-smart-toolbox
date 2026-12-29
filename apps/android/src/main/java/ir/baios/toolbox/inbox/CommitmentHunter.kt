package ir.baios.toolbox.inbox

import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderOps
import ir.baios.toolbox.rooms.AppRoom
import java.util.Locale

/** In-memory proposal only. No conversation is read automatically or persisted. */
data class CommitmentDraft(
    val title: String,
    val jalaliDate: String = "",
    val time: String = "",
    val hintFa: String = ""
)

enum class CommitmentDestination { INBOX, REMINDER }

data class CommitmentPlan(
    val room: AppRoom,
    val title: String,
    val date: String?,
    val time: String?,
    val destination: CommitmentDestination
)

/** Conservative offline extraction; explicit confirmation is always required. */
object CommitmentHunter {
    const val MAX_INPUT = 2000
    const val MAX_DRAFTS = 6

    private val words = listOf("بیست و سه", "بیست و دو", "بیست و یک", "بیست", "نوزده", "هجده",
        "هفده", "شانزده", "پانزده", "چهارده", "سیزده", "دوازده", "یازده", "ده", "نه", "هشت",
        "هفت", "شش", "پنج", "چهار", "سه", "دو", "یک", "صفر")
    private val wordNumbers = words.zip(listOf(23,22,21,20,19,18,17,16,15,14,13,12,11,10,9,8,7,6,5,4,3,2,1,0)).toMap()
    private val wordPattern = words.joinToString("|")
    private val numericDate = Regex("(?<![0-9])([0-9]{4}[/\\-][0-9]{1,2}[/\\-][0-9]{1,2})(?![0-9])")
    private val relative = Regex("(?<![\\p{L}])(پس فردا|پسفردا|فردا|امروز)(?![\\p{L}])")
    private val clock = Regex("(?<![\\p{L}0-9])(?:ساعت\\s+)?([0-9]{1,2})[:٫]([0-9]{2})(?:\\s*(صبح|ظهر|عصر|غروب|شب))?(?![0-9])")
    private val wordClock = Regex("(?<![\\p{L}])ساعت\\s+([0-9]{1,2}|$wordPattern)(?:\\s+و\\s+(نیم|ربع|[0-9]{1,2}))?(?:\\s+(صبح|ظهر|عصر|غروب|شب))?(?![\\p{L}0-9:٫]|\\s+و\\s+(?:چهار|[0-9]|نیم|ربع))")
    private val explicitCommitment = Regex("(?:^|\\s)(?:قول می دهم|قول دادم|متعهد می شوم|قرار است|باید|یادم باشد|یادم بنداز|یادآوری کن)(?:\\s|$)")
    private val firstPerson = Regex("(?:^|\\s)(?:بزنم|کنم|بکنم|بدم|بدهم|بفرستم|بخرم|بروم|برم|بگیرم|بخوانم|بخونم|برسانم|تحویل دهم|تحویل بدم|پرداخت کنم|پیگیری کنم|آماده کنم|تمام کنم)(?:\\s|$)")
    private val unsafeContext = Regex("(?:^|\\s)(?:نمی|نباید|نکنم|نزنم|نروم|نفرستم|نخرم|لغو|کنسل|شاید|اگر|اگه|احتمالا|گفت|گفته|پرسید|آیا)(?:\\s|$)")

    private fun normalized(raw: String): String = LifeInboxOps.toLatinDigits(
        raw.replace('ي', 'ی').replace('ى','ی').replace('ك','ک').replace('‌',' ')
            .replace('ـ',' ').replace(Regex("\\p{Mn}"), "").replace(Regex("\\s+"), " ").trim()
    )

    private fun clockLabel(hour: Int, minute: Int, part: String): String? {
        if (hour !in 0..23 || minute !in 0..59) return null
        val resolved = when (part) {
            "صبح" -> if (hour in 1..11) hour else return null
            "ظهر" -> if (hour == 12 || hour == 0) 12 else return null
            "عصر", "غروب", "شب" -> if (hour in 1..11) hour + 12 else if (hour in 13..23) hour else return null
            else -> hour
        }
        return LifeInboxOps.toPersianDigits(String.format(Locale.ROOT, "%02d:%02d", resolved, minute))
    }

    fun extract(raw: String, today: JalaliDate): List<CommitmentDraft> {
        if (raw.isBlank() || raw.length > MAX_INPUT) return emptyList()
        val seen = mutableSetOf<String>()
        val result = mutableListOf<CommitmentDraft>()
        // Do not interpret a question as a promise. Segment only at clear sentence boundaries.
        for (piece in raw.split(Regex("[\\n\\r؛;.!]+|(?<=م)\\s+و\\s+(?=فردا|پس[ \\u200c]?فردا|امروز)"))) {
            if (result.size >= MAX_DRAFTS) break
            if ('؟' in piece || '?' in piece || '«' in piece || '»' in piece || '"' in piece) continue
            val line = normalized(piece).replace(Regex("[،,]"), " ").replace(Regex("\\s+"), " ").trim()
            if (line.isBlank() || unsafeContext.containsMatchIn(line)) continue
            if (!explicitCommitment.containsMatchIn(line) && !firstPerson.containsMatchIn(line)) continue
            val explicitDates = numericDate.findAll(line).toList()
            val relativeDates = relative.findAll(line).toList()
            val dateCount = explicitDates.size + relativeDates.size
            val date = when {
                dateCount != 1 -> null
                explicitDates.size == 1 -> LifeInboxOps.parseOptionalJalaliDate(explicitDates.single().value).first
                else -> when (relativeDates.single().value) {
                    "امروز" -> today
                    "فردا" -> today.plusDays(1)
                    else -> today.plusDays(2)
                }.formatNumericFa()
            }
            val numericClocks = clock.findAll(line).toList()
            val wordClocks = wordClock.findAll(line).filter { m ->
                numericClocks.none { n -> n.range.first <= m.range.first && n.range.last >= m.range.last }
            }.toList()
            val clockCount = numericClocks.size + wordClocks.size
            val time = when {
                clockCount != 1 -> null
                numericClocks.size == 1 -> numericClocks.single().let { m ->
                    // HH:mm is explicit 24-hour notation; a day-part may further specify it.
                    clockLabel(m.groupValues[1].toInt(), m.groupValues[2].toInt(), m.groupValues[3])
                }
                else -> wordClocks.single().let { m ->
                    val hour = m.groupValues[1].toIntOrNull() ?: wordNumbers[m.groupValues[1]]
                    val part = m.groupValues[3]
                    // «ساعت چهار» is ambiguous: never guess AM/PM.
                    if (hour == null || (hour in 1..12 && part.isBlank())) null
                    else clockLabel(hour, when (m.groupValues[2]) { "نیم" -> 30; "ربع" -> 15; "" -> 0; else -> m.groupValues[2].toIntOrNull() ?: -1 }, part)
                }
            }
            // Keep ambiguous temporal wording visible so users can correct it instead of losing information.
            var title = line
            if (date != null) title = numericDate.replace(relative.replace(title, " "), " ")
            if (time != null) title = wordClock.replace(clock.replace(title, " "), " ")
            title = explicitCommitment.replace(title, " ")
            val clean = LifeInboxOps.sanitizeSingleLine(title, MAX_INPUT)
            if (clean.isBlank() || clean.length > INBOX_MAX_TEXT) continue
            val hint = when {
                date == null && time == null -> "تاریخ و ساعت قطعی نیست؛ در صورت نیاز تعیین کنید."
                date == null -> "تاریخ قطعی نیست؛ برای یادآور تعیین کنید."
                time == null -> "ساعت قطعی نیست؛ برای یادآور ساعت ۲۴ ساعته تعیین کنید."
                else -> "تاریخ و ساعت پیشنهادی را پیش از ثبت بررسی کنید."
            }
            if (seen.add("${normalized(clean)}|${date.orEmpty()}|${time.orEmpty()}")) {
                result.add(CommitmentDraft(clean, date.orEmpty(), time.orEmpty(), hint))
            }
        }
        return result
    }

    fun plan(room: AppRoom, title: String, date: String, time: String, destination: CommitmentDestination): CommitmentPlan? {
        val cleanTitle = LifeInboxOps.sanitizeSingleLine(title, INBOX_MAX_TEXT)
        val (validDate, okDate) = LifeInboxOps.parseOptionalJalaliDate(date)
        if (cleanTitle.isBlank() || !okDate || title.length > INBOX_MAX_TEXT) return null
        val validTime = Regex("([0-9]{1,2}):([0-9]{2})").matchEntire(LifeInboxOps.toLatinDigits(time.trim()))?.let {
            clockLabel(it.groupValues[1].toInt(), it.groupValues[2].toInt(), "")
        }
        if (destination == CommitmentDestination.REMINDER && (validDate == null || validTime == null)) return null
        return CommitmentPlan(room, cleanTitle, validDate, if (destination == CommitmentDestination.REMINDER) validTime else null, destination)
    }

    fun existingInbox(plan: CommitmentPlan, items: List<InboxItem>): Boolean =
        items.any { it.room == plan.room && it.kind == InboxKind.TASK &&
            normalized(it.text) == normalized(plan.title) && it.optionalJalaliDate == plan.date }

    fun existingReminder(plan: CommitmentPlan, reminders: List<RoomReminder>): Boolean =
        reminders.any { it.room == plan.room && !it.isDone && it.intervalDays == 0 &&
            normalized(it.title) == normalized(plan.title) && it.jalaliDate.formatNumericFa() == plan.date &&
            RoomReminderOps.toLatinDigits(it.timeLabel) == RoomReminderOps.toLatinDigits(plan.time.orEmpty()) }
}
