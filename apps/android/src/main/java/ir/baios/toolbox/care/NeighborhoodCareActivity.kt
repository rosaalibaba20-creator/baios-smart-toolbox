package ir.baios.toolbox.care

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

private val CareBg = AuroraPalette.Ink
private val CareCard = AuroraPalette.ReadingPanel
private val CareDeep = AuroraPalette.Inset
private val CareGold = AuroraPalette.Lime
private val CareSoftText = AuroraPalette.Text
private val CareWarn = Color(0xFFFFD180)
private val CareSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «نگهداری کودک و سالمند محله».
 * Shows synthetic child-care and elder-companionship samples with schedule, neighborhood area, and clear conditions.
 * Zero real booking, payment, message, call, or connection, and zero data sent outside the device.
 * Favorites and reminders are saved strictly on-device with explicit touch confirmation.
 */
class NeighborhoodCareActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                NeighborhoodCareScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun NeighborhoodCareScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        CareContent(context = context, onBack = onBack)
    }
}

@Composable
private fun CareContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var favoriteIds by remember { mutableStateOf(LocalNeighborhoodCareStore.favoriteIds(context)) }
    var reminderIds by remember { mutableStateOf(LocalNeighborhoodCareStore.reminderIds(context)) }
    var selectedKind by remember { mutableStateOf(CARE_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var remindersOnly by remember { mutableStateOf(false) }

    var pendingFavSave by remember { mutableStateOf<NeighborhoodCareSample?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborhoodCareSample?>(null) }
    var pendingRemSave by remember { mutableStateOf<NeighborhoodCareSample?>(null) }
    var pendingRemRemove by remember { mutableStateOf<NeighborhoodCareSample?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleSamples = remember(selectedKind, favoritesOnly, remindersOnly, favoriteIds, reminderIds) {
        NeighborhoodCareOps.filterSamples(
            samples = NeighborhoodCareDemoCatalog.samples,
            selectedKind = selectedKind,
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
                        "نگهداری کودک و سالمند محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CareGold
                    )
                    Text(
                        "نمونه‌های نمایشی نگهداری کودک و همراهی سالمند با زمان، شرایط و محدوده محله.",
                        fontSize = 12.sp,
                        color = CareSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = CareGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CareGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, CareGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه نمونه‌ها، زمان‌ها، محدوده‌ها و شرایط مصنوعی هستند. بدون رزرو، پرداخت، پیام، تماس یا اتصال واقعی؛ علاقه‌مندی و یادآوری فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = CareGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CareDeep,
                    border = BorderStroke(1.dp, CareGold.copy(alpha = 0.5f)),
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
                                "علاقه‌مندی‌ها (${NeighborhoodCareOps.countLabel(favoriteIds.size)})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CareGold,
                            selectedLabelColor = CareBg,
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
                                "یادآوری‌ها (${NeighborhoodCareOps.countLabel(reminderIds.size)})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CareGold,
                            selectedLabelColor = CareBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(NeighborhoodCareDemoCatalog.filterKinds, key = { it }) { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CareGold,
                            selectedLabelColor = CareBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleSamples.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = CareCard,
                    border = BorderStroke(1.dp, CareGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        when {
                            favoritesOnly && remindersOnly ->
                                "نمونه‌ای هم‌زمان در علاقه‌مندی‌ها و یادآوری‌های روی گوشی نیست."
                            favoritesOnly ->
                                "هنوز نمونه‌ای در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                            remindersOnly ->
                                "هنوز یادآوری محلی برای نمونه‌ای ثبت نکرده‌اید."
                            else ->
                                "در این بخش نمونه نمایشی پیدا نشد."
                        },
                        color = CareSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleSamples.forEach { item ->
                    CareSampleCard(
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
                "علاقه‌مندی‌ها: ${NeighborhoodCareOps.countLabel(favoriteIds.size)} • " +
                    "یادآوری‌ها: ${NeighborhoodCareOps.countLabel(reminderIds.size)} (فقط روی گوشی)",
                fontSize = 13.sp,
                color = CareSoftText
            )
        }
    }

    pendingFavSave?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا نمونه نمایشی «${item.title}» فقط روی همین گوشی در علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ رزرو، پرداخت، تماس، پیام یا ارسال داده‌ای انجام نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodCareStore.addFavorite(context, item.id)
                        favoriteIds = LocalNeighborhoodCareStore.favoriteIds(context)
                        feedback = "«${item.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CareGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = CareBg)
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
                        LocalNeighborhoodCareStore.removeFavorite(context, item.id)
                        favoriteIds = LocalNeighborhoodCareStore.favoriteIds(context)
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
                    "آیا یادآوری محلی برای نمونه «${item.title}» (${item.scheduleLabel}) فقط روی همین گوشی ثبت شود؟\n\n" +
                        "این یادآوری رزرو یا پرداخت واقعی نیست و هیچ داده‌ای ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalNeighborhoodCareStore.addReminder(context, item.id)
                        reminderIds = LocalNeighborhoodCareStore.reminderIds(context)
                        feedback = "یادآوری محلی «${item.title}» با تأیید لمسی فقط روی گوشی ثبت شد (نمایشی)."
                        pendingRemSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = CareGold)
                ) {
                    Text("تأیید و ثبت یادآوری", color = CareBg)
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
                        LocalNeighborhoodCareStore.removeReminder(context, item.id)
                        reminderIds = LocalNeighborhoodCareStore.reminderIds(context)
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
private fun CareSampleCard(
    item: NeighborhoodCareSample,
    isFavorite: Boolean,
    hasReminder: Boolean,
    onSaveFavorite: () -> Unit,
    onRemoveFavorite: () -> Unit,
    onSaveReminder: () -> Unit,
    onRemoveReminder: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = CareCard),
        border = BorderStroke(1.5.dp, CareGold.copy(alpha = if (isFavorite || hasReminder) 0.9f else 0.4f)),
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
                        item.kind,
                        fontSize = 11.sp,
                        color = CareGold,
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
                    color = CareGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        CARE_DEMO_LABEL,
                        color = CareGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CareDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("زمان: ${item.scheduleLabel}", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    Text("محدوده محله: ${item.areaLabel}", color = CareGold, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = CareDeep,
                border = BorderStroke(1.dp, CareGold.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("شرایط روشن:", color = CareWarn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    Text(item.conditions, color = CareSoftText, fontSize = 12.sp)
                }
            }

            if (isFavorite || hasReminder) {
                val statusParts = buildList {
                    if (isFavorite) add("علاقه‌مندی")
                    if (hasReminder) add("یادآوری")
                }.joinToString(" و ")
                Text(
                    "ثبت‌شده در $statusParts محلی این گوشی (بدون رزرو یا ارسال داده).",
                    fontSize = 12.sp,
                    color = CareSaved,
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
                        colors = ButtonDefaults.buttonColors(containerColor = CareGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("علاقه‌مندی", color = CareBg, fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                    }
                }

                if (hasReminder) {
                    OutlinedButton(
                        onClick = onRemoveReminder,
                        border = BorderStroke(1.dp, CareSaved.copy(alpha = 0.8f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("لغو یادآوری", color = CareSaved, fontSize = 12.sp)
                    }
                } else {
                    OutlinedButton(
                        onClick = onSaveReminder,
                        border = BorderStroke(1.dp, CareGold.copy(alpha = 0.7f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("یادآوری محلی", color = CareGold, fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
