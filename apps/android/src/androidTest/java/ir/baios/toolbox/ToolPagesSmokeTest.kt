package ir.baios.toolbox

import android.util.Log
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.baios.toolbox.api.ToolEntry
import ir.baios.toolbox.converter.LengthTool
import ir.baios.toolbox.media.MediaSuite
import ir.baios.toolbox.productivity.ProductivitySuite
import ir.baios.toolbox.suite.EverydaySuite
import ir.baios.toolbox.ui.ToolboxTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** Device smoke only: mount each tool in real Android Compose, without opening files or sensors permissions. */
@RunWith(AndroidJUnit4::class)
class ToolPagesSmokeTest {
    @get:Rule val compose = createComposeRule()
    private val entries:List<ToolEntry> = listOf(LengthTool) + EverydaySuite.entries + MediaSuite.entries + ProductivitySuite.entries

    @Test fun pages001to050() = renderRange(0,50)
    @Test fun pages051to100() = renderRange(50,100)
    @Test fun pages101to150() = renderRange(100,150)
    @Test fun pages151to200() = renderRange(150,200)

    private fun renderRange(start:Int,end:Int) {
        assertEquals(200,entries.size)
        val selected=mutableIntStateOf(start)
        compose.setContent {
            ToolboxTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    val entry=entries[selected.intValue]
                    key(entry.id) {
                        Surface(Modifier.fillMaxSize()) {
                            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
                                Text(entry.title,Modifier.testTag("smoke-tool-title"))
                                entry.Content()
                            }
                        }
                    }
                }
            }
        }
        for(i in start until end){
            val entry=entries[i]
            Log.i("BAIOS-ToolSmoke","Mount: "+entry.id)
            try {
                if(i!=start)compose.runOnIdle{selected.intValue=i}
                compose.onNodeWithTag("smoke-tool-title").assertIsDisplayed().assertTextEquals(entry.title)
                compose.waitForIdle()
            }catch(t:Throwable){throw AssertionError("Tool page failed: "+entry.id,t)}
        }
    }
}
