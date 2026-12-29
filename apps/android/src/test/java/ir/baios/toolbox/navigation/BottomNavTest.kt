package ir.baios.toolbox.navigation

import ir.baios.toolbox.baiosPanelItems
import ir.baios.toolbox.bottomNavLabelsFa
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BottomNavTest {
    @Test fun bottomNavOrderIsHomeAssistantProgramToolboxBaiosFuture() {
        assertEquals(
            listOf("خانه", "دستیار", "برنامه", "جعبه ابزار", "بایوس", "قابلیت‌های آتی"),
            bottomNavLabelsFa()
        )
    }

    @Test fun baiosPanelKeepsExistingDestinationsAndShowsFutureOff() {
        val items = baiosPanelItems()
        assertEquals(
            listOf("ماژول‌ها", "محله من", "کیف پول", "خرید گروهی", "امتیاز و نظر مغازه", "باشگاه مشتریان"),
            items.map { it.title }
        )
        assertTrue(items.dropLast(1).all { it.enabled })
        assertFalse(items.last().enabled)
    }
}
