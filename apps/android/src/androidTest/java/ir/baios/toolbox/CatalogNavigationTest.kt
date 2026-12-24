package ir.baios.toolbox

import android.os.ParcelFileDescriptor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onAllNodes
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith


/** Real host navigation: home, Persian search, tool help, and back; synthetic UI only. */
@RunWith(AndroidJUnit4::class)
class CatalogNavigationTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()

    @Test fun persianSearchAndOpenStopwatch(){
        compose.onNodeWithText("جعبه‌ابزار بایوس").assertIsDisplayed()
        saveScreenshot("home.png")
        compose.onNode(hasSetTextAction()).performTextInput("کرنومتر")
        saveScreenshot("search.png")
        compose.onAllNodes(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).onFirst().performClick()
        compose.onNodeWithText("راهنمای استفاده").assertIsDisplayed()
        saveScreenshot("stopwatch.png")
        compose.onNodeWithContentDescription("بازگشت به جعبه‌ابزار").performClick()
        compose.onAllNodes(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).onFirst().assertIsDisplayed()
    }
    private fun saveScreenshot(name:String){
        compose.waitForIdle()
        captureQaScreen(name)
    }
}

/** The emulator shell owns this path, so Gradle uninstall cannot remove evidence. */
internal fun captureQaScreen(name: String) {
    require(name.matches(Regex("[a-z-]+\\.png")))
    val automation = InstrumentationRegistry.getInstrumentation().uiAutomation
    ParcelFileDescriptor.AutoCloseInputStream(
        automation.executeShellCommand("screencap -p /data/local/tmp/baios-qa-$name")
    ).use { it.readBytes() }
}
