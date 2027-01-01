package ir.baios.toolbox.settings

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for personal and business settings. */
fun AppRoom.settingsStorageName(): String = "baios-settings-${this.id}"

/**
 * Local per-room appearance/behavior preferences stored only on the phone.
 * Global persistent night mode stays in [ir.baios.toolbox.ui.AuroraAppearance]
 * so it works seamlessly with the existing Aurora Glass theme on every screen.
 */
data class RoomSettings(
    val room: AppRoom,
    val compactCards: Boolean = false,
    val showHonestHints: Boolean = true,
    val hideCompletedInLists: Boolean = false
)

/** Pure, corruption-safe encode/decode logic with strict room isolation. */
object RoomSettingsOps {
    private const val PREFIX = "v1|"

    fun encode(settings: RoomSettings): String = buildString {
        append(PREFIX)
        append(settings.room.id)
        append('|')
        append(if (settings.compactCards) '1' else '0')
        append('|')
        append(if (settings.showHonestHints) '1' else '0')
        append('|')
        append(if (settings.hideCompletedInLists) '1' else '0')
    }

    /** Returns safe defaults when data is missing, malformed, or belongs to another room. */
    fun decode(raw: String?, expectedRoom: AppRoom): RoomSettings {
        if (raw.isNullOrBlank()) return RoomSettings(room = expectedRoom)
        val parts = raw.trim().split('|')
        if (parts.size != 5 || parts[0] != "v1") return RoomSettings(room = expectedRoom)
        if (parts[1] != expectedRoom.id) return RoomSettings(room = expectedRoom)
        val compact = parseBool(parts[2], defaultValue = false)
        val hints = parseBool(parts[3], defaultValue = true)
        val hideDone = parseBool(parts[4], defaultValue = false)
        return RoomSettings(
            room = expectedRoom,
            compactCards = compact,
            showHonestHints = hints,
            hideCompletedInLists = hideDone
        )
    }

    private fun parseBool(token: String, defaultValue: Boolean): Boolean = when (token) {
        "1" -> true
        "0" -> false
        else -> defaultValue
    }
}

/** Isolated per-room settings store. Life and business never share a file or key. */
class RoomSettingsStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keySettings = "room-settings"

    fun load(room: AppRoom): RoomSettings =
        RoomSettingsOps.decode(storeFor(room).getString(keySettings), room)

    fun save(settings: RoomSettings) {
        storeFor(settings.room).putString(keySettings, RoomSettingsOps.encode(settings))
    }

    fun reset(room: AppRoom): RoomSettings {
        val defaults = RoomSettings(room = room)
        save(defaults)
        return defaults
    }

    companion object {
        fun fromContext(context: Context): RoomSettingsStore {
            val app = context.applicationContext
            return RoomSettingsStore { room ->
                SharedPrefsRoomStore(app, room.settingsStorageName())
            }
        }
    }
}
