package ir.baios.toolbox.garden

import android.content.Context
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import java.util.UUID

const val GARDEN_DEMO_LABEL = "نمایشی"
const val GARDEN_FILTER_ALL = "همه"
const val GARDEN_MAX_NAME = 48
const val GARDEN_MAX_RELATION = 32
const val GARDEN_MAX_NOTE = 160
const val GARDEN_MAX_PEOPLE = 5

data class GardenEntry(
    val id: String,
    val displayName: String,
    val relation: String,
    val importantJalaliDate: String,
    val note: String = "",
    val room: AppRoom = AppRoom.LIFE,
    val isDemo: Boolean = false,
    val reminderEnabled: Boolean = false,
    val reminderId: String = ""
)

/**
 * Isolated synthetic starter entries for personal (LIFE) and business (BUSINESS) rooms.
 * Explicitly labeled «نمایشی» so they are never mistaken for real contacts or data.
 */
object RelationshipGardenDemoSeed {
    val lifeCategories: List<String> = listOf("خانواده", "دوست", "همسایه", "آشنا")
    val businessCategories: List<String> = listOf("همکار", "همکاری", "تأمین‌کننده", "مشاور")

    fun categoriesFor(room: AppRoom): List<String> =
        if (room == AppRoom.BUSINESS) businessCategories else lifeCategories

    val lifeStarters: List<GardenEntry> = listOf(
        GardenEntry(
            id = "garden-life-family",
            displayName = "عضو خانواده نمونه",
            relation = "خانواده",
            importantJalaliDate = "۱۴۰۵/۰۷/۱۰",
            note = "سالروز خانوادگی برای یادآوری محلی روی گوشی (نمایشی)",
            room = AppRoom.LIFE,
            isDemo = true
        ),
        GardenEntry(
            id = "garden-life-friend",
            displayName = "دوست قدیمی نمونه",
            relation = "دوست",
            importantJalaliDate = "۱۴۰۵/۰۲/۱۵",
            note = "تاریخ آشنایی و احوال‌پرسی محلی (نمایشی)",
            room = AppRoom.LIFE,
            isDemo = true
        ),
        GardenEntry(
            id = "garden-life-neighbor",
            displayName = "همسایه نمونه",
            relation = "همسایه",
            importantJalaliDate = "۱۴۰۵/۰۴/۰۵",
            note = "یادداشت کوتاه درباره همراهی در محله (نمایشی)",
            room = AppRoom.LIFE,
            isDemo = true
        )
    )

    val businessStarters: List<GardenEntry> = listOf(
        GardenEntry(
            id = "garden-biz-colleague",
            displayName = "همکار نمونه",
            relation = "همکار",
            importantJalaliDate = "۱۴۰۵/۰۳/۲۰",
            note = "تاریخ شروع همکاری نمایشی در فضای کسب‌وکار (نمایشی)",
            room = AppRoom.BUSINESS,
            isDemo = true
        ),
        GardenEntry(
            id = "garden-biz-supplier",
            displayName = "تأمین‌کننده نمونه",
            relation = "تأمین‌کننده",
            importantJalaliDate = "۱۴۰۵/۰۶/۱۲",
            note = "یادداشت مرور دوره‌ای قرارداد نمونه؛ بدون اتصال به مغازه (نمایشی)",
            room = AppRoom.BUSINESS,
            isDemo = true
        )
    )

    fun startersFor(room: AppRoom): List<GardenEntry> =
        if (room == AppRoom.BUSINESS) businessStarters else lifeStarters
}

/**
 * Pure Kotlin logic for «باغ روابط انسانی».
 * Zero Android dependencies so every validation, room-separation, Jalali-date,
 * and codec rule is unit-tested on the JVM.
 */
object RelationshipGardenOps {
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

    /** Parses a Solar Hijri (Jalali) date such as ۱۴۰۵/۰۲/۱۵ or 1405-2-15 and validates it strictly. */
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

    fun filterEntries(
        entries: List<GardenEntry>,
        room: AppRoom,
        selectedRelation: String = GARDEN_FILTER_ALL
    ): List<GardenEntry> = entries.filter { item ->
        item.room == room && (selectedRelation == GARDEN_FILTER_ALL || item.relation == selectedRelation)
    }

    fun addEntry(
        entries: List<GardenEntry>,
        room: AppRoom,
        displayName: String,
        relation: String,
        rawJalaliDate: String,
        note: String = "",
        reminderEnabled: Boolean = false,
        id: String = UUID.randomUUID().toString()
    ): Pair<List<GardenEntry>, GardenEntry?> {
        val cleanName = sanitizeSingleLine(displayName, GARDEN_MAX_NAME)
        val cleanRelation = sanitizeSingleLine(relation, GARDEN_MAX_RELATION)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return entries to null
        if (cleanName.isBlank() || cleanRelation.isBlank()) return entries to null
        if (entries.any { it.id == id }) return entries to null
        if (entries.count { it.room == room } >= GARDEN_MAX_PEOPLE) return entries to null
        val created = GardenEntry(
            id = id,
            displayName = cleanName,
            relation = cleanRelation,
            importantJalaliDate = normalizedDate,
            note = sanitizeSingleLine(note, GARDEN_MAX_NOTE),
            room = room,
            isDemo = false,
            reminderEnabled = reminderEnabled
        )
        return (entries + created) to created
    }

    fun updateEntry(
        entries: List<GardenEntry>,
        room: AppRoom,
        entryId: String,
        displayName: String,
        relation: String,
        rawJalaliDate: String,
        note: String = "",
        reminderEnabled: Boolean = false
    ): Pair<List<GardenEntry>, Boolean> {
        val cleanName = sanitizeSingleLine(displayName, GARDEN_MAX_NAME)
        val cleanRelation = sanitizeSingleLine(relation, GARDEN_MAX_RELATION)
        val normalizedDate = normalizeJalaliDate(rawJalaliDate) ?: return entries to false
        if (cleanName.isBlank() || cleanRelation.isBlank()) return entries to false
        var changed = false
        val updated = entries.map { item ->
            if (item.id == entryId && item.room == room) {
                changed = true
                item.copy(
                    displayName = cleanName,
                    relation = cleanRelation,
                    importantJalaliDate = normalizedDate,
                    note = sanitizeSingleLine(note, GARDEN_MAX_NOTE),
                    isDemo = false,
                    reminderEnabled = reminderEnabled,
                    reminderId = if (reminderEnabled) item.reminderId else ""
                )
            } else {
                item
            }
        }
        return updated to changed
    }

    fun cancelReminder(
        entries: List<GardenEntry>,
        room: AppRoom,
        entryId: String
    ): Pair<List<GardenEntry>, Boolean> {
        var changed = false
        val updated = entries.map { item ->
            if (item.id == entryId && item.room == room && item.reminderEnabled) {
                changed = true
                item.copy(reminderEnabled = false, reminderId = "")
            } else item
        }
        return updated to changed
    }

    fun removeEntry(
        entries: List<GardenEntry>,
        room: AppRoom,
        entryId: String
    ): Pair<List<GardenEntry>, Boolean> {
        val updated = entries.filterNot { it.id == entryId && it.room == room }
        return updated to (updated.size != entries.size)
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

    fun encodeEntries(entries: List<GardenEntry>): String =
        entries.joinToString(RECORD_SEP.toString()) { item ->
            listOf(
                escape(item.id),
                escape(item.room.id),
                escape(item.displayName),
                escape(item.relation),
                escape(item.importantJalaliDate),
                escape(item.note),
                if (item.isDemo) "1" else "0",
                if (item.reminderEnabled) "1" else "0",
                escape(item.reminderId)
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeEntries(raw: String?, expectedRoom: AppRoom): List<GardenEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val room = AppRoom.fromId(unescape(parts[1]))
            if (room != expectedRoom) return@mapNotNull null
            val name = sanitizeSingleLine(unescape(parts[2]), GARDEN_MAX_NAME)
            val relation = sanitizeSingleLine(unescape(parts[3]), GARDEN_MAX_RELATION)
            val date = normalizeJalaliDate(unescape(parts[4])) ?: return@mapNotNull null
            if (id.isBlank() || name.isBlank() || relation.isBlank()) return@mapNotNull null
            val note = sanitizeSingleLine(unescape(parts[5]), GARDEN_MAX_NOTE)
            val isDemo = parts[6] == "1"
            val reminderEnabled = parts.getOrNull(7) == "1"
            val reminderId = if (reminderEnabled) unescape(parts.getOrNull(8).orEmpty()).trim() else ""
            GardenEntry(
                id = id,
                displayName = name,
                relation = relation,
                importantJalaliDate = date,
                note = note,
                room = room,
                isDemo = isDemo,
                reminderEnabled = reminderEnabled,
                reminderId = reminderId
            )
        }.distinctBy { it.id }.take(GARDEN_MAX_PEOPLE)
    }
}

/**
 * Isolated local-only SharedPreferences storage per room.
 * Personal (LIFE) and business (BUSINESS) data live in completely separate preference files.
 * Zero contacts access, zero network or server upload. A reminder is created
 * only when the user explicitly enables it for one entry, and can be cancelled.
 */
object LocalRelationshipGardenStore {
    private const val KEY_ENTRIES = "entries-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefsNameFor(room: AppRoom): String =
        if (room == AppRoom.BUSINESS) "baios-relationship-garden-business"
        else "baios-relationship-garden-life"

    private fun prefs(context: Context, room: AppRoom) =
        context.getSharedPreferences(prefsNameFor(room), Context.MODE_PRIVATE)

    fun load(context: Context, room: AppRoom): List<GardenEntry> {
        val p = prefs(context, room)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            return RelationshipGardenDemoSeed.startersFor(room)
        }
        return RelationshipGardenOps.decodeEntries(p.getString(KEY_ENTRIES, null), room)
    }

    fun save(context: Context, room: AppRoom, entries: List<GardenEntry>) {
        val roomOnly = entries.filter { it.room == room }
        prefs(context, room).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_ENTRIES, RelationshipGardenOps.encodeEntries(roomOnly))
            .apply()
    }

    private fun syncReminder(context: Context, entry: GardenEntry): GardenEntry {
        val store = RoomReminderStore.fromContext(context)
        if (entry.reminderId.isNotBlank()) {
            store.reminders(entry.room).firstOrNull { it.id == entry.reminderId }?.let {
                ReminderAlarmScheduler.cancel(context, it)
            }
            store.deleteReminder(entry.room, entry.reminderId)
        }
        if (!entry.reminderEnabled) return entry.copy(reminderId = "")
        val created = store.addReminder(
            room = entry.room,
            title = "باغ روابط: ${entry.displayName}",
            rawJalaliDate = entry.importantJalaliDate,
            rawTime = "۰۹:۰۰"
        ) ?: return entry.copy(reminderEnabled = false, reminderId = "")
        ReminderAlarmScheduler.schedule(context, created)
        return entry.copy(reminderId = created.id)
    }

    private fun cancelStoredReminder(context: Context, entry: GardenEntry?) {
        if (entry == null || entry.reminderId.isBlank()) return
        val store = RoomReminderStore.fromContext(context)
        store.reminders(entry.room).firstOrNull { it.id == entry.reminderId }?.let {
            ReminderAlarmScheduler.cancel(context, it)
        }
        store.deleteReminder(entry.room, entry.reminderId)
    }

    fun addEntry(
        context: Context,
        room: AppRoom,
        displayName: String,
        relation: String,
        rawJalaliDate: String,
        note: String,
        reminderEnabled: Boolean = false
    ): GardenEntry? {
        val (updated, created) = RelationshipGardenOps.addEntry(
            entries = load(context, room),
            room = room,
            displayName = displayName,
            relation = relation,
            rawJalaliDate = rawJalaliDate,
            note = note,
            reminderEnabled = reminderEnabled
        )
        if (created == null) return null
        val synced = syncReminder(context, created)
        save(context, room, updated.map { if (it.id == synced.id) synced else it })
        return synced
    }

    fun updateEntry(
        context: Context,
        room: AppRoom,
        entryId: String,
        displayName: String,
        relation: String,
        rawJalaliDate: String,
        note: String,
        reminderEnabled: Boolean = false
    ): Boolean {
        val before = load(context, room)
        val (updated, changed) = RelationshipGardenOps.updateEntry(
            entries = before,
            room = room,
            entryId = entryId,
            displayName = displayName,
            relation = relation,
            rawJalaliDate = rawJalaliDate,
            note = note,
            reminderEnabled = reminderEnabled
        )
        if (!changed) return false
        val target = updated.first { it.id == entryId }
        val synced = syncReminder(context, target.copy(reminderId = before.firstOrNull { it.id == entryId }?.reminderId.orEmpty()))
        save(context, room, updated.map { if (it.id == synced.id) synced else it })
        return true
    }

    fun cancelReminder(context: Context, room: AppRoom, entryId: String): Boolean {
        val before = load(context, room)
        val (updated, changed) = RelationshipGardenOps.cancelReminder(before, room, entryId)
        if (!changed) return false
        cancelStoredReminder(context, before.firstOrNull { it.id == entryId })
        save(context, room, updated)
        return true
    }

    fun removeEntry(context: Context, room: AppRoom, entryId: String): Boolean {
        val before = load(context, room)
        val (updated, changed) = RelationshipGardenOps.removeEntry(before, room, entryId)
        if (changed) {
            cancelStoredReminder(context, before.firstOrNull { it.id == entryId })
            save(context, room, updated)
        }
        return changed
    }

    fun restoreDemoStarters(context: Context, room: AppRoom): List<GardenEntry> {
        val starters = RelationshipGardenDemoSeed.startersFor(room)
        save(context, room, starters)
        return starters
    }
}
