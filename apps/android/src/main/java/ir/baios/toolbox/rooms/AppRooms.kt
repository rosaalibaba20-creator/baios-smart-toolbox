package ir.baios.toolbox.rooms

import android.content.Context

const val ROOM_LIFE_HEADER_TITLE = "دستیار زندگی هوشمند"
const val ROOM_BUSINESS_ENTRY_MESSAGE = "شما به بخش کسب‌وکار هوشمند وارد شدید"
const val ROOM_DONT_SHOW_AGAIN_LABEL = "دیگر نمایش نده"

/**
 * The two separate spaces inside the single BAIOS app.
 * Each space uses its own isolated storage namespace and display label.
 */
enum class AppRoom(
    val id: String,
    val titleFa: String,
    val storageName: String
) {
    LIFE(
        id = "life",
        titleFa = "زندگی هوشمند",
        storageName = "baios-room-life"
    ),
    BUSINESS(
        id = "business",
        titleFa = "کسب‌وکار هوشمند",
        storageName = "baios-room-business"
    );

    companion object {
        fun fromId(id: String?): AppRoom =
            entries.firstOrNull { it.id == id } ?: LIFE
    }
}

data class RoomState(
    val activeRoom: AppRoom = AppRoom.LIFE,
    val businessActivated: Boolean = false,
    val hideBusinessEntryNotice: Boolean = false
)

/** A simple user record strictly labeled with its owning space. */
data class RoomEntry(
    val id: String,
    val room: AppRoom,
    val text: String
) {
    val roomLabel: String get() = room.titleFa
}

/**
 * Pure state and isolation logic for «یک اپ، دو اتاق مجزا».
 * No separate password is required; the business space stays hidden until
 * activated via an in-app request, and entering it displays a one-time-dismissible notice.
 */
object AppRoomOps {
    fun activateBusiness(state: RoomState): RoomState =
        state.copy(businessActivated = true)

    /**
     * Attempts to switch to [target].
     * Returns the updated [RoomState] and whether the business entry notice should be shown.
     */
    fun switchTo(state: RoomState, target: AppRoom): Pair<RoomState, Boolean> {
        if (target == AppRoom.BUSINESS && !state.businessActivated) {
            return state to false
        }
        val next = state.copy(activeRoom = target)
        val showNotice = target == AppRoom.BUSINESS && !state.hideBusinessEntryNotice
        return next to showNotice
    }

    fun acknowledgeBusinessNotice(state: RoomState, dontShowAgain: Boolean): RoomState =
        if (dontShowAgain) state.copy(hideBusinessEntryNotice = true) else state

    fun addEntry(
        existing: List<RoomEntry>,
        room: AppRoom,
        rawText: String,
        nextId: Int
    ): Pair<List<RoomEntry>, RoomEntry?> {
        val clean = rawText.trim()
        if (clean.isEmpty()) return existing to null
        val safeId = if (nextId < 1) 1 else nextId
        val entry = RoomEntry(
            id = "${room.id}-$safeId",
            room = room,
            text = clean
        )
        val sameRoomOnly = existing.filter { it.room == room }
        return (listOf(entry) + sameRoomOnly) to entry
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

    fun encodeEntries(entries: List<RoomEntry>, ownerRoom: AppRoom): String =
        entries
            .filter { it.room == ownerRoom }
            .joinToString("\n") { item ->
                listOf(item.id, item.room.id, item.text).joinToString("|") { escape(it) }
            }

    /**
     * Decodes entries strictly belonging to [expectedRoom].
     * Any record tagged with a different room is discarded to prevent cross-room leakage.
     */
    fun decodeEntries(raw: String?, expectedRoom: AppRoom): List<RoomEntry> =
        raw.orEmpty().lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('|')
            if (parts.size != 3) return@mapNotNull null
            val roomId = unescape(parts[1])
            if (roomId != expectedRoom.id) return@mapNotNull null
            RoomEntry(
                id = unescape(parts[0]),
                room = expectedRoom,
                text = unescape(parts[2])
            )
        }
}

/** Minimal key-value storage abstraction for deterministic unit testing of room isolation. */
interface RoomKeyValueStore {
    fun getString(key: String): String?
    fun putString(key: String, value: String)
    fun getInt(key: String, default: Int): Int
    fun putInt(key: String, value: Int)
    fun remove(key: String)
}

class SharedPrefsRoomStore(context: Context, name: String) : RoomKeyValueStore {
    private val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)

    override fun getString(key: String): String? = prefs.getString(key, null)
    override fun putString(key: String, value: String) {
        prefs.edit().putString(key, value).apply()
    }
    override fun getInt(key: String, default: Int): Int = prefs.getInt(key, default)
    override fun putInt(key: String, value: Int) {
        prefs.edit().putInt(key, value).apply()
    }
    override fun remove(key: String) {
        prefs.edit().remove(key).apply()
    }
}

/** Isolated per-room data store. Life and business data never share a storage file or key. */
class RoomDataStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyEntries = "entries"
    private val keyNextId = "next-id"

    fun entries(room: AppRoom): List<RoomEntry> =
        AppRoomOps.decodeEntries(storeFor(room).getString(keyEntries), room)

    fun addEntry(room: AppRoom, text: String): RoomEntry? {
        val kv = storeFor(room)
        val nextId = kv.getInt(keyNextId, 1)
        val (updated, created) = AppRoomOps.addEntry(entries(room), room, text, nextId)
        if (created != null) {
            kv.putString(keyEntries, AppRoomOps.encodeEntries(updated, room))
            kv.putInt(keyNextId, nextId + 1)
        }
        return created
    }

    fun clear(room: AppRoom) {
        storeFor(room).remove(keyEntries)
    }

    companion object {
        fun fromContext(context: Context): RoomDataStore {
            val stores = AppRoom.entries.associateWith { room ->
                SharedPrefsRoomStore(context, room.storageName)
            }
            return RoomDataStore { room -> stores.getValue(room) }
        }
    }
}

/** Persists room activation, active selection, and notice dismissal preference on-device. */
object LocalRoomStateStore {
    private const val PREFS = "baios-room-state"
    private const val KEY_ACTIVE = "active-room"
    private const val KEY_ACTIVATED = "business-activated"
    private const val KEY_HIDE_NOTICE = "hide-business-entry-notice"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): RoomState {
        val p = prefs(context)
        val activated = p.getBoolean(KEY_ACTIVATED, false)
        val storedActive = AppRoom.fromId(p.getString(KEY_ACTIVE, AppRoom.LIFE.id))
        val effectiveActive = if (storedActive == AppRoom.BUSINESS && !activated) {
            AppRoom.LIFE
        } else {
            storedActive
        }
        return RoomState(
            activeRoom = effectiveActive,
            businessActivated = activated,
            hideBusinessEntryNotice = p.getBoolean(KEY_HIDE_NOTICE, false)
        )
    }

    fun save(context: Context, state: RoomState) {
        // Commit synchronously: activation, the active room and the
        // «دیگر نمایش نده» choice must survive an immediate app restart.
        prefs(context).edit()
            .putString(KEY_ACTIVE, state.activeRoom.id)
            .putBoolean(KEY_ACTIVATED, state.businessActivated)
            .putBoolean(KEY_HIDE_NOTICE, state.hideBusinessEntryNotice)
            .commit()
    }
}
