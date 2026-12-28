package ir.baios.toolbox.reminders

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for each room's reminders. */
fun AppRoom.remindersStorageName(): String = "baios-reminders-${this.id}"

/** A local reminder bound to one room with a Solar Hijri (شمسی) date. */
data class RoomReminder(
    val id: String,
    val room: AppRoom,
    val title: String,
    val jalaliDate: JalaliDate,
    val timeLabel: String,
    val isDone: Boolean = false,
    /** 0 = once, 1 = daily, 2 = every other day, 7 = weekly, n = every n days. */
    val intervalDays: Int = 0,
    /** Optional last day of a repeating reminder (بازه زمانی). */
    val endJalaliDate: JalaliDate? = null
) {
    val roomLabel: String get() = room.titleFa
    val dateNumericFa: String get() = jalaliDate.formatNumericFa()
    val dateLongFa: String get() = jalaliDate.formatLongFa()

    val repeatLabelFa: String
        get() = when (intervalDays) {
            0 -> "یک‌بار"
            1 -> "هر روز"
            2 -> "یک روز در میان"
            7 -> "هر هفته"
            else -> RoomReminderOps.toPersianDigits("هر $intervalDays روز")
        }

    /** True when this reminder (once or repeating) falls on [date]. */
    fun occursOn(date: JalaliDate): Boolean {
        if (date < jalaliDate) return false
        if (endJalaliDate != null && date > endJalaliDate) return false
        if (intervalDays <= 0) return date == jalaliDate
        return jalaliDate.daysUntil(date) % intervalDays == 0L
    }

    /** First occurrence on or after [from], or null when the range ended. */
    fun nextOccurrence(from: JalaliDate): JalaliDate? {
        if (intervalDays <= 0) return jalaliDate.takeIf { it >= from }
        val start = if (from <= jalaliDate) jalaliDate else {
            val elapsed = jalaliDate.daysUntil(from)
            val steps = (elapsed + intervalDays - 1) / intervalDays
            jalaliDate.plusDays((steps * intervalDays).toInt())
        }
        if (endJalaliDate != null && start > endJalaliDate) return null
        return start
    }
}

/** Pure logic for Solar Hijri reminders with strict room isolation. */
object RoomReminderOps {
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

    /** Parses a Solar Hijri date written as YYYY/MM/DD or YYYY-MM-DD (Persian or Latin digits). */
    fun parseJalaliDate(raw: String): JalaliDate? {
        val normalized = toLatinDigits(raw.trim()).replace('-', '/')
        val parts = normalized.split('/')
        if (parts.size != 3) return null
        val y = parts[0].toIntOrNull() ?: return null
        val m = parts[1].toIntOrNull() ?: return null
        val d = parts[2].toIntOrNull() ?: return null
        val candidate = JalaliDate(y, m, d)
        return candidate.takeIf { it.isValid() }
    }

    /** Ensures the business room stays inaccessible until activated inside the app. */
    fun resolveVisibleRoom(state: RoomState, requested: AppRoom?): AppRoom {
        if (requested == AppRoom.BUSINESS && !state.businessActivated) return AppRoom.LIFE
        if (requested != null) return requested
        return if (state.activeRoom == AppRoom.BUSINESS && !state.businessActivated) {
            AppRoom.LIFE
        } else {
            state.activeRoom
        }
    }

    fun addReminder(
        existing: List<RoomReminder>,
        room: AppRoom,
        rawTitle: String,
        rawJalaliDate: String,
        rawTime: String,
        nextId: Int,
        intervalDays: Int = 0,
        endJalaliDate: JalaliDate? = null
    ): Pair<List<RoomReminder>, RoomReminder?> {
        val cleanTitle = rawTitle.trim()
        val parsedDate = parseJalaliDate(rawJalaliDate) ?: return existing to null
        if (cleanTitle.isEmpty()) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val cleanTime = rawTime.trim()
        val finalTime = if (cleanTime.isEmpty()) "۰۹:۰۰" else toPersianDigits(cleanTime)
        val reminder = RoomReminder(
            id = "rem-${room.id}-$safeId",
            room = room,
            title = cleanTitle,
            jalaliDate = parsedDate,
            timeLabel = finalTime,
            isDone = false,
            intervalDays = intervalDays.coerceIn(0, 366),
            endJalaliDate = endJalaliDate?.takeIf { it >= parsedDate }
        )
        val sameRoomOnly = existing.filter { it.room == room }
        return (listOf(reminder) + sameRoomOnly)
            .sortedWith(compareBy<RoomReminder> { it.isDone }.thenBy { it.jalaliDate }.thenBy { it.timeLabel }) to reminder
    }

    fun toggleDone(
        existing: List<RoomReminder>,
        room: AppRoom,
        reminderId: String
    ): Pair<List<RoomReminder>, Boolean> {
        var changed = false
        val updated = existing.filter { it.room == room }.map { item ->
            if (item.id == reminderId) {
                changed = true
                item.copy(isDone = !item.isDone)
            } else {
                item
            }
        }
        return updated to changed
    }

    fun deleteReminder(
        existing: List<RoomReminder>,
        room: AppRoom,
        reminderId: String
    ): Pair<List<RoomReminder>, Boolean> {
        val sameRoom = existing.filter { it.room == room }
        val updated = sameRoom.filterNot { it.id == reminderId }
        return updated to (updated.size != sameRoom.size)
    }

    /** Stable colour for one reminder: same dot in calendar and list. */
    val reminderColorPaletteHex: List<Long> = listOf(
        0xFFF472B6, 0xFF38BDF8, 0xFFA3E635, 0xFFFFD580, 0xFFC084FC,
        0xFFFB923C, 0xFF2DD4BF, 0xFFF87171, 0xFF818CF8, 0xFFFACC15
    )

    fun reminderColorHex(reminder: RoomReminder): Long {
        val number = reminder.id.substringAfterLast('-').toIntOrNull()
        val index = if (number != null) (number - 1).mod(reminderColorPaletteHex.size)
        else reminder.id.hashCode().mod(reminderColorPaletteHex.size)
        return reminderColorPaletteHex[index]
    }

    /** Reminders of one room falling on [date], earliest time first. */
    fun remindersOn(
        existing: List<RoomReminder>,
        room: AppRoom,
        date: JalaliDate
    ): List<RoomReminder> = existing
        .filter { it.room == room && it.occursOn(date) }
        .sortedBy { it.timeLabel }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace("|", "\\p").replace("\n", "\\n")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'p' -> append('|')
                    'n' -> append('\n')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encodeReminders(items: List<RoomReminder>, ownerRoom: AppRoom): String =
        items
            .filter { it.room == ownerRoom }
            .joinToString("\n") { item ->
                listOf(
                    item.id,
                    item.room.id,
                    item.title,
                    "${item.jalaliDate.year}/${item.jalaliDate.month}/${item.jalaliDate.day}",
                    item.timeLabel,
                    if (item.isDone) "1" else "0",
                    item.intervalDays.toString(),
                    item.endJalaliDate?.let { "${it.year}/${it.month}/${it.day}" } ?: ""
                ).joinToString("|") { escape(it) }
            }

    /** Strictly discards any record tagged for another room or containing an invalid Jalali date. */
    fun decodeReminders(raw: String?, expectedRoom: AppRoom): List<RoomReminder> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 6 && parts.size != 8) return@mapNotNull null
            if (unescape(parts[1]) != expectedRoom.id) return@mapNotNull null
            val date = parseJalaliDate(unescape(parts[3])) ?: return@mapNotNull null
            RoomReminder(
                id = unescape(parts[0]),
                room = expectedRoom,
                title = unescape(parts[2]),
                jalaliDate = date,
                timeLabel = unescape(parts[4]),
                isDone = unescape(parts[5]) == "1",
                intervalDays = if (parts.size == 8) {
                    unescape(parts[6]).toIntOrNull()?.coerceIn(0, 366) ?: 0
                } else 0,
                endJalaliDate = if (parts.size == 8) {
                    parseJalaliDate(unescape(parts[7]))
                } else null
            )
        }

    fun todayJalaliNumericFa(): String = JalaliCalendar.today().formatNumericFa()
}

/** Isolated per-room reminders store. Life and business reminders never share a file or key. */
class RoomReminderStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyItems = "items"
    private val keyNextId = "next-id"

    fun reminders(room: AppRoom): List<RoomReminder> =
        RoomReminderOps.decodeReminders(storeFor(room).getString(keyItems), room)

    fun addReminder(
        room: AppRoom,
        title: String,
        rawJalaliDate: String,
        rawTime: String,
        intervalDays: Int = 0,
        endJalaliDate: JalaliDate? = null
    ): RoomReminder? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = RoomReminderOps.addReminder(
            existing = reminders(room),
            room = room,
            rawTitle = title,
            rawJalaliDate = rawJalaliDate,
            rawTime = rawTime,
            nextId = nextId,
            intervalDays = intervalDays,
            endJalaliDate = endJalaliDate
        )
        if (created != null) {
            kv.putString(keyItems, RoomReminderOps.encodeReminders(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun toggleDone(room: AppRoom, reminderId: String): Boolean {
        val (updated, changed) = RoomReminderOps.toggleDone(reminders(room), room, reminderId)
        if (changed) {
            storeFor(room).putString(keyItems, RoomReminderOps.encodeReminders(updated, room))
        }
        return changed
    }

    fun deleteReminder(room: AppRoom, reminderId: String): Boolean {
        val (updated, changed) = RoomReminderOps.deleteReminder(reminders(room), room, reminderId)
        if (changed) {
            storeFor(room).putString(keyItems, RoomReminderOps.encodeReminders(updated, room))
        }
        return changed
    }

    fun clear(room: AppRoom) {
        storeFor(room).remove(keyItems)
    }

    companion object {
        fun fromContext(context: Context): RoomReminderStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.remindersStorageName())
            }
            return RoomReminderStore { room -> stores.getValue(room) }
        }
    }
}
