package ir.baios.toolbox.inbox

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
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.ui.AuroraPalette

private val InboxBg = AuroraPalette.Ink
private val InboxCard = AuroraPalette.ReadingPanel
private val InboxDeep = AuroraPalette.Inset
private val InboxGold = AuroraPalette.Lime
private val InboxSoftText = AuroraPalette.Text
private val InboxSaved = AuroraPalette.PaleLime
private val InboxWarn = Color(0xFFFFD180)
private val InboxDanger = Color(0xFFFFB4B4)

private data class PendingInboxSave(
    val editingId: String?,
    val room: AppRoom,
    val kind: InboxKind,
    val text: String,
    val category: String,
    val optionalJalaliDate: String?
)

/**
 * Local-only screen for «صندوق ورودی زندگی و کارهای فراموش‌شده».
 * Lets the user capture, edit, categorize, and delete notes, tasks, and quick ideas on-device.
 * Forgotten items come strictly from real on-device records (undated tasks, overdue reminders,
 * and items untouched for 3+ days). Zero fake starter tasks.
 * Personal (LIFE) and business (BUSINESS) data stay completely separate.
 */
class LifeInboxActivity : ComponentActivity() {
    private var inboxRefresh by mutableStateOf(0)
    override fun onResume() {
        super.onResume()
        inboxRefresh++
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                LifeInboxScreen(
                    context = this,
                    refreshToken = inboxRefresh,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun LifeInboxScreen(
    context: android.content.Context,
    refreshToken: Int,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LifeInboxContent(context = context, refreshToken = refreshToken, onBack = onBack)
    }
}

@Composable
private fun LifeInboxContent(
    context: android.content.Context,
    refreshToken: Int,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var activeRoom by remember { mutableStateOf(AppRoom.LIFE) }
    var items by remember(activeRoom) { mutableStateOf(LocalLifeInboxStore.load(context, activeRoom)) }
    var selectedKind by remember(activeRoom) { mutableStateOf<InboxKind?>(null) }
    var selectedCategory by remember(activeRoom) { mutableStateOf(INBOX_FILTER_ALL) }

    var showAddForm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<InboxItem?>(null) }
    var pendingSave by remember { mutableStateOf<PendingInboxSave?>(null) }
    var pendingDelete by remember { mutableStateOf<InboxItem?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var commitmentRevision by remember { mutableStateOf(0) }

    val forgottenItems = remember(activeRoom, items, today, refreshToken, commitmentRevision) {
        LocalLifeInboxStore.loadForgotten(context, activeRoom, items, today)
    }
    val availableCategories = remember(activeRoom, items) {
        val base = LifeInboxOps.categoriesFor(activeRoom)
        val extra = items.map { it.category }.filter { it !in base }.distinct()
        listOf(INBOX_FILTER_ALL) + base + extra
    }
    val visibleItems = remember(items, activeRoom, selectedKind, selectedCategory) {
        LifeInboxOps.filterItems(items, activeRoom, selectedKind, selectedCategory)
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
                        "صندوق ورودی زندگی",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = InboxGold
                    )
                    Text(
                        "ثبت یادداشت، کار و ایده سریع و کشف کارهای فراموش‌شده فقط از داده روی گوشی.",
                        fontSize = 12.sp,
                        color = InboxSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = InboxGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = InboxGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, InboxGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی و صادقانه — هیچ کار ساختگی نمایش داده نمی‌شود. بدون پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سرور؛ داده شخصی و کسب‌وکار کاملاً جدا ذخیره می‌شوند.",
                    color = InboxGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeRoom == AppRoom.LIFE,
                    onClick = {
                        activeRoom = AppRoom.LIFE
                        feedback = null
                    },
                    label = { Text("شخصی (زندگی)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = InboxGold,
                        selectedLabelColor = InboxBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeRoom == AppRoom.BUSINESS,
                    onClick = {
                        activeRoom = AppRoom.BUSINESS
                        feedback = null
                    },
                    label = { Text("کسب‌وکار (جدا)") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = InboxGold,
                        selectedLabelColor = InboxBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            if (activeRoom == AppRoom.LIFE || LocalRoomStateStore.load(context).businessActivated) {
                androidx.compose.runtime.key(activeRoom) {
                    CommitmentHunterCard(context, activeRoom, refreshToken) {
                        items = LocalLifeInboxStore.load(context, activeRoom)
                        commitmentRevision++
                    }
                }
            }

            // Forgotten items card (computed strictly from real on-device records)
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = InboxCard),
                border = BorderStroke(1.3.dp, (if (forgottenItems.isEmpty()) InboxGold else InboxWarn).copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "کارهای فراموش‌شده (${LifeInboxOps.countLabel(forgottenItems.size)})",
                        color = if (forgottenItems.isEmpty()) InboxSaved else InboxWarn,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    if (forgottenItems.isEmpty()) {
                        Text(
                            "در حال حاضر کار بدون تاریخ، یادآوری گذشته یا مورد دست‌نخورده‌ای در این بخش ثبت نشده است.",
                            color = InboxSoftText,
                            fontSize = 12.sp
                        )
                    } else {
                        forgottenItems.forEach { f ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = InboxDeep,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "${f.sourceLabelFa}: ${f.title}",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(f.reasonFa, color = InboxWarn, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = InboxDeep,
                    border = BorderStroke(1.dp, InboxGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = InboxGold)
            ) {
                Text(
                    if (activeRoom == AppRoom.BUSINESS) "ثبت سریع در صندوق کسب‌وکار" else "ثبت سریع یادداشت، کار یا ایده",
                    color = InboxBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "kind-all") {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        label = { Text("همه (${LifeInboxOps.countLabel(items.size)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InboxGold,
                            selectedLabelColor = InboxBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(InboxKind.entries, key = { it.code }) { kind ->
                    val count = items.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text("${kind.titleFa} (${LifeInboxOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InboxGold,
                            selectedLabelColor = InboxBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableCategories, key = { it }) { cat ->
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text(cat, fontSize = 11.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = InboxSaved,
                            selectedLabelColor = InboxBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleItems.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = InboxCard,
                    border = BorderStroke(1.dp, InboxGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (items.isEmpty()) {
                            "صندوق ورودی این بخش خالی است. هنوز یادداشت، کار یا ایده‌ای ثبت نکرده‌اید."
                        } else {
                            "در این فیلتر موردی پیدا نشد."
                        },
                        color = InboxSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleItems.forEach { item ->
                    InboxItemCard(
                        item = item,
                        onEdit = { editingItem = item },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        InboxFormDialog(
            room = activeRoom,
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    editingItem?.let { editing ->
        InboxFormDialog(
            room = activeRoom,
            editing = editing,
            onDismiss = { editingItem = null },
            onProceedToConfirm = { save ->
                editingItem = null
                pendingSave = save
            }
        )
    }

    pendingSave?.let { req ->
        val isEdit = req.editingId != null
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text(if (isEdit) "تأیید لمسی ویرایش مورد" else "تأیید لمسی ثبت در صندوق ورودی") },
            text = {
                Text(
                    "بخش: ${if (req.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"}\n" +
                        "نوع: ${req.kind.titleFa}\n" +
                        "دسته: ${req.category}\n" +
                        "تاریخ شمسی: ${req.optionalJalaliDate ?: "بدون تاریخ"}\n" +
                        "متن: ${req.text}\n\n" +
                        "ذخیره فقط روی همین گوشی انجام می‌شود و ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalLifeInboxStore.updateItem(
                                context, req.room, req.editingId!!, req.kind, req.text, req.category, req.optionalJalaliDate, today
                            )
                            items = LocalLifeInboxStore.load(context, activeRoom)
                            feedback = if (ok) "مورد با تأیید لمسی ویرایش شد." else "اطلاعات معتبر نبود."
                        } else {
                            val created = LocalLifeInboxStore.addItem(
                                context, req.room, req.kind, req.text, req.category, req.optionalJalaliDate, today
                            )
                            items = LocalLifeInboxStore.load(context, activeRoom)
                            feedback = if (created != null) {
                                "${created.kind.titleFa} با تأیید لمسی روی گوشی ثبت شد."
                            } else {
                                "اطلاعات معتبر نبود."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = InboxGold)
                ) {
                    Text(if (isEdit) "تأیید و ویرایش" else "تأیید و ثبت", color = InboxBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("تأیید لمسی حذف از صندوق ورودی") },
            text = { Text("آیا «${item.text}» از روی همین گوشی حذف شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalLifeInboxStore.removeItem(context, item.room, item.id)
                        items = LocalLifeInboxStore.load(context, activeRoom)
                        feedback = "مورد از صندوق ورودی حذف شد."
                        pendingDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun InboxItemCard(
    item: InboxItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = InboxCard),
        border = BorderStroke(1.2.dp, InboxGold.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${item.kind.titleFa} • ${item.category}",
                    color = InboxGold,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    item.optionalJalaliDate ?: "بدون تاریخ",
                    color = if (item.optionalJalaliDate == null && item.kind == InboxKind.TASK) InboxWarn else InboxSoftText,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(item.text, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = InboxGold),
                    modifier = Modifier.weight(1f)
                ) { Text("ویرایش و دسته", color = InboxBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) { Text("حذف", color = InboxDanger, fontSize = 12.sp) }
            }
        }
    }
}

@Composable
private fun InboxFormDialog(
    room: AppRoom,
    editing: InboxItem?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingInboxSave) -> Unit
) {
    val defaultCategories = remember(room) { LifeInboxOps.categoriesFor(room) }
    var kind by remember(editing?.id) { mutableStateOf(editing?.kind ?: InboxKind.TASK) }
    var text by remember(editing?.id) { mutableStateOf(editing?.text.orEmpty()) }
    var category by remember(editing?.id) { mutableStateOf(editing?.category ?: defaultCategories.first()) }
    var dateText by remember(editing?.id) { mutableStateOf(editing?.optionalJalaliDate.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "ثبت سریع روی گوشی" else "ویرایش مورد صندوق ورودی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(InboxKind.entries, key = { it.code }) { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.titleFa, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = InboxGold,
                                selectedLabelColor = InboxBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it.take(INBOX_MAX_TEXT)
                        errorText = null
                    },
                    label = { Text("متن یادداشت، کار یا ایده") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(defaultCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = InboxGold,
                                selectedLabelColor = InboxBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it.take(INBOX_MAX_CATEGORY) },
                    label = { Text("دسته") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateText,
                    onValueChange = {
                        dateText = it.take(12)
                        errorText = null
                    },
                    label = { Text("تاریخ شمسی (اختیاری؛ خالی = بدون تاریخ)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                errorText?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanText = LifeInboxOps.sanitizeSingleLine(text, INBOX_MAX_TEXT)
                    val cleanCategory = LifeInboxOps.sanitizeSingleLine(category, INBOX_MAX_CATEGORY).ifBlank { "عمومی" }
                    val (parsedDate, dateValid) = LifeInboxOps.parseOptionalJalaliDate(dateText)
                    when {
                        cleanText.isBlank() -> errorText = "لطفاً متن را وارد کن."
                        !dateValid -> errorText = "تاریخ شمسی معتبر نیست (مثلاً ۱۴۰۵/۱۰/۰۷) یا خالی بگذار."
                        else -> onProceedToConfirm(
                            PendingInboxSave(
                                editingId = editing?.id,
                                room = room,
                                kind = kind,
                                text = cleanText,
                                category = cleanCategory,
                                optionalJalaliDate = parsedDate
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = InboxGold)
            ) { Text("ادامه و تأیید", color = InboxBg) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
