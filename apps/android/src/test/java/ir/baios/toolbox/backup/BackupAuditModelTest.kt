package ir.baios.toolbox.backup

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupAuditModelTest {
    @Test fun coveredEntriesMatchRealAllowedStoresPerRoom() {
        AppRoom.entries.forEach { room ->
            val covered = BackupAuditModel.entries(room)
                .filter { it.status == BackupCoverageStatus.IN_BACKUP }
            assertEquals(LocalBackupOps.allowedStoresFor(room).size, covered.size)
            assertEquals(
                LocalBackupOps.allowedStoresFor(room).map { it.second }.sorted(),
                covered.map { it.titleFa }.sorted()
            )
        }
    }

    @Test fun everyEntryHasStatusRouteAndReason() {
        val entries = BackupAuditModel.entries(AppRoom.LIFE)
        assertEquals(entries.size, entries.map { it.id }.distinct().size)
        assertTrue(entries.all { it.titleFa.isNotBlank() && it.routeFa.isNotBlank() && it.reasonFa.isNotBlank() })
        assertTrue(entries.any { it.status == BackupCoverageStatus.NOT_IN_BACKUP })
        assertTrue(entries.any { it.status == BackupCoverageStatus.NO_DATA })
    }

    @Test fun reportStatesMergeRestoreAndNoAutoSend() {
        val report = BackupAuditModel.report(AppRoom.BUSINESS)
        assertTrue(report.contains("ادغام غیرحذفی"))
        assertTrue(report.contains("جایگزینی کامل انجام نمی‌شود"))
        assertTrue(report.contains("خودکار ارسال نشده"))
    }
}
