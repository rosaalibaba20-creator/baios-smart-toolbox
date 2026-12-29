package ir.baios.toolbox.deadline

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import java.util.UUID

const val DEADLINE_DEMO_LABEL = "نمایشی"
const val DEADLINE_FILTER_ALL = "همه"
const val DEADLINE_UPCOMING_DAYS = 7L
const val DEADLINE_MAX_TITLE = 60
const val DEADLINE_MAX_CATEGORY = 32
const val DEADLINE_MAX_NOTE = 160

enum class DeadlineUrgency(val titleFa: String) {
    OVERDUE("گذشته"),
    UPCOMING("نزدیک"),
    LATER("پیشِ‌رو")
}

data class DeadlineItem(
    val id: String,
    val title: String,
    val jalaliDate: String,
    val category: String,
    val note: String = "",
    val reminderEnabled: Boolean = false,
    val room: AppRoom = AppRoom.LIFE,
    val isDemo: Boolean = false
)

/**
 * Isolated synthetic starter deadlines for personal (LIFE) and business (BUSINESS) rooms.
 * Generated relative to [today] so overdue, upcoming, and later sections are always clear.
 * Every starter carries explicit «نمایشی» labels and contains zero real data.
 */
object DeadlineGuardianDemoSeed {
    val lifeCategories: List<String> = listOf("قبض", "مدرک", "سلامت", "خانواده", "متفرقه")
    val businessCategories: List<String> = listOf("قرارداد", "تأمین‌کننده", "مالیات", "مجوز", "متفرقه")

    fun categoriesFor(room: AppRoom): List<String> =
        if (room == AppRoom.BUSINESS) businessCategories else lifeCategories

    fun startersFor(room: AppRoom, today: JalaliDate): List<DeadlineItem> =
        if (room == AppRoom.BUSINESS) {
            listOf(
                DeadlineItem(
                    id = "dl-biz-overdue",
                    title = "مرور فاکتور دوره قبل نمونه",
                    jalaliDate = today.plusDays(-2).formatNumericFa(),
                    category = "تأمین‌کننده",
                    note = "مهلت گذشته نمونه در فضای کسب‌وکار؛ بدون پرداخت واقعی (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                DeadlineItem(
                    id = "dl-biz-upcoming",
                    title = "تمدید قرارداد نمایشی",
                    jalaliDate = today.plusDays(3).formatNumericFa(),
                    category = "قرارداد",
                    note = "مهلت نزدیک نمونه؛ یادآوری فقط روی گوشی و با تأیید لمسی (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.BUSINESS,
                    isDemo = true
                ),
                DeadlineItem(
                    id = "dl-biz-later",
                    title = "بررسی مجوز فصلی نمونه",
                    jalaliDate = today.plusDays(20).formatNumericFa(),
                    category = "مجوز",
                    note = "مهلت پیشِ‌رو مصنوعی؛ بدون اتصال به مغازه یا سرور (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.BUSINESS,
                    isDemo = true
                )
            )
        } else {
            listOf(
                DeadlineItem(
                    id = "dl-life-overdue",
                    title = "بررسی قبض نمونه ماه قبل",
                    jalaliDate = today.plusDays(-3).formatNumericFa(),
                    category = "قبض",
                    note = "مهلت گذشته نمونه؛ بدون پرداخت یا پیامک بانکی (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                DeadlineItem(
                    id = "dl-life-upcoming",
                    title = "نوبت معاینه دوره‌ای نمونه",
                    jalaliDate = today.plusDays(2).formatNumericFa(),
                    category = "سلامت",
                    note = "مهلت نزدیک نمونه؛ یادآوری فقط روی همین گوشی ذخیره می‌شود (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.LIFE,
                    isDemo = true
                ),
                DeadlineItem(
                    id = "dl-life-later",
                    title = "تمدید کارت کتابخانه نمونه",
                    jalaliDate = today.plusDays(18).formatNumericFa(),
                    category = "مدرک",
                    note = "مهلت پیشِ‌رو مصنوعی؛ بدون ارسال داده به سرور (نمایشی)",
                    reminderEnabled = false,
                    room = AppRoom.LIFE,
                    isDemo = true
                )
            )
        }
}

/**
 * Pure Kotlin logic for «نگهبان مهلت».
 * Separates overdue, upcoming (0..7 days), and later (>7 days) items relative to a Jalali date.
 * Zero Android framework dependencies.
 */
object DeadlineGuardianOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toLatinDigits(input: String): String = input.map { ch ->
        when (ch) {
            in '۰'..'۹' -> '0' + (ch - '۰')
            in '٠'..'٩' -> '0' + (ch - '٠')
            else -> ch
        }
    }.joinToString("")

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)

    fun parseJalaliDate(raw: String): JalaliDate? {
        val cleaned = toLatinDigits(raw).trim().replace('-', '/')
        val parts = cleaned.split('/')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val date = JalaliDate(y, m, d)
        return if (date.isValid()) date else null
    }

    fun normalizeJalaliDate(raw: String): String? =
        parseJalaliDate(raw)?.formatNumericFa()

    fun daysRemaining(item: DeadlineItem, today: JalaliDate): Long? =
        parseJalaliDate(item.jalaliDate)?.let { target -> today.daysUntil(target) }

    fun urgencyOf(item: DeadlineItem, today: JalaliDate): DeadlineUrgency {
        val days = daysRemaining(item, today) ?: return DeadlineUrgency.LATER
        return when {
            days < 0L -> DeadlineUrgency.OVERDUE
            days <= DEADLINE_UPCOMING_DAYS -> DeadlineUrgency.UPCOMING
            else -> DeadlineUrgency.LATER
        }
    }

    fun distanceLabelFa(item: DeadlineItem, today: JalaliDate): String {
        val days = daysRemaining(item, today) ?: return "تاریخ نامعتبر"
        return when {
            days == 0L -> "امروز"
            days < 0L -> "${toPersianDigits((-days).toString())} روز گذشته"
            else -> "${toPersianDigits(days.toString())} روز مانده"
        }
    }

    fun filterByRoomAndCategory(
        items: List<DeadlineItem>,
        room: AppRoom,
        category: String = DEADLINE_FILTER_ALL
    ): List<DeadlineItem> = items.filter { item ->
        item.room == room && (category == DEADLINE_FILTER_ALL || item.category == category)
    }

    fun sortedByDate(items: List<DeadlineItem>, today: JalaliDate): List<DeadlineItem> =
        items.sortedBy { daysRemaining(it, today) ?: Long.MAX_VALUE }

    fun addItem(
        items: List<DeadlineItem>,
        room: AppRoom,
        title: String,
        rawJalaliDate: String,
        category: String,
        note: String = "",
        id: String = UUID.randomUUID().toString()
    ): Pair<List<DeadlineItem>, DeadlineItem?> {
        val cleanTitle = sanitizeSingleLine(title, DEADLINE_MAX_TITLE)
        val cleanCategory = sanitizeSingleLine(category, DEADLINE_MAX_CATEGORY)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return items to null
        if (cleanTitle.isBlank() || cleanCategory.isBlank() || items.any { it.id == id }) {
            return items to null
        }
        val created = DeadlineItem(
            id = id,
            title = cleanTitle,
            jalaliDate = normalizedDate,
            category = cleanCategory,
            note = sanitizeSingleLine(note, DEADLINE_MAX_NOTE),
            reminderEnabled = false,
            room = room,
            isDemo = false
        )
        return (items + created) to created
    }

    fun updateItem(
        items: List<DeadlineItem>,
        room: AppRoom,
        itemId: String,
        title: String,
        rawJalaliDate: String,
        category: String,
        note: String = ""
    ): Pair<List<DeadlineItem>, Boolean> {
        val cleanTitle = sanitizeSingleLine(title, DEADLINE_MAX_TITLE)
        val cleanCategory = sanitizeSingleLine(category, DEADLINE_MAX_CATEGORY)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return items to false
        if (cleanTitle.isBlank() || cleanCategory.isBlank()) return items to false
        var changed = false
        val updated = items.map { item ->
            if (item.id == itemId && item.room == room) {
                changed = true
                item.copy(
                    title = cleanTitle,
                    jalaliDate = normalizedDate,
                    category = cleanCategory,
                    note = sanitizeSingleLine(note, DEADLINE_MAX_NOTE),
                    isDemo = false
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun setReminder(
        items: List<DeadlineItem>,
        room: AppRoom,
        itemId: String,
        enabled: Boolean
    ): Pair<List<DeadlineItem>, Boolean> {
        var changed = false
        val updated = items.map { item ->
            if (item.id == itemId && item.room == room && item.reminderEnabled != enabled) {
                changed = true
                item.copy(reminderEnabled = enabled)
            } else {
                item
            }
        }
        return updated to changed
    }

    fun removeItem(
        items: List<DeadlineItem>,
        room: AppRoom,
        itemId: String
    ): Pair<List<DeadlineItem>, Boolean> {
        val updated = items.filterNot { it.id == itemId && it.room == room }
        return updated to (updated.size != items.size)
    }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "")

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    fun encodeItems(items: List<DeadlineItem>): String =
        items.joinToString(RECORD_SEP.toString()) { item ->
            listOf(
                escape(item.id),
                escape(item.room.id),
                escape(item.title),
                escape(item.jalaliDate),
                escape(item.category),
                escape(item.note),
                if (item.reminderEnabled) "1" else "0",
                if (item.isDemo) "1" else "0"
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeItems(raw: String?, expectedRoom: AppRoom): List<DeadlineItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 8) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val room = AppRoom.fromId(unescape(parts[1]))
            if (room != expectedRoom) return@mapNotNull null
            val title = sanitizeSingleLine(unescape(parts[2]), DEADLINE_MAX_TITLE)
            val date = normalizeJalaliDate(unescape(parts[3])) ?: return@mapNotNull null
            val category = sanitizeSingleLine(unescape(parts[4]), DEADLINE_MAX_CATEGORY)
            if (id.isBlank() || title.isBlank() || category.isBlank()) return@mapNotNull null
            val note = sanitizeSingleLine(unescape(parts[5]), DEADLINE_MAX_NOTE)
            val reminderEnabled = parts[6] == "1"
            val isDemo = parts[7] == "1"
            DeadlineItem(
                id = id,
                title = title,
                jalaliDate = date,
                category = category,
                note = note,
                reminderEnabled = reminderEnabled,
                room = room,
                isDemo = isDemo
            )
        }
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) deadlines live in separate preference files.
 * Zero payments, messages, calls, shop connections, or server uploads.
 */
object LocalDeadlineGuardianStore {
    private const val KEY_ITEMS = "items-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-deadline-guardian-business"
        else "baios-deadline-guardian-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun load(context: Context, room: AppRoom): List<DeadlineItem> {
        val p = prefs(context, room)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            return DeadlineGuardianDemoSeed.startersFor(room, JalaliCalendar.today())
        }
        return DeadlineGuardianOps.decodeItems(p.getString(KEY_ITEMS, null), room)
    }

    fun save(context: Context, room: AppRoom, items: List<DeadlineItem>) {
        val roomOnly = items.filter { it.room == room }
        prefs(context, room).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_ITEMS, DeadlineGuardianOps.encodeItems(roomOnly))
            .apply()
    }

    fun addItem(
        context: Context,
        room: AppRoom,
        title: String,
        rawJalaliDate: String,
        category: String,
        note: String
    ): DeadlineItem? {
        val (updated, created) = DeadlineGuardianOps.addItem(
            items = load(context, room),
            room = room,
            title = title,
            rawJalaliDate = rawJalaliDate,
            category = category,
            note = note
        )
        if (created != null) save(context, room, updated)
        return created
    }

    fun updateItem(
        context: Context,
        room: AppRoom,
        itemId: String,
        title: String,
        rawJalaliDate: String,
        category: String,
        note: String
    ): Boolean {
        val (updated, changed) = DeadlineGuardianOps.updateItem(
            items = load(context, room),
            room = room,
            itemId = itemId,
            title = title,
            rawJalaliDate = rawJalaliDate,
            category = category,
            note = note
        )
        if (changed) save(context, room, updated)
        return changed
    }

    fun setReminder(context: Context, room: AppRoom, itemId: String, enabled: Boolean): Boolean {
        val (updated, changed) = DeadlineGuardianOps.setReminder(load(context, room), room, itemId, enabled)
        if (changed) save(context, room, updated)
        return changed
    }

    fun removeItem(context: Context, room: AppRoom, itemId: String): Boolean {
        val (updated, changed) = DeadlineGuardianOps.removeItem(load(context, room), room, itemId)
        if (changed) save(context, room, updated)
        return changed
    }

    fun restoreDemoStarters(context: Context, room: AppRoom): List<DeadlineItem> {
        val starters = DeadlineGuardianDemoSeed.startersFor(room, JalaliCalendar.today())
        save(context, room, starters)
        return starters
    }
}
