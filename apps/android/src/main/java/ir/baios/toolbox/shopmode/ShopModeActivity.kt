package ir.baios.toolbox.shopmode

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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette

private val ShopBg = AuroraPalette.Ink
private val ShopCard = AuroraPalette.ReadingPanel
private val ShopDeep = AuroraPalette.Inset
private val ShopGold = AuroraPalette.Lime
private val ShopSoftText = AuroraPalette.Text
private val ShopSaved = AuroraPalette.PaleLime
private val ShopWarn = Color(0xFFFFD180)
private val ShopDanger = Color(0xFFFFB4B4)

private data class PendingShopSave(
    val editingId: String?,
    val kind: ShopRecordKind,
    val title: String,
    val rawAmount: String,
    val jalaliDate: String,
    val note: String
)

/**
 * Local-only business screen for «حالت مغازه», end-of-day report, and demo shop tour.
 * Stored strictly inside business-only SharedPreferences, separate from personal data.
 * Zero real customer data, messages, calls, payments, real orders, shop connections, or server uploads.
 */
class ShopModeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ShopModeScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ShopModeScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        ShopModeContent(context = context, onBack = onBack)
    }
}

@Composable
private fun ShopModeContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    val todayLabel = remember(today) { today.formatNumericFa() }
    var records by remember { mutableStateOf(LocalShopModeStore.load(context)) }
    var selectedKind by remember { mutableStateOf<ShopRecordKind?>(null) }

    var showAddForm by remember { mutableStateOf(false) }
    var editingRecord by remember { mutableStateOf<ShopRecord?>(null) }
    var pendingSave by remember { mutableStateOf<PendingShopSave?>(null) }
    var pendingDelete by remember { mutableStateOf<ShopRecord?>(null) }
    var showTour by remember { mutableStateOf(false) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val report = remember(records, todayLabel) {
        ShopModeOps.dailyReport(records, todayLabel)
    }
    val visibleRecords = remember(records, selectedKind) {
        ShopModeOps.filterRecords(records, kind = selectedKind)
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
                        "حالت مغازه",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShopGold
                    )
                    Text(
                        "ثبت محلی فروش، سفارش، هزینه و یادداشت روز با گزارش پایان روز و تور نمونه مغازه.",
                        fontSize = 12.sp,
                        color = ShopSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = ShopGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ShopGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ShopGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی و جدا از بخش شخصی — هیچ داده واقعی مشتری، پیام، تماس، پرداخت، سفارش واقعی، اتصال به مغازه یا ارسال به سرور وجود ندارد. موارد اولیه دارای برچسب روشن «نمایشی» هستند.",
                    color = ShopGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            EndOfDayReportCard(
                report = report,
                onOpenTour = { showTour = true }
            )

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ShopDeep,
                    border = BorderStroke(1.dp, ShopGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = { showAddForm = true },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ShopGold)
                ) {
                    Text("ثبت مورد تازه", color = ShopBg, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
                OutlinedButton(
                    onClick = { showTour = true },
                    shape = RoundedCornerShape(22.dp),
                    border = BorderStroke(1.dp, ShopGold)
                ) {
                    Text("تور نمونه مغازه", color = ShopGold, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        label = { Text("همه (${ShopModeOps.countLabel(records.size)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ShopGold,
                            selectedLabelColor = ShopBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(ShopRecordKind.entries, key = { it.code }) { kind ->
                    val count = records.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text("${kind.titleFa} (${ShopModeOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = ShopGold,
                            selectedLabelColor = ShopBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleRecords.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ShopCard,
                    border = BorderStroke(1.dp, ShopGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedKind == null) "هنوز موردی در حالت مغازه ثبت نشده است."
                            else "در دسته «${selectedKind?.titleFa.orEmpty()}» موردی ثبت نشده است.",
                            color = ShopSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedKind == null) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, ShopGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = ShopGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                visibleRecords.forEach { item ->
                    ShopRecordCard(
                        item = item,
                        onEdit = { editingRecord = item },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        ShopRecordFormDialog(
            defaultDate = todayLabel,
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    editingRecord?.let { editing ->
        ShopRecordFormDialog(
            defaultDate = todayLabel,
            editing = editing,
            onDismiss = { editingRecord = null },
            onProceedToConfirm = { save ->
                editingRecord = null
                pendingSave = save
            }
        )
    }

    pendingSave?.let { req ->
        val isEdit = req.editingId != null
        val amountLine = if (req.kind.requiresAmount) {
            val formatted = ShopModeOps.parseAmount(req.rawAmount)?.let { ShopModeOps.formatToman(it) }.orEmpty()
            "\nمبلغ: $formatted"
        } else {
            ""
        }
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text(if (isEdit) "تأیید لمسی ویرایش در حالت مغازه" else "تأیید لمسی ثبت در حالت مغازه") },
            text = {
                Text(
                    "نوع: ${req.kind.titleFa}\n" +
                        "عنوان: ${req.title}$amountLine\n" +
                        "تاریخ شمسی: ${req.jalaliDate}\n\n" +
                        "ذخیره فقط در فضای کسب‌وکار روی همین گوشی انجام می‌شود؛ هیچ پرداخت، پیام یا ارسال به سرور در کار نیست."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalShopModeStore.updateRecord(
                                context = context,
                                recordId = req.editingId!!,
                                kind = req.kind,
                                title = req.title,
                                rawAmount = req.rawAmount,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note
                            )
                            records = LocalShopModeStore.load(context)
                            feedback = if (ok) "«${req.title}» با تأیید لمسی ویرایش شد."
                            else "اطلاعات معتبر نبود؛ تغییری ذخیره نشد."
                        } else {
                            val created = LocalShopModeStore.addRecord(
                                context = context,
                                kind = req.kind,
                                title = req.title,
                                rawAmount = req.rawAmount,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note
                            )
                            records = LocalShopModeStore.load(context)
                            feedback = if (created != null) {
                                "${created.kind.titleFa} «${created.title}» با تأیید لمسی روی همین گوشی ثبت شد."
                            } else {
                                "اطلاعات معتبر نبود؛ موردی ثبت نشد."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopGold)
                ) {
                    Text(if (isEdit) "تأیید و ویرایش" else "تأیید و ثبت روی گوشی", color = ShopBg)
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
            title = { Text("تأیید لمسی حذف از حالت مغازه") },
            text = {
                Text("آیا «${item.title}» (${item.kind.titleFa}) از حالت مغازه روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalShopModeStore.removeRecord(context, item.id)
                        records = LocalShopModeStore.load(context)
                        feedback = "«${item.title}» از حالت مغازه حذف شد."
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

    if (showTour) {
        ShopTourDialog(
            report = report,
            onDismiss = { showTour = false }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("تأیید لمسی افزودن نمونه‌های نمایشی") },
            text = {
                Text("آیا نمونه‌های نمایشی حالت مغازه فقط روی همین گوشی افزوده شوند؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        records = LocalShopModeStore.restoreDemoStarters(context)
                        feedback = "نمونه‌های نمایشی با تأیید لمسی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = ShopGold)
                ) {
                    Text("تأیید و افزودن", color = ShopBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun EndOfDayReportCard(
    report: ShopDailyReport,
    onOpenTour: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ShopCard),
        border = BorderStroke(1.5.dp, ShopGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "گزارش پایان روز",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = ShopGold
                    )
                    Text(
                        "تاریخ شمسی: ${report.jalaliDate} (فقط از داده روی گوشی)",
                        fontSize = 11.sp,
                        color = ShopSoftText
                    )
                }
                TextButton(onClick = onOpenTour) {
                    Text("تور نمونه", color = ShopSaved, fontSize = 12.sp)
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopMetricBox(
                    "فروش (${ShopModeOps.countLabel(report.salesCount)})",
                    ShopModeOps.formatToman(report.totalSales),
                    ShopSaved,
                    Modifier.weight(1f)
                )
                ShopMetricBox(
                    "سفارش (${ShopModeOps.countLabel(report.ordersCount)})",
                    ShopModeOps.formatToman(report.totalOrders),
                    ShopGold,
                    Modifier.weight(1f)
                )
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ShopMetricBox(
                    "هزینه",
                    ShopModeOps.formatToman(report.totalExpenses),
                    ShopWarn,
                    Modifier.weight(1f)
                )
                ShopMetricBox(
                    "خالص روز",
                    ShopModeOps.formatToman(report.netDay),
                    if (report.netDay >= 0L) ShopGold else ShopDanger,
                    Modifier.weight(1f)
                )
            }
            Text(
                "یادداشت‌های روز: ${ShopModeOps.countLabel(report.notesCount)} مورد",
                color = ShopSoftText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ShopMetricBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = ShopDeep,
        modifier = modifier
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = ShopSoftText, fontSize = 11.sp)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ShopRecordCard(
    item: ShopRecord,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (item.kind) {
        ShopRecordKind.SALE -> ShopSaved
        ShopRecordKind.ORDER -> ShopGold
        ShopRecordKind.EXPENSE -> ShopWarn
        ShopRecordKind.NOTE -> ShopSoftText
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ShopCard),
        border = BorderStroke(1.2.dp, accent.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.kind.titleFa, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(item.title, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.isDemo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ShopGold.copy(alpha = 0.22f)
                        ) {
                            Text(
                                SHOP_MODE_DEMO_LABEL,
                                color = ShopGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    if (item.kind.requiresAmount) {
                        Text(
                            ShopModeOps.formatToman(item.amountToman),
                            color = accent,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ShopDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تاریخ شمسی: ${item.jalaliDate}", color = ShopSoftText, fontSize = 12.sp)
                    if (item.note.isNotBlank()) {
                        Text(item.note, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onEdit,
                    colors = ButtonDefaults.buttonColors(containerColor = ShopGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ویرایش", color = ShopBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("حذف", color = ShopDanger, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ShopRecordFormDialog(
    defaultDate: String,
    editing: ShopRecord?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingShopSave) -> Unit
) {
    var kind by remember(editing?.id) { mutableStateOf(editing?.kind ?: ShopRecordKind.SALE) }
    var title by remember(editing?.id) { mutableStateOf(editing?.title.orEmpty()) }
    var amountText by remember(editing?.id) {
        mutableStateOf(
            if (editing != null && editing.amountToman > 0L) editing.amountToman.toString() else ""
        )
    }
    var jalaliDate by remember(editing?.id) { mutableStateOf(editing?.jalaliDate ?: defaultDate) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (editing == null) "ثبت مورد جدید در حالت مغازه" else "ویرایش مورد در حالت مغازه")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ShopRecordKind.entries, key = { it.code }) { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = {
                                kind = option
                                errorText = null
                            },
                            label = { Text(option.titleFa, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ShopGold,
                                selectedLabelColor = ShopBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(SHOP_MODE_MAX_TITLE)
                        errorText = null
                    },
                    label = { Text("عنوان (بدون داده واقعی مشتری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (kind.requiresAmount) {
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = {
                            amountText = it.take(15)
                            errorText = null
                        },
                        label = { Text("مبلغ (تومان)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = jalaliDate,
                    onValueChange = {
                        jalaliDate = it.take(12)
                        errorText = null
                    },
                    label = { Text("تاریخ شمسی (مثلاً ۱۴۰۵/۱۰/۰۷)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(SHOP_MODE_MAX_NOTE) },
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
                    val cleanTitle = ShopModeOps.sanitizeSingleLine(title, SHOP_MODE_MAX_TITLE)
                    val normalizedDate = ShopModeOps.normalizeJalaliDate(jalaliDate)
                    val parsedAmount = if (kind.requiresAmount) ShopModeOps.parseAmount(amountText) else 0L
                    when {
                        cleanTitle.isBlank() -> errorText = "لطفاً عنوان را وارد کن."
                        kind.requiresAmount && parsedAmount == null -> errorText = "مبلغ معتبر به تومان وارد کن."
                        normalizedDate == null -> errorText = "تاریخ شمسی معتبر نیست."
                        else -> onProceedToConfirm(
                            PendingShopSave(
                                editingId = editing?.id,
                                kind = kind,
                                title = cleanTitle,
                                rawAmount = if (kind.requiresAmount) parsedAmount.toString() else "0",
                                jalaliDate = normalizedDate,
                                note = ShopModeOps.sanitizeSingleLine(note, SHOP_MODE_MAX_NOTE)
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = ShopGold)
            ) {
                Text("ادامه و تأیید", color = ShopBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun ShopTourDialog(
    report: ShopDailyReport,
    onDismiss: () -> Unit
) {
    val steps = remember(report) { ShopModeDemoSeed.tourSteps(report) }
    var index by remember { mutableIntStateOf(0) }
    val step = steps[index]

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("تور نمونه مغازه (نمایشی) — گام ${ShopModeOps.countLabel(step.stepNumber)} از ${ShopModeOps.countLabel(steps.size)}")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(step.title, fontWeight = FontWeight.Bold, color = ShopGold)
                Text(step.description)
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (index < steps.lastIndex) index += 1 else onDismiss()
                },
                colors = ButtonDefaults.buttonColors(containerColor = ShopGold)
            ) {
                Text(if (index < steps.lastIndex) "گام بعدی" else "پایان تور", color = ShopBg)
            }
        },
        dismissButton = {
            Row {
                if (index > 0) {
                    TextButton(onClick = { index -= 1 }) { Text("قبلی") }
                }
                TextButton(onClick = onDismiss) { Text("بستن") }
            }
        }
    )
}
