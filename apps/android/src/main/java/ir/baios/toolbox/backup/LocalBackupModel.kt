package ir.baios.toolbox.backup

import android.content.Context
import ir.baios.toolbox.notifications.notificationPrefsStorageName
import ir.baios.toolbox.profile.profileStorageName
import ir.baios.toolbox.reminders.remindersStorageName
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.settings.settingsStorageName
import java.util.UUID

fun AppRoom.backupStorageName(): String = "baios-backup-${this.id}"

/** One room-scoped preference namespace included in a local backup snapshot. */
data class BackupSection(
    val storeName: String,
    val titleFa: String,
    val entries: Map<String, String>
)

/** One local backup snapshot belonging strictly to a single [AppRoom]. */
data class BackupSnapshot(
    val id: String,
    val room: AppRoom,
    val createdAtMillis: Long,
    val sections: List<BackupSection>
) {
    val totalEntries: Int get() = sections.sumOf { it.entries.size }
    val nonEmptySectionCount: Int get() = sections.count { it.entries.isNotEmpty() }
}

/**
 * Pure Kotlin logic for «پشتیبان‌گیری و بازیابی» with strict room isolation.
 * Personal (LIFE) and business (BUSINESS) backups never share a file or mix entries.
 * Zero server uploads, zero external sharing, zero SMS/calls/payments.
 */
object LocalBackupOps {
    const val MAX_BACKUPS_PER_ROOM = 10
    private const val VERSION = "v2"

    fun allowedStoresFor(room: AppRoom): List<Pair<String, String>> = listOf(
        room.storageName to "یادداشت‌های ${room.titleFa}",
        room.remindersStorageName() to "یادآوری‌های ${room.titleFa}",
        room.settingsStorageName() to "تنظیمات ${room.titleFa}",
        room.profileStorageName() to "پروفایل محلی ${room.titleFa}",
        room.notificationPrefsStorageName() to "تنظیم اعلان‌های ${room.titleFa}"
    )

    fun isStoreAllowedFor(room: AppRoom, storeName: String): Boolean =
        allowedStoresFor(room).any { it.first == storeName }

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countFa(count: Int): String = toPersianDigits(count.toString())

    fun buildSnapshot(
        room: AppRoom,
        createdAtMillis: Long,
        sections: List<BackupSection>,
        id: String = UUID.randomUUID().toString()
    ): BackupSnapshot {
        val scoped = sections.filter { isStoreAllowedFor(room, it.storeName) }
        return BackupSnapshot(
            id = id,
            room = room,
            createdAtMillis = createdAtMillis,
            sections = scoped
        )
    }

    fun appendSnapshot(existing: List<BackupSnapshot>, snapshot: BackupSnapshot): List<BackupSnapshot> =
        (listOf(snapshot) + existing.filter { it.room == snapshot.room && it.id != snapshot.id })
            .sortedByDescending { it.createdAtMillis }
            .take(MAX_BACKUPS_PER_ROOM)

    fun deleteSnapshot(existing: List<BackupSnapshot>, room: AppRoom, id: String): List<BackupSnapshot> =
        existing.filter { it.room == room && it.id != id }

    fun previewLines(snapshot: BackupSnapshot): List<String> =
        snapshot.sections.map { section ->
            "${section.titleFa}: ${countFa(section.entries.size)} مورد"
        }

    private fun escape(s: String): String =
        s.replace("\\", "\\\\")
            .replace("\n", "\\n")
            .replace("\r", "\\r")
            .replace("\t", "\\t")
            .replace("|", "\\p")
            .replace("=", "\\e")
            .replace(";", "\\s")
            .replace(",", "\\c")

    private fun unescape(s: String): String = buildString {
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> append('\\')
                    'n' -> append('\n')
                    'r' -> append('\r')
                    't' -> append('\t')
                    'p' -> append('|')
                    'e' -> append('=')
                    's' -> append(';')
                    'c' -> append(',')
                    else -> append(s[i + 1])
                }
                i += 2
            } else {
                append(ch)
                i += 1
            }
        }
    }

    fun encodeSnapshots(items: List<BackupSnapshot>, ownerRoom: AppRoom): String =
        items.filter { it.room == ownerRoom }.take(MAX_BACKUPS_PER_ROOM).joinToString("\n") { snap ->
            val encodedSections = snap.sections
                .filter { isStoreAllowedFor(ownerRoom, it.storeName) }
                .joinToString(";") { section ->
                    val encodedEntries = section.entries.entries.joinToString(",") { (k, v) ->
                        "${escape(k)}=${escape(v)}"
                    }
                    "${escape(section.storeName)}|${escape(section.titleFa)}|$encodedEntries"
                }
            listOf(
                VERSION,
                snap.id,
                snap.room.id,
                snap.createdAtMillis.toString(),
                encodedSections
            ).joinToString("\t") { if (it == encodedSections) it else escape(it) }
        }

    /** Strictly discards malformed lines or backups belonging to another room. */
    fun decodeSnapshots(raw: String?, expectedRoom: AppRoom): List<BackupSnapshot> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lines().mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split('\t')
            if (parts.size != 5) return@mapNotNull null
            if (unescape(parts[0]) !in setOf("v1", VERSION)) return@mapNotNull null
            if (unescape(parts[2]) != expectedRoom.id) return@mapNotNull null
            val ts = unescape(parts[3]).toLongOrNull() ?: return@mapNotNull null
            val sectionsRaw = parts[4]
            val sections = if (sectionsRaw.isBlank()) {
                emptyList()
            } else {
                sectionsRaw.split(';').mapNotNull { sec ->
                    val sp = sec.split('|')
                    if (sp.size != 3) return@mapNotNull null
                    val storeName = unescape(sp[0])
                    if (!isStoreAllowedFor(expectedRoom, storeName)) return@mapNotNull null
                    val titleFa = unescape(sp[1])
                    val entries = if (sp[2].isBlank()) {
                        emptyMap()
                    } else {
                        sp[2].split(',').mapNotNull { pair ->
                            val idx = pair.indexOf('=')
                            if (idx <= 0) return@mapNotNull null
                            unescape(pair.substring(0, idx)) to unescape(pair.substring(idx + 1))
                        }.toMap()
                    }
                    BackupSection(storeName, titleFa, entries)
                }
            }
            BackupSnapshot(
                id = unescape(parts[1]),
                room = expectedRoom,
                createdAtMillis = ts,
                sections = sections
            )
        }
    }
}

/** Local-only SharedPreferences backup storage. Never sends data off the device. */
object LocalBackupStore {
    private const val KEY_LIST = "snapshots-v1"

    private fun backupPrefs(context: Context, room: AppRoom) =
        context.applicationContext.getSharedPreferences(room.backupStorageName(), Context.MODE_PRIVATE)

    fun list(context: Context, room: AppRoom): List<BackupSnapshot> =
        LocalBackupOps.decodeSnapshots(backupPrefs(context, room).getString(KEY_LIST, null), room)

    fun createBackup(
        context: Context,
        room: AppRoom,
        nowMillis: Long = System.currentTimeMillis()
    ): BackupSnapshot {
        val app = context.applicationContext
        val sections = LocalBackupOps.allowedStoresFor(room).map { (storeName, titleFa) ->
            val p = app.getSharedPreferences(storeName, Context.MODE_PRIVATE)
            val entries = p.all.mapNotNull { (k, v) ->
                if (v is String) k to v else null
            }.toMap()
            BackupSection(storeName, titleFa, entries)
        }
        val snapshot = LocalBackupOps.buildSnapshot(room, nowMillis, sections)
        val updated = LocalBackupOps.appendSnapshot(list(app, room), snapshot)
        backupPrefs(app, room).edit()
            .putString(KEY_LIST, LocalBackupOps.encodeSnapshots(updated, room))
            .apply()
        return snapshot
    }

    /** Restores only entries strictly belonging to [room]; never touches the other room. */
    fun restoreBackup(context: Context, room: AppRoom, snapshot: BackupSnapshot): Boolean {
        if (snapshot.room != room) return false
        val app = context.applicationContext
        snapshot.sections.forEach { section ->
            if (!LocalBackupOps.isStoreAllowedFor(room, section.storeName)) return@forEach
            val editor = app.getSharedPreferences(section.storeName, Context.MODE_PRIVATE).edit()
            section.entries.forEach { (k, v) ->
                editor.putString(k, v)
            }
            editor.apply()
        }
        return true
    }

    fun deleteBackup(context: Context, room: AppRoom, id: String): List<BackupSnapshot> {
        val updated = LocalBackupOps.deleteSnapshot(list(context, room), room, id)
        backupPrefs(context, room).edit()
            .putString(KEY_LIST, LocalBackupOps.encodeSnapshots(updated, room))
            .apply()
        return updated
    }
}
