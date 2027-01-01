package ir.baios.toolbox

import android.app.Activity
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.MotionEvent
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.baios.toolbox.admin.AdminCenterActivity
import ir.baios.toolbox.baiospage.BaiosPageActivity
import ir.baios.toolbox.baskets.NeighborBasketsActivity
import ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity
import ir.baios.toolbox.cafe.CafeMenuActivity
import ir.baios.toolbox.calendar.NeighborhoodCalendarActivity
import ir.baios.toolbox.carpool.NeighborhoodCarpoolActivity
import ir.baios.toolbox.classes.NeighborhoodClassesActivity
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.discover.DiscoverNewShopActivity
import ir.baios.toolbox.goals.ShoppingGoalActivity
import ir.baios.toolbox.lifeorbit.LifeOrbitActivity
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.lostfound.LostFoundActivity
import ir.baios.toolbox.market.NeighborMarketActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.orders.OrderQueueActivity
import ir.baios.toolbox.partners.PartnerShopsActivity
import ir.baios.toolbox.privacy.WhyThisMessageActivity
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.roomcalendar.RoomCalendarActivity
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.services.NeighborServiceActivity
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.sports.NeighborhoodSportsActivity
import ir.baios.toolbox.tickets.CapacityTicketActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.trust.NeighborhoodMapActivity
import ir.baios.toolbox.trust.TrustReceiptsActivity
import ir.baios.toolbox.visibility.ShopVisibilityActivity
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import java.io.File
import java.io.FileOutputStream
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Screenshot evidence for redesign: every main page (top/middle/bottom of
 * long pages), priority inner screens, popups and forms. Near-duplicate
 * frames are skipped. Screens that do not exist yet (standalone settings,
 * profile, login, notifications) are intentionally not captured.
 */
@RunWith(AndroidJUnit4::class)
class AllPagesScreenshotTest {

    @Test fun captureEveryMainPage() {
        val pages: List<Pair<String, Class<out Activity>>> = listOf(
            "baios-two-products-entry" to BaiosPageActivity::class.java,
            "my-smart-city" to LocalBusinessSearchActivity::class.java,
            "admin-center" to AdminCenterActivity::class.java,
            "calendar-orbit" to RoomCalendarActivity::class.java,
            "voice-assistant" to VoiceActivity::class.java,
            "modules" to ModulesActivity::class.java,
            "wallet-club" to WalletActivity::class.java,
            "neighborhood" to NeighborhoodActivity::class.java,
            "needs" to NeedsActivity::class.java,
            "group-buy" to GroupBuyActivity::class.java,
            "plan-my-day" to PlanMyDayActivity::class.java,
            "shop-reviews" to ShopReviewsActivity::class.java,
            "trust-receipts" to TrustReceiptsActivity::class.java,
            "neighborhood-map" to NeighborhoodMapActivity::class.java,
            "capacity-ticket" to CapacityTicketActivity::class.java,
            "why-this-message" to WhyThisMessageActivity::class.java,
            "my-week" to MyWeekActivity::class.java,
            "shop-visibility" to ShopVisibilityActivity::class.java,
            "open-slots" to OpenSlotsTodayActivity::class.java,
            "neighbor-baskets" to NeighborBasketsActivity::class.java,
            "partner-shops" to PartnerShopsActivity::class.java,
            "shopping-goal" to ShoppingGoalActivity::class.java,
            "discover-shop" to DiscoverNewShopActivity::class.java,
            "neighborhood-calendar" to NeighborhoodCalendarActivity::class.java,
            "order-queue" to OrderQueueActivity::class.java,
            "neighbor-market" to NeighborMarketActivity::class.java,
            "neighbor-service" to NeighborServiceActivity::class.java,
            "lost-found" to LostFoundActivity::class.java,
            "carpool" to NeighborhoodCarpoolActivity::class.java,
            "classes" to NeighborhoodClassesActivity::class.java,
            "sports" to NeighborhoodSportsActivity::class.java,
            "reminders" to RoomRemindersActivity::class.java,
            "room-calendar" to RoomCalendarActivity::class.java,
            "second-memory" to SecondMemoryActivity::class.java,
            "life-orbit" to LifeOrbitActivity::class.java,
            "cafe-menu" to CafeMenuActivity::class.java
        )
        for ((name, cls) in pages) {
            @Suppress("UNCHECKED_CAST")
            ActivityScenario.launch(cls as Class<Activity>).use {
                Thread.sleep(1400)
                capturePageShot("$name-top")
                swipeUpScreen(); Thread.sleep(700)
                capturePageShot("$name-middle")
                swipeUpScreen(); Thread.sleep(700)
                capturePageShot("$name-bottom")
            }
            Thread.sleep(300)
        }
    }
}

@RunWith(AndroidJUnit4::class)
class MainScreensScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<MainActivity>()

    private fun freezeOrbitForTest() {
        compose.activity.intent.putExtra(
            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_FREEZE_ORBIT_ANIMATION, true
        )
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
    }

    @Test fun homeMenuAndBusiness() {
        freezeOrbitForTest()
        compose.waitForIdle(); Thread.sleep(1000)
        capturePageShot("home-life-top")
        swipeCompose(); capturePageShot("home-life-middle")
        swipeCompose(); capturePageShot("home-life-bottom")
        // Side menu / popup
        runCatching {
            compose.onNodeWithTag("aurora-menu-open").performClick()
            compose.waitForIdle(); Thread.sleep(600)
            capturePageShot("side-menu-popup")
            compose.onNodeWithTag("aurora-menu-close").performClick()
            compose.waitForIdle()
        }
        // Business room: activation dialog + notice + room, or direct tab
        val activated = runCatching {
            compose.onNodeWithTag("room-tab-business").performClick(); true
        }.getOrDefault(false)
        if (!activated) {
            runCatching {
                compose.onRoot().performScrollToNode(hasText("درخواست فعال‌سازی کسب‌وکار هوشمند"))
                compose.onNodeWithText("درخواست فعال‌سازی کسب‌وکار هوشمند").performClick()
                compose.waitForIdle(); Thread.sleep(600)
                capturePageShot("business-activate-dialog")
                compose.onNodeWithText("فعال‌سازی و ورود").performClick()
                compose.waitForIdle(); Thread.sleep(600)
                capturePageShot("business-entry-notice")
                compose.onNodeWithText("متوجه شدم").performClick()
                compose.waitForIdle()
            }
        }
        runCatching {
            val ctx = compose.activity.applicationContext
            ir.baios.toolbox.rooms.LocalRoomStateStore.save(
                ctx,
                ir.baios.toolbox.rooms.RoomState(
                    ir.baios.toolbox.rooms.AppRoom.BUSINESS,
                    businessActivated = true,
                    hideBusinessEntryNotice = true
                )
            )
            compose.activityRule.scenario.recreate()
        }
        Thread.sleep(1200)
        capturePageShot("business-room-top")
        swipeCompose(); capturePageShot("business-room-middle")
        swipeCompose(); capturePageShot("business-room-bottom-form")
    }

    @Test fun toolboxCatalogAndCategory() {
        freezeOrbitForTest()
        compose.waitForIdle(); Thread.sleep(800)
        compose.onNodeWithTag("nav-toolbox").performClick()
        compose.waitForIdle(); Thread.sleep(800)
        capturePageShot("toolbox-catalog-top")
        swipeCompose(); capturePageShot("toolbox-catalog-middle")
        swipeCompose(); capturePageShot("toolbox-catalog-bottom")
        runCatching {
            compose.onNodeWithText("محاسبات و تبدیل").performClick()
            compose.waitForIdle(); Thread.sleep(600)
            capturePageShot("toolbox-category-math")
        }
        runCatching {
            compose.onNodeWithText("متن و فهرست").performClick()
            compose.waitForIdle(); Thread.sleep(600)
            capturePageShot("toolbox-category-text")
        }
    }

    @Test fun toolStopwatch() = openTool("کرنومتر", "tool-stopwatch")
    @Test fun toolLength() = openTool("مبدل طول", "tool-length")
    @Test fun toolQr() = openTool("ساخت کد QR", "tool-qr")

    private fun openTool(query: String, name: String) {
        freezeOrbitForTest()
        compose.waitForIdle(); Thread.sleep(800)
        compose.onNodeWithTag("nav-toolbox").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("catalog-grid").performScrollToNode(hasSetTextAction())
        compose.onNode(hasSetTextAction()).performTextInput(query)
        compose.waitForIdle()
        // CI233 (toolQr): نتیجه جست‌وجو در شبکه تنبل ممکن است هنوز ساخته نشده،
        // بیرون از صفحه باشد یا بیش از یک گره هم‌نام داشته باشد؛ کلیک مستقیم
        // روی onNode در هر سه حالت شکست می‌خورد. اول منتظر نتیجه می‌مانیم،
        // شبکه را تا آن اسکرول می‌کنیم و نخستین تطابق را می‌زنیم.
        val result = hasText(query) and hasClickAction() and !hasSetTextAction()
        compose.waitUntil(timeoutMillis = 15_000) {
            compose.onAllNodes(result).fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("catalog-grid").performScrollToNode(result)
        compose.waitForIdle()
        compose.onAllNodes(result).onFirst().performClick()
        compose.waitForIdle(); Thread.sleep(800)
        capturePageShot("$name-top")
        swipeCompose(); capturePageShot("$name-bottom-form")
    }

    private fun swipeCompose() {
        swipeUpScreen()
        Thread.sleep(700)
    }
}

@RunWith(AndroidJUnit4::class)
class LifeOrbitScreensScreenshotTest {
    @get:Rule val compose = createAndroidComposeRule<LifeOrbitActivity>()

    @Test fun tilesLayer2CalendarModules() {
        Thread.sleep(1200)
        capturePageShot("life-orbit-orbit")
        runCatching {
            tapScreen(0.67f, 0.305f)
            Thread.sleep(700)
            capturePageShot("life-orbit-tiles-top")
            swipeUpScreen()
            Thread.sleep(600)
            capturePageShot("life-orbit-tiles-bottom")
        }
        runCatching {
            tapScreen(0.28f, 0.95f)
            Thread.sleep(700)
            capturePageShot("life-orbit-calendar-top")
            swipeUpScreen()
            Thread.sleep(600)
            capturePageShot("life-orbit-calendar-bottom-form")
        }
        runCatching {
            tapScreen(0.09f, 0.95f)
            Thread.sleep(700)
            capturePageShot("life-orbit-modules-top")
            swipeUpScreen()
            Thread.sleep(600)
            capturePageShot("life-orbit-modules-bottom")
        }
    }
}

private val seenFrames = mutableListOf<IntArray>()

/** Saves a PNG into the additional test output dir, skipping near-duplicates. */
internal fun capturePageShot(name: String) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val bitmap: Bitmap = instrumentation.uiAutomation.takeScreenshot() ?: return
    val sample = IntArray(32 * 32)
    for (y in 0 until 32) for (x in 0 until 32) {
        sample[y * 32 + x] = bitmap.getPixel(
            (x * bitmap.width / 32).coerceAtMost(bitmap.width - 1),
            (y * bitmap.height / 32).coerceAtMost(bitmap.height - 1)
        )
    }
    val duplicate = seenFrames.any { old ->
        var same = 0
        for (i in sample.indices) if (old[i] == sample[i]) same++
        same > sample.size * 98 / 100
    }
    if (duplicate) return
    seenFrames += sample
    val dirPath = InstrumentationRegistry.getArguments().getString("additionalTestOutputDir")
    val dir = if (dirPath != null) File(dirPath)
        else instrumentation.targetContext.getExternalFilesDir(null) ?: return
    runCatching {
        dir.mkdirs()
        FileOutputStream(File(dir, "page-$name.png")).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
    }
    // The CI evidence step pulls these from the emulator shell path.
    captureQaScreen("page-$name.png")
}

private fun swipeUpScreen() {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val metrics = instrumentation.targetContext.resources.displayMetrics
    val x = metrics.widthPixels / 2f
    val startY = metrics.heightPixels * 0.78f
    val endY = metrics.heightPixels * 0.28f
    val downTime = SystemClock.uptimeMillis()
    fun event(action: Int, y: Float, time: Long) =
        MotionEvent.obtain(downTime, time, action, x, y, 0)
    instrumentation.uiAutomation.injectInputEvent(event(MotionEvent.ACTION_DOWN, startY, downTime), true)
    for (step in 1..10) {
        val y = startY + (endY - startY) * step / 10f
        instrumentation.uiAutomation.injectInputEvent(
            event(MotionEvent.ACTION_MOVE, y, downTime + step * 30), true
        )
        Thread.sleep(30)
    }
    instrumentation.uiAutomation.injectInputEvent(
        event(MotionEvent.ACTION_UP, endY, downTime + 350), true
    )
}


private fun tapScreen(xFraction: Float, yFraction: Float) {
    val instrumentation = InstrumentationRegistry.getInstrumentation()
    val metrics = instrumentation.targetContext.resources.displayMetrics
    val x = metrics.widthPixels * xFraction
    val y = metrics.heightPixels * yFraction
    val downTime = SystemClock.uptimeMillis()
    instrumentation.uiAutomation.injectInputEvent(
        MotionEvent.obtain(downTime, downTime, MotionEvent.ACTION_DOWN, x, y, 0), true
    )
    Thread.sleep(80)
    instrumentation.uiAutomation.injectInputEvent(
        MotionEvent.obtain(downTime, downTime + 90, MotionEvent.ACTION_UP, x, y, 0), true
    )
}
