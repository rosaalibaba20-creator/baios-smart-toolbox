package ir.baios.toolbox.calendar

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

private val CalBg = AuroraPalette.Ink
private val CalCard = AuroraPalette.ReadingPanel
private val CalDeep = AuroraPalette.Inset
private val CalGold = AuroraPalette.Lime
private val CalSoftText = AuroraPalette.Text
private val CalWarn = Color(0xFFFFD180)
private val CalSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «تقویم زنده محله» using the Solar Hijri (شمسی) calendar.
 * All events are synthetic demos. Favorites are saved strictly on this device
 * after an explicit touch confirmation, with zero data sent to any shop.
 */
class NeighborhoodCalendarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodCalendarScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodCalendarScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val todayJalali = remember { JalaliCalendar.today() }
    var selectedCategory by remember { mutableStateOf(CALENDAR_ALL_CATEGORY) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var favoriteIds by remember { mutableStateOf(LocalNeighborhoodCalendarStore.favoriteIds(context)) }
    var pendingSave by remember { mutableStateOf<NeighborhoodEvent?>(null) }
    var pendingRemove by remember { mutableStateOf<NeighborhoodEvent?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleEvents = remember(selectedCategory, favoritesOnly, favoriteIds) {
        NeighborhoodCalendarOps.filterEvents(
            events = NeighborhoodCalendarCatalog.events,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteIds
        )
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
                        "تقویم زنده محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CalGold
                    )
                    Text(
                        "رویدادهای نمایشی محله با تاریخ شمسی • امروز: ${todayJalali.formatLongFa()}",
                        fontSize = 12.sp,
                        color = CalSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = CalGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CalGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CalGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — تاریخ‌ها به تقویم هجری شمسی هستند و همه رویدادها، مکان‌ها و شرایط مصنوعی می‌باشند. ذخیره علاقه‌مندی فقط با تأیید لمسی و روی همین گوشی انجام می‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود.",
                    color = CalGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CalDeep,
                    border = BorderStroke(1.dp, CalGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "fav-filter") {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = {
                            Text(
                                "علاقه‌مندی‌ها (${NeighborhoodCalendarOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CalGold,
                            selectedLabelColor = CalBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborhoodCalendarCatalog.categories, key = { it }) { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { selectedCategory = category },
                        label = { Text(category) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CalGold,
                            selectedLabelColor = CalBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleEvents.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CalCard,
                    border = BorderStroke(1.dp, CalGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (favoritesOnly) {
                            "هنوز هیچ رویداد نمایشی را به علاقه‌مندی‌های روی گوشی اضافه نکرده‌اید."
                        } else {
                            "در این دسته رویداد نمایشی پیدا نشد."
                        },
                        color = CalSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleEvents.forEach { event ->
                    val isFav = event.id in favoriteIds
                    EventCard(
                        event = event,
                        isFavorite = isFav,
                        onRequestSave = { pendingSave = event },
                        onRequestRemove = { pendingRemove = event }
                    )
                }
            }

            Text(
                "رویدادهای علاقه‌مندی ذخیره‌شده روی گوشی: ${NeighborhoodCalendarOps.toPersianDigits(favoriteIds.size.toString())} مورد نمایشی",
                fontSize = 13.sp,
                color = CalSoftText
            )
        }
    }

    pendingSave?.let { event ->
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا رویداد «${event.title}» (${event.fullDateLabelFa()}) فقط روی همین گوشی در فهرست علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ داده‌ای به مغازه یا برگزارکننده ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodCalendarStore.addFavorite(context, event.id)
                        favoriteIds = LocalNeighborhoodCalendarStore.favoriteIds(context)
                        feedback = "«${event.title}» با تأیید لمسی فقط روی گوشی ذخیره شد (نمایشی)."
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CalGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = CalBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingRemove?.let { event ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("تأیید لمسی حذف علاقه‌مندی (نمایشی)") },
            text = {
                Text("آیا «${event.title}» از علاقه‌مندی‌های روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodCalendarStore.removeFavorite(context, event.id)
                        favoriteIds = LocalNeighborhoodCalendarStore.favoriteIds(context)
                        feedback = "«${event.title}» از علاقه‌مندی‌های روی گوشی حذف شد."
                        pendingRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun EventCard(
    event: NeighborhoodEvent,
    isFavorite: Boolean,
    onRequestSave: () -> Unit,
    onRequestRemove: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CalCard),
        border = BorderStroke(1.5.dp, CalGold.copy(alpha = if (isFavorite) 0.9f else 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        event.category,
                        fontSize = 11.sp,
                        color = CalGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        event.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = CalGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        CALENDAR_DEMO_LABEL,
                        color = CalGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CalDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "تاریخ شمسی: ${event.fullDateLabelFa()} (${event.date.formatNumericFa()})",
                        color = CalGold,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "ساعت: ${event.timeRange}",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Text(
                        "مکان کلی: ${event.generalLocation}",
                        color = CalSoftText,
                        fontSize = 12.sp
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CalDeep,
                border = BorderStroke(1.dp, CalGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = CalWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(event.conditions, color = CalSoftText, fontSize = 12.sp)
                }
            }

            if (isFavorite) {
                Text(
                    "در علاقه‌مندی‌های محلی این گوشی ذخیره شده است (بدون ارسال به مغازه).",
                    fontSize = 12.sp,
                    color = CalSaved,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = onRequestRemove,
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حذف از علاقه‌مندی (نمایشی)", color = Color(0xFFFFB4B4))
                }
            } else {
                Button(
                    onClick = onRequestSave,
                    colors = ButtonDefaults.buttonColors(containerColor = CalGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ذخیره علاقه‌مندی روی گوشی", color = CalBg, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
