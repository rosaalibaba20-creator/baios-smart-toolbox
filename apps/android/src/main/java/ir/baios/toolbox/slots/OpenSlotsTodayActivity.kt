package ir.baios.toolbox.slots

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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

private val SlotBg = AuroraPalette.Ink
private val SlotCard = AuroraPalette.ReadingPanel
private val SlotDeep = AuroraPalette.Inset
private val SlotGold = AuroraPalette.Lime
private val SlotSoftText = AuroraPalette.Text
private val SlotWarn = Color(0xFFFFD180)

class OpenSlotsTodayActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                OpenSlotsTodayScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun OpenSlotsTodayScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val enabledModules = remember { LocalOpenSlotsStore.enabledModuleIds(context) }
    var selectedInterests by remember { mutableStateOf(LocalOpenSlotsStore.userInterests(context)) }

    val matchingSlots = OpenSlotsOps.filterSlots(
        allSlots = OpenSlotsDemoCatalog.slots,
        enabledModuleIds = enabledModules,
        selectedInterests = selectedInterests
    )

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
                        "ظرفیت خالی امروز (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = SlotGold
                    )
                    Text(
                        "فقط برای علاقه‌های انتخابی شما و بخش‌های روشن.",
                        fontSize = 12.sp,
                        color = SlotSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = SlotGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SlotGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SlotGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه مغازه‌ها، ساعت‌ها و ظرفیت‌ها مصنوعی هستند و هیچ داده‌ای به مغازه ارسال نمی‌شود. فقط پیشنهادهای بخش‌های روشن و علاقه‌های انتخابی شما نشان داده می‌شوند.",
                    color = SlotGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Text(
                "علاقه‌های انتخابی برای فیلتر محلی (نمایشی):",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OpenSlotsDemoCatalog.allInterestOptions) { interest ->
                    FilterChip(
                        selected = interest in selectedInterests,
                        onClick = {
                            selectedInterests = OpenSlotsOps.toggleInterest(selectedInterests, interest)
                        },
                        label = { Text(interest) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SlotGold,
                            selectedLabelColor = SlotBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            Text(
                "بخش‌های روشن روی گوشی: ${enabledModules.size} بخش",
                fontSize = 12.sp,
                color = SlotSoftText
            )

            Text(
                "ظرفیت‌های خالی مطابق با انتخاب شما (${matchingSlots.size} مورد نمایشی)",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )

            if (enabledModules.isEmpty()) {
                EmptySlotsBox(
                    "هیچ بخشی روی گوشی روشن نیست، پس ظرفیت خالی‌ای هم نشان داده نمی‌شود. می‌توانید از «انتخاب بخش‌ها» بخش دلخواهتان را روشن کنید."
                )
            } else if (matchingSlots.isEmpty()) {
                EmptySlotsBox(
                    "برای علاقه‌های فعلی و بخش‌های روشن، ظرفیت خالی نمایشی پیدا نشد."
                )
            } else {
                matchingSlots.forEach { slot ->
                    OpenSlotCard(slot)
                }
            }
        }
    }
}

@Composable
private fun OpenSlotCard(slot: OpenSlotOffer) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = SlotCard),
        border = BorderStroke(1.dp, SlotGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    slot.shopName,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                Surface(shape = RoundedCornerShape(8.dp), color = SlotGold.copy(alpha = 0.22f)) {
                    Text(
                        SLOTS_DEMO_LABEL,
                        color = SlotGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text(slot.serviceTitle, fontSize = 14.sp, color = SlotGold, fontWeight = FontWeight.SemiBold)
            Text("دسته علاقه: ${slot.interestCategory} • ${slot.distanceLabel}", fontSize = 12.sp, color = SlotSoftText)
            Text("ساعت: ${slot.timeWindow}", fontSize = 12.sp, color = SlotWarn)
            Text(
                "ظرفیت خالی امروز: ${slot.openSeats} نفر (نمایشی)",
                fontSize = 13.sp,
                color = Color(0xFFE5FFA4),
                fontWeight = FontWeight.Medium
            )
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SlotDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "شرایط: ${slot.terms}",
                    fontSize = 12.sp,
                    color = SlotSoftText,
                    modifier = Modifier.padding(10.dp)
                )
            }
        }
    }
}

@Composable
private fun EmptySlotsBox(text: String) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = SlotDeep,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(text, color = SlotSoftText, fontSize = 13.sp, modifier = Modifier.padding(14.dp))
    }
}
