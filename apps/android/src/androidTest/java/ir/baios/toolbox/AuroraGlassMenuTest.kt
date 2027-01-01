package ir.baios.toolbox

import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import ir.baios.toolbox.ui.AuroraAppearance
import org.junit.Assert.assertEquals
import org.junit.runner.RunWith
import org.junit.Rule
import org.junit.Test

/** UI smoke tests for the isolated Aurora menu. Fresh app/test data required. */
@RunWith(AndroidJUnit4::class)
class AuroraGlassMenuTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun freezeOrbitForTest() {
        compose.activity.intent.putExtra(
            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_FREEZE_ORBIT_ANIMATION, true
        )
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @Test fun menuSearchAndCloseRestoresHome() {
        freezeOrbitForTest()
        compose.onNodeWithTag("aurora-menu-open").performClick()
        compose.onNodeWithTag("aurora-menu-panel").assertExists()
        compose.onNodeWithTag("aurora-search").performTextInput("كيف")
        compose.onNodeWithTag("aurora-route-wallet").assertExists()
        compose.onNodeWithTag("aurora-route-tools").assertDoesNotExist()
        compose.onNodeWithTag("aurora-menu-close").performClick()
        compose.onNodeWithTag("aurora-menu-panel").assertDoesNotExist()
        compose.onNodeWithTag("home-app-version").assertExists()
    }

    @Test fun nightSwitchPersistsAcrossActivityRecreation() {
        freezeOrbitForTest()
        val context = compose.activity.applicationContext
        val initial = AuroraAppearance.isNight(context)
        try {
            compose.onNodeWithTag("aurora-menu-open").performClick()
            compose.onNodeWithTag("aurora-night").performClick()
            compose.waitForIdle()
            assertEquals(!initial, AuroraAppearance.isNight(context))
            compose.onNodeWithTag("aurora-menu-close").performClick()
            compose.activityRule.scenario.recreate()
            compose.waitForIdle()
            assertEquals(!initial, AuroraAppearance.isNight(context))
        } finally {
            compose.runOnIdle { AuroraAppearance.setNight(context, initial) }
        }
    }
}
