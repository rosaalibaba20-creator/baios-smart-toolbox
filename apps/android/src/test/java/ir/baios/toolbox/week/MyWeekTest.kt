package ir.baios.toolbox.week

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MyWeekTest {
    @Test
    fun summaryCountsAndPrivacyNoteAreValidAndDemoLabeled() {
        assertTrue(WEEK_PRIVACY_NOTE.contains("مغازه خود علاقه‌ها را نمی‌بیند"))
        assertTrue(WEEK_PRIVACY_NOTE.contains("رضایت"))

        val summary = MyWeekOps.buildSummary(
            recentToolIds = listOf("a", "b", "a", "c"),
            savedOfferCount = 2,
            demoTicketCount = 1,
            followedShopCount = 3
        )
        assertTrue(summary.isDemo)
        assertEquals(3, summary.toolsUsedCount)
        assertEquals(2, summary.savedOffersCount)
        assertEquals(1, summary.demoTicketsCount)
        assertEquals(3, summary.followedShopsCount)
    }

    @Test
    fun addEditAndRemoveInterestsTakeImmediateEffectAndPreventDuplicates() {
        val initial = MyWeekOps.defaultInterests()
        assertTrue(initial.isNotEmpty())
        assertTrue(initial.all { it.isDemo })

        val (_, addedEmpty) = MyWeekOps.addInterest(initial, "   ")
        assertFalse(addedEmpty)

        val (_, addedDup) = MyWeekOps.addInterest(initial, initial.first().label)
        assertFalse(addedDup)

        val (afterAdd, added) = MyWeekOps.addInterest(initial, "میوه فصل")
        assertTrue(added)
        assertEquals(initial.size + 1, afterAdd.size)

        val target = afterAdd.last()
        val (_, dupEdit) = MyWeekOps.editInterest(afterAdd, target.id, initial.first().label)
        assertFalse(dupEdit)

        val (afterEdit, edited) = MyWeekOps.editInterest(afterAdd, target.id, "سبزی و میوه تازه")
        assertTrue(edited)
        assertEquals("سبزی و میوه تازه", afterEdit.first { it.id == target.id }.label)

        val (afterRemove, removed) = MyWeekOps.removeInterest(afterEdit, target.id)
        assertTrue(removed)
        assertEquals(initial.size, afterRemove.size)
        assertFalse(afterRemove.any { it.id == target.id })
    }

    @Test
    fun codecsAndLocalCountParsersRoundTripCleanly() {
        val interests = MyWeekOps.defaultInterests()
        val encoded = MyWeekOps.encodeInterests(interests)
        assertEquals(interests, MyWeekOps.decodeInterests(encoded))

        assertEquals(listOf("t1", "t2"), MyWeekOps.parsePipeList("t1||t2"))
        assertEquals(listOf("o1", "o2"), MyWeekOps.parseNewlineList("o1\n\no2\n"))
        assertEquals(2, MyWeekOps.countRecords("r1\u001Er2\u001E"))
    }
}
