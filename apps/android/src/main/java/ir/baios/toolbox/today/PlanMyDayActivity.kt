package ir.baios.toolbox.today

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.auroraGlass
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import androidx.compose.foundation.layout.size

import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.GlassVoiceBar
import ir.baios.toolbox.voice.VoiceActivity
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

private val TodayBg = AuroraPalette.Ink
private val TodayCardBg = AuroraPalette.ReadingPanel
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
                PlanMyDayScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun PlanMyDayScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val candidates = remember { LocalTodayStore.loadCandidates(context) }
    var decisions by remember { mutableStateOf(LocalTodayStore.decisions(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val activeCards = TodayPlanner.selectTodayCards(candidates, decisions, MAX_TODAY_CARDS)
    val reviewedLaterOrDismissed = candidates.filter { card ->
        val d = decisions[card.id]
        d == CardDecision.SNOOZED || d == CardDecision.DISMISSED
    }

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
                        "حداکثر ۳ کارت مهم امروز از داده‌های همین گوشی؛ همه انتخاب‌ها محلی می‌مانند.",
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
                    "نمایشی و محلی — کارت‌ها فقط از یادآوری، کار، پیشنهاد ذخیره‌شده و نیاز ثبت‌شده روی گوشی (یا نمونه نمایشی) ساخته می‌شوند و هیچ داده‌ای بیرون نمی‌رود.",
                    color = TodayGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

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

            if (activeCards.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = TodayDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "همه کارت‌های امروز رد یا به بعد موکول شده‌اند.",
                            color = TodaySoftText,
                            fontSize = 13.sp
                        )
                        OutlinedButton(
                            onClick = {
                                LocalTodayStore.resetAllDecisions(context)
                                decisions = emptyMap()
                                feedback = "انتخاب‌های محلی بازنشانی شدند."
                            },
                            border = BorderStroke(1.dp, TodayGold)
                        ) {
                            Text("نمایش دوباره کارت‌های امروز", color = TodayGold)
                        }
                    }
                }
            } else {
                activeCards.forEach { card ->
                    val currentDecision = decisions[card.id]
                    TodayItemCard(
                        card = card,
                        decision = currentDecision,
                        onAccept = {
                            decisions = LocalTodayStore.setDecision(context, card.id, CardDecision.ACCEPTED)
                            feedback = "قبول شد (ذخیره روی گوشی): ${card.title}"
                        },
                        onSnooze = {
                            decisions = LocalTodayStore.setDecision(context, card.id, CardDecision.SNOOZED)
                            feedback = "به بعد موکول شد (ذخیره روی گوشی): ${card.title}"
                        },
                        onDismiss = {
                            decisions = LocalTodayStore.setDecision(context, card.id, CardDecision.DISMISSED)
                            feedback = "رد شد (ذخیره روی گوشی): ${card.title}"
                        }
                    )
                }
            }

            if (reviewedLaterOrDismissed.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    "انتخاب‌های قبلی روی گوشی (${reviewedLaterOrDismissed.size})",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TodayGold
                )
                reviewedLaterOrDismissed.forEach { card ->
                    val state = decisions[card.id] ?: return@forEach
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
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(card.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(
                                    "${card.source.label} • ${card.domain.label} • ${state.label}",
                                    color = TodaySoftText,
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(
                                onClick = {
                                    decisions = LocalTodayStore.undoDecision(context, card.id)
                                    feedback = "کارت به فهرست امروز بازگردانده شد: ${card.title}"
                                }
                            ) {
                                Text("بازگردانی", color = TodayGold)
                            }
                        }
                    }
                }
            }

            if (decisions.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        LocalTodayStore.resetAllDecisions(context)
                        decisions = emptyMap()
                        feedback = "همه انتخاب‌های محلی پاک و بازنشانی شدند."
                    },
                    border = BorderStroke(1.dp, TodayGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("بازنشانی همه انتخاب‌های امروز", color = TodayGold)
                }
            }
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
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BadgeChip(text = card.domain.label, color = domainColor)
                BadgeChip(text = card.source.label, color = TodaySoftText)
                if (card.isDemo) {
                    BadgeChip(text = TODAY_DEMO_LABEL, color = TodayGold)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                AuroraIllustration(if (card.domain == CardDomain.PERSONAL) AuroraArt.CHECKLIST else AuroraArt.BUSINESS, Modifier.size(48.dp))
                Text(card.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
            }
            Text(
                "دلیل: ${card.reason}",
                fontSize = 12.sp,
                color = TodaySoftText
            )
            if (decision == CardDecision.ACCEPTED) {
                Text(
                    "وضعیت: قبول‌شده برای امروز (ذخیره محلی)",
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
                    Text("قبول", color = TodayBg, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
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
