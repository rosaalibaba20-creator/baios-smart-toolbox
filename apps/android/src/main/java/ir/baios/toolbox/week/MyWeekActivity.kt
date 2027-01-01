package ir.baios.toolbox.week

import ir.baios.toolbox.ui.AuroraPalette
import ir.baios.toolbox.ui.auroraGlass
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import androidx.compose.foundation.layout.size

import ir.baios.toolbox.nava.GlassScreen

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val WeekBg = AuroraPalette.Ink
private val WeekCard = AuroraPalette.ReadingPanel
private val WeekDeep = AuroraPalette.Inset
private val WeekGold = AuroraPalette.Lime
private val WeekSoftText = AuroraPalette.Text
private val WeekWarn = Color(0xFFFFD180)

class MyWeekActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                MyWeekScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun MyWeekScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val summary = remember { LocalMyWeekStore.loadWeeklySummary(context) }
    var interests by remember { mutableStateOf(LocalMyWeekStore.loadInterests(context)) }
    var newInterestInput by remember { mutableStateOf("") }
    var editingInterest by remember { mutableStateOf<UserInterest?>(null) }
    var editText by remember { mutableStateOf("") }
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
                        "هفته من (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = WeekGold
                    )
                    Text(
                        "خلاصه ساده هفته و علاقه‌هایی که خودتان انتخاب کرده‌اید؛ فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = WeekSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = WeekGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WeekGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, WeekGold.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("نمایشی و محلی — هیچ داده‌ای بیرون گوشی نمی‌رود", color = WeekGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(WEEK_PRIVACY_NOTE, color = WeekWarn, fontSize = 12.sp)
                }
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WeekDeep,
                    border = BorderStroke(1.dp, WeekGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Text(
                "خلاصه هفته روی گوشی (نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard("ابزارهای استفاده‌شده", summary.toolsUsedCount, Modifier.weight(1f))
                SummaryMetricCard("پیشنهادهای ذخیره‌شده", summary.savedOffersCount, Modifier.weight(1f))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SummaryMetricCard("بلیت‌های نمایشی", summary.demoTicketsCount, Modifier.weight(1f))
                SummaryMetricCard("مغازه‌های دنبال‌شده", summary.followedShopsCount, Modifier.weight(1f))
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "علاقه‌های انتخابی شما (${interests.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth().auroraGlass(18, .72f)
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = newInterestInput,
                        onValueChange = { newInterestInput = it },
                        label = { Text("افزودن علاقه جدید (فقط روی گوشی)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = WeekGold,
                            unfocusedBorderColor = WeekSoftText.copy(alpha = 0.4f),
                            focusedLabelColor = WeekGold,
                            unfocusedLabelColor = WeekSoftText
                        )
                    )
                    Button(
                        onClick = {
                            val (updated, added) = MyWeekOps.addInterest(interests, newInterestInput)
                            if (added) {
                                interests = updated
                                LocalMyWeekStore.saveInterests(context, updated)
                                feedback = "علاقه «${newInterestInput.trim()}» فقط روی همین گوشی اضافه شد."
                                newInterestInput = ""
                            } else {
                                feedback = "علاقه خالی یا تکراری است."
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = WeekGold)
                    ) {
                        Text("افزودن علاقه", color = WeekBg, fontWeight = FontWeight.SemiBold)
                    }
                }
            }

            if (interests.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WeekDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("هیچ علاقه‌ای انتخاب نشده است.", color = WeekSoftText, fontSize = 13.sp)
                        OutlinedButton(
                            onClick = {
                                interests = LocalMyWeekStore.resetInterests(context)
                                feedback = "علاقه‌های نمونه پیش‌فرض بازگردانده شدند."
                            },
                            border = BorderStroke(1.dp, WeekGold)
                        ) {
                            Text("بازگردانی علاقه‌های نمایشی", color = WeekGold)
                        }
                    }
                }
            } else {
                interests.forEach { interest ->
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                modifier = Modifier.fillMaxWidth().auroraGlass(18, .72f)
                    ) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(interest.label, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                                Text("نمایشی • مغازه این علاقه را نمی‌بیند", color = WeekSoftText, fontSize = 11.sp)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    editingInterest = interest
                                    editText = interest.label
                                }) {
                                    Text("اصلاح", color = WeekGold)
                                }
                                TextButton(onClick = {
                                    val (updated, removed) = MyWeekOps.removeInterest(interests, interest.id)
                                    if (removed) {
                                        interests = updated
                                        LocalMyWeekStore.saveInterests(context, updated)
                                        feedback = "علاقه «${interest.label}» همین لحظه از گوشی حذف شد."
                                    }
                                }) {
                                    Text("حذف", color = Color(0xFFFFB4B4))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingInterest?.let { target ->
        AlertDialog(
            onDismissRequest = { editingInterest = null },
            title = { Text("اصلاح علاقه (فقط روی گوشی)") },
            text = {
                OutlinedTextField(
                    value = editText,
                    onValueChange = { editText = it },
                    label = { Text("عنوان جدید علاقه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val (updated, changed) = MyWeekOps.editInterest(interests, target.id, editText)
                        if (changed) {
                            interests = updated
                            LocalMyWeekStore.saveInterests(context, updated)
                            feedback = "علاقه به «${editText.trim()}» اصلاح شد."
                            editingInterest = null
                        } else {
                            feedback = "عنوان جدید خالی یا تکراری است."
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WeekGold)
                ) {
                    Text("ذخیره اصلاح", color = WeekBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingInterest = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun SummaryMetricCard(label: String, count: Int, modifier: Modifier = Modifier) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        modifier = modifier.auroraGlass(16, .74f)
    ) {
        Column(
            Modifier.fillMaxWidth().padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val art = when {
                label.contains("ابزار") -> AuroraArt.TOOLBOX
                label.contains("پیشنهاد") -> AuroraArt.WALLET
                label.contains("مغازه") -> AuroraArt.BUSINESS
                else -> AuroraArt.CALENDAR
            }
            AuroraIllustration(art, Modifier.size(32.dp))
            Text(count.toString(), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = WeekGold)
            Text(label, fontSize = 12.sp, color = Color.White)
            Text(WEEK_DEMO_LABEL, fontSize = 10.sp, color = WeekSoftText)
        }
    }
}
