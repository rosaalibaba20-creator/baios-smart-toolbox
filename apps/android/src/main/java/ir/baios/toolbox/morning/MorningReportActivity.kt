package ir.baios.toolbox.morning

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val MornBg = AuroraPalette.Ink
private val MornCard = AuroraPalette.ReadingPanel
private val MornDeep = AuroraPalette.Inset
private val MornGold = AuroraPalette.Lime
private val MornSoftText = AuroraPalette.Text
private val MornSaved = AuroraPalette.PaleLime
private val MornWarn = Color(0xFFFFD180)
private val MornDanger = Color(0xFFFFB4B4)

private data class PendingManagerDecision(
    val priority: DayPriority,
    val decision: ManagerDecision
)

/**
 * Local-only screen for «گزارش صبحگاهی و مدیر روز».
 * Reads only real on-device records (today's Jalali reminders, upcoming reminders, voice tasks/goals,
 * and Plan My Day loop). Shows an honest empty state when no data exists.
 * Day Manager displays at most 3 priorities with short reasons; accept/later/reject responses stay
 * strictly on-device per room.
 * Zero messages, calls, payments, shop connections, or server uploads.
 */
class MorningReportActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                MorningReportScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun MorningReportScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MorningReportContent(context = context, onBack = onBack)
    }
}

@Composable
private fun MorningReportContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var activeRoom by remember { mutableStateOf(AppRoom.LIFE) }
    val snapshot = remember(activeRoom, today) {
        LocalMorningReportStore.loadSnapshot(context, activeRoom, today)
    }
    var responses by remember(activeRoom) {
        mutableStateOf(LocalMorningReportStore.loadResponses(context, activeRoom))
    }
    var pendingDecision by remember { mutableStateOf<PendingManagerDecision?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "گزارش صبحگاهی و مدیر روز",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = MornGold
                    )
                    Text(
                        today.formatLongFa() + " — فقط از داده‌های واقعی روی همین گوشی.",
                        fontSize = 12.sp,
                        color = MornSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = MornGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MornGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MornGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی و صادقانه — هیچ عدد یا کار ساختگی تولید نمی‌شود. داده شخصی و کسب‌وکار جدا می‌مانند و بدون پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور است.",
                    color = MornGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeRoom == AppRoom.LIFE,
                    onClick = {
                        activeRoom = AppRoom.LIFE
                        feedback = null
                    },
                    label = { Text("شخصی (زندگی)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MornGold,
                        selectedLabelColor = MornBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeRoom == AppRoom.BUSINESS,
                    onClick = {
                        activeRoom = AppRoom.BUSINESS
                        feedback = null
                    },
                    label = { Text("کسب‌وکار (جدا)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MornGold,
                        selectedLabelColor = MornBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MornDeep,
                    border = BorderStroke(1.dp, MornGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            // Honest factual summary grid
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MornCard),
                border = BorderStroke(1.4.dp, MornGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("خلاصه امروز", color = MornGold, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBox("یادآوری امروز", snapshot.todayReminders.size, MornSaved, Modifier.weight(1f))
                        StatBox("مهلت نزدیک", snapshot.upcomingReminders.size + snapshot.overdueReminders.size, MornWarn, Modifier.weight(1f))
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        StatBox("کارها و هدف‌ها", snapshot.tasks.size + snapshot.goals.size, MornGold, Modifier.weight(1f))
                        StatBox("پاسخ «امروزم را بچین»", snapshot.todayLoopTotalResponses, MornSoftText, Modifier.weight(1f))
                    }
                    Text(
                        "حلقه هفت‌روزه «امروزم را بچین»: " +
                            "${MorningReportBuilder.countLabel(snapshot.loopReport.acceptedDaysInLastSeven)} از " +
                            "${MorningReportBuilder.countLabel(snapshot.loopReport.goalDays)} روز قبول‌شده " +
                            "(در ${MorningReportBuilder.countLabel(snapshot.loopReport.windowDays)} روز اخیر).",
                        color = MornSoftText,
                        fontSize = 12.sp
                    )
                }
            }

            // Day Manager — at most 3 real priorities
            Text(
                "مدیر روز (حداکثر ۳ اولویت)",
                color = MornGold,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )

            if (snapshot.priorities.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MornCard,
                    border = BorderStroke(1.dp, MornGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "هنوز هیچ یادآوری، مهلت، کار یا هدفی در بخش ${if (activeRoom == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} روی این گوشی ثبت نشده است؛ بنابراین اولویت ساختگی نمایش داده نمی‌شود.",
                        color = MornSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                snapshot.priorities.forEach { priority ->
                    val currentDecision = MorningReportBuilder.decisionForToday(responses, priority.id, today)
                    PriorityCard(
                        priority = priority,
                        decision = currentDecision,
                        onChoose = { dec -> pendingDecision = PendingManagerDecision(priority, dec) }
                    )
                }
            }

            // Honest factual detail sections
            if (!snapshot.isCompletelyEmpty) {
                if (snapshot.todayReminders.isNotEmpty()) {
                    SimpleListCard(
                        title = "یادآوری‌های شمسی امروز",
                        lines = snapshot.todayReminders.map { r ->
                            val t = if (r.timeLabel.isNotBlank()) " — ساعت ${MorningReportBuilder.toPersianDigits(r.timeLabel)}" else ""
                            "${r.title}$t"
                        },
                        accent = MornSaved
                    )
                }
                if (snapshot.overdueReminders.isNotEmpty() || snapshot.upcomingReminders.isNotEmpty()) {
                    val lines = buildList {
                        snapshot.overdueReminders.forEach { r ->
                            add("گذشته: ${r.title} (${r.dateNumericFa})")
                        }
                        snapshot.upcomingReminders.forEach { r ->
                            val next = r.nextOccurrence(today)?.formatNumericFa().orEmpty()
                            add("نزدیک: ${r.title} ($next)")
                        }
                    }
                    SimpleListCard(
                        title = "مهلت‌های نزدیک و گذشته",
                        lines = lines,
                        accent = MornWarn
                    )
                }
                if (snapshot.tasks.isNotEmpty() || snapshot.goals.isNotEmpty()) {
                    val lines = buildList {
                        snapshot.tasks.forEach { add("کار: $it") }
                        snapshot.goals.forEach { add("هدف: $it") }
                    }
                    SimpleListCard(
                        title = "کارها و هدف‌های روی گوشی",
                        lines = lines,
                        accent = MornGold
                    )
                }
            }
        }
    }

    pendingDecision?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingDecision = null },
            title = { Text("تأیید لمسی پاسخ مدیر روز") },
            text = {
                Text(
                    "اولویت: «${req.priority.title}»\n" +
                        "پاسخ: «${req.decision.titleFa}»\n\n" +
                        "این پاسخ فقط روی همین گوشی در بخش ${if (activeRoom == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} ذخیره می‌شود و هیچ داده‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        responses = LocalMorningReportStore.setDecision(
                            context, activeRoom, req.priority.id, req.decision, today
                        )
                        feedback = "پاسخ «${req.decision.titleFa}» برای «${req.priority.title}» روی گوشی ثبت شد."
                        pendingDecision = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MornGold)
                ) {
                    Text("تأیید و ذخیره", color = MornBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDecision = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun StatBox(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = MornDeep, modifier = modifier) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(MorningReportBuilder.countLabel(count), color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = MornSoftText, fontSize = 10.sp)
        }
    }
}

@Composable
private fun PriorityCard(
    priority: DayPriority,
    decision: ManagerDecision?,
    onChoose: (ManagerDecision) -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MornCard),
        border = BorderStroke(1.3.dp, MornGold.copy(alpha = if (decision != null) 0.85f else 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "اولویت ${MorningReportBuilder.countLabel(priority.rank)} • ${priority.sourceLabelFa}",
                    color = MornGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                decision?.let {
                    Text(
                        "پاسخ امروز: ${it.titleFa}",
                        color = when (it) {
                            ManagerDecision.ACCEPT -> MornSaved
                            ManagerDecision.LATER -> MornWarn
                            ManagerDecision.REJECT -> MornDanger
                        },
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Text(priority.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
            Surface(shape = RoundedCornerShape(10.dp), color = MornDeep, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "دلیل: ${priority.reasonFa}",
                    color = MornSoftText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(10.dp)
                )
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = { onChoose(ManagerDecision.ACCEPT) },
                    colors = ButtonDefaults.buttonColors(containerColor = MornGold),
                    modifier = Modifier.weight(1f)
                ) { Text("قبول", color = MornBg, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = { onChoose(ManagerDecision.LATER) },
                    border = BorderStroke(1.dp, MornWarn),
                    modifier = Modifier.weight(1f)
                ) { Text("بعداً", color = MornWarn, fontSize = 12.sp) }
                OutlinedButton(
                    onClick = { onChoose(ManagerDecision.REJECT) },
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.weight(1f)
                ) { Text("رد", color = MornDanger, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun SimpleListCard(title: String, lines: List<String>, accent: Color) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MornCard),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = accent, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            lines.forEach { line ->
                Text("• $line", color = MornSoftText, fontSize = 12.sp)
            }
        }
    }
}
