package ir.baios.toolbox

import android.graphics.Bitmap
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/** Real host navigation: home, Persian search, tool help, and back; synthetic UI only. */
@RunWith(AndroidJUnit4::class)
class CatalogNavigationTest {
    @get:Rule val compose=createAndroidComposeRule<MainActivity>()

    @Test fun persianSearchAndOpenStopwatch(){
        compose.onNodeWithText("جعبه‌ابزار بایوس").assertIsDisplayed()
        saveScreenshot("home.png")
        compose.onNode(hasSetTextAction()).performTextInput("کرنومتر")
        compose.onNode(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).performClick()
        compose.onNodeWithText("راهنمای استفاده").assertIsDisplayed()
        saveScreenshot("stopwatch.png")
        compose.onNodeWithContentDescription("بازگشت به جعبه‌ابزار").performClick()
        compose.onNode(hasText("کرنومتر") and hasClickAction() and !hasSetTextAction()).assertIsDisplayed()
    }
    private fun saveScreenshot(name:String){
        compose.waitForIdle()
        val instrumentation=InstrumentationRegistry.getInstrumentation()
        val image=instrumentation.uiAutomation.takeScreenshot()?:return
        val directory=File(instrumentation.targetContext.filesDir,"baios-qa").apply{mkdirs()}
        File(directory,name).outputStream().use{image.compress(Bitmap.CompressFormat.PNG,100,it)}
        image.recycle()
    }
}
