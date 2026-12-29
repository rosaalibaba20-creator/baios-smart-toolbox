package ir.baios.toolbox.garden

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val GardenBg = AuroraPalette.Ink
private val GardenCard = AuroraPalette.ReadingPanel
private val GardenDeep = AuroraPalette.Inset
private val GardenGold = AuroraPalette.Lime
private val GardenSoftText = AuroraPalette.Text
private val GardenSaved = AuroraPalette.PaleLime

private data class PendingGardenSave(
    val editingId: String?,
    val room: AppRoom,
    val displayName: String,
    val relation: String,
    val jalaliDate: String,
    val note: String,
    val reminderEnabled: Boolean = false
)

/**
 * Local-only screen for «باغ روابط انسانی».
 * Personal (LIFE) and business (BUSINESS) entries are stored separately on-device.
 * Lets the user add, edit, and delete display name, relation category, important Jalali date,
 * and short note with explicit touch confirmation.
 * Zero contacts access, zero messages, zero calls, zero payments. Reminders are
 * opt-in per entry (max five people per room) and can be cancelled or deleted,
 * zero shop connections, and zero data sent to any server.
 */
class RelationshipGardenActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                RelationshipGardenScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun RelationshipGardenScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        RelationshipGardenContent(context = context, onBack = onBack)
    }
}

@Composable
private fun RelationshipGardenContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var activeRoom by remember { mutableStateOf(AppRoom.LIFE) }
    var entries by remember(activeRoom) { mutableStateOf(LocalRelationshipGardenStore.load(context, activeRoom)) }
    var selectedRelation by remember(activeRoom) { mutableStateOf(GARDEN_FILTER_ALL) }

    var showFormFor by remember { mutableStateOf<GardenEntry?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var pendingSave by remember { mutableStateOf<PendingGardenSave?>(null) }
    var pendingDelete by remember { mutableStateOf<GardenEntry?>(null) }
    var pendingCancelReminder by remember { mutableStateOf<GardenEntry?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val availableRelations = remember(activeRoom, entries) {
        val base = RelationshipGardenDemoSeed.categoriesFor(activeRoom)
        val extra = entries.map { it.relation }.filter { it !in base }.distinct()
        listOf(GARDEN_FILTER_ALL) + base + extra
    }
    val visibleEntries = remember(entries, activeRoom, selectedRelation) {
        RelationshipGardenOps.filterEntries(entries, activeRoom, selectedRelation)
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
                        "باغ روابط انسانی",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = GardenGold
                    )
                    Text(
                        "حوزه خانواده در اتاق زندگی؛ حداکثر پنج نفر، نام دستی و یادآوری اختیاری. شخصی و کسب‌وکار جدا.",
                        fontSize = 12.sp,
                        color = GardenSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = GardenGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = GardenGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, GardenGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی روی گوشی — هیچ دسترسی به مخاطبین، پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سروری وجود ندارد. یادآوری فقط وقتی خودت برای یک نفر روشنش کنی ساخته می‌شود و هر وقت بخواهی لغو می‌شود. نمونه‌های اولیه «نمایشی» هستند.",
                    color = GardenGold,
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
                        selectedContainerColor = GardenGold,
                        selectedLabelColor = GardenBg,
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
                        selectedContainerColor = GardenGold,
                        selectedLabelColor = GardenBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            GardenVisualCard(
                room = activeRoom,
                entries = entries
            )

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = GardenDeep,
                    border = BorderStroke(1.dp, GardenGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                enabled = entries.size < GARDEN_MAX_PEOPLE,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GardenGold)
            ) {
                Text(
                    if (entries.size >= GARDEN_MAX_PEOPLE) "سقف پنج نفر کامل است؛ اول یک مورد را حذف کن"
                    else if (activeRoom == AppRoom.BUSINESS) "ثبت رابطه تازه در کسب‌وکار" else "ثبت رابطه تازه در بخش شخصی",
                    color = GardenBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(availableRelations, key = { it }) { rel ->
                    val count = if (rel == GARDEN_FILTER_ALL) entries.size else entries.count { it.relation == rel }
                    FilterChip(
                        selected = selectedRelation == rel,
                        onClick = { selectedRelation = rel },
                        label = { Text("$rel (${RelationshipGardenOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = GardenGold,
                            selectedLabelColor = GardenBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleEntries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = GardenCard,
                    border = BorderStroke(1.dp, GardenGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedRelation == GARDEN_FILTER_ALL) {
                                "این بخش از باغ هنوز موردی ندارد."
                            } else {
                                "در دسته «$selectedRelation» موردی ثبت نشده است."
                            },
                            color = GardenSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedRelation == GARDEN_FILTER_ALL) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, GardenGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = GardenGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                visibleEntries.forEach { item ->
                    GardenEntryCard(
                        item = item,
                        onEdit = { showFormFor = item },
                        onDelete = { pendingDelete = item },
                        onCancelReminder = { pendingCancelReminder = item }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        GardenEntryFormDialog(
            room = activeRoom,
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    showFormFor?.let { editing ->
        GardenEntryFormDialog(
            room = activeRoom,
            editing = editing,
            onDismiss = { showFormFor = null },
            onProceedToConfirm = { save ->
                showFormFor = null
                pendingSave = save
            }
        )
    }

    pendingSave?.let { req ->
        val isEdit = req.editingId != null
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text(if (isEdit) "تأیید لمسی ویرایش رابطه" else "تأیید لمسی ثبت رابطه") },
            text = {
                Text(
                    "بخش: ${if (req.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"}\n" +
                        "نام نمایشی: ${req.displayName}\n" +
                        "نسبت / دسته: ${req.relation}\n" +
                        "تاریخ مهم شمسی: ${req.jalaliDate}\n" +
                        "یادآوری اختیاری: ${if (req.reminderEnabled) "روشن، ساعت ۹ صبح همان روز" else "خاموش"}\n\n" +
                        "ذخیره فقط روی همین گوشی انجام می‌شود؛ هیچ دسترسی به مخاطبین، پیام، تماس یا ارسال به سرور وجود ندارد."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalRelationshipGardenStore.updateEntry(
                                context = context,
                                room = req.room,
                                entryId = req.editingId!!,
                                displayName = req.displayName,
                                relation = req.relation,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note,
                                reminderEnabled = req.reminderEnabled
                            )
                            entries = LocalRelationshipGardenStore.load(context, activeRoom)
                            feedback = if (ok) {
                                "«${req.displayName}» با تأیید لمسی روی گوشی ویرایش شد."
                            } else {
                                "اطلاعات معتبر نبود؛ تغییری ذخیره نشد."
                            }
                        } else {
                            val created = LocalRelationshipGardenStore.addEntry(
                                context = context,
                                room = req.room,
                                displayName = req.displayName,
                                relation = req.relation,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note,
                                reminderEnabled = req.reminderEnabled
                            )
                            entries = LocalRelationshipGardenStore.load(context, activeRoom)
                            feedback = if (created != null) {
                                "«${created.displayName}» با تأیید لمسی در بخش ${if (req.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} ذخیره شد."
                            } else {
                                "ثبت نشد؛ یا اطلاعات معتبر نیست یا سقف پنج نفر کامل است."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GardenGold)
                ) {
                    Text(if (isEdit) "تأیید و ذخیره ویرایش" else "تأیید و ثبت روی گوشی", color = GardenBg)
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
            title = { Text("تأیید لمسی حذف از باغ روابط") },
            text = {
                Text("آیا «${item.displayName}» (${item.relation}) از بخش ${if (item.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalRelationshipGardenStore.removeEntry(context, item.room, item.id)
                        entries = LocalRelationshipGardenStore.load(context, activeRoom)
                        feedback = "«${item.displayName}» از باغ روابط روی همین گوشی حذف شد."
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

    pendingCancelReminder?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingCancelReminder = null },
            title = { Text("لغو یادآوری باغ روابط") },
            text = { Text("یادآوری «${item.displayName}» لغو شود؟ خود رابطه حذف نمی‌شود.") },
            confirmButton = {
                Button(
                    onClick = {
                        LocalRelationshipGardenStore.cancelReminder(context, item.room, item.id)
                        entries = LocalRelationshipGardenStore.load(context, activeRoom)
                        feedback = "یادآوری «${item.displayName}» لغو شد."
                        pendingCancelReminder = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GardenGold)
                ) { Text("تأیید و لغو یادآوری", color = GardenBg) }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancelReminder = null }) { Text("انصراف") }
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
                        entries = LocalRelationshipGardenStore.restoreDemoStarters(context, activeRoom)
                        feedback = "نمونه‌های نمایشی با تأیید لمسی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = GardenGold)
                ) {
                    Text("تأیید و افزودن", color = GardenBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun GardenVisualCard(
    room: AppRoom,
    entries: List<GardenEntry>
) {
    val categorySummary = remember(entries) {
        entries.groupingBy { it.relation }.eachCount().entries
            .joinToString(" • ") { "${it.key}: ${RelationshipGardenOps.countLabel(it.value)}" }
    }
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = GardenCard),
        border = BorderStroke(1.5.dp, GardenGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(145.dp)
            ) {
                val w = size.width
                val h = size.height
                val soilY = h * 0.84f

                // Soft curved garden bed
                val soilPath = Path().apply {
                    moveTo(w * 0.08f, soilY + 8f)
                    quadraticTo(w * 0.5f, soilY - 18f, w * 0.92f, soilY + 8f)
                }
                drawPath(
                    path = soilPath,
                    color = GardenGold.copy(alpha = 0.45f),
                    style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                )

                val plotted = entries.take(8)
                if (plotted.isEmpty()) {
                    drawCircle(
                        color = GardenGold.copy(alpha = 0.25f),
                        radius = 12f,
                        center = Offset(w * 0.5f, soilY - 26f)
                    )
                } else {
                    plotted.forEachIndexed { idx, entry ->
                        val frac = if (plotted.size == 1) 0.5f else idx.toFloat() / (plotted.size - 1)
                        val x = w * (0.16f + 0.68f * frac)
                        val stemHeight = h * (0.34f + if (idx % 2 == 0) 0.16f else 0.05f)
                        val topY = soilY - stemHeight
                        val sway = if (idx % 2 == 0) -14f else 14f

                        // Stem
                        val stemPath = Path().apply {
                            moveTo(x, soilY)
                            quadraticTo(x + sway, (soilY + topY) / 2f, x, topY)
                        }
                        drawPath(
                            path = stemPath,
                            color = GardenSaved.copy(alpha = 0.72f),
                            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
                        )

                        // Soft leaf pair
                        drawCircle(
                            color = GardenGold.copy(alpha = 0.45f),
                            radius = 6f,
                            center = Offset(x - 9f, soilY - stemHeight * 0.42f)
                        )
                        drawCircle(
                            color = GardenGold.copy(alpha = 0.45f),
                            radius = 6f,
                            center = Offset(x + 9f, soilY - stemHeight * 0.52f)
                        )

                        // Blossom halo + center (demo entries softer outline)
                        drawCircle(
                            color = GardenGold.copy(alpha = if (entry.isDemo) 0.28f else 0.48f),
                            radius = 18f,
                            center = Offset(x, topY)
                        )
                        drawCircle(
                            color = if (entry.isDemo) GardenSaved.copy(alpha = 0.75f) else GardenGold,
                            radius = 10f,
                            center = Offset(x, topY)
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.8f),
                            radius = 3.5f,
                            center = Offset(x, topY)
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    if (room == AppRoom.BUSINESS) "باغ روابط کسب‌وکار" else "باغ روابط شخصی",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "${RelationshipGardenOps.countLabel(entries.size)} از ${RelationshipGardenOps.countLabel(GARDEN_MAX_PEOPLE)} نفر",
                    color = GardenGold,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Text(
                if (categorySummary.isBlank()) "هنوز موردی در این بخش ثبت نشده است." else categorySummary,
                color = GardenSoftText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun GardenEntryCard(
    item: GardenEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onCancelReminder: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = GardenCard),
        border = BorderStroke(1.2.dp, GardenGold.copy(alpha = 0.42f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        item.relation,
                        fontSize = 11.sp,
                        color = GardenGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        item.displayName,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                if (item.isDemo) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = GardenGold.copy(alpha = 0.22f)
                    ) {
                        Text(
                            GARDEN_DEMO_LABEL,
                            color = GardenGold,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = GardenDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        "تاریخ مهم شمسی: ${item.importantJalaliDate}",
                        color = GardenSaved,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (item.reminderEnabled) "یادآوری اختیاری: روشن، ساعت ۹ صبح همان روز" else "یادآوری اختیاری: خاموش",
                        color = GardenSoftText,
                        fontSize = 12.sp
                    )
                    if (item.note.isNotBlank()) {
                        Text(item.note, color = GardenSoftText, fontSize = 12.sp)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = GardenGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ویرایش", color = GardenBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                if (item.reminderEnabled) {
                    OutlinedButton(
                        onClick = onCancelReminder,
                        border = BorderStroke(1.dp, GardenGold.copy(alpha = 0.7f))
                    ) {
                        Text("لغو یادآوری", color = GardenGold, fontSize = 12.sp)
                    }
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("حذف", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun GardenEntryFormDialog(
    room: AppRoom,
    editing: GardenEntry?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingGardenSave) -> Unit
) {
    val defaultCategories = remember(room) { RelationshipGardenDemoSeed.categoriesFor(room) }
    var displayName by remember(editing?.id) { mutableStateOf(editing?.displayName.orEmpty()) }
    var relation by remember(editing?.id) { mutableStateOf(editing?.relation ?: defaultCategories.first()) }
    var jalaliDate by remember(editing?.id) { mutableStateOf(editing?.importantJalaliDate ?: "۱۴۰۵/۰۱/۰۱") }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var reminderEnabled by remember(editing?.id) { mutableStateOf(editing?.reminderEnabled ?: false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) "ثبت رابطه تازه (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
                else "ویرایش رابطه (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = displayName,
                    onValueChange = {
                        displayName = it.take(GARDEN_MAX_NAME)
                        errorText = null
                    },
                    label = { Text("نام نمایشی") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(defaultCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = relation == cat,
                            onClick = {
                                relation = cat
                                errorText = null
                            },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = GardenGold,
                                selectedLabelColor = GardenBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = relation,
                    onValueChange = {
                        relation = it.take(GARDEN_MAX_RELATION)
                        errorText = null
                    },
                    label = { Text("نسبت یا دسته رابطه") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = jalaliDate,
                    onValueChange = {
                        jalaliDate = it.take(12)
                        errorText = null
                    },
                    label = { Text("تاریخ مهم شمسی (مثلاً ۱۴۰۵/۰۲/۱۵)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(GARDEN_MAX_NOTE) },
                    label = { Text("یادداشت کوتاه (اختیاری)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("یادآوری اختیاری ساعت ۹ صبح همان روز", fontSize = 13.sp)
                    Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                }
                errorText?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanName = RelationshipGardenOps.sanitizeSingleLine(displayName, GARDEN_MAX_NAME)
                    val cleanRelation = RelationshipGardenOps.sanitizeSingleLine(relation, GARDEN_MAX_RELATION)
                    val normalizedDate = RelationshipGardenOps.normalizeJalaliDate(jalaliDate)
                    when {
                        cleanName.isBlank() -> errorText = "لطفاً نام نمایشی را بنویس."
                        cleanRelation.isBlank() -> errorText = "لطفاً نسبت یا دسته رابطه را وارد کن."
                        normalizedDate == null -> errorText = "تاریخ شمسی معتبر نیست (نمونه: ۱۴۰۵/۰۲/۱۵)."
                        else -> onProceedToConfirm(
                            PendingGardenSave(
                                editingId = editing?.id,
                                room = room,
                                displayName = cleanName,
                                relation = cleanRelation,
                                jalaliDate = normalizedDate,
                                note = RelationshipGardenOps.sanitizeSingleLine(note, GARDEN_MAX_NOTE),
                                reminderEnabled = reminderEnabled
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = GardenGold)
            ) {
                Text("ادامه و تأیید", color = GardenBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
