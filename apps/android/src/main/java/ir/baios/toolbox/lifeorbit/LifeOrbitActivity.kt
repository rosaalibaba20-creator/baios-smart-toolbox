package ir.baios.toolbox.lifeorbit

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.ui.auroraGlass

import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaInset
import ir.baios.toolbox.nava.navaRaised

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.runtime.DisposableEffect
import androidx.core.content.ContextCompat
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.material3.AlertDialog
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.MainActivity
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.calendar.JalaliMonthCalendar
import ir.baios.toolbox.deals.GroupBuyActivity
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.finance.FinanceBoxActivity
import ir.baios.toolbox.local.NeighborhoodActivity
import ir.baios.toolbox.local.WalletActivity
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.reviews.ShopReviewsActivity
import ir.baios.toolbox.roomcalendar.RoomCalendarActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.AppRoomOps
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.rooms.RoomState
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private val OrbitCard = AuroraPalette.ReadingPanel
private val OrbitTeal = AuroraPalette.ReadingRaised
private val OrbitGold = AuroraPalette.Gold
private val OrbitSoft = AuroraPalette.Text

/** Aurora Glass container colours, shared by orbit, tiles and layer two. */
internal fun subcategoryPaletteHex(fromOrbit: Boolean): Pair<Long, Long> =
    0xFF232044 to 0xFF13132E

internal enum class OrbitPage { HOME, MODULES, CALENDAR }

/**
 * «دنیای زندگی من» restored into the unified app, as rosa had it on her
 * phone: منظومه with the ten beautiful domain icons and the golden
 * voice assistant in the centre, کاشی‌ها, گزارش شبانه, دسترسی سریع,
 * ماژول‌ها (۱۳ فعال، ۱ به‌زودی), تقویم with اوقات شرعی همدان and
 * یادآورهای سالانه. Every entry opens a section that already exists;
 * nothing was removed to make room for this screen.
 */
internal fun openLifeRoute(context: android.content.Context, route: LifeRoute, room: AppRoom) {
    val intent = when (route) {
        LifeRoute.VOICE -> Intent(context, VoiceActivity::class.java)
        LifeRoute.REMINDERS -> Intent(context, RoomRemindersActivity::class.java)
            .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
        LifeRoute.CALENDAR -> Intent(context, RoomCalendarActivity::class.java)
            .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
        LifeRoute.PROGRAM -> Intent(context, RoomCalendarActivity::class.java)
            .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
            .putExtra(RoomCalendarActivity.EXTRA_PROGRAM, true)
        LifeRoute.SECOND_MEMORY -> Intent(context, SecondMemoryActivity::class.java)
            .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id)
        LifeRoute.PLAN_DAY -> Intent(context, PlanMyDayActivity::class.java)
        LifeRoute.MY_WEEK -> Intent(context, MyWeekActivity::class.java)
        LifeRoute.WALLET -> Intent(context, WalletActivity::class.java)
        LifeRoute.FINANCE -> Intent(context, FinanceBoxActivity::class.java)
        LifeRoute.NEIGHBORHOOD -> Intent(context, NeighborhoodActivity::class.java)
        LifeRoute.MODULES -> Intent(context, ModulesActivity::class.java)
        LifeRoute.NEEDS -> Intent(context, NeedsActivity::class.java)
        LifeRoute.GROUP_BUY -> Intent(context, GroupBuyActivity::class.java)
        LifeRoute.SLOTS -> Intent(context, OpenSlotsTodayActivity::class.java)
        LifeRoute.REVIEWS -> Intent(context, ShopReviewsActivity::class.java)
        LifeRoute.GARDEN -> Intent(context, ir.baios.toolbox.garden.RelationshipGardenActivity::class.java)
    }
    context.startActivity(intent)
}

class LifeOrbitActivity : ComponentActivity() {

    private fun openRoute(route: LifeRoute, room: AppRoom) {
        val intent = when (route) {
            LifeRoute.VOICE -> Intent(this, VoiceActivity::class.java)
            LifeRoute.REMINDERS -> Intent(this, RoomRemindersActivity::class.java)
                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.CALENDAR -> Intent(this, RoomCalendarActivity::class.java)
                .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.PROGRAM -> Intent(this, RoomCalendarActivity::class.java)
                .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
                .putExtra(RoomCalendarActivity.EXTRA_PROGRAM, true)
            LifeRoute.SECOND_MEMORY -> Intent(this, SecondMemoryActivity::class.java)
                .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.PLAN_DAY -> Intent(this, PlanMyDayActivity::class.java)
            LifeRoute.MY_WEEK -> Intent(this, MyWeekActivity::class.java)
            LifeRoute.WALLET -> Intent(this, WalletActivity::class.java)
            LifeRoute.FINANCE -> Intent(this, FinanceBoxActivity::class.java)
            LifeRoute.NEIGHBORHOOD -> Intent(this, NeighborhoodActivity::class.java)
            LifeRoute.MODULES -> Intent(this, ModulesActivity::class.java)
            LifeRoute.NEEDS -> Intent(this, NeedsActivity::class.java)
            LifeRoute.GROUP_BUY -> Intent(this, GroupBuyActivity::class.java)
            LifeRoute.SLOTS -> Intent(this, OpenSlotsTodayActivity::class.java)
            LifeRoute.REVIEWS -> Intent(this, ShopReviewsActivity::class.java)
            LifeRoute.GARDEN -> Intent(this, ir.baios.toolbox.garden.RelationshipGardenActivity::class.java)
        }
        startActivity(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val startPage = when (intent?.getStringExtra(EXTRA_PAGE)) {
            PAGE_CALENDAR -> OrbitPage.CALENDAR
            PAGE_MODULES -> OrbitPage.MODULES
            else -> OrbitPage.HOME
        }
        val extraSubId = intent?.getIntExtra(EXTRA_SUBCATEGORY_ID, -1) ?: -1
        val initialSub = if (extraSubId > 0) LifeOrbitCatalog.subcategoryById(extraSubId) else null
        val initialDomain = LifeOrbitCatalog.domainById(
            initialSub?.domainId ?: intent?.getStringExtra(EXTRA_DOMAIN_ID)
        )
        if (initialSub?.route != null) {
            val roomState = LocalRoomStateStore.load(this)
            val room = if (roomState.activeRoom == AppRoom.BUSINESS && roomState.businessActivated) {
                AppRoom.BUSINESS
            } else {
                AppRoom.LIFE
            }
            openRoute(initialSub.route, room)
        }
        setContent {
            GlassScreen {
                LifeOrbitScreen(
                    context = this,
                    startPage = startPage,
                    initialDomain = initialDomain,
                    initialSubcategory = if (initialSub?.route == null) initialSub else null,
                    onOpenRoute = { route, room -> openRoute(route, room) },
                    onHome = {
                        startActivity(
                            Intent(this, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
                        )
                    },
                    onVoice = { startActivity(Intent(this, VoiceActivity::class.java)) }
                )
            }
        }
    }

    companion object {
        const val EXTRA_PAGE = "ir.baios.toolbox.extra.LIFE_ORBIT_PAGE"
        const val EXTRA_DOMAIN_ID = "ir.baios.toolbox.extra.LIFE_ORBIT_DOMAIN_ID"
        const val EXTRA_SUBCATEGORY_ID = "ir.baios.toolbox.extra.LIFE_ORBIT_SUBCATEGORY_ID"
        const val PAGE_CALENDAR = "calendar"
        const val PAGE_MODULES = "modules"
        // Test-only: screenshot/UI tests freeze the continuous orbit rotation
        // so Compose can reach idle. Never set by the app itself; user
        // graphics, colours, icons and rotation are unchanged.
        const val EXTRA_FREEZE_ORBIT_ANIMATION =
            "ir.baios.toolbox.extra.FREEZE_ORBIT_ANIMATION"
    }
}

@Composable
internal fun LifeOrbitScreen(
    context: android.content.Context,
    startPage: OrbitPage = OrbitPage.HOME,
    initialDomain: LifeDomain? = null,
    initialSubcategory: LifeOrbitCatalog.Subcategory? = null,
    onOpenRoute: (LifeRoute, AppRoom) -> Unit,
    onHome: () -> Unit,
    onVoice: () -> Unit,
    embeddedHome: Boolean = false,
    externalRoomState: RoomState? = null,
    onRoomChanged: (RoomState) -> Unit = {},
    onRequestActivateBusiness: () -> Unit = {}
) {
    val freezeOrbitAnimation = (context as? android.app.Activity)?.intent
        ?.getBooleanExtra(LifeOrbitActivity.EXTRA_FREEZE_ORBIT_ANIMATION, false) == true
    var page by remember { mutableStateOf(startPage) }
    var roomState by remember {
        mutableStateOf(externalRoomState ?: LocalRoomStateStore.load(context))
    }
    // Embedded on home, MainActivity owns activation/notice state. Keep this
    // screen in sync with it; otherwise activating business in the parent
    // dialog left this toggle stale (personal stayed green, business looked
    // inactive and tapping it asked for activation again).
    LaunchedEffect(externalRoomState) {
        if (externalRoomState != null && externalRoomState != roomState) {
            roomState = externalRoomState
        }
    }
    var notice by remember { mutableStateOf<String?>(null) }
    val room = if (roomState.activeRoom == AppRoom.BUSINESS && roomState.businessActivated) {
        AppRoom.BUSINESS
    } else {
        AppRoom.LIFE
    }
    val todayJalali = remember { JalaliCalendar.today() }
    val greeting = remember { lifeGreetingFa(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    Surface(if (embeddedHome) Modifier.fillMaxWidth() else Modifier.fillMaxSize(), color = Color.Transparent) {
        Column((if (embeddedHome) Modifier.fillMaxWidth() else Modifier.fillMaxSize()).safeDrawingPadding()) {
            // Header: «بایوس · شب بخیر» + Jalali date + شخصی/کسب‌وکار, as on rosa's phone.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "بایوس · $greeting",
                        fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White
                    )
                    Text(todayJalali.formatNumericFa(), fontSize = 13.sp, color = OrbitSoft)
                }
                Box(
                    Modifier.size(52.dp).clip(CircleShape).background(Nava.PrimaryContainer)
                        .semantics { contentDescription = "دستیار صوتی"; role = Role.Button }
                        .clickable { onVoice() },
                    contentAlignment = Alignment.Center
                ) { Text("🎙️", fontSize = 24.sp) }
                Spacer(Modifier.width(8.dp))
                Box(
                    Modifier.size(48.dp).navaGlass(cornerDp = 999, alpha = 0.62f)
                        .semantics { contentDescription = "تنظیمات"; role = Role.Button }
                        .clickable { onOpenRoute(LifeRoute.MODULES, room) },
                    contentAlignment = Alignment.Center
                ) { Text("⚙️", fontSize = 22.sp) }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomToggleChip("شخصی", selected = room == AppRoom.LIFE, modifier = Modifier.weight(1f)) {
                    val (next, _) = AppRoomOps.switchTo(roomState, AppRoom.LIFE)
                    roomState = next
                    LocalRoomStateStore.save(context, next)
                    onRoomChanged(next)
                    notice = null
                }
                RoomToggleChip("کسب‌وکار", selected = room == AppRoom.BUSINESS, modifier = Modifier.weight(1f)) {
                    if (!roomState.businessActivated) {
                        onRequestActivateBusiness()
                    } else {
                        val (next, _) = AppRoomOps.switchTo(roomState, AppRoom.BUSINESS)
                        roomState = next
                        LocalRoomStateStore.save(context, next)
                        onRoomChanged(next)
                        notice = "شما به بخش کسب‌وکار هوشمند وارد شدید"
                    }
                }
            }
            notice?.let {
                Text(
                    it, fontSize = 12.sp, color = AuroraPalette.PaleLime,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Box((if (embeddedHome) Modifier.fillMaxWidth() else Modifier.weight(1f).fillMaxWidth())) {
                when (page) {
                    OrbitPage.HOME -> OrbitHome(
                        context = context, room = room,
                        initialDomain = initialDomain,
                        initialSubcategory = initialSubcategory,
                        onOpenRoute = onOpenRoute, onVoice = onVoice,
                        embeddedHome = embeddedHome,
                        freezeOrbitAnimation = freezeOrbitAnimation,
                        onOpenModules = { page = OrbitPage.MODULES }
                    )
                    OrbitPage.MODULES -> OrbitModules(
                        onOpenRoute = { route -> onOpenRoute(route, room) }
                    )
                    OrbitPage.CALENDAR -> OrbitCalendar(
                        context = context, room = room,
                        onOpenRoomCalendar = { onOpenRoute(LifeRoute.CALENDAR, room) }
                    )
                }
            }

            // Bottom bar exactly as on rosa's phone: خانه، دستیار، برنامه، تقویم، ماژول‌ها.
            // Embedded on home, the current six-icon bottom navigation stays instead.
            if (!embeddedHome) Row(
                Modifier.fillMaxWidth()
                    .background(AuroraPalette.Panel.copy(alpha = 0.86f))
                    .border(1.dp, AuroraPalette.Rim)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OrbitNavItem("🏠", "خانه", false, Modifier.weight(1f)) { onHome() }
                OrbitNavItem("🎙️", "دستیار", false, Modifier.weight(1f)) { onVoice() }
                OrbitNavItem("🔔", "برنامه", false, Modifier.weight(1f)) {
                    onOpenRoute(LifeRoute.PROGRAM, room)
                }
                OrbitNavItem("📅", "تقویم", page == OrbitPage.CALENDAR, Modifier.weight(1f)) {
                    page = OrbitPage.CALENDAR
                }
                OrbitNavItem("▦", "ماژول‌ها", page == OrbitPage.MODULES, Modifier.weight(1f)) {
                    page = OrbitPage.MODULES
                }
            }
        }
    }
}

@Composable
private fun RoomToggleChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp)
            .then(
                if (selected) Modifier.clip(RoundedCornerShape(16.dp))
                    .background(Nava.PrimaryContainer)
                else Modifier.navaGlass(cornerDp = 16, alpha = 0.55f)
            )
            .semantics {
                contentDescription = label; role = Role.Tab; this.selected = selected
            }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Nava.OnPrimaryContainer else Color.White
        )
    }
}

@Composable
private fun OrbitNavItem(
    emoji: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (selected) Nava.PrimaryContainer else Color.Transparent)
            .semantics {
                contentDescription = label; role = Role.Tab; this.selected = selected
            }
            .clickable { onClick() }
            .padding(vertical = 7.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(emoji, fontSize = 20.sp, color = Color.White)
        Text(
            label, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) Nava.OnPrimaryContainer else Color.White
        )
    }
}

@Composable
private fun OrbitIconImage(
    iconName: String,
    description: String,
    modifier: Modifier,
    preferOriginalIcon: Boolean = false
) {
    val heroArt = if (preferOriginalIcon) null else when {
        description.contains("مدیریت زندگی روزمره") -> AuroraArt.CALENDAR
        description.contains("اقتصاد و مدیریت مالی") -> AuroraArt.WALLET
        description.contains("سلامت و تندرستی") -> AuroraArt.HEART
        description.contains("آموزش و رشد فردی") -> AuroraArt.EDUCATION
        description.contains("خانواده و روابط اجتماعی") -> AuroraArt.FAMILY
        description.contains("شغل و کسب") -> AuroraArt.BUSINESS
        description.contains("خانه و خدمات زندگی") -> AuroraArt.HOME
        description.contains("هوش مصنوعی پیشرفته") -> AuroraArt.NAVA
        description.contains("امنیت و حمایت") -> AuroraArt.SUPPORT
        description.contains("رادار فرصت") -> AuroraArt.RADAR
        else -> null
    }
    if (heroArt != null) {
        AuroraIllustration(heroArt, modifier, description)
        return
    }
    val bitmap = remember(iconName) {
        OrbitIcons.byName[iconName]?.let { encoded ->
            val bytes = android.util.Base64.decode(encoded, android.util.Base64.DEFAULT)
            android.graphics.BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                ?.asImageBitmap()
        }
    }
    if (bitmap != null) {
        // Fit only: rosa's icons keep their exact proportions and colors;
        // no tint, no crop, no stretch.
        Image(
            bitmap = bitmap, contentDescription = description,
            modifier = modifier, contentScale = ContentScale.Fit
        )
    } else {
        Box(modifier, contentAlignment = Alignment.Center) { Text("✦", color = Color.White) }
    }
}

@Composable
private fun GoldMic(size: Int, listening: Boolean = false) {
    Box(
        Modifier.size(size.dp)
            .background(Brush.radialGradient(listOf(if (listening) AuroraPalette.Lime.copy(alpha = .30f) else OrbitGold.copy(alpha = .22f), Color.Transparent)), CircleShape)
            .border(if (listening) 2.dp else 1.dp, if (listening) AuroraPalette.Lime else OrbitGold.copy(alpha = .45f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        AuroraIllustration(AuroraArt.MIC, Modifier.fillMaxSize().padding(3.dp))
    }
}

@Composable
private fun OrbitHome(
    context: android.content.Context,
    room: AppRoom,
    initialDomain: LifeDomain? = null,
    initialSubcategory: LifeOrbitCatalog.Subcategory? = null,
    onOpenRoute: (LifeRoute, AppRoom) -> Unit,
    onVoice: () -> Unit,
    onOpenModules: () -> Unit,
    embeddedHome: Boolean = false,
    freezeOrbitAnimation: Boolean = false
) {
    var orbit by remember { mutableStateOf(true) }
    var openDomain by remember { mutableStateOf(initialDomain) }
    var openSubcategory by remember { mutableStateOf(initialSubcategory) }
    var openFromOrbit by remember { mutableStateOf(true) }
    var highlightDomain by remember { mutableStateOf<String?>(null) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }
    val rotation = remember { Animatable(0f) }
    val shiftProgress = remember { Animatable(1f) }
    var shifting by remember { mutableStateOf(false) }
    var rotationPaused by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val shift = when {
        shifting && orbit -> shiftProgress.value
        shifting -> 1f - shiftProgress.value
        orbit -> 1f
        else -> 0f
    }

    val domains = LifeOrbitCatalog.domainsFor(room)

    // Slow continuous rotation: one revolution in 63 seconds, as designed.
    LaunchedEffect(orbit, shifting, rotationPaused, highlightDomain, openDomain, freezeOrbitAnimation) {
        if (orbit && !shifting && !rotationPaused && !freezeOrbitAnimation &&
            highlightDomain == null && openDomain == null) {
            while (true) {
                rotation.animateTo(
                    rotation.value + 360f,
                    tween(ORBIT_ROTATION_MS, easing = LinearEasing)
                )
                rotation.snapTo(rotation.value % 360f)
            }
        }
    }

    fun switchMode(value: Boolean) {
        if (shifting || orbit == value) return
        orbit = value
        shifting = true
        scope.launch {
            shiftProgress.snapTo(0f)
            shiftProgress.animateTo(1f, tween(ORBIT_SHIFT_MS))
            shifting = false
        }
    }

    fun openByName(heard: String) {
        when (val matched = LifeOrbitVoiceMatcher.match(heard)) {
            is LifeOrbitVoiceMatcher.Match.SubcategoryMatch -> {
                val sub = matched.subcategory
                openFromOrbit = orbit
                openDomain = matched.domain
                openSubcategory = if (sub.route == null) sub else null
                voiceStatus = "شنیدم: «$heard» — ${sub.titleFa} (${sub.status.labelFa})"
                sub.route?.let { onOpenRoute(it, room) }
            }
            is LifeOrbitVoiceMatcher.Match.DomainMatch -> {
                val domain = matched.domain
                if (!orbit) switchMode(true)
                highlightDomain = domain.id
                voiceStatus = "شنیدم: «$heard» — منظومه می‌چرخد تا ${domain.titleFa} جلو بیاید"
                scope.launch {
                    val index = domains.indexOf(domain).coerceAtLeast(0)
                    rotation.animateTo(
                        orbitRotationToFront(index, rotation.value), tween(900)
                    )
                    highlightDomain = null
                    openFromOrbit = true
                    openSubcategory = null
                    openDomain = domain
                }
            }
            null -> voiceStatus =
                "شنیدم: «$heard» — اسم یکی از بخش‌ها را بگویید، مثل «سلامت» یا «مدیر مالی شخصی»"
        }
    }

    val recognizer = remember {
        if (SpeechRecognizer.isRecognitionAvailable(context)) {
            SpeechRecognizer.createSpeechRecognizer(context)
        } else null
    }
    DisposableEffect(Unit) { onDispose { recognizer?.destroy() } }
    fun startListening() {
        val rec = recognizer
        if (rec == null) { voiceStatus = "شنیدن صدا روی این گوشی در دسترس نیست"; return }
        listening = true
        voiceStatus = "در حال شنیدن… اسم بخش را بگویید"
        rec.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                listening = false
                val heard = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (heard.isBlank()) voiceStatus = "چیزی نشنیدم؛ دوباره میکروفون را بزنید"
                else openByName(heard)
            }
            override fun onError(error: Int) {
                listening = false
                voiceStatus = "شنیدن انجام نشد؛ دوباره میکروفون را بزنید"
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        Handler(Looper.getMainLooper()).post { rec.startListening(intent) }
    }
    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startListening()
        else voiceStatus = "برای شنیدن صدا، اجازه میکروفون لازم است"
    }
    val inPageVoice: () -> Unit = {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        ) startListening() else micPermission.launch(Manifest.permission.RECORD_AUDIO)
    }

    Column(
        (if (embeddedHome) Modifier.fillMaxWidth()
        else Modifier.fillMaxSize().verticalScroll(rememberScrollState()))
            .padding(horizontal = if (embeddedHome) 0.dp else 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val domain = openDomain
        if (domain != null) {
            SubcategoryPage(
                domain = domain,
                fromOrbit = openFromOrbit,
                initialSubcategory = openSubcategory,
                onBack = { openSubcategory = null; openDomain = null },
                onOpenRoute = { route -> onOpenRoute(route, room) }
            )
        } else {
            // «دنیای زندگی من» in Aurora Glass, like every other page:
            // translucent plum panel over the sunset backdrop, bright rim,
            // rosa's own icons and the golden mic in the heart.
            Column(
                Modifier.fillMaxWidth()
                    .navaGlass(cornerDp = 28, alpha = 0.50f + 0.14f * shift)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "دنیای زندگی من", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = AuroraPalette.Text
                )
                Text(
                    if (room == AppRoom.BUSINESS) "فقط آیتم‌های کسب‌وکار" else "فقط آیتم‌های شخصی",
                    color = AuroraPalette.Muted
                )
                // Attractive orbit/tiles switch in the same installed
                // colours: glowing lime pill for the active side, a
                // clear glyph and label on both sides. Domain icons and
                // every other colour stay exactly as rosa approved.
                Row(
                    Modifier.fillMaxWidth().navaInset(cornerDp = 50).padding(5.dp),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    listOf(
                        false to ("▦" to "کاشی‌ها"),
                        true to ("◎" to "منظومه")
                    ).forEach { (value, glyphLabel) ->
                        val (glyph, label) = glyphLabel
                        val active = orbit == value
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(50))
                                .background(
                                    if (active) Brush.horizontalGradient(
                                        listOf(
                                            AuroraPalette.PaleLime,
                                            AuroraPalette.Lime
                                        )
                                    ) else Brush.horizontalGradient(
                                        listOf(Color.Transparent, Color.Transparent)
                                    )
                                )
                                .border(
                                    1.dp,
                                    if (active) AuroraPalette.Lime
                                    else AuroraPalette.Muted.copy(alpha = 0.35f),
                                    RoundedCornerShape(50)
                                )
                                .semantics {
                                    contentDescription = label; role = Role.Tab
                                    selected = active
                                }
                                .clickable { switchMode(value) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                if (value) {
                                    OrbitToggleSymbol(
                                        color = if (active) AuroraPalette.OnLime
                                        else AuroraPalette.Lime
                                    )
                                } else {
                                    Text(
                                        glyph,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (active) AuroraPalette.OnLime
                                        else AuroraPalette.Lime
                                    )
                                }
                                Text(
                                    label,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (active) AuroraPalette.OnLime
                                    else AuroraPalette.Text
                                )
                            }
                        }
                    }
                }
                if (listening) {
                    Column(
                        Modifier.fillMaxWidth().navaInset(cornerDp = 18).padding(12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            "🎙️ گوش می‌دهم… بگویید: «مالی»",
                            color = OrbitGold, fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                if (!orbit) {
                    TilesView(
                        domains = domains,
                        highlightDomain = highlightDomain,
                        onSelect = { openFromOrbit = false; openDomain = it },
                        onVoice = inPageVoice,
                        listening = listening
                    )
                } else {
                    OrbitView(
                        domains = domains,
                        rotationDegrees = rotation.value,
                        highlightDomain = highlightDomain,
                        listening = listening,
                        onSelect = { openFromOrbit = true; openDomain = it },
                        onVoice = inPageVoice,
                        onTouchPause = { rotationPaused = it }
                    )
                }
                voiceStatus?.let { status ->
                    Text(
                        (if (listening) "🔴 " else "") + status,
                        fontSize = 13.sp,
                        color = AuroraPalette.PaleLime
                    )
                }
            }

            NightlyReportCard(context = context, room = room)

            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "دسترسی سریع", fontSize = 17.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, modifier = Modifier.weight(1f)
                )
                Text(
                    "همه ماژول‌ها", fontSize = 13.sp, color = AuroraPalette.PaleLime,
                    modifier = Modifier.clickable { onOpenModules() }
                )
            }
            val quick = listOf(
                Triple("📅", "یادآوری هوشمند", LifeRoute.REMINDERS),
                Triple("✓", "عادت‌سازی", LifeRoute.PLAN_DAY),
                Triple("❤️", "سلامت و سبک زندگی", LifeRoute.MY_WEEK),
                Triple("💰", "دستیار مالی", LifeRoute.WALLET),
                Triple("🔖", "حافظه شخصی", LifeRoute.SECOND_MEMORY),
                Triple("🛒", "خرید هوشمند", LifeRoute.NEEDS)
            )
            quick.chunked(3).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { (emoji, label, route) ->
                        Column(
                            Modifier.weight(1f).height(104.dp)
                                .navaRaised(cornerDp = 24)
                                .semantics { contentDescription = label; role = Role.Button }
                                .clickable { onOpenRoute(route, room) }
                                .padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(emoji, fontSize = 26.sp)
                            Text(
                                label, fontSize = 14.sp, fontWeight = FontWeight.Bold,
                                color = Color.White, lineHeight = 20.sp
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

/** Original orbit symbol from rosa's approved home design. */
@Composable
private fun OrbitToggleSymbol(color: Color) {
    Canvas(Modifier.size(20.dp)) {
        val center = Offset(size.width / 2f, size.height / 2f)
        drawCircle(color, radius = size.minDimension * 0.13f, center = center)
        drawOval(
            color = color,
            topLeft = Offset(size.width * 0.08f, size.height * 0.28f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.84f, size.height * 0.44f),
            style = Stroke(width = size.minDimension * 0.09f)
        )
        drawCircle(color, radius = size.minDimension * 0.10f,
            center = Offset(size.width * 0.82f, size.height * 0.30f))
        drawCircle(color, radius = size.minDimension * 0.08f,
            center = Offset(size.width * 0.18f, size.height * 0.72f))
        drawCircle(color, radius = size.minDimension * 0.07f,
            center = Offset(size.width * 0.50f, size.height * 0.12f))
    }
}

@Composable
private fun OrbitView(
    domains: List<LifeDomain> = LifeOrbitCatalog.domains,
    rotationDegrees: Float,
    highlightDomain: String?,
    listening: Boolean,
    onSelect: (LifeDomain) -> Unit,
    onVoice: () -> Unit,
    onTouchPause: (Boolean) -> Unit
) {
    Box(
        Modifier.fillMaxWidth().height(360.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        onTouchPause(event.changes.any { it.pressed })
                    }
                }
            }
    ) {
        // Glass orbit disc and luminous rings, as on the other Aurora pages.
        Box(
            Modifier.size(330.dp).align(Alignment.Center)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            AuroraPalette.Raised.copy(alpha = 0.34f),
                            AuroraPalette.Lowest.copy(alpha = 0.18f)
                        )
                    )
                )
                .border(1.dp, AuroraPalette.Rim, CircleShape)
        )
        listOf(300, 220).forEach { size ->
            Box(
                Modifier.size(size.dp).align(Alignment.Center)
                    .border(
                        1.dp,
                        if (size == 300) OrbitGold.copy(alpha = 0.38f)
                        else AuroraPalette.Lime.copy(alpha = 0.30f),
                        CircleShape
                    )
            )
        }
        domains.forEachIndexed { index, domain ->
            val angle = Math.toRadians(orbitAngleDegrees(index, rotationDegrees, domains.size))
            val x = (cos(angle) * 138).dp
            val y = (sin(angle) * 138).dp
            val highlighted = domain.id == highlightDomain
            Column(
                Modifier.align(Alignment.Center).offset(x = x, y = y)
                    .semantics { contentDescription = domain.titleFa; role = Role.Button }
                    .clickable { onSelect(domain) },
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(if (highlighted) 84.dp else 56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(domain.colorHex).copy(alpha = 0.55f),
                                    AuroraPalette.Panel.copy(alpha = 0.72f)
                                )
                            )
                        )
                        .border(
                            if (highlighted) 3.dp else 1.dp,
                            if (highlighted) AuroraPalette.Lime else AuroraPalette.Rim,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    OrbitIconImage(
                        domain.iconName, domain.fullTitleFa,
                        Modifier.size(if (highlighted) 80.dp else 52.dp)
                    )
                }
                Text(
                    domain.titleFa, color = Color.White, fontSize = 12.sp,
                    fontWeight = FontWeight.Bold, maxLines = 1
                )
            }
        }
        Column(
            Modifier.align(Alignment.Center)
                .semantics { contentDescription = "دستیار هوشمند"; role = Role.Button }
                .clickable { onVoice() },
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GoldMic(96, listening)
            Text("دستیار هوشمند", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun TilesView(
    domains: List<LifeDomain> = LifeOrbitCatalog.domains,
    highlightDomain: String?,
    onSelect: (LifeDomain) -> Unit,
    onVoice: () -> Unit,
    listening: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.fillMaxWidth().navaGlass(cornerDp = 24, alpha = 0.62f)
                .border(1.dp, OrbitGold.copy(alpha = 0.45f), RoundedCornerShape(24.dp))
                .semantics { contentDescription = "دستیار هوشمند"; role = Role.Button }
                .clickable { onVoice() }.padding(18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            GoldMic(84, listening)
            Text(
                "دستیار هوشمند", color = Color.White, fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "قلب برنامه؛ برای شروع، میکروفون را بزنید و صحبت کنید",
                color = AuroraPalette.Muted, textAlign = TextAlign.Center
            )
        }
        domains.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { domain ->
                    Column(
                        Modifier.weight(1f).heightIn(min = TILE_HEIGHT_DP.dp)
                            .navaGlass(cornerDp = 24, alpha = 0.58f)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(domain.colorHex).copy(alpha = 0.42f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .border(
                                if (domain.id == highlightDomain) 3.dp else 1.dp,
                                if (domain.id == highlightDomain) AuroraPalette.Lime
                                else AuroraPalette.Rim,
                                RoundedCornerShape(24.dp)
                            )
                            .semantics {
                                contentDescription = domain.fullTitleFa; role = Role.Button
                            }
                            .clickable { onSelect(domain) }
                            .padding(14.dp)
                    ) {
                        OrbitIconImage(
                            domain.iconName, domain.fullTitleFa,
                            Modifier.size(66.dp)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            domain.fullTitleFa, color = Color.White,
                            fontWeight = FontWeight.Bold, modifier = Modifier.heightIn(min = 46.dp)
                        )
                        Text(
                            domain.subTitlesFa.joinToString(" · "),
                            color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp,
                            maxLines = 2, overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(34.dp)
                        )
                    }
                }
            }
        }
    }
}

/** لایه دوم: ۱۰ زیرمجموعه هر حوزه با آیکون‌های اصلی رزا، وضعیت، مسیر واقعی و صفحه صادقانه «به‌زودی». */
@Composable
private fun SubcategoryPage(
    domain: LifeDomain,
    fromOrbit: Boolean,
    initialSubcategory: LifeOrbitCatalog.Subcategory? = null,
    onBack: () -> Unit,
    onOpenRoute: (LifeRoute) -> Unit
) {
    var selected by remember(domain.id, initialSubcategory?.id) {
        mutableStateOf(initialSubcategory?.takeIf { it.domainId == domain.id })
    }
    var statusFilter by remember(domain.id) {
        mutableStateOf<LifeOrbitCatalog.SubStatus?>(null)
    }
    val allSubs = remember(domain.id) { LifeOrbitCatalog.subcategoriesOf(domain.id) }
    val (builtCount, partialCount, soonCount) = remember(domain.id) {
        LifeOrbitCatalog.statusCountsOf(domain.id)
    }
    val filteredSubs = remember(allSubs, statusFilter) {
        if (statusFilter == null) allSubs else allSubs.filter { it.status == statusFilter }
    }
    Column(
        Modifier.fillMaxWidth().auroraGlass(cornerDp = 28, alpha = 0.58f, accent = Color(domain.colorHex))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().auroraGlass(cornerDp = 28, alpha = 0.62f, accent = Color(domain.colorHex))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(domain.colorHex).copy(alpha = 0.40f), Color.Transparent)
                    )
                ).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TextButton(onClick = onBack) {
                Text(
                    "بازگشت به دنیای زندگی من", color = OrbitGold,
                    fontWeight = FontWeight.Bold
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OrbitIconImage(
                    domain.iconName, domain.fullTitleFa,
                    Modifier.size(82.dp),
                    preferOriginalIcon = true
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        domain.fullTitleFa, color = Color.White, fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "۱۰ زیرگروه · از ${if (fromOrbit) "منظومه" else "کاشی‌ها"} · فقط داده محلی",
                        fontSize = 12.sp, color = AuroraPalette.Muted
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    null to "همه (${NightlyReport.fa(allSubs.size)})",
                    LifeOrbitCatalog.SubStatus.BUILT to "موجود (${NightlyReport.fa(builtCount)})",
                    LifeOrbitCatalog.SubStatus.PARTIAL to "بخشی (${NightlyReport.fa(partialCount)})",
                    LifeOrbitCatalog.SubStatus.SOON to "به‌زودی (${NightlyReport.fa(soonCount)})"
                ).forEach { (filter, label) ->
                    val active = statusFilter == filter
                    Box(
                        Modifier.weight(1f).clip(RoundedCornerShape(50))
                            .background(
                                if (active) AuroraPalette.Lime else Color.White.copy(alpha = 0.14f)
                            )
                            .border(
                                1.dp,
                                if (active) AuroraPalette.Lime else Color.White.copy(alpha = 0.24f),
                                RoundedCornerShape(50)
                            )
                            .semantics {
                                contentDescription = label; role = Role.Tab; this.selected = active
                            }
                            .clickable { statusFilter = filter }
                            .padding(horizontal = 4.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            label, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            maxLines = 1, overflow = TextOverflow.Ellipsis,
                            color = if (active) AuroraPalette.OnLime else Color.White
                        )
                    }
                }
            }
        }
        if (filteredSubs.isEmpty()) {
            Box(
                Modifier.fillMaxWidth()
                    .auroraGlass(cornerDp = 22, alpha = 0.50f, accent = Color(domain.colorHex))
                    .padding(18.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "در این حوزه زیرگروهی با وضعیت انتخاب‌شده وجود ندارد.",
                    color = AuroraPalette.Muted, fontSize = 13.sp, textAlign = TextAlign.Center
                )
            }
        } else {
            filteredSubs.chunked(2).forEach { rowItems ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    rowItems.forEach { sub ->
                        val soon = sub.status == LifeOrbitCatalog.SubStatus.SOON
                        val partial = sub.status == LifeOrbitCatalog.SubStatus.PARTIAL
                        Column(
                            Modifier.weight(1f).heightIn(min = 208.dp)
                                .auroraGlass(cornerDp = 24, alpha = if (soon) 0.55f else 0.68f, accent = Color(domain.colorHex))
                                .background(
                                    Brush.verticalGradient(
                                        listOf(
                                            Color(domain.colorHex)
                                                .copy(alpha = if (soon) 0.20f else 0.40f),
                                            Color.Transparent
                                        )
                                    )
                                )
                                .semantics {
                                    contentDescription = "${sub.titleFa} — ${sub.status.labelFa} — مسیر: ${sub.routeFa}"
                                    role = Role.Button
                                }
                                .clickable {
                                    if (sub.route != null) onOpenRoute(sub.route)
                                    else selected = sub
                                }.padding(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier.size(72.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                OrbitIconImage(
                                    sub.iconName, sub.titleFa,
                                    Modifier.fillMaxSize(),
                                    preferOriginalIcon = true
                                )
                            }
                            Text(
                                sub.titleFa, color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold, maxLines = 2, textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.heightIn(min = 40.dp)
                            )
                            Box(
                                Modifier.clip(RoundedCornerShape(50))
                                    .background(
                                        when {
                                            soon -> Color.White.copy(alpha = 0.25f)
                                            partial -> AuroraPalette.PaleLime
                                            else -> OrbitGold
                                        }
                                    ).padding(horizontal = 10.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    sub.status.labelFa, fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (soon) Color.White else AuroraPalette.OnLime
                                )
                            }
                            Text(
                                "مسیر: ${sub.routeFa}",
                                color = AuroraPalette.Muted,
                                fontSize = 11.sp,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                lineHeight = 16.sp
                            )
                        }
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
    selected?.let { sub ->
        AlertDialog(
            onDismissRequest = { selected = null },
            title = { Text(sub.titleFa) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OrbitIconImage(
                        sub.iconName, sub.titleFa,
                        Modifier.size(84.dp),
                        preferOriginalIcon = true
                    )
                    Text(
                        "به‌زودی", fontWeight = FontWeight.Bold,
                        color = Color(domain.colorHex)
                    )
                    Text(
                        "مسیر: ${sub.routeFa}",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Text(sub.descriptionFa, textAlign = TextAlign.Center)
                    Text(
                        "این قابلیت هنوز ساخته نشده است و هیچ داده یا عملکرد ساختگی برای آن نمایش داده نمی‌شود.",
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text("باشه") }
            }
        )
    }
}

@Composable
private fun NightlyReportCard(context: android.content.Context, room: AppRoom) {
    val (lines, progress) = remember(room) {
        val today = JalaliCalendar.today()
        val reminders = RoomReminderStore.fromContext(context).reminders(room)
        val doneToday = reminders.count { it.jalaliDate == today && it.isDone }
        val openToday = reminders.count { it.jalaliDate == today && !it.isDone }
        val overdue = reminders.count { it.jalaliDate < today && !it.isDone }
        val tomorrow = reminders.count { it.jalaliDate > today && !it.isDone }
        val annualSoon = AnnualReminderOps.upcoming(
            AnnualReminderStore.fromContext(context).items(room), today, withinDays = 7
        ).map { (item, days) ->
            val whenFa = when (days) {
                0 -> "امروز"
                1 -> "فردا"
                else -> "${NightlyReport.fa(days)} روز دیگر"
            }
            "${item.kind.titleFa} ${item.name}، $whenFa"
        }
        NightlyReport.build(doneToday, openToday, overdue, tomorrow, annualSoon) to
            if (doneToday + openToday > 0) doneToday.toFloat() / (doneToday + openToday) else 0f
    }
    Column(
        Modifier.fillMaxWidth().navaGlass(cornerDp = 28, alpha = 0.62f)
            .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "گزارش شبانه", fontSize = 19.sp,
                fontWeight = FontWeight.Bold, color = OrbitGold
            )
            Box(Modifier.fillMaxWidth().height(116.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(108.dp)) {
                    drawCircle(AuroraPalette.Violet.copy(alpha = .30f), style = Stroke(10.dp.toPx()))
                    drawArc(Brush.sweepGradient(listOf(AuroraPalette.Cyan, AuroraPalette.Lime, AuroraPalette.Cyan)),
                        startAngle = -90f, sweepAngle = progress * 360f, useCenter = false,
                        style = Stroke(10.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${NightlyReport.fa((progress * 100).toInt())}٪", fontSize = 24.sp, color = AuroraPalette.Text, fontWeight = FontWeight.Bold)
                    Text("کارهای امروز", fontSize = 11.sp, color = AuroraPalette.Muted)
                }
            }
            lines.forEach { line ->
                Text(line, fontSize = 14.sp, color = AuroraPalette.Text, lineHeight = 24.sp)
            }
    }
}

@Composable
private fun OrbitModules(onOpenRoute: (LifeRoute) -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            "ماژول‌ها", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White
        )
        Surface(
            shape = RoundedCornerShape(26.dp), color = OrbitTeal,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "ماژول‌های زندگی", fontSize = 20.sp,
                    fontWeight = FontWeight.Bold, color = AuroraPalette.PaleLime
                )
                Text(
                    "هر ماژول یک کار مشخص در زندگی‌تان انجام می‌دهد؛ روشن‌ها آماده استفاده‌اند.",
                    fontSize = 13.sp, color = Color.White, lineHeight = 22.sp
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CountChip("${NightlyReport.fa(LifeOrbitCatalog.activeModuleCount)} فعال")
                    CountChip("۰ خاموش")
                    CountChip("${NightlyReport.fa(LifeOrbitCatalog.soonModuleCount)} به‌زودی")
                }
            }
        }
        LifeOrbitCatalog.modules.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { module ->
                    Column(
                        Modifier.weight(1f).height(168.dp)
                            .navaGlass(cornerDp = 26, alpha = 0.58f)
                            .background(
                                Brush.verticalGradient(
                                    listOf(
                                        Color(module.colorHex).copy(alpha = 0.38f),
                                        Color.Transparent
                                    )
                                )
                            )
                            .semantics {
                                contentDescription = module.titleFa; role = Role.Button
                            }
                            .clickable(enabled = module.route != null) {
                                module.route?.let(onOpenRoute)
                            }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(module.emoji, fontSize = 32.sp)
                            Surface(
                                shape = RoundedCornerShape(99.dp),
                                color = AuroraPalette.PaleLime
                            ) {
                                Text(
                                    if (module.active) "فعال" else "به‌زودی",
                                    fontSize = 11.sp, fontWeight = FontWeight.Bold,
                                    color = Color(0xFF713F12),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Text(
                            module.titleFa, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = Color.White
                        )
                        Text(
                            module.descriptionFa, fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.92f), lineHeight = 20.sp
                        )
                    }
                }
                if (rowItems.size == 1) Spacer(Modifier.weight(1f))
            }
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CountChip(label: String) {
    Surface(shape = RoundedCornerShape(99.dp), color = AuroraPalette.PaleLime) {
        Text(
            label, fontSize = 12.sp, fontWeight = FontWeight.Bold,
            color = Color(0xFF713F12),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
        )
    }
}

/**
 * Full شمسی month grid for the calendar page: every day of the current
 * month, Fridays and official holidays in red, today bold inside a golden
 * circle, and the month's occasions listed right under the grid.
 */
@Composable
private fun JalaliMonthGrid(today: JalaliDate) {
    val occasions = remember(today.year, today.month) {
        JalaliMonthCalendar.occasionsOfMonth(today.year, today.month)
    }
    val holidayDays = remember(occasions) {
        occasions.filter { it.isHoliday }.map { it.day }.toSet()
    }
    val daysInMonth = JalaliCalendar.daysInMonth(today.year, today.month)
    val firstWeekday = JalaliMonthCalendar.weekdayIndex(JalaliDate(today.year, today.month, 1))
    val cells: List<Int?> = List(firstWeekday) { null } + (1..daysInMonth).toList()
    val red = Color(0xFFF87171)

    Surface(
        shape = RoundedCornerShape(28.dp), color = OrbitCard,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                "${today.monthNameFa()} ${NightlyReport.fa(today.year)}",
                fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color.White
            )
            Row(Modifier.fillMaxWidth()) {
                JalaliMonthCalendar.weekdayNamesFa.forEachIndexed { index, name ->
                    Text(
                        name, fontSize = 12.sp, fontWeight = FontWeight.Bold,
                        color = if (index == 6) red else OrbitSoft,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            cells.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth()) {
                    week.forEachIndexed { index, day ->
                        Box(
                            Modifier.weight(1f).height(42.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day != null) {
                                val isToday = day == today.day
                                val isHoliday = index == 6 || day in holidayDays
                                Box(
                                    Modifier.size(38.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isToday) OrbitGold else Color.Transparent
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        NightlyReport.fa(day),
                                        fontSize = 15.sp,
                                        fontWeight = if (isToday || isHoliday) {
                                            FontWeight.Bold
                                        } else {
                                            FontWeight.Normal
                                        },
                                        color = when {
                                            isToday -> Color(0xFF422006)
                                            isHoliday -> red
                                            else -> Color.White
                                        }
                                    )
                                }
                            }
                        }
                    }
                    repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Text(
                "مناسبت‌های ${today.monthNameFa()}",
                fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White
            )
            if (occasions.isEmpty()) {
                Text(
                    "این ماه مناسبت ثبت‌شده‌ای ندارد.",
                    fontSize = 13.sp, color = OrbitSoft
                )
            } else {
                occasions.forEach { occasion ->
                    Text(
                        "${NightlyReport.fa(occasion.day)} ${today.monthNameFa()} — " +
                            occasion.titleFa +
                            if (occasion.isHoliday) " (تعطیل)" else "",
                        fontSize = 13.sp, lineHeight = 22.sp,
                        fontWeight = if (occasion.isHoliday) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        },
                        color = if (occasion.isHoliday) red else OrbitSoft
                    )
                }
            }
            Text(
                "جمعه‌ها و تعطیل‌های رسمی قرمزند. مناسبت‌های قمری ممکن است با تقویم رسمی یک روز تفاوت داشته باشند.",
                fontSize = 12.sp, color = OrbitSoft, lineHeight = 20.sp
            )
        }
    }
}

@Composable
private fun OrbitCalendar(
    context: android.content.Context,
    room: AppRoom,
    onOpenRoomCalendar: () -> Unit
) {
    val todayJalali = remember { JalaliCalendar.today() }
    var city by remember { mutableStateOf(PrayerTimes.cities.first()) }
    val prayer = remember(city) { PrayerTimes.today(city) }
    val annualStore = remember { AnnualReminderStore.fromContext(context) }
    var annualItems by remember(room) { mutableStateOf(annualStore.items(room)) }
    var kind by remember { mutableStateOf(AnnualKind.BIRTHDAY) }
    var name by remember { mutableStateOf("") }
    var monthName by remember { mutableStateOf(todayJalali.monthNameFa()) }
    var dayText by remember { mutableStateOf(NightlyReport.fa(todayJalali.day)) }
    var yearText by remember { mutableStateOf("") }
    var remindBefore by remember { mutableStateOf(1) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = OrbitGold,
        unfocusedBorderColor = OrbitSoft,
        focusedLabelColor = AuroraPalette.PaleLime,
        unfocusedLabelColor = OrbitSoft
    )

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            "تقویم", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Color.White
        )
        Text(
            "امروز: ${JalaliMonthCalendar.weekdayNameFa(todayJalali)} " +
                todayJalali.formatLongFa(),
            fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Color.White
        )
        Text(
            "برابر با ${JalaliMonthCalendar.gregorianLabelFa(todayJalali)} میلادی",
            fontSize = 14.sp, color = OrbitSoft
        )
        JalaliMonthGrid(todayJalali)
        Button(
            onClick = onOpenRoomCalendar,
            colors = ButtonDefaults.buttonColors(containerColor = OrbitGold),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                "تقویم شمسی و رویدادهای ${room.titleFa}",
                color = Color(0xFF422006), fontWeight = FontWeight.Bold
            )
        }

        // اوقات شرعی همدان — computed offline on the phone, Iran method.
        Surface(
            shape = RoundedCornerShape(28.dp), color = OrbitTeal,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "اوقات شرعی ${city.nameFa}", fontSize = 19.sp,
                        fontWeight = FontWeight.Bold, color = AuroraPalette.PaleLime
                    )
                    Text("انتخاب شهر", fontSize = 13.sp, color = AuroraPalette.Muted)
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerTimes.cities.take(4).forEach { c ->
                        CityChip(c.nameFa, city == c, Modifier.weight(1f)) { city = c }
                    }
                }
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PrayerTimes.cities.drop(4).forEach { c ->
                        CityChip(c.nameFa, city == c, Modifier.weight(1f)) { city = c }
                    }
                }
                Text(
                    "برای ${todayJalali.formatLongFa()}",
                    fontSize = 13.sp, color = Color.White
                )
                prayer.rowsFa().chunked(2).forEach { rowItems ->
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowItems.forEach { (label, time) ->
                            Row(
                                Modifier.weight(1f).clip(RoundedCornerShape(18.dp))
                                    .navaInset(cornerDp = 18)
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 14.sp, color = Color.White)
                                Text(
                                    time, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = AuroraPalette.PaleLime
                                )
                            }
                        }
                    }
                }
                Text(
                    "محاسبه آفلاین روی گوشی با روش تهران است و ممکن است چند دقیقه با جدول رسمی تفاوت داشته باشد.",
                    fontSize = 12.sp, color = AuroraPalette.Muted, lineHeight = 20.sp
                )
            }
        }

        // یادآورهای تقویمی سالانه
        Text(
            "یادآورهای تقویمی سالانه", fontSize = 18.sp,
            fontWeight = FontWeight.Bold, color = OrbitGold
        )
        Text(
            "روز تولد، سالگرد ازدواج یا هر مناسبت سالانه را ثبت کن؛ هر سال در همین تاریخ شمسی یادآوری می‌شود. اعلان در روز مقرر هنگام باز کردن برنامه می‌آید.",
            fontSize = 13.sp, color = OrbitSoft, lineHeight = 22.sp
        )
        if (annualItems.isEmpty()) {
            Text(
                "هنوز یادآور تقویمی ثبت نکرده‌ای.",
                fontSize = 14.sp, color = Color.White
            )
        } else {
            annualItems.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(20.dp), color = OrbitCard,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.kind.titleFa} ${item.name}",
                                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White
                            )
                            Text(
                                "${item.dateLabelFa} · یادآوری: ${item.remindLabelFa} · ${item.roomLabel}",
                                fontSize = 12.sp, color = OrbitSoft
                            )
                        }
                        TextButton(onClick = {
                            annualStore.delete(room, item.id)
                            annualItems = annualStore.items(room)
                        }) { Text("حذف", color = Color(0xFFFCA5A5)) }
                    }
                }
            }
        }
        Text(
            "ثبت یادآور تازه", fontSize = 16.sp,
            fontWeight = FontWeight.Bold, color = Color.White
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            AnnualKind.entries.forEach { k ->
                CityChip(k.titleFa, kind == k, Modifier.weight(1f)) { kind = k }
            }
        }
        OutlinedTextField(
            value = name, onValueChange = { name = it },
            label = { Text("نام شخص یا عنوان") }, singleLine = true,
            colors = fieldColors, modifier = Modifier.fillMaxWidth()
        )
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = monthName, onValueChange = { monthName = it },
                label = { Text("ماه شمسی") }, singleLine = true,
                colors = fieldColors, modifier = Modifier.weight(1.2f)
            )
            OutlinedTextField(
                value = dayText, onValueChange = { dayText = it },
                label = { Text("روز") }, singleLine = true,
                colors = fieldColors, modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = yearText, onValueChange = { yearText = it },
                label = { Text("سال (اختیاری)") }, singleLine = true,
                colors = fieldColors, modifier = Modifier.weight(1.2f)
            )
        }
        Text("یادآوری:", fontSize = 13.sp, color = OrbitSoft)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(0 to "همان روز", 1 to "۱ روز قبل", 3 to "۳ روز قبل", 7 to "۷ روز قبل")
                .forEach { (days, label) ->
                    CityChip(label, remindBefore == days, Modifier.weight(1f)) {
                        remindBefore = days
                    }
                }
        }
        feedback?.let {
            Text(it, fontSize = 13.sp, color = AuroraPalette.PaleLime)
        }
        Button(
            onClick = {
                val month = JalaliCalendar.monthNamesFa.indexOf(monthName.trim()) + 1
                val day = dayText.map { ch ->
                    when (ch) {
                        in '۰'..'۹' -> '0' + (ch - '۰')
                        in '٠'..'٩' -> '0' + (ch - '٠')
                        else -> ch
                    }
                }.joinToString("").toIntOrNull()
                val year = yearText.map { ch ->
                    if (ch in '۰'..'۹') '0' + (ch - '۰') else ch
                }.joinToString("").toIntOrNull()
                val created = if (month in 1..12 && day != null) {
                    annualStore.add(room, kind, name, month, day, year, remindBefore)
                } else {
                    null
                }
                if (created != null) {
                    annualItems = annualStore.items(room)
                    name = ""
                    feedback = "یادآور «${created.kind.titleFa} ${created.name}» برای ${created.dateLabelFa} ثبت شد."
                } else {
                    feedback = "نام، ماه شمسی و روز معتبر را وارد کن؛ مثلاً ماه «دی» و روز «۴»."
                }
            },
            colors = ButtonDefaults.buttonColors(containerColor = OrbitTeal),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp)
        ) {
            Text("ثبت یادآور", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun CityChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp)
            .then(
                if (selected) Modifier.clip(RoundedCornerShape(99.dp))
                    .background(AuroraPalette.Lime)
                else Modifier.navaGlass(cornerDp = 99, alpha = 0.55f)
            )
            .semantics {
                contentDescription = label; role = Role.Tab; this.selected = selected
            }
            .clickable { onClick() }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) AuroraPalette.OnLime else AuroraPalette.Text,
            textAlign = TextAlign.Center
        )
    }
}
