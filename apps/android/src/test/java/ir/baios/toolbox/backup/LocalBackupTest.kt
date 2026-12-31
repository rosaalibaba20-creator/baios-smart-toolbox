package ir.baios.toolbox.backup

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LocalBackupTest {
    @Test
    fun roundTripsSnapshotsAndStrictlyIsolatesRooms() {
        val lifeSection = BackupSection(
            storeName = AppRoom.LIFE.storageName,
            titleFa = "یادداشت‌های زندگی هوشمند",
            entries = mapOf("items" to "یادداشت ۱|متن=آزمایشی\nخط دوم")
        )
        val crossSection = BackupSection(
            storeName = AppRoom.BUSINESS.storageName,
            titleFa = "نامعتبر",
            entries = mapOf("secret" to "business")
        )

        val snap = LocalBackupOps.buildSnapshot(
            room = AppRoom.LIFE,
            createdAtMillis = 1_767_000_000_000L,
            sections = listOf(lifeSection, crossSection),
            id = "b-1"
        )
        assertEquals(1, snap.sections.size)
        assertEquals(AppRoom.LIFE.storageName, snap.sections.single().storeName)
        assertEquals(1, snap.totalEntries)

        val encoded = LocalBackupOps.encodeSnapshots(listOf(snap), AppRoom.LIFE)
        val decodedLife = LocalBackupOps.decodeSnapshots(encoded, AppRoom.LIFE)
        assertEquals(listOf(snap), decodedLife)

        // Decoding as BUSINESS strictly rejects LIFE backup.
        assertTrue(LocalBackupOps.decodeSnapshots(encoded, AppRoom.BUSINESS).isEmpty())
        assertTrue(LocalBackupOps.decodeSnapshots("corrupt\tdata\nline", AppRoom.LIFE).isEmpty())
    }

    @Test
    fun appendDeleteAndPreviewWorkCleanly() {
        val s1 = LocalBackupOps.buildSnapshot(AppRoom.BUSINESS, 100L, emptyList(), id = "b1")
        val s2 = LocalBackupOps.buildSnapshot(AppRoom.BUSINESS, 200L, emptyList(), id = "b2")
        val list = LocalBackupOps.appendSnapshot(listOf(s1), s2)
        assertEquals(listOf("b2", "b1"), list.map { it.id })

        val afterDelete = LocalBackupOps.deleteSnapshot(list, AppRoom.BUSINESS, "b2")
        assertEquals(listOf("b1"), afterDelete.map { it.id })

        val preview = LocalBackupOps.previewLines(
            LocalBackupOps.buildSnapshot(
                room = AppRoom.LIFE,
                createdAtMillis = 300L,
                sections = listOf(BackupSection(AppRoom.LIFE.storageName, "یادداشت‌ها", mapOf("k1" to "v1"))),
                id = "p1"
            )
        )
        assertEquals(listOf("یادداشت‌ها: ۱ مورد"), preview)
    }

    @Test
    fun commasAndLiteralEscapesRoundTripAndLegacyStillReadable() {
        val room = AppRoom.LIFE
        val snap = LocalBackupOps.buildSnapshot(room, 100L, listOf(
            BackupSection(room.storageName, "یادداشت", mapOf(
                "key,=\\c" to "علی,رضا،متن|=;\\c\nخط دوم"
            ))
        ), id = "comma")
        assertEquals(listOf(snap),
            LocalBackupOps.decodeSnapshots(LocalBackupOps.encodeSnapshots(listOf(snap), room), room))
        val legacy = listOf("v1", "old", room.id, "100",
            room.storageName + "|عنوان|key=value").joinToString("\t")
        assertEquals("value", LocalBackupOps.decodeSnapshots(legacy, room)
            .single().sections.single().entries["key"])
    }
}
