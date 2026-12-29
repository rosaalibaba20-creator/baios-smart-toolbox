package ir.baios.toolbox.profile

import android.content.Context
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.RoomKeyValueStore
import ir.baios.toolbox.rooms.SharedPrefsRoomStore

/** Storage names kept strictly separate for personal and business local profiles. */
fun AppRoom.profileStorageName(): String = "baios-profile-${this.id}"

/**
 * Local-only profile stored strictly on the phone.
 * There is no real login, signup, OTP, password, or server sync.
 */
data class LocalProfile(
    val room: AppRoom,
    val displayName: String = "",
    val cityOrArea: String = "",
    val bio: String = "",
    val isDemo: Boolean = true
) {
    val hasContent: Boolean
        get() = displayName.isNotBlank() || cityOrArea.isNotBlank() || bio.isNotBlank()
}

/** Pure validation, room isolation, and corruption-safe serialization for local profiles. */
object LocalProfileOps {
    const val MAX_NAME_LENGTH = 60
    const val MAX_CITY_LENGTH = 60
    const val MAX_BIO_LENGTH = 200
    const val HONEST_STATUS_FA = "نمایشی و محلی"
    const val AUTH_STATUS_FA = "به‌زودی"

    private const val VERSION = "v1"

    fun sanitize(input: String, maxLength: Int): String =
        input
            .replace("\r", " ")
            .replace("\n", " ")
            .replace("\t", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLength)

    fun build(
        room: AppRoom,
        rawDisplayName: String,
        rawCityOrArea: String,
        rawBio: String
    ): LocalProfile = LocalProfile(
        room = room,
        displayName = sanitize(rawDisplayName, MAX_NAME_LENGTH),
        cityOrArea = sanitize(rawCityOrArea, MAX_CITY_LENGTH),
        bio = sanitize(rawBio, MAX_BIO_LENGTH),
        isDemo = true
    )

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

    fun encode(profile: LocalProfile): String = listOf(
        VERSION,
        profile.room.id,
        profile.displayName,
        profile.cityOrArea,
        profile.bio
    ).joinToString("|") { escape(it) }

    /** Discards malformed payloads or records tagged for a different room. */
    fun decode(raw: String?, expectedRoom: AppRoom): LocalProfile {
        if (raw.isNullOrBlank()) return LocalProfile(room = expectedRoom)
        val parts = raw.split('|')
        if (parts.size != 5 || unescape(parts[0]) != VERSION) {
            return LocalProfile(room = expectedRoom)
        }
        if (unescape(parts[1]) != expectedRoom.id) {
            return LocalProfile(room = expectedRoom)
        }
        return LocalProfile(
            room = expectedRoom,
            displayName = sanitize(unescape(parts[2]), MAX_NAME_LENGTH),
            cityOrArea = sanitize(unescape(parts[3]), MAX_CITY_LENGTH),
            bio = sanitize(unescape(parts[4]), MAX_BIO_LENGTH),
            isDemo = true
        )
    }
}

/** Isolated per-room local profile store. Personal and business never share a file or key. */
class LocalProfileStore(private val storeFor: (AppRoom) -> RoomKeyValueStore) {
    private val keyProfile = "profile"

    fun load(room: AppRoom): LocalProfile =
        LocalProfileOps.decode(storeFor(room).getString(keyProfile), room)

    fun save(profile: LocalProfile): LocalProfile {
        val clean = LocalProfileOps.build(
            room = profile.room,
            rawDisplayName = profile.displayName,
            rawCityOrArea = profile.cityOrArea,
            rawBio = profile.bio
        )
        storeFor(clean.room).putString(keyProfile, LocalProfileOps.encode(clean))
        return clean
    }

    fun clear(room: AppRoom): LocalProfile {
        val empty = LocalProfile(room = room)
        storeFor(room).putString(keyProfile, LocalProfileOps.encode(empty))
        return empty
    }

    companion object {
        fun fromContext(context: Context): LocalProfileStore {
            val app = context.applicationContext
            return LocalProfileStore { room ->
                SharedPrefsRoomStore(app, room.profileStorageName())
            }
        }
    }
}
