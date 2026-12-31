package ir.baios.toolbox

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.TextButton
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.cafe.CafeMenuActivity
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.lifeorbit.LifeOrbitActivity
import ir.baios.toolbox.lifeorbit.LifeOrbitScreen
import ir.baios.toolbox.lifeorbit.openLifeRoute
import ir.baios.toolbox.baiospage.BaiosPageActivity
import ir.baios.toolbox.baiospage.FutureCapabilitiesActivity
import ir.baios.toolbox.baiospage.baiosActionClass
import ir.baios.toolbox.shortcuts.HomeShortcut
import ir.baios.toolbox.shortcuts.HomeShortcutsDialog
import ir.baios.toolbox.shortcuts.HomeShortcutsModel
import ir.baios.toolbox.shortcuts.HomeShortcutsSection
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.quicksearch.HomeQuickSearchSection
import ir.baios.toolbox.quicksearch.QuickSearchResult
import ir.baios.toolbox.quicksearch.QuickSearchTargetType
import ir.baios.toolbox.todayoffer.NeighborhoodTodayOfferCard
import ir.baios.toolbox.ui.toolboxCatalogDescriptors
import ir.baios.toolbox.ui.AuroraAppearance
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.nava.GlassTheme
import ir.baios.toolbox.nava.AuroraBackdrop
import ir.baios.toolbox.nava.AuroraGlassMenu
import ir.baios.toolbox.nava.AuroraMenuTrigger
import ir.baios.toolbox.nava.auroraMenuItems
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaRaised
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.roomcalendar.RoomCalendarActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.AppRoomOps
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.ROOM_BUSINESS_ENTRY_MESSAGE
import ir.baios.toolbox.rooms.ROOM_DONT_SHOW_AGAIN_LABEL
import ir.baios.toolbox.rooms.ROOM_LIFE_HEADER_TITLE
import ir.baios.toolbox.rooms.RoomDataStore
import ir.baios.toolbox.rooms.RoomEntry
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.favorites.FavoritesActivity
import ir.baios.toolbox.search.GlobalSearchActivity
import ir.baios.toolbox.onboarding.OnboardingTourActivity
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.simplemode.SimpleModeActivity
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.ui.ToolboxRoute
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Pure banner rotation so it can be unit-tested without a device. */
internal fun nextBannerIndex(current: Int, count: Int): Int =
    if (count <= 0) 0 else (current + 1) % count

/**
 * Bottom panel colours: rosa's «نوا» glass shell (smoky plum + phosphor
 * lime) on every screen — life home, business room and toolbox alike
 * (glass redesign, batch three, 2026-12-26). The parameters stay so the
 * call sites and their destinations are unchanged.
 */
internal fun bottomPanelPaletteHex(showTools: Boolean, businessActive: Boolean = false): List<Long> =
    listOf(0xFF232044L, 0xFF342D60L, 0xFFD9F875L, 0xFFFFD580L, 0xFFFFB445L)

/**
 * Bottom navigation order chosen by rosa (2026-12-28), first item on the
 * right: خانه، دستیار، برنامه (golden bell in the middle)، جعبه ابزار، بایوس.
 * Stage one keeps the useful tools, calendar and assistant up front; the
 * BAIOS button gathers the modules, neighbourhood, wallet and the future
 * BAIOS capabilities that are not launched yet.
 */
internal fun bottomNavLabelsFa(): List<String> =
    listOf("خانه", "دستیار", "برنامه", "جعبه ابزار", "بایوس", "قابلیت‌های آتی")

/** One entry of the BAIOS panel; future capabilities stay visible but off. */
internal data class BaiosPanelItem(val id: String, val title: String, val enabled: Boolean)

internal fun baiosPanelItems(): List<BaiosPanelItem> = listOf(
    BaiosPanelItem("modules", "ماژول‌ها", enabled = true),
    BaiosPanelItem("neighborhood", "محله من", enabled = true),
    BaiosPanelItem("wallet", "کیف پول", enabled = true),
    BaiosPanelItem("groupbuy", "خرید گروهی", enabled = true),
    BaiosPanelItem("reviews", "امتیاز و نظر مغازه", enabled = true),
    BaiosPanelItem("club", "باشگاه مشتریان", enabled = false)
)

private data class HomeBanner(val title: String, val body: String, val emoji: String, val colors: List<Color>)

private val homeBanners = listOf(
    HomeBanner(
        "بایوس؛ دستیار هوشمند زندگی و محله",
        "ابزارهای سریع گوشی، باشگاه مغازه‌های محله و پیشنهادهای مفید، همه در یک اپ.",
        "🌿",
        listOf(Color(0xFF21163F), Color(0xFF9364F5))
    ),
    HomeBanner(
        "پیشنهاد درست، نزدیک تو، بدون مزاحمت",
        "فقط پیشنهادهایی که خودت انتخاب کرده‌ای؛ با دلیل روشن و برچسب مشخص.",
        "🎁",
        listOf(Color(0xFF10132D), Color(0xFF36DDEB))
    ),
    HomeBanner(
        "۲۰۰ ابزار دم دست توست",
        "از یادداشت و تقویم تا ابزار عکس و سند؛ برای باز کردنشان آیکون قرمز پایین را بزن.",
        "🧰",
        listOf(Color(0xFF21163F), Color(0xFF6931CB))
    ),
    HomeBanner(
        "باشگاه مشتریان محله‌ات",
        "مغازه‌های همسایه را دنبال کن و ظرفیت خالی و تخفیف‌هایشان را زودتر ببین.",
        "🏘️",
        listOf(Color(0xFF10132D), Color(0xFF9364F5))
    )
)

class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_TOOLS = "extra_open_tools"
        const val EXTRA_INITIAL_TOOL_ID = "extra_initial_tool_id"
    }

    private val externalOpenTools = mutableStateOf(false)
    private val externalInitialToolId = mutableStateOf<String?>(null)

    private fun consumeToolIntent(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_TOOLS, false) == true) {
            externalInitialToolId.value = intent.getStringExtra(EXTRA_INITIAL_TOOL_ID)
            externalOpenTools.value = true
            intent.removeExtra(EXTRA_OPEN_TOOLS)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeToolIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        consumeToolIntent(intent)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassTheme {
            val roomStore = remember { RoomDataStore.fromContext(this@MainActivity) }
            var roomState by remember { mutableStateOf(LocalRoomStateStore.load(this@MainActivity)) }
            var lifeEntries by remember { mutableStateOf(roomStore.entries(AppRoom.LIFE)) }
            var businessEntries by remember { mutableStateOf(roomStore.entries(AppRoom.BUSINESS)) }
            var showActivateDialog by remember { mutableStateOf(false) }
            var showBusinessNotice by remember { mutableStateOf(false) }
            var dontShowNoticeAgain by remember { mutableStateOf(false) }
            var showTools by rememberSaveable { mutableStateOf(false) }
            var homeResetKey by rememberSaveable { mutableStateOf(0) }
            var initialToolId by rememberSaveable { mutableStateOf<String?>(null) }
            LaunchedEffect(externalOpenTools.value, externalInitialToolId.value) {
                if (externalOpenTools.value) {
                    initialToolId = externalInitialToolId.value
                    showTools = true
                    externalOpenTools.value = false
                }
            }
            var showBaiosPanel by rememberSaveable { mutableStateOf(false) }
            var auroraMenuOpen by rememberSaveable { mutableStateOf(false) }
            val auroraNight by AuroraAppearance.observeNight()

            fun updateRoomState(next: RoomState) {
                roomState = next
                LocalRoomStateStore.save(this@MainActivity, next)
            }

            fun requestSwitchRoom(target: AppRoom) {
                val (next, shouldShowNotice) = AppRoomOps.switchTo(roomState, target)
                updateRoomState(next)
                if (shouldShowNotice) {
                    dontShowNoticeAgain = false
                    showBusinessNotice = true
                }
            }

            BackHandler(enabled = showTools) { showTools = false }
            val businessActive = !showTools && roomState.businessActivated &&
                roomState.activeRoom == AppRoom.BUSINESS
            Box(
                Modifier.fillMaxSize().background(Nava.Background)
            ) {
                // Shared Aurora appearance is applied by the existing screen shells.
                AuroraBackdrop(night = auroraNight)
                Column(Modifier.fillMaxSize().then(if (auroraMenuOpen) Modifier.blur(18.dp) else Modifier)) {
                    Box(Modifier.weight(1f).fillMaxWidth()) {
                        if (showTools) {
                            ToolboxRoute(initialToolId = initialToolId)
                        } else {
                            HomeScreen(
                                homeResetKey = homeResetKey,
                                roomState = roomState,
                                onOpenAurora = { auroraMenuOpen = true },
                                lifeEntries = lifeEntries,
                                businessEntries = businessEntries,
                                onOpenTools = { showTools = true },
                                onOpenTool = { toolId ->
                                    initialToolId = toolId
                                    showTools = true
                                },
                                onRequestActivateBusiness = { showActivateDialog = true },
                                onSwitchRoom = { target -> requestSwitchRoom(target) },
                                onRoomChanged = { next -> updateRoomState(next) },
                                onAddRoomEntry = { room, text ->
                                    if (roomStore.addEntry(room, text) != null) {
                                        if (room == AppRoom.LIFE) {
                                            lifeEntries = roomStore.entries(AppRoom.LIFE)
                                        } else {
                                            businessEntries = roomStore.entries(AppRoom.BUSINESS)
                                        }
                                    }
                                },
                                onClearRoomEntries = { room ->
                                    roomStore.clear(room)
                                    if (room == AppRoom.LIFE) {
                                        lifeEntries = emptyList()
                                    } else {
                                        businessEntries = emptyList()
                                    }
                                },
                                onOpenReminders = { room ->
                                    startActivity(
                                        Intent(this@MainActivity, RoomRemindersActivity::class.java)
                                            .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
                                    )
                                },
                                onOpenCalendar = { room ->
                                    startActivity(
                                        Intent(this@MainActivity, RoomCalendarActivity::class.java)
                                            .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
                                    )
                                },
                                onOpenSecondMemory = { room ->
                                    startActivity(
                                        Intent(this@MainActivity, SecondMemoryActivity::class.java)
                                            .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id)
                                    )
                                },
                                open = { cls -> startActivity(Intent(this@MainActivity, cls)) }
                            )
                        }
                    }
                    BottomNav(
                        showTools = showTools,
                        businessActive = businessActive,
                        onHome = { showTools = false; homeResetKey++ },
                        onAssistant = {
                            startActivity(Intent(this@MainActivity, VoiceActivity::class.java))
                        },
                        onProgram = {
                            val room = if (roomState.businessActivated &&
                                roomState.activeRoom == AppRoom.BUSINESS
                            ) AppRoom.BUSINESS else AppRoom.LIFE
                            startActivity(
                                Intent(this@MainActivity, RoomCalendarActivity::class.java)
                                    .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
                                    .putExtra(RoomCalendarActivity.EXTRA_PROGRAM, true)
                            )
                        },
                        onTools = { showTools = true },
                        onBaios = { startActivity(Intent(this@MainActivity, BaiosPageActivity::class.java)) },
                        onFuture = { startActivity(Intent(this@MainActivity, FutureCapabilitiesActivity::class.java)) }
                    )
                }
            }

            if (showBaiosPanel) {
                // BAIOS panel: existing sections keep their destinations and
                // graphics; capabilities not launched yet stay visible, off.
                AlertDialog(
                    onDismissRequest = { showBaiosPanel = false },
                    title = { Text("بایوس") },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            baiosPanelItems().forEach { item ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (item.enabled) Nava.SurfaceContainer
                                            else Nava.SurfaceContainer.copy(alpha = 0.45f)
                                        )
                                        .semantics {
                                            contentDescription = item.title
                                            role = Role.Button
                                        }
                                        .clickable(enabled = item.enabled) {
                                            showBaiosPanel = false
                                            when (item.id) {
                                                "modules" -> startActivity(
                                                    Intent(this@MainActivity, ModulesActivity::class.java)
                                                )
                                                "neighborhood" -> startActivity(
                                                    Intent(this@MainActivity, NeighborhoodActivity::class.java)
                                                )
                                                "wallet" -> startActivity(
                                                    Intent(this@MainActivity, WalletActivity::class.java)
                                                )
                                                "groupbuy" -> startActivity(
                                                    Intent(this@MainActivity, GroupBuyActivity::class.java)
                                                )
                                                "reviews" -> startActivity(
                                                    Intent(this@MainActivity, ShopReviewsActivity::class.java)
                                                )
                                            }
                                        }
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        item.title,
                                        fontSize = 15.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (item.enabled) Nava.OnSurface
                                        else Nava.OnSurfaceVariant
                                    )
                                    if (!item.enabled) {
                                        Text(
                                            "به‌زودی",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Nava.Primary
                                        )
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = { showBaiosPanel = false }) {
                            Text("بستن")
                        }
                    }
                )
            }

            if (auroraMenuOpen) {
                val room = if (roomState.businessActivated && roomState.activeRoom == AppRoom.BUSINESS) AppRoom.BUSINESS else AppRoom.LIFE
                AuroraGlassMenu(
                    items = auroraMenuItems(roomState.businessActivated),
                    selectedId = if (showTools) "tools" else "home",
                    roomTitle = room.titleFa, night = auroraNight,
                    onNightChange = { AuroraAppearance.setNight(this@MainActivity, it) },
                    onDismiss = { auroraMenuOpen = false },
                    onSelect = { id ->
                        auroraMenuOpen = false
                        when (id) {
                            "home" -> { showTools = false; homeResetKey++ }
                            "tools" -> showTools = true
                            "voice" -> startActivity(Intent(this@MainActivity, VoiceActivity::class.java))
                            "neighborhood" -> startActivity(Intent(this@MainActivity, NeighborhoodActivity::class.java))
                            "wallet" -> startActivity(Intent(this@MainActivity, WalletActivity::class.java))
                            "orbit" -> startActivity(Intent(this@MainActivity, LifeOrbitActivity::class.java))
                            "cafe" -> startActivity(Intent(this@MainActivity, CafeMenuActivity::class.java))
                            "reminders" -> startActivity(Intent(this@MainActivity, RoomRemindersActivity::class.java).putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id))
                            "calendar" -> startActivity(Intent(this@MainActivity, RoomCalendarActivity::class.java).putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id))
                            "memory" -> startActivity(Intent(this@MainActivity, SecondMemoryActivity::class.java).putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id))
                            "life" -> { showTools = false; requestSwitchRoom(AppRoom.LIFE) }
                            "business" -> if (roomState.businessActivated) { showTools = false; requestSwitchRoom(AppRoom.BUSINESS) }
                        }
                    }
                )
            }

            if (showActivateDialog) {
                AlertDialog(
                    onDismissRequest = { showActivateDialog = false },
                    title = { Text("فعال‌سازی کسب‌وکار هوشمند") },
                    text = {
                        Text(
                            "می‌خواهید بخش «کسب‌وکار هوشمند» در همین برنامه فعال شود؟\n\n" +
                                "اطلاعات این بخش جدا از «زندگی هوشمند» نگهداری می‌شود و نیازی به رمز جداگانه نیست."
                        )
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                showActivateDialog = false
                                val activated = AppRoomOps.activateBusiness(roomState)
                                val (switched, shouldShowNotice) = AppRoomOps.switchTo(activated, AppRoom.BUSINESS)
                                updateRoomState(switched)
                                if (shouldShowNotice) {
                                    dontShowNoticeAgain = false
                                    showBusinessNotice = true
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer)
                        ) {
                            Text("فعال‌سازی و ورود", color = Nava.OnPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showActivateDialog = false }) {
                            Text("انصراف")
                        }
                    }
                )
            }

            if (showBusinessNotice) {
                AlertDialog(
                    onDismissRequest = {
                        updateRoomState(AppRoomOps.acknowledgeBusinessNotice(roomState, dontShowNoticeAgain))
                        showBusinessNotice = false
                    },
                    title = { Text(AppRoom.BUSINESS.titleFa) },
                    text = {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text(
                                ROOM_BUSINESS_ENTRY_MESSAGE,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Medium,
                                color = Nava.OnSurface
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { dontShowNoticeAgain = !dontShowNoticeAgain }
                                    .padding(vertical = 4.dp)
                            ) {
                                Checkbox(
                                    checked = dontShowNoticeAgain,
                                    onCheckedChange = { dontShowNoticeAgain = it }
                                )
                                Text(ROOM_DONT_SHOW_AGAIN_LABEL, fontSize = 14.sp)
                            }
                        }
                    },
                    confirmButton = {
                        Button(
                            onClick = {
                                updateRoomState(AppRoomOps.acknowledgeBusinessNotice(roomState, dontShowNoticeAgain))
                                showBusinessNotice = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer)
                        ) {
                            Text("متوجه شدم", color = Nava.OnPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                    }
                )
            }
            }
        }
    }
}

@Composable
private fun HomeScreen(
    homeResetKey: Int = 0,
    roomState: RoomState,
    onOpenAurora: () -> Unit,
    lifeEntries: List<RoomEntry>,
    businessEntries: List<RoomEntry>,
    onOpenTools: () -> Unit,
    onOpenTool: (String) -> Unit = {},
    onRequestActivateBusiness: () -> Unit,
    onSwitchRoom: (AppRoom) -> Unit,
    onRoomChanged: (RoomState) -> Unit = {},
    onAddRoomEntry: (AppRoom, String) -> Unit,
    onClearRoomEntries: (AppRoom) -> Unit,
    onOpenReminders: (AppRoom) -> Unit,
    onOpenCalendar: (AppRoom) -> Unit,
    onOpenSecondMemory: (AppRoom) -> Unit,
    open: (Class<*>) -> Unit
) {
    val homeScrollState = androidx.compose.runtime.key(homeResetKey) { rememberScrollState() }
    Column(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .verticalScroll(homeScrollState)
            .padding(horizontal = 16.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Home is the approved orbit/tiles layout itself (rosa, 2026-12-30):
        // شخصی/کسب‌وکار toggle on top, منظومه/کاشی‌ها below, graphics,
        // colours and icons exactly as approved. The old «دنیای زندگی من»
        // entry card and the banners are gone; every capability below and
        // in the orbit stays reachable, and the six-icon bottom navigation
        // (with «قابلیت‌های آتی») is unchanged.
        val homeContext = LocalContext.current
        var shortcutIds by remember { mutableStateOf(HomeShortcutsModel.load(homeContext)) }
        var showManageShortcutsDialog by remember { mutableStateOf(false) }

        fun toggleShortcut(id: String) {
            val next = HomeShortcutsModel.toggle(shortcutIds, id)
            shortcutIds = next
            HomeShortcutsModel.save(homeContext, next)
        }

        fun openHomeShortcut(shortcut: HomeShortcut) {
            val cls = baiosActionClass(shortcut.action)
            if (cls != null) {
                val intent = Intent(homeContext, cls)
                if (shortcut.action == "second_memory") {
                    intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                } else if (shortcut.action == "global_search") {
                    intent.putExtra(GlobalSearchActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                } else if (shortcut.action == "smart_reminder" || shortcut.action == "jalali_calendar") {
                    intent.putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                }
                homeContext.startActivity(intent)
            }
        }

        val activeShortcuts = remember(shortcutIds) {
            shortcutIds.mapNotNull { HomeShortcutsModel.getShortcutById(it) }
        }

        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                AppVersion.label(homeContext),
                fontSize = 11.sp,
                color = Nava.OnSurfaceVariant,
                modifier = Modifier.testTag("home-app-version")
            )
            AuroraMenuTrigger(onOpenAurora)
        }
        androidx.compose.runtime.key(homeResetKey) {
        LifeOrbitScreen(
            context = homeContext,
            startPage = ir.baios.toolbox.lifeorbit.OrbitPage.HOME,
            onOpenRoute = { route, room -> openLifeRoute(homeContext, route, room) },
            onHome = {},
            onVoice = { open(VoiceActivity::class.java) },
            embeddedHome = true,
            externalRoomState = roomState,
            onRoomChanged = onRoomChanged,
            onRequestActivateBusiness = onRequestActivateBusiness
        )
        }

        HomeQuickSearchSection(
            tools = remember { toolboxCatalogDescriptors() },
            baiosCategories = remember { baiosCatalog() },
            onOpenResult = { result ->
                when (result.type) {
                    QuickSearchTargetType.TOOL -> {
                        onOpenTool(result.actionOrToolId)
                    }
                    QuickSearchTargetType.CAPABILITY,
                    QuickSearchTargetType.SECTION -> {
                        val action = result.actionOrToolId
                        val cls = baiosActionClass(action)
                        if (cls != null) {
                            val intent = Intent(homeContext, cls)
                            val room = if (roomState.businessActivated && roomState.activeRoom == AppRoom.BUSINESS) {
                                AppRoom.BUSINESS
                            } else {
                                AppRoom.LIFE
                            }
                            when (action) {
                                "second_memory" -> intent.putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id)
                                "smart_reminder" -> intent.putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
                                "jalali_calendar" -> intent.putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
                                "global_search" -> intent.putExtra(GlobalSearchActivity.EXTRA_ROOM_ID, room.id)
                            }
                            homeContext.startActivity(intent)
                        }
                    }
                }
            }
        )

        // بخش «پیشنهاد امروز محله»: تفکیک پیشنهادهای نمونه محله بر اساس شخصی یا کسب‌وکار
        NeighborhoodTodayOfferCard(
            currentRoom = if (roomState.businessActivated && roomState.activeRoom == AppRoom.BUSINESS) {
                AppRoom.BUSINESS
            } else {
                AppRoom.LIFE
            }
        )

        if (roomState.activeRoom == AppRoom.BUSINESS && roomState.businessActivated) {
            BusinessRoomContent(
                entries = businessEntries,
                onBackToLife = { onSwitchRoom(AppRoom.LIFE) },
                onAddEntry = { text -> onAddRoomEntry(AppRoom.BUSINESS, text) },
                onClearEntries = { onClearRoomEntries(AppRoom.BUSINESS) },
                onOpenReminders = { onOpenReminders(AppRoom.BUSINESS) },
                onOpenCalendar = { onOpenCalendar(AppRoom.BUSINESS) },
                onOpenSecondMemory = { onOpenSecondMemory(AppRoom.BUSINESS) },
                open = open
            )
        } else {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                QuickTool("🔦", "چراغ‌قوه", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
                QuickTool("🕰️", "ساعت", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
                QuickTool("🔋", "باتری", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
                QuickTool("📳", "ویبره", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
            }

            // بخش «میانبرهای صفحه خانه»: قابلیت‌های پرکاربرد روی همان گوشی
            HomeShortcutsSection(
                shortcuts = activeShortcuts,
                onOpenShortcut = { shortcut -> openHomeShortcut(shortcut) },
                onManageClick = { showManageShortcutsDialog = true }
            )

            if (showManageShortcutsDialog) {
                HomeShortcutsDialog(
                    selectedIds = shortcutIds,
                    onToggle = { id -> toggleShortcut(id) },
                    onDismiss = { showManageShortcutsDialog = false }
                )
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "امروز برای تو",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.OnSurface,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    "همه ابزارها ←",
                    fontSize = 13.sp,
                    color = Nava.PrimaryContainer,
                    modifier = Modifier.clickable { onOpenTools() }
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeCard(
                        "🌅", "امروزم را بچین", "سه کار مهم امروز، ساده و روشن",
                        listOf(Color(0xFFFFF3CF), Color(0xFFFFE2A1)), Modifier.weight(1f)
                    ) { open(PlanMyDayActivity::class.java) }
                    HomeCard(
                        "👛", "کیف عضویت", "مغازه‌های محله و پیشنهادهای ذخیره‌شده",
                        listOf(Color(0xFFDFF3FF), Color(0xFFBFE6FF)), Modifier.weight(1f)
                    ) { open(WalletActivity::class.java) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    HomeCard(
                        "🎟️", "ظرفیت خالی امروز", "فرصت‌های نزدیک، بدون مزاحمت",
                        listOf(Color(0xFFFFE3EC), Color(0xFFFFC9DA)), Modifier.weight(1f)
                    ) { open(OpenSlotsTodayActivity::class.java) }
                    HomeCard(
                        "🌿", "هفته من", "علاقه‌ها و انتخاب‌های خودت",
                        listOf(Color(0xFFE5DCFF), Color(0xFFCFC0FF)), Modifier.weight(1f)
                    ) { open(MyWeekActivity::class.java) }
                }
            }
            // The remaining sections stay reachable, as small colourful chips.
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionChip("🧩 انتخاب بخش‌ها", Modifier.weight(1f)) { open(ModulesActivity::class.java) }
                    SectionChip("محله من", Modifier.weight(1f)) { open(NeighborhoodActivity::class.java) }
                    SectionChip("اعلام نیاز", Modifier.weight(1f)) { open(NeedsActivity::class.java) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionChip("خرید گروهی", Modifier.weight(1f)) { open(GroupBuyActivity::class.java) }
                    SectionChip("امتیاز و نظر مغازه", Modifier.weight(1f)) { open(ShopReviewsActivity::class.java) }
                    SectionChip("🎙 فرمان صوتی", Modifier.weight(1f)) { open(VoiceActivity::class.java) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionChip("☕ منوی سه‌بعدی کافه", Modifier.weight(1f)) { open(CafeMenuActivity::class.java) }
                    SectionChip("🔍 جستجوی سراسری", Modifier.weight(1f)) {
                        homeContext.startActivity(
                            Intent(homeContext, GlobalSearchActivity::class.java)
                                .putExtra(GlobalSearchActivity.EXTRA_ROOM_ID, AppRoom.LIFE.id)
                        )
                    }
                    SectionChip("🌿 حالت ساده", Modifier.weight(1f)) { open(SimpleModeActivity::class.java) }
                    SectionChip("🧭 آموزش شروع کار", Modifier.weight(1f)) { open(OnboardingTourActivity::class.java) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionChip("⭐ علاقه‌مندی‌ها", Modifier.weight(1f)) { open(FavoritesActivity::class.java) }
                }
            }

            RoomNotesCard(
                room = AppRoom.LIFE,
                entries = lifeEntries,
                placeholder = "یک یادداشت برای زندگی هوشمند بنویس...",
                onAdd = { text -> onAddRoomEntry(AppRoom.LIFE, text) },
                onClear = { onClearRoomEntries(AppRoom.LIFE) },
                onOpenReminders = { onOpenReminders(AppRoom.LIFE) },
                onOpenCalendar = { onOpenCalendar(AppRoom.LIFE) },
                onOpenSecondMemory = { onOpenSecondMemory(AppRoom.LIFE) },
                navaShell = true
            )

            if (!roomState.businessActivated) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = Nava.SurfaceContainer.copy(alpha = 0.65f),
                    border = BorderStroke(1.dp, Nava.GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("activate-business-card")
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "کسب‌وکار هوشمند",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        Text(
                            "اگر مغازه یا کار خودت را داری، می‌توانی فضای جداگانه کسب‌وکار را همین‌جا فعال کنی.",
                            fontSize = 12.sp,
                            color = Nava.OnSurfaceVariant,
                            lineHeight = 20.sp
                        )
                        Button(
                            onClick = onRequestActivateBusiness,
                            colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                "درخواست فعال‌سازی کسب‌وکار هوشمند",
                                color = Nava.OnPrimaryContainer, fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(56.dp))
    }
}

@Composable
private fun RoomSwitcher(activeRoom: AppRoom, businessActive: Boolean, onSelect: (AppRoom) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .navaGlass(18)
            .padding(4.dp)
            .testTag("room-switcher"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        AppRoom.entries.forEach { room ->
            val selected = activeRoom == room
            Box(
                Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (selected) Nava.PrimaryContainer else Color.Transparent
                    )
                    .semantics {
                        contentDescription = room.titleFa
                        role = Role.Tab
                        this.selected = selected
                    }
                    .clickable { onSelect(room) }
                    .testTag("room-tab-${room.id}"),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    room.titleFa,
                    fontSize = 13.sp,
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                    color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BusinessRoomContent(
    entries: List<RoomEntry>,
    onBackToLife: () -> Unit,
    onAddEntry: (String) -> Unit,
    onClearEntries: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSecondMemory: () -> Unit,
    open: (Class<*>) -> Unit
) {
    val context = LocalContext.current
    // Glass + neumorphism shell (rosa's prompt, batch three 2026-12-26)
    // mounted on the existing logic: every button, note save and page
    // switch keeps its previous connection; phosphor lime is reserved
    // for the voice tile, active states and the primary save action.
    Column(verticalArrangement = Arrangement.spacedBy(16.dp), modifier = Modifier.testTag("business-room-content")) {
        // Hero banner: smoky-plum glass panel with a phosphor-lime badge.
        Box(
            Modifier
                .fillMaxWidth()
                .navaGlass(24, alpha = 0.72f)
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Nava.PrimaryContainer.copy(alpha = 0.18f)
                ) {
                    Text(
                        AppRoom.BUSINESS.titleFa,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
                Text(
                    "فضای ساده مدیریت کار و مشتری",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = Nava.OnSurface,
                    lineHeight = 32.sp
                )
                Text(
                    "یادداشت‌ها و کارهای این بخش به‌صورت جداگانه و با برچسب «کسب‌وکار هوشمند» روی همین گوشی نگهداری می‌شوند.",
                    fontSize = 13.sp,
                    color = Nava.OnSurfaceVariant,
                    lineHeight = 23.sp
                )
            }
        }

        // Quick access 2x2 tiles, same order and destinations as the shell.
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "⭐", "امتیاز و نظر مغازه", alert = false, modifier = Modifier.weight(1f)
                ) { open(ShopReviewsActivity::class.java) }
                BusinessQuickTile(
                    "🎟️", "ظرفیت خالی امروز", alert = true, modifier = Modifier.weight(1f)
                ) { open(OpenSlotsTodayActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "🎙", "فرمان صوتی", alert = false, modifier = Modifier.weight(1f)
                ) { open(VoiceActivity::class.java) }
                BusinessQuickTile(
                    "🧩", "انتخاب بخش‌ها", alert = false, modifier = Modifier.weight(1f)
                ) { open(ModulesActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "🏪", "حالت مغازه و گزارش پایان روز", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.shopmode.ShopModeActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "🧾", "رسید واریز با تأیید مالک", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.deposit.DepositReceiptActivity::class.java) }
                BusinessQuickTile(
                    "🎁", "باشگاه مشتریان", alert = false, modifier = Modifier.weight(1f)
                ) {
                    context.startActivity(
                        Intent(context, ir.baios.toolbox.club.CustomerClubActivity::class.java)
                            .putExtra(ir.baios.toolbox.club.CustomerClubActivity.EXTRA_ROOM_ID, AppRoom.BUSINESS.id)
                    )
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "✅", "چک‌لیست نمونه و پل باشگاه", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.clubbridge.ClubChecklistActivity::class.java) }
                BusinessQuickTile(
                    "🔁", "پیگیری مشتری برگشتی", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.returning.ReturningCustomersActivity::class.java) }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                BusinessQuickTile(
                    "🛍", "ویترین‌ساز هوشمند", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.storefront.SmartStorefrontActivity::class.java) }
                BusinessQuickTile(
                    "🧪", "آزمایشگاه فروش هفت‌روزه", alert = false, modifier = Modifier.weight(1f)
                ) { open(ir.baios.toolbox.saleslab.SalesLabActivity::class.java) }
            }
        }

        RoomNotesCard(
            room = AppRoom.BUSINESS,
            entries = entries,
            placeholder = "یک یادداشت کاری برای کسب‌وکار هوشمند بنویس...",
            onAdd = onAddEntry,
            onClear = onClearEntries,
            onOpenReminders = onOpenReminders,
            onOpenCalendar = onOpenCalendar,
            onOpenSecondMemory = onOpenSecondMemory,
            navaShell = true,
            multiline = true
        )

        OutlinedButton(
            onClick = onBackToLife,
            border = BorderStroke(1.dp, Nava.GlassBorder),
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth().height(50.dp)
        ) {
            Text("بازگشت به زندگی هوشمند", color = Nava.OnSurface, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun BusinessQuickTile(
    emoji: String,
    title: String,
    alert: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Row(
        modifier
            .height(64.dp)
            .navaRaised(18)
            .semantics { contentDescription = title; role = Role.Button }
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(
                    when {
                        alert -> Color(0xFFEF4444).copy(alpha = 0.16f)
                        title == "فرمان صوتی" -> Nava.PrimaryContainer.copy(alpha = 0.28f)
                        else -> Nava.SurfaceHigh.copy(alpha = 0.70f)
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 17.sp)
        }
        Text(
            title,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = Nava.OnSurface,
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun RoomNotesCard(
    room: AppRoom,
    entries: List<RoomEntry>,
    placeholder: String,
    onAdd: (String) -> Unit,
    onClear: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenSecondMemory: () -> Unit,
    darkShell: Boolean = false,
    navaShell: Boolean = false,
    multiline: Boolean = false
) {
    var draft by remember(room) { mutableStateOf("") }
    // Colours only: the note logic, saving and destinations are unchanged.
    val cardColor = when {
        darkShell -> Color(0xFF0F172A)
        navaShell -> Nava.SurfaceContainer.copy(alpha = 0.65f)
        else -> Color.White
    }
    val titleColor = when {
        darkShell -> Color.White
        navaShell -> Nava.OnSurface
        else -> Color(0xFF17352A)
    }
    val mutedColor = when {
        darkShell -> Color(0xFF94A3B8)
        navaShell -> Nava.OnSurfaceVariant
        else -> Color(0xFF5C6B63)
    }
    val accentColor = when {
        darkShell -> Color(0xFF0D9488)
        navaShell -> Nava.PrimaryContainer
        else -> Color(0xFF0B3D2E)
    }
    val accentText = if (navaShell) Nava.OnPrimaryContainer else Color.White
    val outlineColor = when {
        darkShell -> Color(0xFF475569)
        navaShell -> Nava.GlassBorder
        else -> Color(0xFF0B3D2E).copy(alpha = 0.5f)
    }
    val outlineText = when {
        darkShell -> Color(0xFFE2E8F0)
        navaShell -> Nava.OnSurface
        else -> Color(0xFF0B3D2E)
    }
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = cardColor,
        shadowElevation = 6.dp,
        border = BorderStroke(
            1.dp,
            when {
                darkShell -> Color(0xFF14B8A6).copy(alpha = 0.40f)
                navaShell -> Nava.GlassBorder
                else -> Color(0xFF0B3D2E).copy(alpha = 0.10f)
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "یادداشت‌های ${room.titleFa}",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor
                )
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = when {
                        darkShell -> Color(0xFF14B8A6).copy(alpha = 0.18f)
                        navaShell -> Nava.PrimaryContainer.copy(alpha = 0.18f)
                        room == AppRoom.LIFE -> Color(0xFFE1F3EC)
                        else -> Color(0xFFFFF2CC)
                    }
                ) {
                    Text(
                        room.titleFa,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            darkShell -> Color(0xFF2DD4BF)
                            navaShell -> Nava.Primary
                            room == AppRoom.LIFE -> Color(0xFF0E5C46)
                            else -> Color(0xFF6B5000)
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text(placeholder, fontSize = 12.sp, color = mutedColor) },
                singleLine = !(darkShell || multiline),
                minLines = if (darkShell || multiline) 3 else 1,
                colors = if (navaShell) OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Nava.OnSurface,
                    unfocusedTextColor = Nava.OnSurface,
                    focusedBorderColor = Nava.PrimaryContainer,
                    unfocusedBorderColor = Nava.GlassBorder,
                    focusedContainerColor = Nava.SurfaceLowest.copy(alpha = 0.72f),
                    unfocusedContainerColor = Nava.SurfaceLowest.copy(alpha = 0.72f),
                    cursorColor = Nava.PrimaryContainer
                ) else OutlinedTextFieldDefaults.colors(),
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        onAdd(draft)
                        draft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = accentColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Text("ذخیره در همین بخش", color = accentText, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            if (entries.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClear,
                    border = BorderStroke(1.dp, Color(0xFFEF4444).copy(alpha = 0.65f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("پاک کردن یادداشت‌ها", color = Color(0xFFEF4444), fontSize = 12.sp)
                }
            }
            if (entries.isEmpty()) {
                Text(
                    "هنوز یادداشتی در «${room.titleFa}» ثبت نشده است.",
                    fontSize = 12.sp,
                    color = mutedColor,
                    textAlign = if (darkShell || multiline) TextAlign.Center else TextAlign.Start,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                entries.forEach { entry ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = when {
                                darkShell -> Color(0xFF1E293B)
                                navaShell -> Nava.SurfaceHigh.copy(alpha = 0.70f)
                                else -> Color(0xFFF4F1E6)
                            },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                entry.text,
                                fontSize = 13.sp,
                                color = titleColor,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                entry.roomLabel,
                                fontSize = 10.sp,
                                color = when {
                                    darkShell -> Color(0xFF2DD4BF)
                                    navaShell -> Nava.Primary
                                    else -> Color(0xFF0E5C46)
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedButton(
                    onClick = onOpenCalendar,
                    border = BorderStroke(1.dp, outlineColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(
                        "تقویم شمسی",
                        color = outlineText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = onOpenReminders,
                    border = BorderStroke(1.dp, outlineColor),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text(
                        "یادآور شمسی",
                        color = outlineText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            OutlinedButton(
                onClick = onOpenSecondMemory,
                border = BorderStroke(1.dp, outlineColor),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text(
                    "حافظه دوم",
                    color = outlineText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun BannerCarousel() {
    val pagerState = rememberPagerState(pageCount = { homeBanners.size })
    val scope = rememberCoroutineScope()
    var paused by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(pagerState.currentPage, paused) {
        if (paused) return@LaunchedEffect
        delay(3500)
        val next = nextBannerIndex(pagerState.currentPage, homeBanners.size)
        pagerState.animateScrollToPage(next)
    }
    Box(Modifier.fillMaxWidth().testTag("home-banners")) {
        HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth()) { page ->
            val banner = homeBanners[page]
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(190.dp)
                    .shadow(14.dp, RoundedCornerShape(30.dp))
                    .clip(RoundedCornerShape(30.dp))
                    .background(Brush.linearGradient(banner.colors))
                    .border(1.dp, Nava.GlassBorder, RoundedCornerShape(30.dp))
                    .padding(22.dp)
            ) {
                Column(Modifier.fillMaxWidth(0.78f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        banner.title,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        lineHeight = 34.sp
                    )
                    Text(banner.body, fontSize = 14.sp, color = Color.White, lineHeight = 28.sp)
                }
                Text(
                    banner.emoji,
                    fontSize = 64.sp,
                    modifier = Modifier.align(Alignment.BottomEnd)
                )
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 12.dp, bottom = 8.dp)
                .size(48.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.25f))
                .semantics {
                    contentDescription = if (paused) "پخش خودکار بنرها" else "توقف ورق خوردن بنرها"
                    role = Role.Button
                }
                .clickable { paused = !paused }
                .testTag("banner-pause"),
            contentAlignment = Alignment.Center
        ) {
            Text(if (paused) "▶" else "⏸", fontSize = 18.sp, color = Color.White)
        }
        Row(
            Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            homeBanners.indices.forEach { index ->
                val selected = pagerState.currentPage == index
                Box(
                    Modifier
                        .size(48.dp)
                        .semantics {
                            contentDescription = "بنر ${index + 1} از ${homeBanners.size}"
                            role = Role.Button
                            this.selected = selected
                        }
                        .clickable { scope.launch { pagerState.animateScrollToPage(index) } },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .height(8.dp)
                            .width(if (selected) 22.dp else 8.dp)
                            .clip(RoundedCornerShape(99.dp))
                            .background(if (selected) Color(0xFFFFD873) else Color.White.copy(alpha = 0.4f))
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickTool(emoji: String, label: String, modifier: Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .navaRaised(22)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable { onClick() }
            .padding(vertical = 13.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape).background(Nava.PrimaryContainer.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center
        ) {
            Text(emoji, fontSize = 24.sp)
        }
        Text(label, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
    }
}

@Composable
private fun HomeCard(
    emoji: String,
    title: String,
    body: String,
    colors: List<Color>,
    modifier: Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier
            .height(148.dp)
            .navaRaised(26)
            .semantics { contentDescription = title; role = Role.Button }
            .clickable { onClick() }
            .padding(17.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            Modifier.size(48.dp).clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.first().copy(alpha = 0.35f), Nava.SurfaceLowest.copy(alpha = 0.85f))))
                .border(1.dp, Nava.GlassBorder, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            val art = when {
                title.contains("زندگی") -> AuroraArt.NAVA
                title.contains("محله") -> AuroraArt.HOME
                title.contains("کیف") -> AuroraArt.WALLET
                title.contains("ابزار") -> AuroraArt.TOOLBOX
                title.contains("امروز") || title.contains("برنامه") -> AuroraArt.CHECKLIST
                else -> null
            }
            if (art != null) AuroraIllustration(art, Modifier.size(44.dp))
            else Text(emoji, fontSize = 26.sp)
        }
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
        Text(body, fontSize = 12.sp, color = Nava.OnSurfaceVariant, lineHeight = 20.sp)
    }
}

@Composable
private fun SectionChip(label: String, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier
            .height(52.dp)
            .navaGlass(99)
            .semantics { contentDescription = label; role = Role.Button }
            .clickable { onClick() }
            .padding(horizontal = 6.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            fontSize = if (label.length > 8) 10.sp else 12.sp,
            maxLines = 1,
            fontWeight = FontWeight.Bold,
            color = Nava.Primary,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun BottomNav(
    showTools: Boolean,
    businessActive: Boolean,
    onHome: () -> Unit,
    onAssistant: () -> Unit,
    onProgram: () -> Unit,
    onTools: () -> Unit,
    onBaios: () -> Unit,
    onFuture: () -> Unit
) {
    var selectedNav by remember(showTools) {
        mutableStateOf(if (showTools) "جعبه ابزار" else "خانه")
    }
    // Rosa's order (2026-12-28), first on the right: خانه، دستیار، برنامه
    // with the golden bell in the middle, جعبه ابزار، بایوس. The row is
    // laid out LTR so the visual order is fixed on every phone; icons,
    // colours and the glass panel are the installed ones, unchanged.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
                .navaGlass(28, alpha = 0.75f)
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NavItem(
                "✨", "قابلیت‌های آتی", selected = selectedNav == "قابلیت‌های آتی",
                modifier = Modifier.weight(1f), testTag = "nav-future",
                onClick = { selectedNav = "قابلیت‌های آتی"; onFuture() }
            )
            NavItem(
                "", "بایوس", selected = selectedNav == "بایوس", modifier = Modifier.weight(1f),
                testTag = "nav-baios", art = AuroraArt.NAVA,
                onClick = { selectedNav = "بایوس"; onBaios() }
            )
            NavItem(
                "🧰", "جعبه ابزار", selected = selectedNav == "جعبه ابزار",
                modifier = Modifier.weight(1f), testTag = "nav-toolbox", alertDot = true,
                selectedColor = Color(bottomPanelPaletteHex(showTools, businessActive)[2]),
                selectedTextColor = Nava.OnPrimaryContainer,
                onClick = { selectedNav = "جعبه ابزار"; onTools() }
            )
            NavItem(
                "🔔", "برنامه", selected = selectedNav == "برنامه", modifier = Modifier.weight(1f),
                testTag = "nav-program", goldenBell = true,
                onClick = { selectedNav = "برنامه"; onProgram() }
            )
            NavItem(
                "", "دستیار", selected = selectedNav == "دستیار", modifier = Modifier.weight(1f),
                testTag = "nav-assistant", art = AuroraArt.MIC,
                onClick = { selectedNav = "دستیار"; onAssistant() }
            )
            NavItem(
                "🏠", "خانه", selected = selectedNav == "خانه", modifier = Modifier.weight(1f),
                testTag = "nav-home",
                selectedColor = Color(bottomPanelPaletteHex(showTools, businessActive)[2]),
                selectedTextColor = Nava.OnPrimaryContainer,
                onClick = { selectedNav = "خانه"; onHome() }
            )
        }
    }
}
@Composable
private fun NavItem(
    emoji: String,
    label: String,
    selected: Boolean,
    modifier: Modifier,
    testTag: String? = null,
    alertDot: Boolean = false,
    selectedColor: Color = Nava.PrimaryContainer,
    selectedTextColor: Color = Color.White,
    walletIcon: Boolean = false,
    art: AuroraArt? = null,
    goldenBell: Boolean = false,
    onClick: () -> Unit
) {
    val glow by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = tween(420),
        label = "nav-glow"
    )
    Column(
        modifier
            .semantics {
                contentDescription = label
                role = Role.Tab
                this.selected = selected
            }
            .then(if (testTag != null) Modifier.testTag(testTag) else Modifier)
            .clip(RoundedCornerShape(18.dp))
            .background(selectedColor.copy(alpha = glow * 0.92f))
            .clickable { onClick() }
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        // All five navigation icons share one fixed box and one fixed
        // artwork size, aligned on the same baseline; the original shape,
        // colours and aspect ratio are untouched (no zoom, no crop).
        Box(
            Modifier.size(44.dp).offset(y = (-4 * glow).dp).scale(1f + 0.10f * glow),
            contentAlignment = Alignment.Center
        ) {
            val itemArt = art ?: when {
                walletIcon -> AuroraArt.WALLET
                label == "جعبه ابزار" -> AuroraArt.TOOLBOX
                label == "خانه" || label == "محله من" -> AuroraArt.HOME
                else -> null
            }
            when {
                goldenBell -> Box(
                    Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    Color(bottomPanelPaletteHex(false)[3]),
                                    Color(bottomPanelPaletteHex(false)[4])
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) { Text(emoji, fontSize = 22.sp, lineHeight = 22.sp) }
                itemArt != null -> AuroraIllustration(itemArt, Modifier.size(40.dp))
                else -> Text(emoji, fontSize = 30.sp, lineHeight = 30.sp)
            }
            if (alertDot) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 4.dp)
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFEF4444))
                )
            }
        }
        Text(
            label,
            fontSize = if (label.length > 8) 10.sp else 12.sp,
            maxLines = 1,
            fontWeight = if (selected || goldenBell) FontWeight.Bold else FontWeight.Normal,
            color = when {
                selected -> selectedTextColor
                goldenBell -> Color(bottomPanelPaletteHex(false)[3])
                else -> Color(0xFFC4C9AF)
            }
        )
    }
}

/** Clear borderless wallet: purple body, visible card and gold clasp. */
@Composable
private fun WalletNavIcon() {
    Canvas(Modifier.size(38.dp)) {
        val w = size.width
        val h = size.height
        // Card peeking from the top of the wallet.
        drawRoundRect(
            color = Color(0xFFF1CE74),
            topLeft = Offset(w * 0.18f, h * 0.08f),
            size = Size(w * 0.58f, h * 0.34f),
            cornerRadius = CornerRadius(w * 0.08f, w * 0.08f)
        )
        drawLine(
            color = Color(0xFF8966CC),
            start = Offset(w * 0.25f, h * 0.20f),
            end = Offset(w * 0.68f, h * 0.20f),
            strokeWidth = w * 0.045f
        )
        // Wallet body.
        drawRoundRect(
            brush = Brush.linearGradient(listOf(Color(0xFF8966CC), Color(0xFF543974))),
            topLeft = Offset(w * 0.06f, h * 0.28f),
            size = Size(w * 0.88f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f)
        )
        drawRoundRect(
            color = Color(0xFFC9BBD7),
            topLeft = Offset(w * 0.06f, h * 0.28f),
            size = Size(w * 0.88f, h * 0.60f),
            cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
            style = Stroke(width = w * 0.035f)
        )
        // Flap and gold clasp.
        drawRoundRect(
            color = Color(0xFF342648),
            topLeft = Offset(w * 0.58f, h * 0.45f),
            size = Size(w * 0.36f, h * 0.28f),
            cornerRadius = CornerRadius(w * 0.14f, w * 0.14f)
        )
        drawCircle(
            color = Color(0xFFF1CE74),
            radius = w * 0.075f,
            center = Offset(w * 0.76f, h * 0.59f)
        )
        drawCircle(
            color = Color(0xFF543974),
            radius = w * 0.032f,
            center = Offset(w * 0.76f, h * 0.59f)
        )
    }
}
