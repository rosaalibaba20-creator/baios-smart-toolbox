package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class ShortcutRowTest {
    @Test fun sixShortcutsSplitIntoTwoRowsOfThree() {
        val rows = ShortcutRow.rows()
        assertEquals(2, rows.size)
        assertEquals(listOf("ساعت", "ماشین حساب", "گالری"), rows[0])
        assertEquals(listOf("تنظیمات", "تقویم", "مخاطبین"), rows[1])
    }

    @Test fun tappingSelectedShortcutOpensApp() {
        val selected = setOf("ساعت", "گالری", "تقویم")
        assertEquals(ShortcutRow.Tap.OPEN, ShortcutRow.tapAction("گالری", selected))
        assertEquals(ShortcutRow.Tap.OPEN, ShortcutRow.tapAction("تقویم", selected))
        assertEquals(ShortcutRow.Tap.SELECT, ShortcutRow.tapAction("مخاطبین", selected))
    }
}
