package ir.baios.toolbox.inbox

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.baios.toolbox.rooms.AppRoom
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Synthetic device test: never clear existing data or grant a permission. */
@RunWith(AndroidJUnit4::class)
class CommitmentHunterUiTest {
    @get:Rule val compose = createAndroidComposeRule<LifeInboxActivity>()

    @Test fun proposalCancelThenExplicitSaveOnlyOnce() {
        val context = compose.activity
        val marker = "نمونه-Q89-" + System.nanoTime()
        val source = "باید $marker را پیگیری کنم"
        fun count() = LocalLifeInboxStore.load(context, AppRoom.LIFE).count { marker in it.text }
        try {
            compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(source)
            compose.onNodeWithText("بررسی تعهدات").performScrollTo().performClick()
            compose.onNodeWithText("بررسی و تأیید").performScrollTo().performClick()
            compose.onNodeWithText("پیش‌نمایش ثبت فقط در صندوق").performScrollTo().performClick()
            compose.runOnIdle { assertEquals(0, count()) }
            compose.onNodeWithText("بازگشت و اصلاح").performClick()
            compose.onNodeWithText("انصراف").performClick()
            compose.runOnIdle { assertEquals(0, count()) }
            compose.onNodeWithText("بررسی و تأیید").performScrollTo().performClick()
            compose.onNodeWithText("پیش‌نمایش ثبت فقط در صندوق").performScrollTo().performClick()
            compose.onNodeWithText("تأیید و ثبت", substring = false).performClick()
            compose.runOnIdle { assertEquals(1, count()) }
            compose.onNode(hasSetTextAction()).performScrollTo().performTextInput(source)
            compose.onNodeWithText("بررسی تعهدات").performScrollTo().performClick()
            compose.onNodeWithText("بررسی و تأیید").performScrollTo().performClick()
            compose.onNodeWithText("پیش‌نمایش ثبت فقط در صندوق").performScrollTo().performClick()
            compose.onNodeWithText("تأیید و ثبت", substring = false).performClick()
            compose.runOnIdle { assertEquals(1, count()) }
            assertEquals(0, LocalLifeInboxStore.load(context, AppRoom.BUSINESS).count { marker in it.text })
        } finally {
            LocalLifeInboxStore.load(context, AppRoom.LIFE).filter { marker in it.text }.forEach {
                LocalLifeInboxStore.removeItem(context, AppRoom.LIFE, it.id)
            }
        }
    }
}
