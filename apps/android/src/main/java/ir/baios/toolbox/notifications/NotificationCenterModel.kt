package ir.baios.toolbox.notifications

import android.content.Context
import ir.baios.toolbox.reminders.RoomReminder
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for personal and business notification preferences. */
fun AppRoom.notificationPrefsStorageName(): String = "baios-notifications-${this.id}"

/** Per-room notification toggles bound strictly to real local reminders. */
data class RoomNotificationPrefs(
    val room: AppRoom,
    val masterEnabled: Boolean = true,
    val disabledReminderIds: Set<String> = emptySet()
) {
    fun isEnabledFor(reminderId: String): Boolean =
        masterEnabled && reminderId !in disabledReminderIds
}

/** One item shown in the local notification center, derived solely from a real reminder. */
data class NotificationCenterItem(
    val reminder: RoomReminder,
    val individuallyEnabled: Boolean,
    val effectivelyEnabled: Boolean
)

/** Pure logic for local notification preferences and reminder mapping. */
object NotificationCenterOps {
    private const val VERSION = "v1"

    fun encode(prefs: RoomNotificationPrefs): String {
        val ids = prefs.disabledReminderIds
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .sorted()
            .joinToString(",") { escape(it) }
        return listOf(
            VERSION,
            prefs.room.id,
            if (prefs.masterEnabled) "1" else "0",
            ids
        ).joinToString("|")
    }

    /** Returns safe defaults on missing, malformed, or cross-room payloads. */
    fun decode(raw: String?, expectedRoom: AppRoom): RoomNotificationPrefs {
        if (raw.isNullOrBlank()) return RoomNotificationPrefs(room = expectedRoom)
        val parts = raw.trim().split('|')
        if (parts.size != 4 || parts[0] != VERSION || parts[1] != expectedRoom.id) {
            return RoomNotificationPrefs(room = expectedRoom)
        }
        val master = when (parts[2]) {
            "1" -> true
            "0" -> false
            else -> true
        }
        val disabled = if (parts[3].isBlank()) {
            emptySet()
        } else {
            parts[3].split(',')
                .map { unescape(it).trim() }
                .filter { it.isNotEmpty() && it.startsWith("rem-${expectedRoom.id}-") }
                .toSet()
        }
        return RoomNotificationPrefs(
            room = expectedRoom,
            masterEnabled = master,
            disabledReminderIds = disabled
        )
    }

    fun setMaster(prefs: RoomNotificationPrefs, enabled: Boolean): RoomNotificationPrefs =
        prefs.copy(masterEnabled = enabled)

    fun setReminderEnabled(
        prefs: RoomNotificationPrefs,
        reminderId: String,
        enabled: Boolean
    ): RoomNotificationPrefs {
        val updated = if (enabled) {
            prefs.disabledReminderIds - reminderId
        } else {
            prefs.disabledReminderIds + reminderId
        }
        return prefs.copy(disabledReminderIds = updated)
    }

    /** Builds notification center items only from real reminders belonging to [room]. */
    fun buildItems(
        reminders: List<RoomReminder>,
        prefs: RoomNotificationPrefs,
        room: AppRoom
    ): List<NotificationCenterItem> = reminders
        .filter { it.room == room }
        .sortedWith(compareBy<RoomReminder> { it.isDone }.thenBy { it.jalaliDate }.thenBy { it.timeLabel })
        .map { reminder ->
            val individual = reminder.id !in prefs.disabledReminderIds
            NotificationCenterItem(
                reminder = reminder,
                individuallyEnabled = individual,
                effectivelyEnabled = !reminder.isDone && prefs.masterEnabled && individual
            )
        }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\").replace(",", "\\c").replace("|", "\\p")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'c' -> append(',')
                    'p' -> append('|')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }
}

/** Isolated per-room notification preferences store. */
class NotificationPrefStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyPrefs = "prefs"

    fun load(room: AppRoom): RoomNotificationPrefs =
        NotificationCenterOps.decode(storeFor(room).getString(keyPrefs), room)

    fun save(prefs: RoomNotificationPrefs) {
        storeFor(prefs.room).putString(keyPrefs, NotificationCenterOps.encode(prefs))
    }

    fun shouldNotify(room: AppRoom, reminderId: String): Boolean =
        load(room).isEnabledFor(reminderId)

    companion object {
        fun fromContext(context: Context): NotificationPrefStore {
            val app = context.applicationContext
            return NotificationPrefStore { room ->
                SharedPrefsRoomStore(app, room.notificationPrefsStorageName())
            }
        }
    }
}
