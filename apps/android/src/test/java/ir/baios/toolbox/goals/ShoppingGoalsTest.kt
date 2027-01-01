package ir.baios.toolbox.goals

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingGoalsTest {
    @Test
    fun budgetParserHandlesPersianDigitsSeparatorsAndInvalidInput() {
        assertEquals(200_000, ShoppingGoalsOps.parseBudgetToman("۲۰۰٬۰۰۰"))
        assertEquals(150_000, ShoppingGoalsOps.parseBudgetToman("150,000"))
        assertEquals(50_000, ShoppingGoalsOps.parseBudgetToman(" ٥٠٠٠٠ "))
        assertNull(ShoppingGoalsOps.parseBudgetToman("0"))
        assertNull(ShoppingGoalsOps.parseBudgetToman("-500"))
        assertNull(ShoppingGoalsOps.parseBudgetToman("abc"))
    }

    @Test
    fun matchOffersRespectsCategoryAndBudgetCeilingWithClearReason() {
        val goals = listOf(
            ShoppingGoal("g1", "سبد صبحانه", "خواربار و نان", 200_000)
        )
        val matched = ShoppingGoalsOps.matchOffers(goals, ShoppingGoalsDemoCatalog.offers)
        assertEquals(1, matched.size)
        assertEquals("go-bakery-breakfast", matched.first().offer.id)
        assertTrue(matched.first().isDemo)
        assertTrue(matched.first().reason.contains("سبد صبحانه"))
        assertTrue(matched.first().reason.contains("نمایشی"))
        // The 450,000 rice offer must be excluded because it exceeds 200,000.
        assertFalse(matched.any { it.offer.id == "go-market-pantry" })
    }

    @Test
    fun addRemoveAndCodecWorkWithoutLoss() {
        val (_, badTitle) = ShoppingGoalsOps.addGoal(emptyList(), "   ", "خواربار و نان", "100000")
        assertFalse(badTitle)

        val (_, badBudget) = ShoppingGoalsOps.addGoal(emptyList(), "سبد میوه", "میوه و سبزی", "0")
        assertFalse(badBudget)

        val (list1, added) = ShoppingGoalsOps.addGoal(emptyList(), "سبد میوه", "میوه و سبزی", "۲۰۰٬۰۰۰")
        assertTrue(added)
        assertEquals(1, list1.size)
        assertTrue(list1.first().isLocalOnly)

        val encoded = ShoppingGoalsOps.encodeGoals(list1)
        assertEquals(list1, ShoppingGoalsOps.decodeGoals(encoded))

        val (afterRemove, removed) = ShoppingGoalsOps.removeGoal(list1, list1.first().id)
        assertTrue(removed)
        assertTrue(afterRemove.isEmpty())
    }
}
