package ir.baios.toolbox

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.baios.toolbox.ui.ToolboxRoute
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.atomic.AtomicBoolean

/** Exercises inputs, outputs and host callbacks on a real emulator, using synthetic data only. */
@RunWith(AndroidJUnit4::class)
class PracticalToolTest {
    @get:Rule val compose = createComposeRule()

    @Test fun lengthPersianDigitsInvalidAndReset() {
        compose.setContent { ToolboxRoute(initialToolId = "baios.length-converter") }
        val input = compose.onNode(hasSetTextAction())
        input.performTextInput("۲٫۵")
        compose.onNodeWithText("250").performScrollTo().assertIsDisplayed()
        captureQaScreen("length-result.png")
        input.performTextReplacement("abc")
        compose.onNodeWithText("عدد معتبر وارد کنید.").assertExists()
        compose.onNodeWithText("پاک کردن").performScrollTo().performClick()
        compose.onNodeWithText("—").assertExists()
    }

    @Test fun dedupeTextAndClear() {
        compose.setContent { ToolboxRoute(initialToolId = "baios.text-dedupe") }
        compose.onNode(hasSetTextAction()).performTextInput("الف\nب\nالف")
        compose.onNodeWithText("اجرا").performScrollTo().performClick()
        compose.onNodeWithText("الف\nب", substring = false).performScrollTo().assertIsDisplayed()
        captureQaScreen("text-result.png")
        compose.onNodeWithText("پاک کردن").performScrollTo().performClick()
        compose.onNodeWithText("نتیجه").assertDoesNotExist()
    }

    @Test fun stopwatchStartStopReset() {
        compose.setContent { ToolboxRoute(initialToolId = "baios.stopwatch") }
        compose.onNodeWithText("شروع").performScrollTo().performClick()
        compose.onNodeWithText("توقف").assertExists().performClick()
        compose.onNodeWithText("بازنشانی").performScrollTo().performClick()
        compose.onNodeWithText("00:00:00.0").assertExists()
    }

    @Test fun embeddedNavigationAndCloseCallback() {
        val closed = AtomicBoolean(false)
        compose.setContent {
            ToolboxRoute(initialToolId = "baios.length-converter", onClose = { closed.set(true) })
        }
        // «مبدل طول» appears twice by design: the workbench sibling chip and
        // the tool title. Assert both exist and the title is displayed.
        compose.onAllNodesWithText("مبدل طول").assertCountEquals(2)
        compose.onAllNodesWithText("مبدل طول").onLast().performScrollTo().assertIsDisplayed()
        compose.onNodeWithContentDescription("بازگشت به جعبه‌ابزار").performClick()
        compose.onNodeWithText("جعبه‌ابزار بایوس").assertIsDisplayed()
        compose.onNodeWithContentDescription("بازگشت به برنامه میزبان").performClick()
        compose.runOnIdle { assertTrue(closed.get()) }
    }

    @Test fun favoriteAndRecentCatalog() {
        // Reset only the two synthetic test preferences inside the isolated CI emulator.
        val prefs = InstrumentationRegistry.getInstrumentation().targetContext
            .getSharedPreferences("toolbox-ui", android.content.Context.MODE_PRIVATE)
        prefs.edit().remove("favorites").remove("recent").commit()
        compose.setContent { ToolboxRoute() }
        compose.onNode(hasSetTextAction()).performTextInput("کرنومتر")
        compose.onNodeWithContentDescription("افزودن به علاقه‌مندی‌ها").performClick()
        compose.onNodeWithText("علاقه‌مندی‌ها").performClick()
        compose.onNode(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).performClick()
        compose.onNodeWithContentDescription("بازگشت به جعبه‌ابزار").performClick()
        compose.onNodeWithText("اخیر").performClick()
        compose.onNode(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).assertIsDisplayed()
    }
}
