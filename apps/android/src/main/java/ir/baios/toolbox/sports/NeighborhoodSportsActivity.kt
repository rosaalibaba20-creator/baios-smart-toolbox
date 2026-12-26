package ir.baios.toolbox.sports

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

private val SptBg = AuroraPalette.Ink
private val SptCard = AuroraPalette.ReadingPanel
private val SptDeep = AuroraPalette.Inset
private val SptGold = AuroraPalette.Lime
private val SptSoftText = AuroraPalette.Text
private val SptWarn = Color(0xFFFFD180)
private val SptSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «ورزش و بازی محله».
 * Shows synthetic sports and games with schedule, general location, capacity, and clear conditions.
 * Zero real payment, zero real registration, and zero data sent outside the device.
 * Favorites and reminders are saved strictly on-device with explicit touch confirmation.
 */
class NeighborhoodSportsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodSportsScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodSportsScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var favoriteIds by remember { mutableStateOf(LocalNeighborhoodSportsStore.favoriteIds(context)) }
    var reminderIds by remember { mutableStateOf(LocalNeighborhoodSportsStore.reminderIds(context)) }
    var selectedCategory by remember { mutableStateOf(SPORTS_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var remindersOnly by remember { mutableStateOf(false) }

    var pendingFavSave by remember { mutableStateOf<NeighborhoodSportEvent?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborhoodSportEvent?>(null) }
    var pendingRemSave by remember { mutableStateOf<NeighborhoodSportEvent?>(null) }
    var pendingRemRemove by remember { mutableStateOf<NeighborhoodSportEvent?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleEvents = remember(selectedCategory, favoritesOnly, remindersOnly, favoriteIds, reminderIds) {
        NeighborhoodSportsOps.filterEvents(
            events = NeighborhoodSportsDemoCatalog.events,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            remindersOnly = remindersOnly,
            favoriteIds = favoriteIds,
            reminderIds = reminderIds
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
                        "ورزش و بازی محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = SptGold
                    )
                    Text(
                        "برنامه‌های نمایشی با زمان، مکان کلی، ظرفیت و شرایط روشن.",
                        fontSize = 12.sp,
                        color = SptSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = SptGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SptGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, SptGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه برنامه‌های ورزش و بازی، زمان، مکان کلی، ظرفیت و شرایط مصنوعی هستند. بدون پرداخت یا ثبت‌نام واقعی؛ علاقه‌مندی و یادآوری فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = SptGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SptDeep,
                    border = BorderStroke(1.dp, SptGold.copy(alpha = 0.5f)),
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
                                "علاقه‌مندی‌ها (${NeighborhoodSportsOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SptGold,
                            selectedLabelColor = SptBg,
                            labelColor = Color.White
                        )
                    )
                }
                item(key = "rem-filter") {
                    FilterChip(
                        selected = remindersOnly,
                        onClick = { remindersOnly = !remindersOnly },
                        label = {
                            Text(
                                "یادآوری‌ها (${NeighborhoodSportsOps.toPersianDigits(reminderIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SptGold,
                            selectedLabelColor = SptBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborhoodSportsDemoCatalog.filterCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SptGold,
                            selectedLabelColor = SptBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleEvents.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SptCard,
                    border = BorderStroke(1.dp, SptGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            favoritesOnly && remindersOnly ->
                                "برنامه‌ای هم‌زمان در علاقه‌مندی‌ها و یادآوری‌های روی گوشی نیست."
                            favoritesOnly ->
                                "هنوز برنامه‌ای در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                            remindersOnly ->
                                "هنوز یادآوری محلی برای برنامه‌ای ثبت نکرده‌اید."
                            else ->
                                "در این دسته برنامه نمایشی پیدا نشد."
                        },
                        color = SptSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleEvents.forEach { item ->
                    SportEventCard(
                        item = item,
                        isFavorite = item.id in favoriteIds,
                        hasReminder = item.id in reminderIds,
                        onSaveFavorite = { pendingFavSave = item },
                        onRemoveFavorite = { pendingFavRemove = item },
                        onSaveReminder = { pendingRemSave = item },
                        onRemoveReminder = { pendingRemRemove = item }
                    )
                }
            }

            Text(
                "علاقه‌مندی‌ها: ${NeighborhoodSportsOps.toPersianDigits(favoriteIds.size.toString())} • " +
                    "یادآوری‌ها: ${NeighborhoodSportsOps.toPersianDigits(reminderIds.size.toString())} (فقط روی گوشی)",
                fontSize = 13.sp,
                color = SptSoftText
            )
        }
    }

    pendingFavSave?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا برنامه نمایشی «${item.title}» فقط روی همین گوشی در علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ پرداخت، ثبت‌نام واقعی یا ارسال داده‌ای انجام نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodSportsStore.addFavorite(context, item.id)
                        favoriteIds = LocalNeighborhoodSportsStore.favoriteIds(context)
                        feedback = "«${item.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SptGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = SptBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavRemove?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingFavRemove = null },
            title = { Text("تأیید لمسی حذف علاقه‌مندی (نمایشی)") },
            text = {
                Text("آیا «${item.title}» از علاقه‌مندی‌های روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodSportsStore.removeFavorite(context, item.id)
                        favoriteIds = LocalNeighborhoodSportsStore.favoriteIds(context)
                        feedback = "«${item.title}» از علاقه‌مندی‌های روی گوشی حذف شد."
                        pendingFavRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingFavRemove = null }) { Text("انصراف") }
            }
        )
    }

    pendingRemSave?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingRemSave = null },
            title = { Text("تأیید لمسی ثبت یادآوری (نمایشی)") },
            text = {
                Text(
                    "آیا یادآوری محلی برای «${item.title}» (${item.scheduleLabel}) فقط روی همین گوشی ثبت شود؟\n\n" +
                        "این یادآوری ثبت‌نام یا پرداخت واقعی نیست و هیچ داده‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodSportsStore.addReminder(context, item.id)
                        reminderIds = LocalNeighborhoodSportsStore.reminderIds(context)
                        feedback = "یادآوری محلی «${item.title}» با تأیید لمسی فقط روی گوشی ثبت شد (نمایشی)."
                        pendingRemSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SptGold)
                ) {
                    Text("تأیید و ثبت یادآوری", color = SptBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingRemRemove?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingRemRemove = null },
            title = { Text("تأیید لمسی لغو یادآوری (نمایشی)") },
            text = {
                Text("آیا یادآوری محلی «${item.title}» از روی همین گوشی لغو شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodSportsStore.removeReminder(context, item.id)
                        reminderIds = LocalNeighborhoodSportsStore.reminderIds(context)
                        feedback = "یادآوری محلی «${item.title}» لغو شد."
                        pendingRemRemove = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemRemove = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun SportEventCard(
    item: NeighborhoodSportEvent,
    isFavorite: Boolean,
    hasReminder: Boolean,
    onSaveFavorite: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onSaveReminder: () -> Unit,
    onRemoveReminder: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = SptCard),
        border = BorderStroke(1.5.dp, SptGold.copy(alpha = if (isFavorite || hasReminder) 0.9f else 0.4f)),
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
                        item.category,
                        fontSize = 11.sp,
                        color = SptGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        item.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = SptGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        SPORTS_DEMO_LABEL,
                        color = SptGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SptDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("زمان: ${item.scheduleLabel}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("مکان کلی: ${item.generalLocation}", color = SptSoftText, fontSize = 12.sp)
                    Text(
                        "ظرفیت: ${NeighborhoodSportsOps.capacityLabel(item)}",
                        color = if (item.isFull) SptWarn else SptGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = SptDeep,
                border = BorderStroke(1.dp, SptGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = SptWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(item.conditions, color = SptSoftText, fontSize = 12.sp)
                }
            }

            if (isFavorite || hasReminder) {
                val statusParts = buildList {
                    if (isFavorite) add("علاقه‌مندی")
                    if (hasReminder) add("یادآوری")
                }.joinToString(" و ")
                Text(
                    "ثبت‌شده در $statusParts محلی این گوشی (بدون ثبت‌نام یا ارسال داده).",
                    fontSize = 12.sp,
                    color = SptSaved,
                    fontWeight = FontWeight.Medium
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isFavorite) {
                    OutlinedButton(
                        onClick = onRemoveFavorite,
                        border = BorderStroke(1.dp, Color(0xFFE57373)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("حذف علاقه‌مندی", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                    }
                } else {
                    Button(
                        onClick = onSaveFavorite,
                        colors = ButtonDefaults.buttonColors(containerColor = SptGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("علاقه‌مندی", color = SptBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                if (hasReminder) {
                    OutlinedButton(
                        onClick = onRemoveReminder,
                        border = BorderStroke(1.dp, SptSaved.copy(alpha = 0.8f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("لغو یادآوری", color = SptSaved, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onSaveReminder,
                        border = BorderStroke(1.dp, SptGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("یادآوری محلی", color = SptGold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
