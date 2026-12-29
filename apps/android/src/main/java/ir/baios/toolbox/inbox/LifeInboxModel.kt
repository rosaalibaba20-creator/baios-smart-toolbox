package ir.baios.toolbox.inbox

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import java.util.UUID

const val INBOX_FILTER_ALL = "همه"
const val INBOX_STALE_DAYS = 3L
const val INBOX_MAX_TEXT = 180
const val INBOX_MAX_CATEGORY = 32

enum class InboxKind(val code: String, val titleFa: String) {
    NOTE("note", "یادداشت"),
    TASK("task", "کار"),
    IDEA("idea", "ایده سریع");

    companion object {
        fun fromCode(code: String?): InboxKind =
            entries.firstOrNull { it.code == code } ?: NOTE
    }
}

data class InboxItem(
    val id: String,
    val kind: InboxKind,
    val text: String,
    val category: String,
    val optionalJalaliDate: String? = null,
    val createdEpochDay: Long,
    val updatedEpochDay: Long,
    val room: AppRoom = AppRoom.LIFE
)

data class ForgottenEntry(
    val id: String,
    val title: String,
    val reasonFa: String,
    val sourceLabelFa: String
)

/**
 * Pure Kotlin logic for «صندوق ورودی زندگی و کارهای فراموش‌شده».
 * Forgotten items are computed strictly from real on-device records:
 * 1) Undated tasks inside this inbox.
 * 2) Overdue once-off Jalali reminders in the same room.
 * 3) Inbox items left untouched for INBOX_STALE_DAYS (3+) days.
 * Deliberately ZERO fake or synthetic starter items.
 */
object LifeInboxOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'

    val defaultLifeCategories: List<String> = listOf("عمومی", "خانه", "سلامت", "خانواده", "یادگیری")
    val defaultBusinessCategories: List<String> = listOf("عمومی", "مشتری", "کالا", "مالی", "پیگیری")

    fun categoriesFor(room: AppRoom): List<String> =
        if (room == AppRoom.BUSINESS) defaultBusinessCategories else defaultLifeCategories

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

    fun parseOptionalJalaliDate(raw: String?): Pair<String?, Boolean> {
        val trimmed = raw.orEmpty().trim()
        if (trimmed.isEmpty()) return null to true
        val cleaned = toLatinDigits(trimmed).replace('-', '/')
        val parts = cleaned.split('/')
        if (parts.size != 3) return null to false
        val y = parts[0].toIntOrNull() ?: return null to false
        val m = parts[1].toIntOrNull() ?: return null to false
        val d = parts[2].toIntOrNull() ?: return null to false
        val date = JalaliDate(y, m, d)
        return if (date.isValid()) date.formatNumericFa() to true else null to false
    }

    fun filterItems(
        items: List<InboxItem>,
        room: AppRoom,
        kind: InboxKind? = null,
        category: String = INBOX_FILTER_ALL
    ): List<InboxItem> = items.filter { item ->
        item.room == room &&
            (kind == null || item.kind == kind) &&
            (category == INBOX_FILTER_ALL || item.category == category)
    }

    fun findForgottenItems(
        room: AppRoom,
        today: JalaliDate,
        inboxItems: List<InboxItem>,
        roomReminders: List<RoomReminder>
    ): List<ForgottenEntry> {
        val result = mutableListOf<ForgottenEntry>()
        val todayEpoch = today.epochDay()

        // 1) Overdue once-off reminders from the same room
        roomReminders
            .filter { it.room == room && !it.isDone && it.intervalDays <= 0 && it.jalaliDate < today }
            .sortedBy { it.jalaliDate }
            .forEach { r ->
                val late = r.jalaliDate.daysUntil(today).toInt()
                result.add(
                    ForgottenEntry(
                        id = "rem-${r.id}",
                        title = r.title,
                        reasonFa = "یادآوری گذشته (${countLabel(late)} روز تأخیر)",
                        sourceLabelFa = "یادآوری"
                    )
                )
            }

        // 2) Undated tasks & 3) items untouched for 3+ days
        inboxItems
            .filter { it.room == room }
            .forEach { item ->
                val untouchedDays = (todayEpoch - item.updatedEpochDay).coerceAtLeast(0L)
                val reasons = buildList {
                    if (item.kind == InboxKind.TASK && item.optionalJalaliDate.isNullOrBlank()) {
                        add("کار بدون تاریخ")
                    }
                    if (untouchedDays >= INBOX_STALE_DAYS) {
                        add("${countLabel(untouchedDays.toInt())} روز دست‌نخورده")
                    }
                }
                if (reasons.isNotEmpty()) {
                    result.add(
                        ForgottenEntry(
                            id = "inbox-${item.id}",
                            title = item.text,
                            reasonFa = reasons.joinToString(" • "),
                            sourceLabelFa = item.kind.titleFa
                        )
                    )
                }
            }

        return result
    }

    fun addItem(
        items: List<InboxItem>,
        room: AppRoom,
        kind: InboxKind,
        rawText: String,
        rawCategory: String,
        rawOptionalJalaliDate: String?,
        today: JalaliDate,
        id: String = UUID.randomUUID().toString()
    ): Pair<List<InboxItem>, InboxItem?> {
        val cleanText = sanitizeSingleLine(rawText, INBOX_MAX_TEXT)
        val cleanCategory = sanitizeSingleLine(rawCategory, INBOX_MAX_CATEGORY).ifBlank { "عمومی" }
        val (dateVal, dateValid) = parseOptionalJalaliDate(rawOptionalJalaliDate)
        if (cleanText.isBlank() || !dateValid || items.any { it.id == id }) return items to null
        val epoch = today.epochDay()
        val created = InboxItem(
            id = id,
            kind = kind,
            text = cleanText,
            category = cleanCategory,
            optionalJalaliDate = dateVal,
            createdEpochDay = epoch,
            updatedEpochDay = epoch,
            room = room
        )
        return (listOf(created) + items) to created
    }

    fun updateItem(
        items: List<InboxItem>,
        room: AppRoom,
        itemId: String,
        kind: InboxKind,
        rawText: String,
        rawCategory: String,
        rawOptionalJalaliDate: String?,
        today: JalaliDate
    ): Pair<List<InboxItem>, Boolean> {
        val cleanText = sanitizeSingleLine(rawText, INBOX_MAX_TEXT)
        val cleanCategory = sanitizeSingleLine(rawCategory, INBOX_MAX_CATEGORY).ifBlank { "عمومی" }
        val (dateVal, dateValid) = parseOptionalJalaliDate(rawOptionalJalaliDate)
        if (cleanText.isBlank() || !dateValid) return items to false
        var changed = false
        val updated = items.map { item ->
            if (item.id == itemId && item.room == room) {
                changed = true
                item.copy(
                    kind = kind,
                    text = cleanText,
                    category = cleanCategory,
                    optionalJalaliDate = dateVal,
                    updatedEpochDay = today.epochDay()
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun removeItem(
        items: List<InboxItem>,
        room: AppRoom,
        itemId: String
    ): Pair<List<InboxItem>, Boolean> {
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

    fun encodeItems(items: List<InboxItem>): String =
        items.joinToString(RECORD_SEP.toString()) { item ->
            listOf(
                escape(item.id),
                escape(item.room.id),
                escape(item.kind.code),
                escape(item.text),
                escape(item.category),
                escape(item.optionalJalaliDate.orEmpty()),
                item.createdEpochDay.toString(),
                item.updatedEpochDay.toString()
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeItems(raw: String?, expectedRoom: AppRoom): List<InboxItem> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 8) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val room = AppRoom.fromId(unescape(parts[1]))
            if (room != expectedRoom) return@mapNotNull null
            val kind = InboxKind.fromCode(unescape(parts[2]))
            val text = sanitizeSingleLine(unescape(parts[3]), INBOX_MAX_TEXT)
            val category = sanitizeSingleLine(unescape(parts[4]), INBOX_MAX_CATEGORY).ifBlank { "عمومی" }
            val (dateVal, dateValid) = parseOptionalJalaliDate(unescape(parts[5]))
            if (id.isBlank() || text.isBlank() || !dateValid) return@mapNotNull null
            val created = parts[6].toLongOrNull() ?: return@mapNotNull null
            val updated = parts[7].toLongOrNull() ?: created
            InboxItem(
                id = id,
                kind = kind,
                text = text,
                category = category,
                optionalJalaliDate = dateVal,
                createdEpochDay = created,
                updatedEpochDay = updated,
                room = room
            )
        }
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) inbox items stay completely separate.
 * Zero fake starter items, zero messages, zero calls, zero payments, zero server uploads.
 */
object LocalLifeInboxStore {
    private const val KEY_ITEMS = "items-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-life-inbox-business"
        else "baios-life-inbox-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun load(context: Context, room: AppRoom): List<InboxItem> =
        LifeInboxOps.decodeItems(prefs(context, room).getString(KEY_ITEMS, null), room)

    fun save(context: Context, room: AppRoom, items: List<InboxItem>) {
        val roomOnly = items.filter { it.room == room }
        prefs(context, room).edit()
            .putString(KEY_ITEMS, LifeInboxOps.encodeItems(roomOnly))
            .apply()
    }

    fun addItem(
        context: Context,
        room: AppRoom,
        kind: InboxKind,
        rawText: String,
        rawCategory: String,
        rawOptionalJalaliDate: String?,
        today: JalaliDate = JalaliCalendar.today()
    ): InboxItem? {
        val (updated, created) = LifeInboxOps.addItem(
            load(context, room), room, kind, rawText, rawCategory, rawOptionalJalaliDate, today
        )
        if (created != null) save(context, room, updated)
        return created
    }

    fun updateItem(
        context: Context,
        room: AppRoom,
        itemId: String,
        kind: InboxKind,
        rawText: String,
        rawCategory: String,
        rawOptionalJalaliDate: String?,
        today: JalaliDate = JalaliCalendar.today()
    ): Boolean {
        val (updated, changed) = LifeInboxOps.updateItem(
            load(context, room), room, itemId, kind, rawText, rawCategory, rawOptionalJalaliDate, today
        )
        if (changed) save(context, room, updated)
        return changed
    }

    fun removeItem(context: Context, room: AppRoom, itemId: String): Boolean {
        val (updated, changed) = LifeInboxOps.removeItem(load(context, room), room, itemId)
        if (changed) save(context, room, updated)
        return changed
    }

    fun loadForgotten(
        context: Context,
        room: AppRoom,
        inboxItems: List<InboxItem> = load(context, room),
        today: JalaliDate = JalaliCalendar.today()
    ): List<ForgottenEntry> {
        val reminders = RoomReminderStore.fromContext(context).reminders(room)
        return LifeInboxOps.findForgottenItems(room, today, inboxItems, reminders)
    }
}
