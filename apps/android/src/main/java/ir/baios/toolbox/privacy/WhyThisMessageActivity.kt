package ir.baios.toolbox.privacy

import ir.baios.toolbox.ui.AuroraPalette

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import java.util.Calendar

private val WhyBg = AuroraPalette.Ink
private val WhyCard = AuroraPalette.ReadingPanel
private val WhyDeep = AuroraPalette.Inset
private val WhyGold = AuroraPalette.Lime
private val WhySoftText = AuroraPalette.Text
private val WhyWarn = Color(0xFFFFD180)

class WhyThisMessageActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                WhyThisMessageScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun WhyThisMessageScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var state by remember { mutableStateOf(LocalSilenceControlsStore.load(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val quietNow = WhyMessageOps.isInQuietHours(currentHour, state.quietFromHour, state.quietToHour)
    val visible = WhyMessageOps.visibleMessages(WhyMessageDemoCatalog.messages, state)

    fun updateState(newState: SilenceControlsState, message: String) {
        state = newState
        LocalSilenceControlsStore.save(context, newState)
        feedback = message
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
                        "این پیام چرا رسید؟ (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = WhyGold
                    )
                    Text(
                        "دلیل نمایش هر پیام و کنترل سکوت؛ همه انتخاب‌ها فقط روی گوشی می‌مانند.",
                        fontSize = 12.sp,
                        color = WhySoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = WhyGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = WhyGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, WhyGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — بر پایه قانون مشترک پیام و سکوت برنامه. هیچ داده‌ای به مغازه یا سرور ارسال نمی‌شود و تغییرات فوراً فقط روی همین گوشی اعمال می‌شوند.",
                    color = WhyGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = WhyDeep,
                    border = BorderStroke(1.dp, WhyGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            // Quiet hours & daily cap controls card
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = WhyCard),
                border = BorderStroke(1.dp, WhyGold.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("کنترل ساعت سکوت و سقف پیام روزانه (نمایشی)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    Text(
                        if (quietNow) {
                            "وضعیت فعلی: الان در ساعت سکوت هستید (از ${state.quietFromHour}:۰۰ تا ${state.quietToHour}:۰۰)."
                        } else {
                            "وضعیت فعلی: بیرون از ساعت سکوت (سکوت تنظیم‌شده: از ${state.quietFromHour}:۰۰ تا ${state.quietToHour}:۰۰)."
                        },
                        fontSize = 12.sp,
                        color = if (quietNow) Color(0xFFE5FFA4) else WhyWarn
                    )

                    Text("شروع ساعت سکوت:", fontSize = 12.sp, color = WhySoftText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WhyMessageDemoCatalog.quietStartOptions) { h ->
                            FilterChip(
                                selected = state.quietFromHour == h,
                                onClick = {
                                    updateState(
                                        WhyMessageOps.setQuietHours(state, h, state.quietToHour),
                                        "شروع ساعت سکوت روی گوشی روی $h:۰۰ تنظیم شد."
                                    )
                                },
                                label = { Text("$h:۰۰") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhyGold,
                                    selectedLabelColor = WhyBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("پایان ساعت سکوت:", fontSize = 12.sp, color = WhySoftText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WhyMessageDemoCatalog.quietEndOptions) { h ->
                            FilterChip(
                                selected = state.quietToHour == h,
                                onClick = {
                                    updateState(
                                        WhyMessageOps.setQuietHours(state, state.quietFromHour, h),
                                        "پایان ساعت سکوت روی گوشی روی $h:۰۰ تنظیم شد."
                                    )
                                },
                                label = { Text("$h:۰۰") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhyGold,
                                    selectedLabelColor = WhyBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Text("سقف پیام روزانه روی گوشی: ${state.dailyCap} پیام", fontSize = 12.sp, color = WhySoftText)
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(WhyMessageDemoCatalog.dailyCapOptions) { cap ->
                            FilterChip(
                                selected = state.dailyCap == cap,
                                onClick = {
                                    updateState(
                                        WhyMessageOps.setDailyCap(state, cap),
                                        "سقف پیام روزانه روی گوشی روی $cap پیام تنظیم شد."
                                    )
                                },
                                label = { Text(if (cap == 0) "خاموش (۰)" else "$cap پیام") },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = WhyGold,
                                    selectedLabelColor = WhyBg,
                                    labelColor = Color.White
                                )
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = WhyDeep,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("قانون مشترک پیام و سکوت (نمایشی):", color = WhyGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            WhyMessageDemoCatalog.sharedSilenceRuleLines().forEach { line ->
                                Text("• $line", color = WhySoftText, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            Text(
                "پیام‌های نمایشی فعال (${visible.size} از ${WhyMessageDemoCatalog.messages.size})",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (visible.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhyDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "همه پیام‌های نمایشی پنهان، بی‌صدا یا لغو دنبال کردن شده‌اند.",
                            color = WhySoftText,
                            fontSize = 13.sp
                        )
                        OutlinedButton(
                            onClick = {
                                state = LocalSilenceControlsStore.reset(context)
                                feedback = "همه تنظیمات محلی پیام و سکوت به حالت پیش‌فرض بازگشتند."
                            },
                            border = BorderStroke(1.dp, WhyGold)
                        ) {
                            Text("بازگردانی پیام‌های نمایشی", color = WhyGold)
                        }
                    }
                }
            } else {
                visible.forEach { msg ->
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = WhyCard),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(msg.title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White, modifier = Modifier.weight(1f))
                                Surface(shape = RoundedCornerShape(8.dp), color = WhyGold.copy(alpha = 0.22f)) {
                                    Text(
                                        PRIVACY_DEMO_LABEL,
                                        color = WhyGold,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(msg.body, fontSize = 12.sp, color = WhySoftText)

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = WhyDeep,
                                border = BorderStroke(1.dp, WhyGold.copy(alpha = 0.4f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("این پیام چرا رسید؟", color = WhyGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text("• ${msg.reasonInterest}", color = Color.White, fontSize = 12.sp)
                                    Text("• ${msg.reasonShop}", color = Color.White, fontSize = 12.sp)
                                }
                            }

                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = {
                                        updateState(
                                            WhyMessageOps.muteCategory(state, msg.categoryId),
                                            "دسته «${msg.categoryLabel}» فقط روی همین گوشی خاموش شد."
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, WhyWarn)
                                ) {
                                    Text("خاموشی دسته", color = WhyWarn, fontSize = 11.sp)
                                }
                                OutlinedButton(
                                    onClick = {
                                        updateState(
                                            WhyMessageOps.unfollowShop(state, msg.shopId),
                                            "دنبال کردن «${msg.shopName}» فقط روی همین گوشی لغو شد."
                                        )
                                    },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, WhyGold)
                                ) {
                                    Text("لغو مغازه", color = WhyGold, fontSize = 11.sp)
                                }
                            }

                            Button(
                                onClick = {
                                    updateState(
                                        WhyMessageOps.hideMessage(state, msg.id),
                                        "دیگر این پیام نمایشی نشان داده نمی‌شود (فقط روی همین گوشی)."
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                            ) {
                                Text("دیگر این را نشان نده", color = Color.White, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Summary of muted categories, unfollowed shops, and hidden messages with one-tap undo
            val hasFilters = state.mutedCategoryIds.isNotEmpty() ||
                state.unfollowedShopIds.isNotEmpty() ||
                state.hiddenMessageIds.isNotEmpty()
            if (hasFilters) {
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = WhyDeep,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("موارد خاموش یا پنهان روی گوشی:", color = WhyGold, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        state.mutedCategoryIds.forEach { catId ->
                            val label = WhyMessageDemoCatalog.messages.firstOrNull { it.categoryId == catId }?.categoryLabel ?: catId
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("دسته خاموش: $label", color = WhySoftText, fontSize = 12.sp)
                                TextButton(onClick = {
                                    updateState(WhyMessageOps.unmuteCategory(state, catId), "دسته «$label» دوباره روشن شد.")
                                }) { Text("روشن کن", color = WhyGold) }
                            }
                        }
                        state.unfollowedShopIds.forEach { shopId ->
                            val name = WhyMessageDemoCatalog.messages.firstOrNull { it.shopId == shopId }?.shopName ?: shopId
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("مغازه لغو‌شده: $name", color = WhySoftText, fontSize = 12.sp)
                                TextButton(onClick = {
                                    updateState(WhyMessageOps.refollowShop(state, shopId), "«$name» دوباره دنبال شد.")
                                }) { Text("بازگردانی", color = WhyGold) }
                            }
                        }
                        state.hiddenMessageIds.forEach { msgId ->
                            val title = WhyMessageDemoCatalog.messageById(msgId)?.title ?: msgId
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("پنهان‌شده: $title", color = WhySoftText, fontSize = 12.sp, modifier = Modifier.weight(1f))
                                TextButton(onClick = {
                                    updateState(WhyMessageOps.unhideMessage(state, msgId), "پیام «$title» بازگردانده شد.")
                                }) { Text("بازگردانی", color = WhyGold) }
                            }
                        }
                    }
                }
            }
        }
    }
}
