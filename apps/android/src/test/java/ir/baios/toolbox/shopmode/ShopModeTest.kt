package ir.baios.toolbox.shopmode

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShopModeTest {
    @Test
    fun starterRecordsAndTourAreClearlyDemoAndValid() {
        val starters = ShopModeDemoSeed.startersFor("1405/10/07")
        assertEquals(4, starters.size)
        starters.forEach { item ->
            assertTrue(item.isDemo)
            assertTrue(item.note.contains(SHOP_MODE_DEMO_LABEL))
            assertEquals("۱۴۰۵/۱۰/۰۷", item.jalaliDate)
        }
        assertTrue(starters.any { it.kind == ShopRecordKind.SALE })
        assertTrue(starters.any { it.kind == ShopRecordKind.ORDER })
        assertTrue(starters.any { it.kind == ShopRecordKind.EXPENSE })
        assertTrue(starters.any { it.kind == ShopRecordKind.NOTE })

        val report = ShopModeOps.dailyReport(starters, "۱۴۰۵/۱۰/۰۷")
        assertEquals(1_850_000L, report.totalSales)
        assertEquals(650_000L, report.totalOrders)
        assertEquals(280_000L, report.totalExpenses)
        assertEquals(1_570_000L, report.netDay)
        assertEquals(1, report.notesCount)

        val steps = ShopModeDemoSeed.tourSteps(report)
        assertEquals(4, steps.size)
        assertTrue(steps.all { it.title.contains(SHOP_MODE_DEMO_LABEL) })
    }

    @Test
    fun crudValidationAndDailyReportFilteringWork() {
        // Amount required for SALE/ORDER/EXPENSE
        assertNull(
            ShopModeOps.addRecord(emptyList(), ShopRecordKind.SALE, "فروش", "0", "1405/10/07").second
        )
        // Blank title rejected
        assertNull(
            ShopModeOps.addRecord(emptyList(), ShopRecordKind.NOTE, "  ", "0", "1405/10/07").second
        )
        // Invalid Jalali date rejected
        assertNull(
            ShopModeOps.addRecord(emptyList(), ShopRecordKind.SALE, "فروش", "50000", "1405/13/01").second
        )

        val (afterSale, sale) = ShopModeOps.addRecord(
            emptyList(), ShopRecordKind.SALE, "فروش صبح", "۱٬۰۰۰٬۰۰۰", "1405-10-07", "یادداشت", id = "s1"
        )
        assertNotNull(sale)
        assertFalse(sale!!.isDemo)

        val (afterNote, note) = ShopModeOps.addRecord(
            afterSale, ShopRecordKind.NOTE, "بستن صندوق", "0", "1405/10/07", "همه چیز منظم بود", id = "n1"
        )
        assertNotNull(note)
        assertEquals(0L, note!!.amountToman)

        val (afterOtherDay, _) = ShopModeOps.addRecord(
            afterNote, ShopRecordKind.EXPENSE, "هزینه دیروز", "400000", "1405/10/06", id = "e0"
        )

        val reportToday = ShopModeOps.dailyReport(afterOtherDay, "۱۴۰۵/۱۰/۰۷")
        assertEquals(1_000_000L, reportToday.totalSales)
        assertEquals(0L, reportToday.totalExpenses)
        assertEquals(1, reportToday.notesCount)

        val (afterEdit, edited) = ShopModeOps.updateRecord(
            afterOtherDay, "s1", ShopRecordKind.SALE, "فروش اصلاح‌شده", "1200000", "1405/10/07", "ویرایش"
        )
        assertTrue(edited)
        assertEquals(1_200_000L, ShopModeOps.dailyReport(afterEdit, "1405/10/07").totalSales)

        val (afterDelete, deleted) = ShopModeOps.removeRecord(afterEdit, "n1")
        assertTrue(deleted)
        assertEquals(0, ShopModeOps.dailyReport(afterDelete, "1405/10/07").notesCount)
    }

    @Test
    fun codecRoundTripsPersianAndEscapedCharactersSafely() {
        val records = listOf(
            ShopRecord("r1", ShopRecordKind.SALE, "فروش\tویژه", 750_000L, "۱۴۰۵/۱۰/۰۷", "خط اول\\دوم", false),
            ShopRecord("r2", ShopRecordKind.NOTE, "یادداشت نمونه", 0L, "۱۴۰۵/۱۰/۰۷", "نمایشی", true)
        )
        val decoded = ShopModeOps.decodeRecords(ShopModeOps.encodeRecords(records))
        assertEquals(2, decoded.size)
        assertEquals("فروش ویژه", decoded[0].title)
        assertEquals("خط اول\\دوم", decoded[0].note)
        assertFalse(decoded[0].isDemo)
        assertEquals(0L, decoded[1].amountToman)
        assertTrue(decoded[1].isDemo)
    }
}
