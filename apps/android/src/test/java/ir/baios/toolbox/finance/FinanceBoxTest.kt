package ir.baios.toolbox.finance

import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceBoxTest {
    @Test
    fun starterEntriesAreRoomSeparatedClearlyDemoAndValid() {
        val life = FinanceBoxDemoSeed.startersFor(AppRoom.LIFE, 1405, 10)
        val biz = FinanceBoxDemoSeed.startersFor(AppRoom.BUSINESS, 1405, 10)

        assertTrue(life.all { it.room == AppRoom.LIFE && it.isDemo && it.note.contains(FINANCE_DEMO_LABEL) })
        assertTrue(biz.all { it.room == AppRoom.BUSINESS && it.isDemo && it.note.contains(FINANCE_DEMO_LABEL) })
        assertTrue(life.any { it.kind == FinanceEntryKind.INCOME })
        assertTrue(life.any { it.kind == FinanceEntryKind.EXPENSE })
        assertTrue(life.any { it.kind == FinanceEntryKind.RECEIVABLE })
        assertTrue(life.any { it.kind == FinanceEntryKind.PAYABLE })
        assertEquals((life + biz).size, (life + biz).map { it.id }.toSet().size)
    }

    @Test
    fun monthlyReportCalculatesTotalsAndExpenseBreakdownAccurately() {
        val entries = listOf(
            FinanceEntry("1", FinanceEntryKind.INCOME, 10_000_000L, "حقوق", "1405/10/01", room = AppRoom.LIFE),
            FinanceEntry("2", FinanceEntryKind.EXPENSE, 3_000_000L, "خوراک", "1405/10/05", room = AppRoom.LIFE),
            FinanceEntry("3", FinanceEntryKind.EXPENSE, 1_000_000L, "حمل‌ونقل", "1405/10/08", room = AppRoom.LIFE),
            FinanceEntry("4", FinanceEntryKind.RECEIVABLE, 500_000L, "آشنا", "1405/10/10", room = AppRoom.LIFE),
            FinanceEntry("5", FinanceEntryKind.PAYABLE, 200_000L, "قسط", "1405/10/12", room = AppRoom.LIFE),
            // Different month — must NOT be counted
            FinanceEntry("6", FinanceEntryKind.EXPENSE, 9_000_000L, "قبض", "1405/09/05", room = AppRoom.LIFE),
            // Different room — must NOT be counted
            FinanceEntry("7", FinanceEntryKind.EXPENSE, 8_000_000L, "خرید کالا", "1405/10/05", room = AppRoom.BUSINESS)
        )

        val report = FinanceBoxOps.monthlyReport(entries, AppRoom.LIFE, 1405, 10)
        assertEquals(10_000_000L, report.totalIncome)
        assertEquals(4_000_000L, report.totalExpense)
        assertEquals(6_000_000L, report.netBalance)
        assertEquals(500_000L, report.totalReceivable)
        assertEquals(200_000L, report.totalPayable)
        assertEquals(2, report.expenseBreakdown.size)
        assertEquals("خوراک", report.expenseBreakdown[0].category)
        assertEquals(75, report.expenseBreakdown[0].sharePercent)
        assertEquals("حمل‌ونقل", report.expenseBreakdown[1].category)
        assertEquals(25, report.expenseBreakdown[1].sharePercent)

        assertEquals(1404 to 12, FinanceBoxOps.shiftMonth(1405, 1, -1))
        assertEquals(1406 to 1, FinanceBoxOps.shiftMonth(1405, 12, 1))
    }

    @Test
    fun crudValidationRoomIsolationAndCodecWorkCleanly() {
        assertNull(FinanceBoxOps.parseAmount("0"))
        assertNull(FinanceBoxOps.parseAmount("-500"))
        assertNull(FinanceBoxOps.parseAmount("abc"))
        assertEquals(1_250_000L, FinanceBoxOps.parseAmount("۱٬۲۵۰٬۰۰۰"))
        assertEquals("۱٬۲۵۰٬۰۰۰ تومان", FinanceBoxOps.formatToman(1_250_000L))

        val (afterAdd, created) = FinanceBoxOps.addEntry(
            entries = emptyList(),
            room = AppRoom.LIFE,
            kind = FinanceEntryKind.EXPENSE,
            rawAmount = "۲۵۰٬۰۰۰",
            category = "خوراک",
            rawJalaliDate = "1405-10-07",
            note = "نان\tو میوه",
            id = "f1"
        )
        assertNotNull(created)
        assertEquals("۱۴۰۵/۱۰/۰۷", created!!.jalaliDate)
        assertFalse(created.isDemo)

        // Business room update/delete must NOT touch personal LIFE record.
        assertFalse(
            FinanceBoxOps.updateEntry(
                afterAdd, AppRoom.BUSINESS, "f1", FinanceEntryKind.INCOME, "100", "فروش", "1405/10/07"
            ).second
        )
        assertFalse(FinanceBoxOps.removeEntry(afterAdd, AppRoom.BUSINESS, "f1").second)

        val (afterEdit, edited) = FinanceBoxOps.updateEntry(
            afterAdd, AppRoom.LIFE, "f1", FinanceEntryKind.EXPENSE, "300000", "خوراک", "1405/10/08", "اصلاح شد"
        )
        assertTrue(edited)
        assertEquals(300_000L, afterEdit.single().amountToman)

        val encoded = FinanceBoxOps.encodeEntries(afterEdit)
        val decodedLife = FinanceBoxOps.decodeEntries(encoded, AppRoom.LIFE)
        assertEquals(1, decodedLife.size)
        assertEquals("اصلاح شد", decodedLife[0].note)
        assertTrue(FinanceBoxOps.decodeEntries(encoded, AppRoom.BUSINESS).isEmpty())

        val (afterDelete, deleted) = FinanceBoxOps.removeEntry(afterEdit, AppRoom.LIFE, "f1")
        assertTrue(deleted)
        assertTrue(afterDelete.isEmpty())
    }

    @Test
    fun demoRecordsNeverAffectActualReportOrOverwriteRealEntries() {
        val room = AppRoom.BUSINESS
        val demo = FinanceBoxDemoSeed.startersFor(room, 1405, 10)
        val actual = FinanceEntry(demo.first().id, FinanceEntryKind.INCOME,
            1_000_000L, "فروش", "1405/10/01", room = room)
        val merged = FinanceBoxOps.mergeDemoStarters(listOf(actual), demo, room)
        assertEquals(actual, merged.first())
        assertEquals(merged.size, merged.map { it.id }.distinct().size)
        assertEquals(merged, FinanceBoxOps.mergeDemoStarters(merged, demo, room))
        val report = FinanceBoxOps.monthlyReport(listOf(actual) + demo, room, 1405, 10)
        assertEquals(1_000_000L, report.totalIncome)
        assertEquals(0L, report.totalExpense)
        assertEquals(0L, report.totalReceivable)
        assertEquals(0L, report.totalPayable)
        assertEquals(1_000_000L, report.netBalance)
        assertTrue(report.expenseBreakdown.isEmpty())
        assertEquals(0L, FinanceBoxOps.monthlyReport(demo, room, 1405, 10).netBalance)
    }
}
