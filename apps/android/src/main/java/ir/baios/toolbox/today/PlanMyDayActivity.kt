package ir.baios.toolbox.today

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import ir.baios.toolbox.nava.GlassVoiceBar
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.auroraGlass
import ir.baios.toolbox.voice.VoiceActivity

private val TodayBg = AuroraPalette.Ink
private val TodayDeep = AuroraPalette.Inset
private val TodayGold = AuroraPalette.Lime
private val TodaySoftText = AuroraPalette.Text
private val PersonalTint = Color(0xFF81D4FA)
private val BusinessTint = Color(0xFFFFCC80)

class PlanMyDayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                PlanMyDayScreen(context = this, onBack = { finish() })
            }
        }
    }
}

@Composable
private fun PlanMyDayScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    val candidates = remember { LocalTodayStore.loadCandidates(context, today) }
    var responses by remember { mutableStateOf(LocalTodayStore.responses(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val activeCards = TodayPlanner.selectTodayCards(candidates, responses, today)
    val todayDecisions = responses
        .filter { it.jalaliDate == today }
        .associate { it.cardId to it.decision }
    val answeredLaterOrDismissed = candidates.filter { card ->
        val decision = todayDecisions[card.id]
        decision == CardDecision.SNOOZED || decision == CardDecision.DISMISSED
    }
    val report = TodayPlanner.report(responses, today)

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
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
                            "امروزم را بچین",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = TodayGold
                        )
                        Text(
                            "${today.formatLongFa()}؛ حداکثر ۳ کارت از یادآوری‌ها، کارها، هدف‌ها و حافظه دوم همین گوشی.",
                            fontSize = 12.sp,
                            color = TodaySoftText
                        )
                    }
                    TextButton(onClick = onBack) {
                        Text("بازگشت", color = TodayGold, fontSize = 15.sp)
                    }
                }

                GlassVoiceBar(onVoice = {
                    context.startActivity(Intent(context, VoiceActivity::class.java))
                })

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TodayGold.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, TodayGold.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "فقط داده واقعی روی گوشی؛ اگر یادآوری، کار، هدف یا یادداشت تازه‌ای نباشد، کارت ساختگی نشان داده نمی‌شود و پاسخ‌ها فقط روی همین گوشی می‌مانند.",
                        color = TodayGold,
                        fontSize = 12.sp,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                DailyLoopReportCard(report)

                feedback?.let { message ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TodayDeep,
                        border = BorderStroke(1.dp, TodayGold.copy(alpha = 0.5f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            message,
                            color = Color.White,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                Text(
                    "کارت‌های مهم امروز (${activeCards.size} از $MAX_TODAY_CARDS)",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )

                if (candidates.isEmpty()) {
                    EmptyTodayCard()
                } else if (activeCards.isEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = TodayDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "برای امروز کارت باز دیگری نمانده است؛ پاسخ‌های امروز پایین صفحه قابل بازگردانی‌اند.",
                            color = TodaySoftText,
                            fontSize = 13.sp,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                } else {
                    activeCards.forEach { card ->
                        TodayItemCard(
                            card = card,
                            decision = todayDecisions[card.id],
                            onAccept = {
                                responses = LocalTodayStore.setDecision(
                                    context, card.id, CardDecision.ACCEPTED, today
                                )
                                feedback = "قبول شد و روی گوشی ثبت شد: ${card.title}"
                            },
                            onSnooze = {
                                responses = LocalTodayStore.setDecision(
                                    context, card.id, CardDecision.SNOOZED, today
                                )
                                feedback = "برای امروز موکول شد و روی گوشی ثبت شد: ${card.title}"
                            },
                            onDismiss = {
                                responses = LocalTodayStore.setDecision(
                                    context, card.id, CardDecision.DISMISSED, today
                                )
                                feedback = "برای امروز رد شد و روی گوشی ثبت شد: ${card.title}"
                            }
                        )
                    }
                }

                if (answeredLaterOrDismissed.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "پاسخ‌های امروز (${answeredLaterOrDismissed.size})",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TodayGold
                    )
                    answeredLaterOrDismissed.forEach { card ->
                        val state = todayDecisions[card.id] ?: return@forEach
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = TodayDeep,
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                Modifier.fillMaxWidth().padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(
                                    Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    Text(
                                        card.title,
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                    Text(
                                        "${card.source.label} • ${card.domain.label} • ${state.label}",
                                        color = TodaySoftText,
                                        fontSize = 11.sp
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        responses = LocalTodayStore.undoDecision(
                                            context, card.id, today
                                        )
                                        feedback = "کارت به فهرست امروز بازگردانده شد: ${card.title}"
                                    }
                                ) {
                                    Text("بازگردانی", color = TodayGold)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DailyLoopReportCard(report: DailyLoopReport) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TodayDeep,
        border = BorderStroke(1.dp, TodayGold.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                "گزارش ۵ از ۷",
                color = TodayGold,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "در ۷ روز گذشته، در ${report.recordedDaysInLastSeven} روز پاسخ ثبت شده و در ${report.acceptedDaysInLastSeven} روز دست‌کم یک کارت قبول شده است.",
                color = Color.White,
                fontSize = 13.sp
            )
            Text(
                if (report.goalReached) {
                    "هدف پنج روز قبول‌شده در این بازه رسیده است."
                } else {
                    "هدف، قبول دست‌کم یک کارت در ۵ روز از ۷ روز است؛ روز بدون پاسخ شمرده نمی‌شود."
                },
                color = TodaySoftText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun EmptyTodayCard() {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TodayDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                "امروز داده‌ای برای چیدن نیست.",
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                "یک یادآوری شمسی، کار، هدف یا یادداشت تازه در حافظه دوم ثبت کن؛ کارت واقعی از همان داده ساخته می‌شود.",
                color = TodaySoftText,
                fontSize = 13.sp
            )
        }
    }
}

@Composable
private fun TodayItemCard(
    card: TodayCard,
    decision: CardDecision?,
    onAccept: () -> Unit,
    onSnooze: () -> Unit,
    onDismiss: () -> Unit
) {
    val domainColor = if (card.domain == CardDomain.PERSONAL) PersonalTint else BusinessTint
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = Modifier.fillMaxWidth().auroraGlass(20, .74f, domainColor)
    ) {
        Column(
            Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BadgeChip(text = card.domain.label, color = domainColor)
                BadgeChip(text = card.source.label, color = TodaySoftText)
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                AuroraIllustration(
                    if (card.domain == CardDomain.PERSONAL) {
                        AuroraArt.CHECKLIST
                    } else {
                        AuroraArt.BUSINESS
                    },
                    Modifier.size(48.dp)
                )
                Text(
                    card.title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "دلیل: ${card.reason}",
                fontSize = 12.sp,
                color = TodaySoftText
            )
            if (decision == CardDecision.ACCEPTED) {
                Text(
                    "وضعیت: قبول‌شده برای امروز و ثبت‌شده روی گوشی",
                    fontSize = 12.sp,
                    color = Color(0xFFE5FFA4),
                    fontWeight = FontWeight.Medium
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onAccept,
                    modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = TodayGold)
                ) {
                    Text(
                        "قبول",
                        color = TodayBg,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                OutlinedButton(
                    onClick = onSnooze,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, TodayGold)
                ) {
                    Text("بعداً", color = TodayGold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("رد", color = Color(0xFFFFB4B4), fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
private fun BadgeChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.2f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.45f))
    ) {
        Text(
            text = text,
            color = color,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
        )
    }
}
