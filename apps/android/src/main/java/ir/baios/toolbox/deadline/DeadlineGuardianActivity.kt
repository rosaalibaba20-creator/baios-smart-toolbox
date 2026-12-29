package ir.baios.toolbox.deadline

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
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val DlBg = AuroraPalette.Ink
private val DlCard = AuroraPalette.ReadingPanel
private val DlDeep = AuroraPalette.Inset
private val DlGold = AuroraPalette.Lime
private val DlSoftText = AuroraPalette.Text
private val DlSaved = AuroraPalette.PaleLime
private val DlWarn = Color(0xFFFFD180)
private val DlOverdue = Color(0xFFFFB4B4)

private data class PendingDeadlineSave(
    val editingId: String?,
    val room: AppRoom,
    val title: String,
    val jalaliDate: String,
    val category: String,
    val note: String
)

private data class PendingReminderToggle(
    val item: DeadlineItem,
    val targetEnabled: Boolean
)

/**
 * Local-only screen for «نگهبان مهلت».
 * Clearly separates overdue, upcoming (0..7 days), and later (>7 days) items.
 * Personal (LIFE) and business (BUSINESS) deadlines are stored separately on-device.
 * Reminders are saved strictly on-device with explicit touch confirmation.
 * Zero payments, messages, calls, shop connections, or server uploads.
 */
class DeadlineGuardianActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                DeadlineGuardianScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun DeadlineGuardianScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DeadlineGuardianContent(context = context, onBack = onBack)
    }
}

@Composable
private fun DeadlineGuardianContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var activeRoom by remember { mutableStateOf(AppRoom.LIFE) }
    var items by remember(activeRoom) { mutableStateOf(LocalDeadlineGuardianStore.load(context, activeRoom)) }
    var selectedCategory by remember(activeRoom) { mutableStateOf(DEADLINE_FILTER_ALL) }

    var showAddForm by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<DeadlineItem?>(null) }
    var pendingSave by remember { mutableStateOf<PendingDeadlineSave?>(null) }
    var pendingReminder by remember { mutableStateOf<PendingReminderToggle?>(null) }
    var pendingDelete by remember { mutableStateOf<DeadlineItem?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val availableCategories = remember(activeRoom, items) {
        val base = DeadlineGuardianDemoSeed.categoriesFor(activeRoom)
        val extra = items.map { it.category }.filter { it !in base }.distinct()
        listOf(DEADLINE_FILTER_ALL) + base + extra
    }
    val filtered = remember(items, activeRoom, selectedCategory, today) {
        DeadlineGuardianOps.sortedByDate(
            DeadlineGuardianOps.filterByRoomAndCategory(items, activeRoom, selectedCategory),
            today
        )
    }
    val overdueItems = remember(filtered, today) {
        filtered.filter { DeadlineGuardianOps.urgencyOf(it, today) == DeadlineUrgency.OVERDUE }
    }
    val upcomingItems = remember(filtered, today) {
        filtered.filter { DeadlineGuardianOps.urgencyOf(it, today) == DeadlineUrgency.UPCOMING }
    }
    val laterItems = remember(filtered, today) {
        filtered.filter { DeadlineGuardianOps.urgencyOf(it, today) == DeadlineUrgency.LATER }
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
                        "نگهبان مهلت",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DlGold
                    )
                    Text(
                        "ثبت و جداسازی مهلت‌های گذشته، نزدیک و پیشِ‌رو فقط روی همین گوشی.",
                        fontSize = 12.sp,
                        color = DlSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = DlGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DlGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, DlGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی روی گوشی — بدون پرداخت، پیام، تماس، اتصال به مغازه یا ارسال به سرور. نمونه‌های اولیه با برچسب «نمایشی» هستند و یادآوری فقط با تأیید لمسی روی همین گوشی ذخیره می‌شود.",
                    color = DlGold,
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
                        selectedContainerColor = DlGold,
                        selectedLabelColor = DlBg,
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
                        selectedContainerColor = DlGold,
                        selectedLabelColor = DlBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = DlCard),
                border = BorderStroke(1.5.dp, DlGold.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    DeadlineCountBox("گذشته", overdueItems.size, DlOverdue, Modifier.weight(1f))
                    DeadlineCountBox("نزدیک (تا ۷ روز)", upcomingItems.size, DlWarn, Modifier.weight(1f))
                    DeadlineCountBox("پیشِ‌رو", laterItems.size, DlSaved, Modifier.weight(1f))
                }
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DlDeep,
                    border = BorderStroke(1.dp, DlGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DlGold)
            ) {
                Text(
                    if (activeRoom == AppRoom.BUSINESS) "ثبت مهلت تازه (کسب‌وکار)" else "ثبت مهلت تازه (شخصی)",
                    color = DlBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableCategories, key = { it }) { cat ->
                    val count = if (cat == DEADLINE_FILTER_ALL) items.size else items.count { it.category == cat }
                    FilterChip(
                        selected = selectedCategory == cat,
                        onClick = { selectedCategory = cat },
                        label = { Text("$cat (${DeadlineGuardianOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DlGold,
                            selectedLabelColor = DlBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (filtered.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DlCard,
                    border = BorderStroke(1.dp, DlGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedCategory == DEADLINE_FILTER_ALL) "موردی در نگهبان مهلت این بخش ثبت نشده است."
                            else "در دسته «$selectedCategory» مهلتی ثبت نشده است.",
                            color = DlSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedCategory == DEADLINE_FILTER_ALL) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, DlGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = DlGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                if (overdueItems.isNotEmpty()) {
                    DeadlineSection(
                        title = "مهلت‌های گذشته",
                        accent = DlOverdue,
                        items = overdueItems,
                        today = today,
                        onToggleReminder = { item, enable -> pendingReminder = PendingReminderToggle(item, enable) },
                        onEdit = { editingItem = it },
                        onDelete = { pendingDelete = it }
                    )
                }
                if (upcomingItems.isNotEmpty()) {
                    DeadlineSection(
                        title = "مهلت‌های نزدیک (امروز تا ۷ روز آینده)",
                        accent = DlWarn,
                        items = upcomingItems,
                        today = today,
                        onToggleReminder = { item, enable -> pendingReminder = PendingReminderToggle(item, enable) },
                        onEdit = { editingItem = it },
                        onDelete = { pendingDelete = it }
                    )
                }
                if (laterItems.isNotEmpty()) {
                    DeadlineSection(
                        title = "مهلت‌های پیشِ‌رو",
                        accent = DlSaved,
                        items = laterItems,
                        today = today,
                        onToggleReminder = { item, enable -> pendingReminder = PendingReminderToggle(item, enable) },
                        onEdit = { editingItem = it },
                        onDelete = { pendingDelete = it }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        DeadlineFormDialog(
            room = activeRoom,
            defaultDate = today.plusDays(3).formatNumericFa(),
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    editingItem?.let { editing ->
        DeadlineFormDialog(
            room = activeRoom,
            defaultDate = today.formatNumericFa(),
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
            title = { Text(if (isEdit) "تأیید لمسی ویرایش مهلت" else "تأیید لمسی ثبت مهلت") },
            text = {
                Text(
                    "بخش: ${if (req.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"}\n" +
                        "عنوان: ${req.title}\n" +
                        "دسته: ${req.category}\n" +
                        "تاریخ شمسی: ${req.jalaliDate}\n\n" +
                        "ذخیره فقط روی همین گوشی انجام می‌شود؛ هیچ پرداخت یا ارسال به سروری در کار نیست."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalDeadlineGuardianStore.updateItem(
                                context, req.room, req.editingId!!, req.title, req.jalaliDate, req.category, req.note
                            )
                            items = LocalDeadlineGuardianStore.load(context, activeRoom)
                            feedback = if (ok) "«${req.title}» با تأیید لمسی ویرایش شد." else "اطلاعات معتبر نبود."
                        } else {
                            val created = LocalDeadlineGuardianStore.addItem(
                                context, req.room, req.title, req.jalaliDate, req.category, req.note
                            )
                            items = LocalDeadlineGuardianStore.load(context, activeRoom)
                            feedback = if (created != null) {
                                "مهلت «${created.title}» با تأیید لمسی روی گوشی ثبت شد."
                            } else {
                                "اطلاعات معتبر نبود."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DlGold)
                ) {
                    Text(if (isEdit) "تأیید و ویرایش" else "تأیید و ثبت روی گوشی", color = DlBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingReminder?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingReminder = null },
            title = {
                Text(if (req.targetEnabled) "تأیید لمسی ثبت یادآوری محلی" else "تأیید لمسی لغو یادآوری محلی")
            },
            text = {
                Text(
                    if (req.targetEnabled) {
                        "آیا یادآوری محلی برای «${req.item.title}» (${req.item.jalaliDate}) فقط روی همین گوشی فعال شود؟\n\nهیچ پیام، تماس یا ارسال به سروری انجام نمی‌شود."
                    } else {
                        "آیا یادآوری محلی «${req.item.title}» از روی همین گوشی لغو شود؟"
                    }
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDeadlineGuardianStore.setReminder(context, req.item.room, req.item.id, req.targetEnabled)
                        items = LocalDeadlineGuardianStore.load(context, activeRoom)
                        feedback = if (req.targetEnabled) {
                            "یادآوری محلی «${req.item.title}» با تأیید لمسی فعال شد."
                        } else {
                            "یادآوری محلی «${req.item.title}» لغو شد."
                        }
                        pendingReminder = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (req.targetEnabled) DlGold else Color(0xFFB33A3A)
                    )
                ) {
                    Text(
                        if (req.targetEnabled) "تأیید و فعال‌سازی" else "تأیید و لغو",
                        color = if (req.targetEnabled) DlBg else Color.White
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingReminder = null }) { Text("انصراف") }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("تأیید لمسی حذف مهلت") },
            text = { Text("آیا «${item.title}» (${item.jalaliDate}) از روی همین گوشی حذف شود؟") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDeadlineGuardianStore.removeItem(context, item.room, item.id)
                        items = LocalDeadlineGuardianStore.load(context, activeRoom)
                        feedback = "مهلت «${item.title}» حذف شد."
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

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("تأیید لمسی افزودن نمونه‌های نمایشی") },
            text = {
                Text("آیا نمونه‌های نمایشی بخش ${if (activeRoom == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} فقط روی همین گوشی افزوده شوند؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        items = LocalDeadlineGuardianStore.restoreDemoStarters(context, activeRoom)
                        feedback = "نمونه‌های نمایشی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DlGold)
                ) {
                    Text("تأیید و افزودن", color = DlBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun DeadlineCountBox(label: String, count: Int, color: Color, modifier: Modifier = Modifier) {
    Surface(shape = RoundedCornerShape(12.dp), color = DlDeep, modifier = modifier) {
        Column(
            Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(DeadlineGuardianOps.countLabel(count), color = color, fontSize = 18.sp, fontWeight = FontWeight.Bold)
            Text(label, color = DlSoftText, fontSize = 10.sp)
        }
    }
}

@Composable
private fun DeadlineSection(
    title: String,
    accent: Color,
    items: List<DeadlineItem>,
    today: JalaliDate,
    onToggleReminder: (DeadlineItem, Boolean) -> Unit,
    onEdit: (DeadlineItem) -> Unit,
    onDelete: (DeadlineItem) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            "$title (${DeadlineGuardianOps.countLabel(items.size)})",
            color = accent,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold
        )
        items.forEach { item ->
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = DlCard),
                border = BorderStroke(1.3.dp, accent.copy(alpha = 0.6f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(item.category, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(item.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (item.isDemo) {
                                Surface(shape = RoundedCornerShape(8.dp), color = DlGold.copy(alpha = 0.22f)) {
                                    Text(
                                        DEADLINE_DEMO_LABEL,
                                        color = DlGold,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                DeadlineGuardianOps.distanceLabelFa(item, today),
                                color = accent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(shape = RoundedCornerShape(12.dp), color = DlDeep, modifier = Modifier.fillMaxWidth()) {
                        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("تاریخ شمسی: ${item.jalaliDate}", color = DlSoftText, fontSize = 12.sp)
                            if (item.note.isNotBlank()) {
                                Text(item.note, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                            }
                            if (item.reminderEnabled) {
                                Text(
                                    "یادآوری محلی روی همین گوشی فعال است.",
                                    color = DlSaved,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (item.reminderEnabled) {
                            OutlinedButton(
                                onClick = { onToggleReminder(item, false) },
                                border = BorderStroke(1.dp, DlSaved.copy(alpha = 0.8f)),
                                modifier = Modifier.weight(1f)
                            ) { Text("لغو یادآوری", color = DlSaved, fontSize = 11.sp) }
                        } else {
                            Button(
                                onClick = { onToggleReminder(item, true) },
                                colors = ButtonDefaults.buttonColors(containerColor = DlGold),
                                modifier = Modifier.weight(1f)
                            ) { Text("یادآوری محلی", color = DlBg, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) }
                        }
                        OutlinedButton(
                            onClick = { onEdit(item) },
                            border = BorderStroke(1.dp, DlGold.copy(alpha = 0.65f))
                        ) { Text("ویرایش", color = DlGold, fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { onDelete(item) },
                            border = BorderStroke(1.dp, Color(0xFFE57373))
                        ) { Text("حذف", color = DlOverdue, fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun DeadlineFormDialog(
    room: AppRoom,
    defaultDate: String,
    editing: DeadlineItem?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingDeadlineSave) -> Unit
) {
    val defaultCategories = remember(room) { DeadlineGuardianDemoSeed.categoriesFor(room) }
    var title by remember(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var jalaliDate by remember(editing?.id) { mutableStateOf(editing?.jalaliDate ?: defaultDate) }
    var category by remember(editing?.id) { mutableStateOf(editing?.category ?: defaultCategories.first()) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) "ثبت مهلت (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
                else "ویرایش مهلت (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(DEADLINE_MAX_TITLE)
                        errorText = null
                    },
                    label = { Text("عنوان مهلت یا سررسید") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jalaliDate,
                    onValueChange = {
                        jalaliDate = it.take(12)
                        errorText = null
                    },
                    label = { Text("تاریخ شمسی (مثلاً ۱۴۰۵/۱۰/۱۰)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(defaultCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                errorText = null
                            },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DlGold,
                                selectedLabelColor = DlBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = {
                        category = it.take(DEADLINE_MAX_CATEGORY)
                        errorText = null
                    },
                    label = { Text("دسته") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(DEADLINE_MAX_NOTE) },
                    label = { Text("یادداشت کوتاه (اختیاری)") },
                    maxLines = 2,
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
                    val cleanTitle = DeadlineGuardianOps.sanitizeSingleLine(title, DEADLINE_MAX_TITLE)
                    val cleanCategory = DeadlineGuardianOps.sanitizeSingleLine(category, DEADLINE_MAX_CATEGORY)
                    val normalizedDate = DeadlineGuardianOps.normalizeJalaliDate(jalaliDate)
                    when {
                        cleanTitle.isBlank() -> errorText = "لطفاً عنوان را بنویس."
                        normalizedDate == null -> errorText = "تاریخ شمسی معتبر نیست."
                        cleanCategory.isBlank() -> errorText = "لطفاً دسته را وارد کن."
                        else -> onProceedToConfirm(
                            PendingDeadlineSave(
                                editingId = editing?.id,
                                room = room,
                                title = cleanTitle,
                                jalaliDate = normalizedDate,
                                category = cleanCategory,
                                note = DeadlineGuardianOps.sanitizeSingleLine(note, DEADLINE_MAX_NOTE)
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DlGold)
            ) {
                Text("ادامه و تأیید", color = DlBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
