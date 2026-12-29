package ir.baios.toolbox.flowers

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
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette

private val FlowersCard = AuroraPalette.ReadingPanel
private val FlowersDeep = AuroraPalette.Inset
private val FlowersGold = AuroraPalette.Lime
private val FlowersSoftText = AuroraPalette.Text
private val FlowersWarn = Color(0xFFFFD180)
private val FlowersSaved = AuroraPalette.PaleLime

/**
 * Local demo screen for «باغ و گل محله».
 * Shows 6 synthetic demo samples across flower, houseplant, garden, and care categories.
 * Favorites and reminders work strictly on the phone with explicit touch confirmation.
 * Zero real data, SMS, calls, payments, orders, shop connections, or server uploads.
 */
class NeighborhoodFlowersActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    NeighborhoodFlowersContent(context = this, onBack = { finish() })
                }
            }
        }
    }
}

@Composable
private fun NeighborhoodFlowersContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var favoriteIds by remember { mutableStateOf(LocalNeighborhoodFlowersStore.favoriteIds(context)) }
    var reminderIds by remember { mutableStateOf(LocalNeighborhoodFlowersStore.reminderIds(context)) }
    var selectedKind by remember { mutableStateOf(FLOWERS_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }
    var remindersOnly by remember { mutableStateOf(false) }

    var pendingFavSave by remember { mutableStateOf<NeighborhoodFlowerSample?>(null) }
    var pendingFavRemove by remember { mutableStateOf<NeighborhoodFlowerSample?>(null) }
    var pendingRemSave by remember { mutableStateOf<NeighborhoodFlowerSample?>(null) }
    var pendingRemRemove by remember { mutableStateOf<NeighborhoodFlowerSample?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleSamples = remember(selectedKind, favoritesOnly, remindersOnly, favoriteIds, reminderIds) {
        NeighborhoodFlowersOps.filterSamples(
            samples = NeighborhoodFlowersDemoCatalog.samples,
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
                        "باغ و گل محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = FlowersGold
                    )
                    Text(
                        "نمونه‌های نمایشی گل، گیاه آپارتمانی، باغچه و نگهداری فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = FlowersSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = FlowersGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FlowersGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, FlowersGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه ۶ نمونه، زمان‌ها، محدوده‌ها و شرایط ساختگی هستند. بدون داده واقعی، پیام، تماس، پرداخت، سفارش، اتصال به مغازه یا ارسال به سرور؛ علاقه‌مندی و یادآوری فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = FlowersSoftText,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // Category filter chips.
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(NeighborhoodFlowersDemoCatalog.filterKinds) { kind ->
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text(kind, fontSize = 13.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FlowersGold,
                            selectedLabelColor = AuroraPalette.OnLime,
                            labelColor = FlowersSoftText
                        )
                    )
                }
            }

            // Local favorites / reminders filter toggles.
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = favoritesOnly,
                    onClick = { favoritesOnly = !favoritesOnly },
                    label = {
                        Text(
                            "علاقه‌مندی‌ها (${NeighborhoodFlowersOps.countLabel(favoriteIds.size)})",
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FlowersGold,
                        selectedLabelColor = AuroraPalette.OnLime,
                        labelColor = FlowersSoftText
                    )
                )
                FilterChip(
                    selected = remindersOnly,
                    onClick = { remindersOnly = !remindersOnly },
                    label = {
                        Text(
                            "یادآوری‌ها (${NeighborhoodFlowersOps.countLabel(reminderIds.size)})",
                            fontSize = 12.sp
                        )
                    },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = FlowersGold,
                        selectedLabelColor = AuroraPalette.OnLime,
                        labelColor = FlowersSoftText
                    )
                )
            }

            if (feedback != null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FlowersDeep,
                    border = BorderStroke(1.dp, FlowersSaved.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        feedback.orEmpty(),
                        color = FlowersSaved,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (visibleSamples.isEmpty()) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = FlowersCard)
                ) {
                    Text(
                        "هیچ نمونه نمایشی با این فیلتر پیدا نشد.",
                        color = FlowersSoftText,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleSamples.forEach { sample ->
                    val isFav = sample.id in favoriteIds
                    val isRem = sample.id in reminderIds
                    FlowerSampleCard(
                        sample = sample,
                        isFavorite = isFav,
                        isReminder = isRem,
                        onFavoriteClick = {
                            if (isFav) pendingFavRemove = sample else pendingFavSave = sample
                        },
                        onReminderClick = {
                            if (isRem) pendingRemRemove = sample else pendingRemSave = sample
                        }
                    )
                }
            }
        }
    }

    pendingFavSave?.let { sample ->
        ConfirmDialog(
            title = "افزودن به علاقه‌مندی‌ها (روی گوشی)",
            text = "آیا «${sample.title}» به‌صورت محلی در فهرست علاقه‌مندی‌های باغ و گل ذخیره شود؟",
            confirmLabel = "تأیید و ذخیره",
            onConfirm = {
                if (LocalNeighborhoodFlowersStore.addFavorite(context, sample.id)) {
                    favoriteIds = LocalNeighborhoodFlowersStore.favoriteIds(context)
                    feedback = "«${sample.title}» به علاقه‌مندی‌های محلی اضافه شد."
                }
                pendingFavSave = null
            },
            onDismiss = { pendingFavSave = null }
        )
    }

    pendingFavRemove?.let { sample ->
        ConfirmDialog(
            title = "حذف از علاقه‌مندی‌ها",
            text = "آیا «${sample.title}» از علاقه‌مندی‌های محلی حذف شود؟",
            confirmLabel = "تأیید و حذف",
            onConfirm = {
                if (LocalNeighborhoodFlowersStore.removeFavorite(context, sample.id)) {
                    favoriteIds = LocalNeighborhoodFlowersStore.favoriteIds(context)
                    feedback = "«${sample.title}» از علاقه‌مندی‌های محلی حذف شد."
                }
                pendingFavRemove = null
            },
            onDismiss = { pendingFavRemove = null }
        )
    }

    pendingRemSave?.let { sample ->
        ConfirmDialog(
            title = "ثبت یادآوری محلی (روی گوشی)",
            text = "آیا «${sample.title}» فقط روی همین گوشی در فهرست یادآوری باغ و گل نشانه‌گذاری شود؟ هیچ اعلان یا ارسال بیرونی انجام نمی‌شود.",
            confirmLabel = "تأیید و ثبت",
            onConfirm = {
                if (LocalNeighborhoodFlowersStore.addReminder(context, sample.id)) {
                    reminderIds = LocalNeighborhoodFlowersStore.reminderIds(context)
                    feedback = "یادآوری محلی «${sample.title}» روی گوشی ثبت شد."
                }
                pendingRemSave = null
            },
            onDismiss = { pendingRemSave = null }
        )
    }

    pendingRemRemove?.let { sample ->
        ConfirmDialog(
            title = "حذف یادآوری محلی",
            text = "آیا یادآوری محلی «${sample.title}» حذف شود؟",
            confirmLabel = "تأیید و حذف",
            onConfirm = {
                if (LocalNeighborhoodFlowersStore.removeReminder(context, sample.id)) {
                    reminderIds = LocalNeighborhoodFlowersStore.reminderIds(context)
                    feedback = "یادآوری محلی «${sample.title}» حذف شد."
                }
                pendingRemRemove = null
            },
            onDismiss = { pendingRemRemove = null }
        )
    }
}

@Composable
private fun FlowerSampleCard(
    sample: NeighborhoodFlowerSample,
    isFavorite: Boolean,
    isReminder: Boolean,
    onFavoriteClick: () -> Unit,
    onReminderClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FlowersCard),
        border = BorderStroke(1.dp, FlowersGold.copy(alpha = 0.25f))
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    sample.kind,
                    color = FlowersGold,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    FLOWERS_DEMO_LABEL,
                    color = FlowersWarn,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                sample.title,
                color = FlowersSoftText,
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold
            )
            Text(sample.scheduleLabel, color = FlowersSoftText, fontSize = 13.sp)
            Text(sample.areaLabel, color = FlowersSoftText.copy(alpha = 0.9f), fontSize = 12.sp)
            Text(sample.conditions, color = FlowersSoftText.copy(alpha = 0.85f), fontSize = 12.sp)

            Row(
                Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isFavorite) {
                    Button(
                        onClick = onFavoriteClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlowersGold,
                            contentColor = AuroraPalette.OnLime
                        )
                    ) {
                        Text("علاقه‌مندی ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onFavoriteClick,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, FlowersGold)
                    ) {
                        Text("علاقه‌مندی", fontSize = 12.sp, color = FlowersGold)
                    }
                }

                if (isReminder) {
                    Button(
                        onClick = onReminderClick,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = FlowersSaved,
                            contentColor = AuroraPalette.OnLime
                        )
                    ) {
                        Text("یادآوری ✓", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                } else {
                    OutlinedButton(
                        onClick = onReminderClick,
                        modifier = Modifier.weight(1f),
                        border = BorderStroke(1.dp, FlowersSaved)
                    ) {
                        Text("یادآوری محلی", fontSize = 12.sp, color = FlowersSaved)
                    }
                }
            }
        }
    }
}

@Composable
private fun ConfirmDialog(
    title: String,
    text: String,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text(confirmLabel, color = FlowersGold, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("انصراف", color = FlowersSoftText)
            }
        },
        containerColor = AuroraPalette.Panel,
        titleContentColor = FlowersGold,
        textContentColor = FlowersSoftText
    )
}
