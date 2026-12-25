package ir.baios.toolbox.lifeorbit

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
import androidx.compose.animation.core.animateFloatAsState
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

private val OrbitBg = Color(0xFF101E8F)
private val OrbitDeep = Color(0xFF0B1466)
private val OrbitCard = Color(0xFF1D3ED8)
private val OrbitTeal = Color(0xFF0E7490)
private val OrbitGold = Color(0xFFC9A227)
private val OrbitSoft = Color(0xFFC7D2FE)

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
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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

    Surface(Modifier.fillMaxSize(), color = OrbitBg) {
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
                    Modifier.size(52.dp).clip(CircleShape).background(Color.White)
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
            .background(if (selected) Color(0xFF8A7A1F) else Color.Transparent)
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
            color = Color.White
        )
    }
}

@Composable
private fun OrbitNavItem(
    emoji: String, label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit
) {
    Column(
        modifier.clip(RoundedCornerShape(18.dp))
            .background(if (selected) Color(0xFF8A7A1F) else Color.Transparent)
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
            color = Color.White
        )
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
    var tiles by remember { mutableStateOf(false) }
    var selectedDomain by remember { mutableStateOf<LifeDomain?>(null) }
    var spinTarget by remember { mutableStateOf(0f) }
    var voiceStatus by remember { mutableStateOf<String?>(null) }
    var listening by remember { mutableStateOf(false) }

    fun openByName(heard: String) {
        val text = heard.replace('ي', 'ی').replace('ك', 'ک')
        val domain = LifeOrbitCatalog.domains.firstOrNull { text.contains(it.titleFa) }
        val child = LifeOrbitCatalog.children.entries.firstNotNullOfOrNull { (id, kids) ->
            kids.firstOrNull { text.contains(it.titleFa) }?.let { id to it }
        }
        when {
            domain != null -> {
                val index = LifeOrbitCatalog.domains.indexOf(domain)
                // منظومه می‌چرخد تا حوزه گفته‌شده بالا بیاید و لایه دومش باز شود.
                spinTarget = -index * 36f
                selectedDomain = domain
                voiceStatus = "شنیدم: «$heard» — ${domain.titleFa} باز شد"
            }
            child != null -> {
                selectedDomain = LifeOrbitCatalog.domains.firstOrNull { it.id == child.first }
                voiceStatus = "شنیدم: «$heard»"
                onOpenRoute(child.second.route, room)
            }
            else -> voiceStatus = "شنیدم: «$heard» — اسم یکی از بخش‌ها را بگویید، مثل «سلامت» یا «مالی»"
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
        // «دنیای زندگی من» — ۱۰ حوزه، یک خانه — منظومه/کاشی‌ها
        Surface(
            shape = RoundedCornerShape(30.dp),
            color = Color(0xFF0B3B5E),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    "دنیای زندگی من",
                    fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color.White
                )
                Text("۱۰ حوزه، یک خانه", fontSize = 14.sp, color = Color(0xFFCFFAFE))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(99.dp))
                        .background(Color(0xFF155E75)).padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ViewToggleChip("کاشی‌ها", tiles, Modifier.weight(1f)) { tiles = true }
                    ViewToggleChip("منظومه", !tiles, Modifier.weight(1f)) { tiles = false }
                }
                if (tiles) {
                    TilesView(
                        selected = selectedDomain,
                        onSelect = { domain ->
                            if (selectedDomain?.id == domain.id) {
                                onOpenRoute(domain.route, room)
                            } else {
                                selectedDomain = domain
                            }
                        },
                        onVoice = inPageVoice
                    )
                } else {
                    OrbitView(
                        spinTarget = spinTarget,
                        selected = selectedDomain,
                        onSelect = { domain ->
                            if (selectedDomain?.id == domain.id) {
                                onOpenRoute(domain.route, room)
                            } else {
                                selectedDomain = domain
                            }
                        },
                        onVoice = inPageVoice
                    )
                }
                voiceStatus?.let { status ->
                    Text(
                        (if (listening) "🔴 " else "") + status,
                        fontSize = 13.sp, color = Color(0xFFFFDF8A)
                    )
                }
                selectedDomain?.let { domain ->
                    // The little white bubble above the icon, as rosa designed it.
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color.White,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(domain.emoji, fontSize = 30.sp)
                            Column(Modifier.weight(1f)) {
                                Text(
                                    domain.titleFa, fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold, color = Color(0xFF1E293B)
                                )
                                Text(domain.descriptionFa, fontSize = 13.sp, color = Color(0xFF475569))
                            }
                            Button(
                                onClick = { onOpenRoute(domain.route, room) },
                                colors = ButtonDefaults.buttonColors(containerColor = OrbitTeal),
                                shape = RoundedCornerShape(14.dp)
                            ) { Text("ورود", color = Color.White) }
                        }
                    }
                    // لایه دوم: آیکون‌های همان حوزه با کلیک می‌آیند.
                    val kids = LifeOrbitCatalog.children[domain.id].orEmpty()
                    if (kids.isNotEmpty()) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            kids.forEach { kid ->
                                Column(
                                    Modifier.weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .background(Color.White)
                                        .semantics { contentDescription = kid.titleFa; role = Role.Button }
                                        .clickable { onOpenRoute(kid.route, room) }
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(kid.emoji, fontSize = 30.sp)
                                    Text(
                                        kid.titleFa, fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold, color = Color(0xFF1E293B)
                                    )
                                    Text(
                                        kid.descriptionFa, fontSize = 11.sp,
                                        color = Color(0xFF475569), lineHeight = 16.sp
                                    )
                                }
                            }
                        }
                    }
                }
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

@Composable
private fun ViewToggleChip(label: String, selected: Boolean, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier.height(48.dp).clip(RoundedCornerShape(99.dp))
            .background(if (selected) Color(0xFFCFFAFE) else Color.Transparent)
            .semantics {
                contentDescription = label; role = Role.Tab; this.selected = selected
            }
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(
            label, fontSize = 15.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color(0xFF155E75) else Color.White
        )
    }
}

@Composable
private fun OrbitView(
    spinTarget: Float,
    selected: LifeDomain?,
    onSelect: (LifeDomain) -> Unit,
    onVoice: () -> Unit
) {
    val transition = rememberInfiniteTransition(label = "orbit")
    val ringRotation by transition.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(63000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ring"
    )
    val halo by transition.animateFloat(
        initialValue = 1f, targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(1600, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "halo"
    )
    val spin by animateFloatAsState(
        targetValue = spinTarget,
        animationSpec = tween(900, easing = LinearEasing),
        label = "spin"
    )
    BoxWithConstraints(Modifier.fillMaxWidth().height(360.dp)) {
        val size = minOf(maxWidth, 360.dp)
        val center = size / 2
        val radius = size / 2 - 44.dp
        Canvas(
            Modifier.size(size).align(Alignment.Center).rotate(ringRotation)
        ) {
            val c = Offset(this.size.width / 2, this.size.height / 2)
            drawCircle(
                color = Color.White.copy(alpha = 0.35f),
                radius = this.size.minDimension / 2 - 44.dp.toPx(),
                center = c, style = Stroke(width = 2f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.18f),
                radius = this.size.minDimension / 2 - 78.dp.toPx(),
                center = c, style = Stroke(width = 2f)
            )
        }
        LifeOrbitCatalog.domains.forEachIndexed { index, domain ->
            val angle = Math.toRadians(-90.0 + index * 36.0 + spin)
            val x = center + radius * cos(angle).toFloat() - 34.dp
            val y = center + radius * sin(angle).toFloat() - 34.dp
            Column(
                Modifier.offset(x = x, y = y).width(68.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    Modifier.size(56.dp).clip(CircleShape)
                        .background(Color(domain.colorHex))
                        .border(
                            if (selected?.id == domain.id) 3.dp else 0.dp,
                            Color.White, CircleShape
                        )
                        .semantics { contentDescription = domain.titleFa; role = Role.Button }
                        .clickable { onSelect(domain) },
                    contentAlignment = Alignment.Center
                ) { Text(domain.emoji, fontSize = 27.sp) }
                Text(
                    domain.titleFa, fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    color = Color.White, textAlign = TextAlign.Center, maxLines = 1
                )
            }
        }
        // Golden microphone in the heart of the orbit: «دستیار هوشمند».
        Column(
            Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier.size(104.dp).scale(halo).clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFF134E4A), Color(0xFF0F766E))
                        )
                    )
                    .border(3.dp, OrbitGold, CircleShape)
                    .semantics { contentDescription = "دستیار هوشمند"; role = Role.Button }
                    .clickable { onVoice() },
                contentAlignment = Alignment.Center
            ) { Text("🎙️", fontSize = 48.sp) }
            Text(
                "دستیار هوشمند", fontSize = 17.sp,
                fontWeight = FontWeight.Bold, color = Color.White
            )
        }
    }
}

@Composable
private fun TilesView(
    selected: LifeDomain?,
    onSelect: (LifeDomain) -> Unit,
    onVoice: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = Color(0xFF134E4A),
            modifier = Modifier.fillMaxWidth()
                .semantics { contentDescription = "دستیار هوشمند"; role = Role.Button }
                .clickable { onVoice() }
        ) {
            Column(
                Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    Modifier.size(84.dp).clip(CircleShape)
                        .border(3.dp, OrbitGold, CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("🎙️", fontSize = 40.sp) }
                Text(
                    "دستیار هوشمند", fontSize = 19.sp,
                    fontWeight = FontWeight.Bold, color = Color.White
                )
                Text(
                    "قلب برنامه؛ برای شروع، میکروفون را بزنید و صحبت کنید",
                    fontSize = 13.sp, color = Color(0xFFCFFAFE), textAlign = TextAlign.Center
                )
            }
        }
        LifeOrbitCatalog.domains.chunked(2).forEach { rowItems ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                rowItems.forEach { domain ->
                    Column(
                        Modifier.weight(1f).height(128.dp)
                            .clip(RoundedCornerShape(26.dp))
                            .background(Color(domain.colorHex))
                            .border(
                                if (selected?.id == domain.id) 3.dp else 0.dp,
                                Color.White, RoundedCornerShape(26.dp)
                            )
                            .semantics { contentDescription = domain.titleFa; role = Role.Button }
                            .clickable { onSelect(domain) }
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(domain.emoji, fontSize = 34.sp)
                        Text(
                            domain.titleFa, fontSize = 16.sp,
                            fontWeight = FontWeight.Bold, color = Color.White
                        )
                        Text(
                            domain.descriptionFa, fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.9f), lineHeight = 19.sp
                        )
                    }
                }
            }
        }
    }
}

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
            "امروز: ${todayJalali.formatLongFa()} (${todayJalali.formatNumericFa()})",
            fontSize = 14.sp, color = OrbitSoft
        )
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
