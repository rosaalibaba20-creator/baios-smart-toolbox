package ir.baios.toolbox.secondmemory

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for each room's second memory. */
fun AppRoom.secondMemoryStorageName(): String = "baios-second-memory-${this.id}"

/** A local second-memory note bound to strictly one room, dated in Solar Hijri (شمسی). */
data class SecondMemoryNote(
    val id: String,
    val room: AppRoom,
    val text: String,
    val tags: List<String> = emptyList(),
    val jalaliDate: JalaliDate
) {
    val roomLabel: String get() = room.titleFa
    val dateNumericFa: String get() = jalaliDate.formatNumericFa()
    val dateLongFa: String get() = jalaliDate.formatLongFa()
}

/** Pure logic for room-isolated second memory notes. */
object SecondMemoryOps {
    const val MAX_NOTES_PER_ROOM = 200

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

    fun parseTags(raw: String): List<String> =
        raw.split('،', ',', '؛', ';')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun addNote(
        existing: List<SecondMemoryNote>,
        room: AppRoom,
        rawText: String,
        rawTags: String,
        date: JalaliDate,
        nextId: Int
    ): Pair<List<SecondMemoryNote>, SecondMemoryNote?> {
        val clean = rawText.trim()
        if (clean.isEmpty() || !date.isValid()) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val note = SecondMemoryNote(
            id = "mem-${room.id}-$safeId",
            room = room,
            text = clean,
            tags = parseTags(rawTags),
            jalaliDate = date
        )
        val sameRoomOnly = existing.filter { it.room == room }.take(MAX_NOTES_PER_ROOM)
        if (sameRoomOnly.size >= MAX_NOTES_PER_ROOM) return sameRoomOnly to null
        return (listOf(note) + sameRoomOnly) to note
    }

    /** Search stays inside one room; a note from the other room never matches. */
    fun search(
        notes: List<SecondMemoryNote>,
        room: AppRoom,
        query: String
    ): List<SecondMemoryNote> {
        val own = notes.filter { it.room == room }
        val q = query.trim()
        if (q.isEmpty()) return own
        return own.filter { note ->
            note.text.contains(q) || note.tags.any { it.contains(q) }
        }
    }

    fun editNote(
        existing: List<SecondMemoryNote>,
        room: AppRoom,
        noteId: String,
        rawText: String,
        rawTags: String
    ): Pair<List<SecondMemoryNote>, Boolean> {
        val clean = rawText.trim()
        val sameRoom = existing.filter { it.room == room }.take(MAX_NOTES_PER_ROOM)
        if (clean.isEmpty()) return sameRoom to false
        var changed = false
        val updated = sameRoom.map { note ->
            if (note.id == noteId) {
                changed = true
                note.copy(text = clean, tags = parseTags(rawTags))
            } else note
        }
        return updated to changed
    }

    fun deleteNote(
        existing: List<SecondMemoryNote>,
        room: AppRoom,
        noteId: String
    ): Pair<List<SecondMemoryNote>, Boolean> {
        val sameRoom = existing.filter { it.room == room }
        val updated = sameRoom.filterNot { it.id == noteId }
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

    fun encodeNotes(items: List<SecondMemoryNote>, ownerRoom: AppRoom): String =
        items
            .filter { it.room == ownerRoom }
            .joinToString("\n") { item ->
                listOf(
                    item.id,
                    item.room.id,
                    item.text,
                    item.tags.joinToString("،"),
                    "${item.jalaliDate.year}/${item.jalaliDate.month}/${item.jalaliDate.day}"
                ).joinToString("|") { escape(it) }
            }

    /** Strictly discards any record tagged for another room or with an invalid Jalali date. */
    fun decodeNotes(raw: String?, expectedRoom: AppRoom): List<SecondMemoryNote> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 5) return@mapNotNull null
            if (unescape(parts[1]) != expectedRoom.id) return@mapNotNull null
            val dateParts = unescape(parts[4]).split('/')
            if (dateParts.size != 3) return@mapNotNull null
            val y = dateParts[0].toIntOrNull() ?: return@mapNotNull null
            val m = dateParts[1].toIntOrNull() ?: return@mapNotNull null
            val d = dateParts[2].toIntOrNull() ?: return@mapNotNull null
            val date = JalaliDate(y, m, d)
            if (!date.isValid()) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val text = unescape(parts[2]).trim()
            if (id.isEmpty() || text.isEmpty()) return@mapNotNull null
            SecondMemoryNote(
                id = id,
                room = expectedRoom,
                text = text,
                tags = parseTags(unescape(parts[3])),
                jalaliDate = date
            )
        }.distinctBy { it.id }.take(MAX_NOTES_PER_ROOM)

    fun todayJalali(): JalaliDate = JalaliCalendar.today()
}

/** Isolated per-room second memory store. Life and business notes never share a file or key. */
class SecondMemoryStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyItems = "notes"
    private val keyNextId = "next-id"

    fun notes(room: AppRoom): List<SecondMemoryNote> =
        SecondMemoryOps.decodeNotes(storeFor(room).getString(keyItems), room)

    fun addNote(
        room: AppRoom,
        text: String,
        rawTags: String = "",
        date: JalaliDate = SecondMemoryOps.todayJalali()
    ): SecondMemoryNote? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = SecondMemoryOps.addNote(
            existing = notes(room),
            room = room,
            rawText = text,
            rawTags = rawTags,
            date = date,
            nextId = nextId
        )
        if (created != null) {
            kv.putString(keyItems, SecondMemoryOps.encodeNotes(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun search(room: AppRoom, query: String): List<SecondMemoryNote> =
        SecondMemoryOps.search(notes(room), room, query)

    fun editNote(room: AppRoom, noteId: String, text: String, rawTags: String = ""): Boolean {
        val (updated, changed) = SecondMemoryOps.editNote(notes(room), room, noteId, text, rawTags)
        if (changed) {
            storeFor(room).putString(keyItems, SecondMemoryOps.encodeNotes(updated, room))
        }
        return changed
    }

    fun deleteNote(room: AppRoom, noteId: String): Boolean {
        val (updated, changed) = SecondMemoryOps.deleteNote(notes(room), room, noteId)
        if (changed) {
            storeFor(room).putString(keyItems, SecondMemoryOps.encodeNotes(updated, room))
        }
        return changed
    }

    fun clear(room: AppRoom) {
        storeFor(room).remove(keyItems)
    }

    companion object {
        fun fromContext(context: Context): SecondMemoryStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.secondMemoryStorageName())
            }
            return SecondMemoryStore { room -> stores.getValue(room) }
        }
    }
}
