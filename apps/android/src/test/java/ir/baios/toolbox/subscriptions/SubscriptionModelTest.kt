package ir.baios.toolbox.subscriptions

import ir.baios.toolbox.calendar.JalaliDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubscriptionModelTest {
    @Test fun monthlyAndYearlyTotalsCountActiveOnly() {
        val items = listOf(
            Subscription(1, "موسیقی", 100_000, SubscriptionCycle.MONTHLY, 10),
            Subscription(2, "فضای ابری", 1_200_000, SubscriptionCycle.YEARLY, 5, 2),
            Subscription(3, "متوقف", 500_000, SubscriptionCycle.MONTHLY, 1, active = false)
        )
        assertEquals(200_000, SubscriptionModel.activeMonthlyTotal(items))
    }

    @Test fun nextRenewalUsesJalaliAndClampsShortMonth() {
        val monthly = Subscription(1, "الف", 10, SubscriptionCycle.MONTHLY, 31)
        assertEquals(JalaliDate(1405, 7, 30), monthly.nextRenewal(JalaliDate(1405, 7, 1)))
        assertEquals(JalaliDate(1405, 8, 30), monthly.nextRenewal(JalaliDate(1405, 7, 30).plusDays(1)))
        val yearly = Subscription(2, "ب", 10, SubscriptionCycle.YEARLY, 15, 1)
        assertEquals(JalaliDate(1406, 1, 15), yearly.nextRenewal(JalaliDate(1405, 12, 1)))
    }

    @Test fun amountAcceptsPersianDigitsAndRejectsZero() {
        assertEquals(250_000L, SubscriptionModel.parseAmount("۲۵۰٬۰۰۰ تومان"))
        assertNull(SubscriptionModel.parseAmount("۰"))
    }

    @Test fun encodeDecodeDropsCorruptRows() {
        val item = Subscription(7, "کتاب", 90_000, SubscriptionCycle.MONTHLY, 12)
        assertEquals(listOf(item), SubscriptionModel.decode(SubscriptionModel.encode(listOf(item))))
        assertTrue(SubscriptionModel.decode("[{\"name\":\"خراب\"}]").isEmpty())
        assertTrue(SubscriptionModel.decode("not-json").isEmpty())
    }

    @Test fun toggleAndRemoveAreLocalStateChanges() {
        val item = Subscription(1, "الف", 10, SubscriptionCycle.MONTHLY, 1)
        assertEquals(false, SubscriptionModel.toggle(listOf(item), 1).single().active)
        assertTrue(SubscriptionModel.remove(listOf(item), 1).isEmpty())
    }
}
