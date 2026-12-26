package ir.baios.toolbox.lifeorbit

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava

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
import ir.baios.toolbox.secondmemory.SecondMemoryActivity
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import java.util.Calendar
import kotlin.math.cos
import kotlin.math.sin

private val OrbitBg = AuroraPalette.Ink
private val OrbitDeep = AuroraPalette.ReadingPanel
private val OrbitCard = AuroraPalette.ReadingPanel
private val OrbitTeal = AuroraPalette.ReadingRaised
private val OrbitGold = Color(0xFFD9A441)
private val DeepGreen = Color(0xFF07332F)
private val OrbitSoft = AuroraPalette.Text

/** Previous «دنیای زندگی من» container colours: cream from tiles, deep green from orbit. */
internal fun subcategoryPaletteHex(fromOrbit: Boolean): Pair<Long, Long> =
    if (fromOrbit) 0xFF07332F to 0xFF0A2422 else 0xFFF6F1E7 to 0xFFEFE6D4

private enum class OrbitPage { HOME, MODULES, CALENDAR }

/**
 * «دنیای زندگی من» restored into the unified app, as rosa had it on her
 * phone: منظومه with the ten beautiful domain icons and the golden
 * voice assistant in the centre, کاشی‌ها, گزارش شبانه, دسترسی سریع,
 * ماژول‌ها (۱۳ فعال، ۱ به‌زودی), تقویم with اوقات شرعی همدان and
 * یادآورهای سالانه. Every entry opens a section that already exists;
 * nothing was removed to make room for this screen.
 */
class LifeOrbitActivity : ComponentActivity() {

    private fun openRoute(route: LifeRoute, room: AppRoom) {
        val intent = when (route) {
            LifeRoute.VOICE -> Intent(this, VoiceActivity::class.java)
            LifeRoute.REMINDERS -> Intent(this, RoomRemindersActivity::class.java)
                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.CALENDAR -> Intent(this, RoomCalendarActivity::class.java)
                .putExtra(RoomCalendarActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.SECOND_MEMORY -> Intent(this, SecondMemoryActivity::class.java)
                .putExtra(SecondMemoryActivity.EXTRA_ROOM_ID, room.id)
            LifeRoute.PLAN_DAY -> Intent(this, PlanMyDayActivity::class.java)
            LifeRoute.MY_WEEK -> Intent(this, MyWeekActivity::class.java)
            LifeRoute.WALLET -> Intent(this, WalletActivity::class.java)
            LifeRoute.NEIGHBORHOOD -> Intent(this, NeighborhoodActivity::class.java)
            LifeRoute.MODULES -> Intent(this, ModulesActivity::class.java)
            LifeRoute.NEEDS -> Intent(this, NeedsActivity::class.java)
            LifeRoute.GROUP_BUY -> Intent(this, GroupBuyActivity::class.java)
            LifeRoute.SLOTS -> Intent(this, OpenSlotsTodayActivity::class.java)
            LifeRoute.REVIEWS -> Intent(this, ShopReviewsActivity::class.java)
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
        setContent {
            GlassScreen {
                LifeOrbitScreen(
                    context = this,
                    startPage = startPage,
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
        const val PAGE_CALENDAR = "calendar"
        const val PAGE_MODULES = "modules"
    }
}

@Composable
private fun LifeOrbitScreen(
    context: android.content.Context,
    startPage: OrbitPage,
    onOpenRoute: (LifeRoute, AppRoom) -> Unit,
    onHome: () -> Unit,
    onVoice: () -> Unit
) {
    var page by remember { mutableStateOf(startPage) }
    var roomState by remember { mutableStateOf(LocalRoomStateStore.load(context)) }
    var notice by remember { mutableStateOf<String?>(null) }
    val room = if (roomState.activeRoom == AppRoom.BUSINESS && roomState.businessActivated) {
        AppRoom.BUSINESS
    } else {
        AppRoom.LIFE
    }
    val todayJalali = remember { JalaliCalendar.today() }
    val greeting = remember { lifeGreetingFa(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }

    Surface(Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(Modifier.fillMaxSize().safeDrawingPadding()) {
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
                    Modifier.size(48.dp).clip(CircleShape)
                        .semantics { contentDescription = "تنظیمات"; role = Role.Button }
                        .clickable { onOpenRoute(LifeRoute.MODULES, room) },
                    contentAlignment = Alignment.Center
                ) { Text("⚙️", fontSize = 22.sp) }
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                RoomToggleChip("شخصی", selected = room == AppRoom.LIFE, modifier = Modifier.weight(1f)) {
                    val (next, _) = AppRoomOps.switchTo(roomState, AppRoom.LIFE)
                    roomState = next
                    LocalRoomStateStore.save(context, next)
                    notice = null
                }
                RoomToggleChip("کسب‌وکار", selected = room == AppRoom.BUSINESS, modifier = Modifier.weight(1f)) {
                    if (!roomState.businessActivated) {
                        notice = "بخش کسب‌وکار هنوز فعال نشده است؛ از صفحه خانه، کارت «کسب‌وکار هوشمند» را فعال کنید."
                    } else {
                        val (next, _) = AppRoomOps.switchTo(roomState, AppRoom.BUSINESS)
                        roomState = next
                        LocalRoomStateStore.save(context, next)
                        notice = "شما به بخش کسب‌وکار هوشمند وارد شدید"
                    }
                }
            }
            notice?.let {
                Text(
                    it, fontSize = 12.sp, color = Color(0xFFFFDF8A),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }

            Box(Modifier.weight(1f).fillMaxWidth()) {
                when (page) {
                    OrbitPage.HOME -> OrbitHome(
                        context = context, room = room,
                        onOpenRoute = onOpenRoute, onVoice = onVoice,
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
            Row(
                Modifier.fillMaxWidth().background(OrbitDeep)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OrbitNavItem("🏠", "خانه", false, Modifier.weight(1f)) { onHome() }
                OrbitNavItem("🎙️", "دستیار", false, Modifier.weight(1f)) { onVoice() }
                OrbitNavItem("🔔", "برنامه", false, Modifier.weight(1f)) {
                    onOpenRoute(LifeRoute.REMINDERS, room)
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
        modifier.height(48.dp).clip(RoundedCornerShape(16.dp))
            .background(if (selected) Nava.PrimaryContainer else Color.Transparent)
            .border(1.dp, if (selected) Color.Transparent else OrbitSoft, RoundedCornerShape(16.dp))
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
private fun OrbitIconImage(iconName: String, description: String, modifier: Modifier) {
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
        Modifier.size(size.dp).clip(CircleShape).background(DeepGreen)
            .border(if (listening) 4.dp else 2.dp, OrbitGold, CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size((size * 0.45f).dp)) {
            val w = this.size.width; val h = this.size.height
            // Golden microphone, as in rosa's original design.
            drawRoundRect(
                color = OrbitGold,
                topLeft = Offset(w * 0.36f, h * 0.05f),
                size = androidx.compose.ui.geometry.Size(w * 0.28f, h * 0.52f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.14f, w * 0.14f)
            )
            drawArc(
                color = OrbitGold, startAngle = 0f, sweepAngle = 180f, useCenter = false,
                topLeft = Offset(w * 0.18f, h * 0.28f),
                size = androidx.compose.ui.geometry.Size(w * 0.64f, h * 0.52f),
                style = Stroke(width = w * 0.07f)
            )
            drawLine(
                OrbitGold, Offset(w * 0.5f, h * 0.8f), Offset(w * 0.5f, h * 0.95f),
                strokeWidth = w * 0.07f
            )
        }
    }
}

@Composable
private fun OrbitHome(
    context: android.content.Context,
    room: AppRoom,
    onOpenRoute: (LifeRoute, AppRoom) -> Unit,
    onVoice: () -> Unit,
    onOpenModules: () -> Unit
) {
    var orbit by remember { mutableStateOf(true) }
    var openDomain by remember { mutableStateOf<LifeDomain?>(null) }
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

    // Slow continuous rotation: one revolution in 63 seconds, as designed.
    LaunchedEffect(orbit, shifting, rotationPaused, highlightDomain, openDomain) {
        if (orbit && !shifting && !rotationPaused && highlightDomain == null && openDomain == null) {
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
        val text = heard.replace('ي', 'ی').replace('ك', 'ک')
        val domain = LifeOrbitCatalog.domains.firstOrNull {
            text.contains(it.titleFa) || text.contains(it.fullTitleFa)
        }
        val sub = LifeOrbitCatalog.subcategories.firstOrNull { text.contains(it.titleFa) }
        when {
            sub != null && domain == null -> {
                openFromOrbit = orbit
                openDomain = LifeOrbitCatalog.domains.firstOrNull { it.id == sub.domainId }
                voiceStatus = "شنیدم: «$heard» — ${sub.titleFa} (${sub.status.labelFa})"
                sub.route?.let { onOpenRoute(it, room) }
            }
            domain != null -> {
                if (!orbit) switchMode(true)
                highlightDomain = domain.id
                voiceStatus = "شنیدم: «$heard» — منظومه می‌چرخد تا ${domain.titleFa} جلو بیاید"
                scope.launch {
                    val index = LifeOrbitCatalog.domains.indexOf(domain)
                    rotation.animateTo(
                        orbitRotationToFront(index, rotation.value), tween(900)
                    )
                    highlightDomain = null
                    openFromOrbit = true
                    openDomain = domain
                }
            }
            else -> voiceStatus =
                "شنیدم: «$heard» — اسم یکی از بخش‌ها را بگویید، مثل «سلامت» یا «مالی»"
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
        Modifier.fillMaxSize().verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        val domain = openDomain
        if (domain != null) {
            SubcategoryPage(
                domain = domain,
                fromOrbit = openFromOrbit,
                onBack = { openDomain = null },
                onOpenRoute = { route -> onOpenRoute(route, room) }
            )
        } else {
            // «دنیای زندگی من» exactly as rosa designed it: cream tiles /
            // deep-green orbit, her own icons, golden mic in the heart.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color(0xFFF6F1E7).copy(alpha = 1f - shift)
                                    .compositeOver(DeepGreen),
                                Color(0xFFEFE6D4).copy(alpha = 1f - shift)
                                    .compositeOver(Color(0xFF0A2422))
                            )
                        )
                    ).padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "دنیای زندگی من", fontSize = 26.sp, fontWeight = FontWeight.Bold,
                    color = if (shift > 0.5f) Color.White else DeepGreen
                )
                Text(
                    "۱۰ حوزه، یک خانه",
                    color = if (shift > 0.5f) Color(0xFFCFE8DF) else Color(0xFF5A6B66)
                )
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                        .background(Color(0xFF123B37)).padding(4.dp)
                ) {
                    listOf(false to "کاشی‌ها", true to "منظومه").forEach { (value, label) ->
                        Box(
                            Modifier.weight(1f).clip(RoundedCornerShape(50))
                                .background(
                                    if (orbit == value) Color(0xFFB9F2DF)
                                    else Color.Transparent
                                )
                                .semantics {
                                    contentDescription = label; role = Role.Tab
                                    selected = orbit == value
                                }
                                .clickable { switchMode(value) }
                                .padding(vertical = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                label, fontWeight = FontWeight.Bold,
                                color = if (orbit == value) DeepGreen else Color.White
                            )
                        }
                    }
                }
                if (listening) {
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp))
                            .background(Color(0xFF123B37)).padding(12.dp),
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
                        highlightDomain = highlightDomain,
                        onSelect = { openFromOrbit = false; openDomain = it },
                        onVoice = inPageVoice,
                        listening = listening
                    )
                } else {
                    OrbitView(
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
                        color = if (shift > 0.5f) Color(0xFFFFDF8A) else DeepGreen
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
                    "همه ماژول‌ها", fontSize = 13.sp, color = Color(0xFFFFDF8A),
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
                                .clip(RoundedCornerShape(24.dp)).background(OrbitCard)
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

@Composable
private fun OrbitView(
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
        listOf(300, 220).forEach { size ->
            Box(
                Modifier.size(size.dp).align(Alignment.Center)
                    .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            )
        }
        LifeOrbitCatalog.domains.forEachIndexed { index, domain ->
            val angle = Math.toRadians(orbitAngleDegrees(index, rotationDegrees))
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
                        .clip(CircleShape).background(Color(domain.colorHex))
                        .border(
                            if (highlighted) 3.dp else 0.dp, OrbitGold, CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    OrbitIconImage(
                        domain.iconName, domain.fullTitleFa,
                        Modifier.size(if (highlighted) 84.dp else 56.dp).clip(CircleShape)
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
    highlightDomain: String?,
    onSelect: (LifeDomain) -> Unit,
    onVoice: () -> Unit,
    listening: Boolean
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(0xFF0B4A42), DeepGreen))
                )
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
                color = Color(0xFFCFE8DF), textAlign = TextAlign.Center
            )
        }
        LifeOrbitCatalog.domains.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { domain ->
                    Column(
                        Modifier.weight(1f).height(TILE_HEIGHT_DP.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(Color(domain.colorHex))
                            .border(
                                if (domain.id == highlightDomain) 3.dp else 0.dp,
                                OrbitGold, RoundedCornerShape(24.dp)
                            )
                            .semantics {
                                contentDescription = domain.fullTitleFa; role = Role.Button
                            }
                            .clickable { onSelect(domain) }
                            .padding(14.dp)
                    ) {
                        OrbitIconImage(
                            domain.iconName, domain.fullTitleFa,
                            Modifier.size(48.dp).clip(CircleShape)
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            domain.fullTitleFa, color = Color.White,
                            fontWeight = FontWeight.Bold, maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(46.dp)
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

/** لایه دوم: ۱۰ زیرمجموعه هر حوزه با آیکون‌های رزا و وضعیت صادقانه. */
@Composable
private fun SubcategoryPage(
    domain: LifeDomain,
    fromOrbit: Boolean,
    onBack: () -> Unit,
    onOpenRoute: (LifeRoute) -> Unit
) {
    var selected by remember(domain.id) {
        mutableStateOf<LifeOrbitCatalog.Subcategory?>(null)
    }
    val palette = subcategoryPaletteHex(fromOrbit)
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(listOf(Color(palette.first), Color(palette.second)))
            ).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                .background(
                    Brush.verticalGradient(listOf(Color(domain.colorHex), DeepGreen))
                ).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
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
                    Modifier.size(72.dp).clip(CircleShape)
                        .border(2.dp, OrbitGold, CircleShape)
                )
                Column {
                    Text(
                        domain.fullTitleFa, color = Color.White, fontSize = 24.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text("۱۰ زیرمجموعه؛ روی هر کدام بزنید", color = Color(0xFFCFE8DF))
                }
            }
        }
        LifeOrbitCatalog.subcategoriesOf(domain.id).chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                rowItems.forEach { sub ->
                    val soon = sub.status == LifeOrbitCatalog.SubStatus.SOON
                    Column(
                        Modifier.weight(1f).height(TILE_HEIGHT_DP.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                if (soon) Color(domain.colorHex).copy(alpha = 0.55f)
                                else Color(domain.colorHex)
                            )
                            .semantics {
                                contentDescription = sub.titleFa; role = Role.Button
                            }
                            .clickable {
                                if (sub.route != null) onOpenRoute(sub.route)
                                else selected = sub
                            }.padding(14.dp)
                    ) {
                        Box(
                            Modifier.size(64.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFFF6F1E7))
                                .padding(4.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            OrbitIconImage(
                                sub.iconName, sub.titleFa,
                                Modifier.fillMaxSize()
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            sub.titleFa, color = Color.White,
                            fontWeight = FontWeight.Bold, maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.height(46.dp)
                        )
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .background(
                                    if (soon) Color.White.copy(alpha = 0.25f)
                                    else OrbitGold
                                ).padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                sub.status.labelFa, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (soon) Color.White else DeepGreen
                            )
                        }
                    }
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
                        Modifier.size(84.dp).clip(CircleShape)
                    )
                    Text(
                        "به‌زودی", fontWeight = FontWeight.Bold,
                        color = Color(domain.colorHex)
                    )
                    Text(sub.descriptionFa, textAlign = TextAlign.Center)
                    Text(
                        "این قابلیت هنوز ساخته نشده است و در نوبت توسعه است.",
                        textAlign = TextAlign.Center
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { selected = null }) { Text("باشه") }
            }
        )
    }
}

private fun Color.compositeOver(background: Color): Color = Color(
    red = red * alpha + background.red * (1 - alpha),
    green = green * alpha + background.green * (1 - alpha),
    blue = blue * alpha + background.blue * (1 - alpha), alpha = 1f
)

@Composable
private fun NightlyReportCard(context: android.content.Context, room: AppRoom) {
    val lines = remember(room) {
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
        NightlyReport.build(doneToday, openToday, overdue, tomorrow, annualSoon)
    }
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = Color(0xFF3B82F6),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "گزارش شبانه", fontSize = 19.sp,
                fontWeight = FontWeight.Bold, color = Color.White
            )
            lines.forEach { line ->
                Text(line, fontSize = 14.sp, color = Color.White, lineHeight = 24.sp)
            }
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
                    fontWeight = FontWeight.Bold, color = Color(0xFFFFDF8A)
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
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(module.colorHex))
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
                                color = Color(0xFFFFDF8A)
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
    Surface(shape = RoundedCornerShape(99.dp), color = Color(0xFFFFDF8A)) {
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
        focusedLabelColor = Color(0xFFFFDF8A),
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
                        fontWeight = FontWeight.Bold, color = Color(0xFFFFDF8A)
                    )
                    Text("انتخاب شهر", fontSize = 13.sp, color = Color(0xFFCFFAFE))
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
                                    .background(Color(0xFF155E75))
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(label, fontSize = 14.sp, color = Color.White)
                                Text(
                                    time, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = Color(0xFFFFDF8A)
                                )
                            }
                        }
                    }
                }
                Text(
                    "محاسبه آفلاین روی گوشی با روش تهران است و ممکن است چند دقیقه با جدول رسمی تفاوت داشته باشد.",
                    fontSize = 12.sp, color = Color(0xFFCFFAFE), lineHeight = 20.sp
                )
            }
        }

        // یادآورهای تقویمی سالانه
        Text(
            "یادآورهای تقویمی سالانه", fontSize = 18.sp,
            fontWeight = FontWeight.Bold, color = Color(0xFFC7D2FE)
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
            Text(it, fontSize = 13.sp, color = Color(0xFFFFDF8A))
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
        modifier.height(48.dp).clip(RoundedCornerShape(99.dp))
            .background(if (selected) Color(0xFFCFFAFE) else Color(0xFF1E3A8A))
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
            color = if (selected) Color(0xFF155E75) else Color.White,
            textAlign = TextAlign.Center
        )
    }
}
