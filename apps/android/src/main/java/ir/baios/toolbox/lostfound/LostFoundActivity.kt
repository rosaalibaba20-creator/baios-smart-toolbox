package ir.baios.toolbox.lostfound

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

private val LfBg = AuroraPalette.Ink
private val LfCard = AuroraPalette.ReadingPanel
private val LfDeep = AuroraPalette.Inset
private val LfGold = AuroraPalette.Lime
private val LfSoftText = AuroraPalette.Text
private val LfLostColor = Color(0xFFFFB4B4)
private val LfFoundColor = AuroraPalette.PaleLime

private data class PendingLostFoundDraft(
    val type: LostFoundType,
    val title: String,
    val category: String,
    val generalArea: String,
    val timeLabel: String
)

/**
 * Local demo screen for «گمشده و پیداشده محله».
 * Shows synthetic lost/found items with general area and time only.
 * Zero phone numbers, zero exact addresses, zero data sent outside the device.
 * Creating a listing or saving/removing a favorite requires touch confirmation.
 */
class LostFoundActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                LostFoundScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun LostFoundScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var allItems by remember { mutableStateOf(LocalLostFoundStore.items(context)) }
    var favoriteIds by remember { mutableStateOf(LocalLostFoundStore.favoriteIds(context)) }
    var selectedType by remember { mutableStateOf<LostFoundType?>(null) }
    var selectedCategory by remember { mutableStateOf(LOST_FOUND_FILTER_ALL) }
    var favoritesOnly by remember { mutableStateOf(false) }

    var showCreateForm by remember { mutableStateOf(false) }
    var formType by remember { mutableStateOf(LostFoundType.LOST) }
    var titleInput by remember { mutableStateOf("") }
    var formCategory by remember { mutableStateOf(LostFoundDemoCatalog.categories.first()) }
    var areaInput by remember { mutableStateOf("") }
    var timeInput by remember { mutableStateOf("") }

    var pendingCreate by remember { mutableStateOf<PendingLostFoundDraft?>(null) }
    var pendingFavSave by remember { mutableStateOf<LostFoundItem?>(null) }
    var pendingFavRemove by remember { mutableStateOf<LostFoundItem?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleItems = remember(allItems, selectedType, selectedCategory, favoritesOnly, favoriteIds) {
        LostFoundOps.filterItems(
            items = allItems,
            selectedType = selectedType,
            selectedCategory = selectedCategory,
            favoritesOnly = favoritesOnly,
            favoriteIds = favoriteIds
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Color.White,
        unfocusedTextColor = Color.White,
        focusedBorderColor = LfGold,
        unfocusedBorderColor = LfSoftText.copy(alpha = 0.6f),
        focusedLabelColor = LfGold,
        unfocusedLabelColor = LfSoftText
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
                        "گمشده و پیداشده محله (نمایشی)",
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        color = LfGold
                    )
                    Text(
                        "محدوده کلی و زمان بدون نمایش شماره تماس یا نشانی دقیق.",
                        fontSize = 12.sp,
                        color = LfSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = LfGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = LfGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, LfGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه آگهی‌ها مصنوعی هستند و هیچ شماره تماس یا نشانی دقیقی نمایش داده نمی‌شود. ثبت آگهی و علاقه‌مندی فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = LfGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LfDeep,
                    border = BorderStroke(1.dp, LfGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            if (showCreateForm) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = LfCard),
                    border = BorderStroke(1.dp, LfGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "ثبت آگهی نمایشی جدید (فقط روی گوشی)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = LfGold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LostFoundType.entries.forEach { t ->
                                FilterChip(
                                    selected = formType == t,
                                    onClick = { formType = t },
                                    label = { Text(t.labelFa) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LfGold,
                                        selectedLabelColor = LfBg,
                                        labelColor = Color.White
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("شرح کوتاه وسیله (بدون اطلاعات شخصی)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text("دسته‌بندی:", fontSize = 12.sp, color = LfSoftText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(LostFoundDemoCatalog.categories, key = { it }) { cat ->
                                FilterChip(
                                    selected = formCategory == cat,
                                    onClick = { formCategory = cat },
                                    label = { Text(cat) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = LfGold,
                                        selectedLabelColor = LfBg,
                                        labelColor = Color.White
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = areaInput,
                            onValueChange = { areaInput = it },
                            label = { Text("محدوده کلی (بدون نشانی دقیق)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = timeInput,
                            onValueChange = { timeInput = it },
                            label = { Text("زمان (مثلاً: ۵ دی ۱۴۰۵، عصر)") },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    when {
                                        titleInput.trim().isEmpty() ->
                                            feedback = "لطفاً شرح کوتاه وسیله را بنویسید."
                                        areaInput.trim().isEmpty() ->
                                            feedback = "لطفاً محدوده کلی (بدون نشانی دقیق) را وارد کنید."
                                        else -> pendingCreate = PendingLostFoundDraft(
                                            type = formType,
                                            title = titleInput.trim(),
                                            category = formCategory,
                                            generalArea = areaInput.trim(),
                                            timeLabel = timeInput.trim()
                                        )
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = LfGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ثبت نمایشی", color = LfBg, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    showCreateForm = false
                                    titleInput = ""
                                    areaInput = ""
                                    timeInput = ""
                                },
                                border = BorderStroke(1.dp, LfSoftText.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("بستن", color = LfSoftText)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showCreateForm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = LfGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ثبت آگهی نمایشی جدید روی گوشی",
                        color = LfBg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "fav-filter") {
                    FilterChip(
                        selected = favoritesOnly,
                        onClick = { favoritesOnly = !favoritesOnly },
                        label = {
                            Text(
                                "علاقه‌مندی‌ها (${LostFoundOps.toPersianDigits(favoriteIds.size.toString())})"
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LfGold,
                            selectedLabelColor = LfBg,
                            labelColor = Color.White
                        )
                    )
                }
                item(key = "type-all") {
                    FilterChip(
                        selected = selectedType == null,
                        onClick = { selectedType = null },
                        label = { Text("همه وضعیت‌ها") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LfGold,
                            selectedLabelColor = LfBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(LostFoundType.entries, key = { it.code }) { t ->
                    FilterChip(
                        selected = selectedType == t,
                        onClick = { selectedType = t },
                        label = { Text(t.labelFa) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LfGold,
                            selectedLabelColor = LfBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(LostFoundDemoCatalog.filterCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = LfGold,
                            selectedLabelColor = LfBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = LfCard,
                    border = BorderStroke(1.dp, LfGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (favoritesOnly) {
                            "هنوز آگهی نمایشی در علاقه‌مندی‌های روی گوشی ذخیره نکرده‌اید."
                        } else {
                            "با این فیلتر آگهی نمایشی پیدا نشد."
                        },
                        color = LfSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleItems.forEach { item ->
                    LostFoundCard(
                        item = item,
                        isFavorite = item.id in favoriteIds,
                        onRequestFavSave = { pendingFavSave = item },
                        onRequestFavRemove = { pendingFavRemove = item }
                    )
                }
            }

            Text(
                "علاقه‌مندی‌های ذخیره‌شده روی گوشی: ${LostFoundOps.toPersianDigits(favoriteIds.size.toString())} آگهی نمایشی",
                fontSize = 13.sp,
                color = LfSoftText
            )
        }
    }

    pendingCreate?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingCreate = null },
            title = { Text("تأیید لمسی ثبت آگهی (نمایشی)") },
            text = {
                Text(
                    "آیا آگهی نمایشی «${draft.title}» (${draft.type.labelFa} - ${draft.category}) فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ شماره تماس یا نشانی دقیقی ذخیره یا ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalLostFoundStore.createItem(
                            context = context,
                            type = draft.type,
                            title = draft.title,
                            category = draft.category,
                            generalArea = draft.generalArea,
                            timeLabel = draft.timeLabel
                        )
                        allItems = LocalLostFoundStore.items(context)
                        if (created != null) {
                            feedback = "آگهی نمایشی «${created.title}» با تأیید لمسی فقط روی گوشی ثبت شد."
                            selectedType = null
                            selectedCategory = LOST_FOUND_FILTER_ALL
                            favoritesOnly = false
                            titleInput = ""
                            areaInput = ""
                            timeInput = ""
                            showCreateForm = false
                        }
                        pendingCreate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LfGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = LfBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCreate = null }) { Text("انصراف") }
            }
        )
    }

    pendingFavSave?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingFavSave = null },
            title = { Text("تأیید لمسی ذخیره علاقه‌مندی (نمایشی)") },
            text = {
                Text(
                    "آیا آگهی نمایشی «${item.title}» فقط روی همین گوشی در علاقه‌مندی‌ها ذخیره شود؟\n\n" +
                        "هیچ داده‌ای به بیرون ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalLostFoundStore.addFavorite(context, item.id)
                        favoriteIds = LocalLostFoundStore.favoriteIds(context)
                        feedback = "«${item.title}» با تأیید لمسی در علاقه‌مندی‌های روی گوشی ذخیره شد (نمایشی)."
                        pendingFavSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = LfGold)
                ) {
                    Text("تأیید و ذخیره روی گوشی", color = LfBg)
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
                        LocalLostFoundStore.removeFavorite(context, item.id)
                        favoriteIds = LocalLostFoundStore.favoriteIds(context)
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
}

@Composable
private fun LostFoundCard(
    item: LostFoundItem,
    isFavorite: Boolean,
    onRequestFavSave: () -> Unit,
    onRequestFavRemove: () -> Unit
) {
    val typeColor = if (item.type == LostFoundType.LOST) LfLostColor else LfFoundColor

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = LfCard),
        border = BorderStroke(1.5.dp, LfGold.copy(alpha = if (isFavorite) 0.9f else 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = typeColor.copy(alpha = 0.18f)
                        ) {
                            Text(
                                item.type.labelFa,
                                color = typeColor,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            item.category,
                            fontSize = 11.sp,
                            color = LfGold,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        item.title,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = LfGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        LOST_FOUND_DEMO_LABEL,
                        color = LfGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = LfDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "محدوده کلی: ${item.generalArea}",
                        color = LfGold,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "زمان: ${item.timeLabel}",
                        color = Color.White,
                        fontSize = 12.sp
                    )
                    Text(
                        item.note,
                        color = LfSoftText,
                        fontSize = 11.sp
                    )
                }
            }

            if (isFavorite) {
                Text(
                    "در علاقه‌مندی‌های محلی این گوشی ذخیره شده است (بدون ارسال داده).",
                    fontSize = 12.sp,
                    color = LfFoundColor,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = onRequestFavRemove,
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("حذف از علاقه‌مندی (نمایشی)", color = Color(0xFFFFB4B4))
                }
            } else {
                Button(
                    onClick = onRequestFavSave,
                    colors = ButtonDefaults.buttonColors(containerColor = LfGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("ذخیره علاقه‌مندی روی گوشی", color = LfBg, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
