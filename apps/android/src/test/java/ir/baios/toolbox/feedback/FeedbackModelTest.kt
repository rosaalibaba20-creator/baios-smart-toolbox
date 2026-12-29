package ir.baios.toolbox.feedback

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FeedbackModelTest {
    @Test fun addDraftValidatesAndPrependsAndCaps() {
        val (unchanged, empty) = FeedbackOps.addDraft(
            emptyList(), FeedbackKind.BUG, "خانه", "   ", "  ", "۱۴۰۵/۱۰/۰۸", 1
        )
        assertNull(empty)
        assertTrue(unchanged.isEmpty())

        val (afterOne, first) = FeedbackOps.addDraft(
            emptyList(), FeedbackKind.BUG, "بایوس", "خطای دکمه", "با لمس اول باز نشد", "۱۴۰۵/۱۰/۰۸", 1
        )
        assertNotNull(first)
        assertEquals("fb-1", first?.id)
        assertEquals(1, afterOne.size)

        val (afterTwo, second) = FeedbackOps.addDraft(
            afterOne, FeedbackKind.SUGGESTION, "دستیار", "", "پیشنهاد بدون عنوان", "۱۴۰۵/۱۰/۰۸", 2
        )
        assertEquals("پیشنهاد بهبود", second?.title)
        assertEquals(listOf("fb-2", "fb-1"), afterTwo.map { it.id })

        // Cap check at MAX_DRAFTS.
        var list = emptyList<FeedbackDraft>()
        for (i in 1..(FeedbackOps.MAX_DRAFTS + 5)) {
            list = FeedbackOps.addDraft(list, FeedbackKind.FEEDBACK, "خانه", "گزارش $i", "متن", "۱۴۰۵/۱۰/۰۸", i).first
        }
        assertEquals(FeedbackOps.MAX_DRAFTS, list.size)
    }

    @Test fun buildPreviewTextIncludesDetailsCleanly() {
        val preview = FeedbackOps.buildPreviewText(
            kind = FeedbackKind.BUG,
            section = "جعبه ابزار",
            title = "کندی جستجو",
            description = "هنگام تایپ سریع یک لحظه مکث داشت.",
            appVersion = "0.10.10"
        )
        assertTrue("نوع: گزارش اشکال" in preview)
        assertTrue("بخش: جعبه ابزار" in preview)
        assertTrue("نسخه برنامه: 0.10.10" in preview)
        assertTrue("عنوان: کندی جستجو" in preview)
        assertTrue("هنگام تایپ سریع" in preview)
    }

    @Test fun deleteDraftRemovesOnlyTarget() {
        val d1 = FeedbackOps.addDraft(emptyList(), FeedbackKind.BUG, "خانه", "الف", "متن ۱", "۱۴۰۵/۱۰/۰۸", 1).first
        val d2 = FeedbackOps.addDraft(d1, FeedbackKind.FEEDBACK, "بایوس", "ب", "متن ۲", "۱۴۰۵/۱۰/۰۸", 2).first
        val (remaining, deleted) = FeedbackOps.deleteDraft(d2, "fb-1")
        assertTrue(deleted)
        assertEquals(listOf("fb-2"), remaining.map { it.id })

        val (_, deletedMissing) = FeedbackOps.deleteDraft(remaining, "fb-999")
        assertFalse(deletedMissing)
    }

    @Test fun encodeDecodeRoundTripHandlesSpecialCharactersAndMalformedLines() {
        val original = listOf(
            FeedbackDraft(
                id = "fb-1",
                kind = FeedbackKind.BUG,
                section = "دستیار",
                title = "عنوان | با خط تیره \\ اسلش",
                description = "خط اول\nخط دوم | پایان",
                createdAtLabel = "۱۴۰۵/۱۰/۰۸"
            )
        )
        val encoded = FeedbackOps.encode(original)
        assertEquals(original, FeedbackOps.decode(encoded))

        val corrupt = "bad|line\nv2|fb-2|bug|x|y|z|d\n$encoded"
        assertEquals(original, FeedbackOps.decode(corrupt))
        assertTrue(FeedbackOps.decode(null).isEmpty())
    }
}
