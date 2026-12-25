package ir.baios.toolbox.roomcalendar

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for each room's Solar Hijri calendar events. */
fun AppRoom.calendarStorageName(): String = "baios-calendar-${this.id}"

/** A local Solar Hijri (شمسی) calendar event bound to strictly one room. */
data class RoomCalendarEvent(
    val id: String,
    val room: AppRoom,
    val title: String,
    val jalaliDate: JalaliDate,
    val timeRange: String,
    val note: String = ""
) {
    val roomLabel: String get() = room.titleFa
    val dateNumericFa: String get() = jalaliDate.formatNumericFa()
    val dateLongFa: String get() = jalaliDate.formatLongFa()
}

/** Pure logic for Solar Hijri room-isolated calendar events. */
object RoomCalendarOps {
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

    fun eventsForDate(
        events: List<RoomCalendarEvent>,
        room: AppRoom,
        date: JalaliDate
    ): List<RoomCalendarEvent> =
        events
            .filter { it.room == room && it.jalaliDate == date }
            .sortedBy { it.timeRange }

    fun addEvent(
        existing: List<RoomCalendarEvent>,
        room: AppRoom,
        rawTitle: String,
        rawJalaliDate: String,
        rawTimeRange: String,
        rawNote: String,
        nextId: Int
    ): Pair<List<RoomCalendarEvent>, RoomCalendarEvent?> {
        val cleanTitle = rawTitle.trim()
        val parsedDate = parseJalaliDate(rawJalaliDate) ?: return existing to null
        if (cleanTitle.isEmpty()) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val cleanTime = rawTimeRange.trim()
        val finalTime = if (cleanTime.isEmpty()) "۱۰:۰۰ تا ۱۱:۰۰" else toPersianDigits(cleanTime)
        val event = RoomCalendarEvent(
            id = "cal-${room.id}-$safeId",
            room = room,
            title = cleanTitle,
            jalaliDate = parsedDate,
            timeRange = finalTime,
            note = rawNote.trim()
        )
        val sameRoomOnly = existing.filter { it.room == room }
        return (sameRoomOnly + event)
            .sortedWith(compareBy<RoomCalendarEvent> { it.jalaliDate }.thenBy { it.timeRange }) to event
    }

    fun deleteEvent(
        existing: List<RoomCalendarEvent>,
        room: AppRoom,
        eventId: String
    ): Pair<List<RoomCalendarEvent>, Boolean> {
        val sameRoom = existing.filter { it.room == room }
        val updated = sameRoom.filterNot { it.id == eventId }
        return updated to (updated.size != sameRoom.size)
    }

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

    fun encodeEvents(items: List<RoomCalendarEvent>, ownerRoom: AppRoom): String =
        items
            .filter { it.room == ownerRoom }
            .joinToString("\n") { item ->
                listOf(
                    item.id,
                    item.room.id,
                    item.title,
                    "${item.jalaliDate.year}/${item.jalaliDate.month}/${item.jalaliDate.day}",
                    item.timeRange,
                    item.note
                ).joinToString("|") { escape(it) }
            }

    /** Strictly discards any record tagged for another room or containing an invalid Jalali date. */
    fun decodeEvents(raw: String?, expectedRoom: AppRoom): List<RoomCalendarEvent> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 6) return@mapNotNull null
            if (unescape(parts[1]) != expectedRoom.id) return@mapNotNull null
            val date = parseJalaliDate(unescape(parts[3])) ?: return@mapNotNull null
            RoomCalendarEvent(
                id = unescape(parts[0]),
                room = expectedRoom,
                title = unescape(parts[2]),
                jalaliDate = date,
                timeRange = unescape(parts[4]),
                note = unescape(parts[5])
            )
        }

    fun todayJalali(): JalaliDate = JalaliCalendar.today()
}

/** Isolated per-room Solar Hijri calendar store. Life and business events never share a file or key. */
class RoomCalendarStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyItems = "events"
    private val keyNextId = "next-id"

    fun events(room: AppRoom): List<RoomCalendarEvent> =
        RoomCalendarOps.decodeEvents(storeFor(room).getString(keyItems), room)

    fun addEvent(
        room: AppRoom,
        title: String,
        rawJalaliDate: String,
        rawTimeRange: String,
        note: String = ""
    ): RoomCalendarEvent? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = RoomCalendarOps.addEvent(
            existing = events(room),
            room = room,
            rawTitle = title,
            rawJalaliDate = rawJalaliDate,
            rawTimeRange = rawTimeRange,
            rawNote = note,
            nextId = nextId
        )
        if (created != null) {
            kv.putString(keyItems, RoomCalendarOps.encodeEvents(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun deleteEvent(room: AppRoom, eventId: String): Boolean {
        val (updated, changed) = RoomCalendarOps.deleteEvent(events(room), room, eventId)
        if (changed) {
            storeFor(room).putString(keyItems, RoomCalendarOps.encodeEvents(updated, room))
        }
        return changed
    }

    fun clear(room: AppRoom) {
        storeFor(room).remove(keyItems)
    }

    companion object {
        fun fromContext(context: Context): RoomCalendarStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.calendarStorageName())
            }
            return RoomCalendarStore { room -> stores.getValue(room) }
        }
    }
}
