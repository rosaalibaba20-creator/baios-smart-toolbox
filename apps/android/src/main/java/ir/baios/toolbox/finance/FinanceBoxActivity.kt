package ir.baios.toolbox.finance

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
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.ui.AuroraPalette

private val FinBg = AuroraPalette.Ink
private val FinCard = AuroraPalette.ReadingPanel
private val FinDeep = AuroraPalette.Inset
private val FinGold = AuroraPalette.Lime
private val FinSoftText = AuroraPalette.Text
private val FinSaved = AuroraPalette.PaleLime
private val FinWarn = Color(0xFFFFD180)
private val FinDanger = Color(0xFFFFB4B4)

private data class PendingFinanceSave(
    val editingId: String?,
    val room: AppRoom,
    val kind: FinanceEntryKind,
    val rawAmount: String,
    val category: String,
    val jalaliDate: String,
    val note: String
)

/**
 * Local-only screen for «صندوق مالی», receivables/payables table, and monthly «پولم کجا رفت؟» report.
 * Personal (LIFE) and business (BUSINESS) data are isolated in separate SharedPreferences files.
 * Zero payments, zero bank SMS, zero account access, zero messages, zero calls, zero shop connections,
 * and zero data sent to any server.
 */
class FinanceBoxActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                FinanceBoxScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun FinanceBoxScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        FinanceBoxContent(context = context, onBack = onBack)
    }
}

@Composable
private fun FinanceBoxContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val today = remember { JalaliCalendar.today() }
    var activeRoom by remember { mutableStateOf(AppRoom.LIFE) }
    var entries by remember(activeRoom) { mutableStateOf(LocalFinanceBoxStore.load(context, activeRoom)) }
    var selectedKind by remember { mutableStateOf<FinanceEntryKind?>(null) }
    var reportYear by remember { mutableIntStateOf(today.year) }
    var reportMonth by remember { mutableIntStateOf(today.month) }

    var showAddForm by remember { mutableStateOf(false) }
    var editingEntry by remember { mutableStateOf<FinanceEntry?>(null) }
    var pendingSave by remember { mutableStateOf<PendingFinanceSave?>(null) }
    var pendingDelete by remember { mutableStateOf<FinanceEntry?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val report = remember(entries, activeRoom, reportYear, reportMonth) {
        FinanceBoxOps.monthlyReport(entries, activeRoom, reportYear, reportMonth)
    }
    val visibleEntries = remember(entries, activeRoom, selectedKind) {
        FinanceBoxOps.filterEntries(entries, activeRoom, selectedKind)
    }
    val debtItems = remember(entries, activeRoom) {
        entries.filter {
            it.room == activeRoom &&
                (it.kind == FinanceEntryKind.RECEIVABLE || it.kind == FinanceEntryKind.PAYABLE)
        }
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
                        "صندوق مالی",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = FinGold
                    )
                    Text(
                        "ثبت درآمد، هزینه، طلب و بدهی با گزارش «پولم کجا رفت؟» فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = FinSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = FinGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = FinGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, FinGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی روی گوشی — بدون پرداخت، پیامک بانکی، دسترسی به حساب، پیام، تماس، اتصال به مغازه یا ارسال به سرور. نمونه‌های اولیه با برچسب «نمایشی» هستند و بخش شخصی و کسب‌وکار کاملاً جدا ذخیره می‌شوند.",
                    color = FinGold,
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
                        selectedContainerColor = FinGold,
                        selectedLabelColor = FinBg,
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
                        selectedContainerColor = FinGold,
                        selectedLabelColor = FinBg,
                        labelColor = Color.White
                    ),
                    modifier = Modifier.weight(1f)
                )
            }

            MonthlyReportCard(
                report = report,
                onPrevMonth = {
                    val (ny, nm) = FinanceBoxOps.shiftMonth(reportYear, reportMonth, -1)
                    reportYear = ny
                    reportMonth = nm
                },
                onNextMonth = {
                    val (ny, nm) = FinanceBoxOps.shiftMonth(reportYear, reportMonth, 1)
                    reportYear = ny
                    reportMonth = nm
                }
            )

            if (debtItems.isNotEmpty()) {
                ReceivablePayableTableCard(
                    items = debtItems,
                    onEdit = { editingEntry = it }
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = FinDeep,
                    border = BorderStroke(1.dp, FinGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FinGold)
            ) {
                Text(
                    if (activeRoom == AppRoom.BUSINESS) "ثبت مورد مالی جدید (کسب‌وکار)" else "ثبت مورد مالی جدید (شخصی)",
                    color = FinBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        label = { Text("همه (${FinanceBoxOps.toPersianDigits(entries.size.toString())})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinGold,
                            selectedLabelColor = FinBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(FinanceEntryKind.entries, key = { it.code }) { kind ->
                    val count = entries.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text("${kind.titleFa} (${FinanceBoxOps.toPersianDigits(count.toString())})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = FinGold,
                            selectedLabelColor = FinBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleEntries.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = FinCard,
                    border = BorderStroke(1.dp, FinGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedKind == null) "این بخش از صندوق مالی هنوز موردی ندارد."
                            else "در دسته «${selectedKind?.titleFa.orEmpty()}» موردی ثبت نشده است.",
                            color = FinSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedKind == null) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, FinGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = FinGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                visibleEntries.forEach { item ->
                    FinanceEntryCard(
                        item = item,
                        onEdit = { editingEntry = item },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        FinanceEntryFormDialog(
            room = activeRoom,
            defaultDate = today.formatNumericFa(),
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    editingEntry?.let { editing ->
        FinanceEntryFormDialog(
            room = activeRoom,
            defaultDate = today.formatNumericFa(),
            editing = editing,
            onDismiss = { editingEntry = null },
            onProceedToConfirm = { save ->
                editingEntry = null
                pendingSave = save
            }
        )
    }

    pendingSave?.let { req ->
        val isEdit = req.editingId != null
        val formattedAmount = FinanceBoxOps.parseAmount(req.rawAmount)?.let { FinanceBoxOps.formatToman(it) }.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text(if (isEdit) "تأیید لمسی ویرایش مالی" else "تأیید لمسی ثبت مالی") },
            text = {
                Text(
                    "بخش: ${if (req.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"}\n" +
                        "نوع: ${req.kind.titleFa}\n" +
                        "مبلغ: $formattedAmount\n" +
                        "دسته: ${req.category}\n" +
                        "تاریخ شمسی: ${req.jalaliDate}\n\n" +
                        "ذخیره فقط روی همین گوشی انجام می‌شود؛ هیچ پرداخت یا ارسال به سروری در کار نیست."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalFinanceBoxStore.updateEntry(
                                context = context,
                                room = req.room,
                                entryId = req.editingId!!,
                                kind = req.kind,
                                rawAmount = req.rawAmount,
                                category = req.category,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note
                            )
                            entries = LocalFinanceBoxStore.load(context, activeRoom)
                            feedback = if (ok) {
                                "مورد «${req.category}» با تأیید لمسی ویرایش شد."
                            } else {
                                "اطلاعات معتبر نبود؛ تغییری ذخیره نشد."
                            }
                        } else {
                            val created = LocalFinanceBoxStore.addEntry(
                                context = context,
                                room = req.room,
                                kind = req.kind,
                                rawAmount = req.rawAmount,
                                category = req.category,
                                rawJalaliDate = req.jalaliDate,
                                note = req.note
                            )
                            entries = LocalFinanceBoxStore.load(context, activeRoom)
                            feedback = if (created != null) {
                                "${created.kind.titleFa} «${created.category}» با تأیید لمسی فقط روی همین گوشی ثبت شد."
                            } else {
                                "اطلاعات معتبر نبود؛ موردی ثبت نشد."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FinGold)
                ) {
                    Text(if (isEdit) "تأیید و ویرایش" else "تأیید و ثبت روی گوشی", color = FinBg)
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
            title = { Text("تأیید لمسی حذف مورد مالی") },
            text = {
                Text(
                    "آیا ${item.kind.titleFa} «${item.category}» (${FinanceBoxOps.formatToman(item.amountToman)}) " +
                        "از صندوق مالی ${if (item.room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} حذف شود؟"
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalFinanceBoxStore.removeEntry(context, item.room, item.id)
                        entries = LocalFinanceBoxStore.load(context, activeRoom)
                        feedback = "مورد «${item.category}» از صندوق مالی روی گوشی حذف شد."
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
                Text("آیا نمونه‌های نمایشی صندوق مالی بخش ${if (activeRoom == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"} فقط روی همین گوشی افزوده شوند؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        entries = LocalFinanceBoxStore.restoreDemoStarters(context, activeRoom)
                        feedback = "نمونه‌های نمایشی با تأیید لمسی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FinGold)
                ) {
                    Text("تأیید و افزودن", color = FinBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun MonthlyReportCard(
    report: MonthlyFinanceReport,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = FinCard),
        border = BorderStroke(1.5.dp, FinGold.copy(alpha = 0.55f)),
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
                Text(
                    "پولم کجا رفت؟",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = FinGold
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onPrevMonth) { Text("ماه قبل", color = FinSaved, fontSize = 11.sp) }
                    Text(report.monthTitleFa(), color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onNextMonth) { Text("ماه بعد", color = FinSaved, fontSize = 11.sp) }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBox("درآمد واقعی", FinanceBoxOps.formatToman(report.totalIncome), FinSaved, Modifier.weight(1f))
                SummaryBox("هزینه واقعی", FinanceBoxOps.formatToman(report.totalExpense), FinWarn, Modifier.weight(1f))
            }
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryBox(
                    "مانده ماه",
                    FinanceBoxOps.formatToman(report.netBalance),
                    if (report.netBalance >= 0L) FinGold else FinDanger,
                    Modifier.weight(1f)
                )
                SummaryBox("طلب / بدهی", "${FinanceBoxOps.toPersianDigits("↑")} ${FinanceBoxOps.formatToman(report.totalReceivable)} • ${FinanceBoxOps.toPersianDigits("↓")} ${FinanceBoxOps.formatToman(report.totalPayable)}", FinSoftText, Modifier.weight(1f))
            }

            if (report.expenseBreakdown.isEmpty()) {
                Text(
                    "در این ماه هزینه واقعی روی گوشی ثبت نشده است.",
                    color = FinSoftText,
                    fontSize = 12.sp
                )
            } else {
                Text(
                    "سهم دسته‌های هزینه در این ماه:",
                    color = Color.White,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                report.expenseBreakdown.forEach { cat ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(cat.category, color = FinSoftText, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            Text(
                                "${FinanceBoxOps.formatToman(cat.amountToman)} (${FinanceBoxOps.toPersianDigits(cat.sharePercent.toString())}٪)",
                                color = FinGold,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        LinearProgressIndicator(
                            progress = { cat.sharePercent / 100f },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(7.dp)),
                            color = FinGold,
                            trackColor = FinDeep
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = FinDeep,
        modifier = modifier
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = FinSoftText, fontSize = 11.sp)
            Text(value, color = color, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ReceivablePayableTableCard(
    items: List<FinanceEntry>,
    onEdit: (FinanceEntry) -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = FinCard),
        border = BorderStroke(1.2.dp, FinGold.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("جدول طلب و بدهی", color = FinGold, fontSize = 15.sp, fontWeight = FontWeight.Bold)
            items.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FinDeep,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${item.kind.titleFa}: ${item.category}" + if (item.isDemo) " (نمایشی)" else "",
                                color = if (item.kind == FinanceEntryKind.RECEIVABLE) FinSaved else FinWarn,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(item.jalaliDate, color = FinSoftText, fontSize = 11.sp)
                        }
                        Text(
                            FinanceBoxOps.formatToman(item.amountToman),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                        TextButton(onClick = { onEdit(item) }) {
                            Text("ویرایش", color = FinGold, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FinanceEntryCard(
    item: FinanceEntry,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (item.kind) {
        FinanceEntryKind.INCOME -> FinSaved
        FinanceEntryKind.EXPENSE -> FinWarn
        FinanceEntryKind.RECEIVABLE -> FinGold
        FinanceEntryKind.PAYABLE -> FinDanger
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = FinCard),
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
                    Text(item.category, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (item.isDemo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FinGold.copy(alpha = 0.22f)
                        ) {
                            Text(
                                FINANCE_DEMO_LABEL,
                                color = FinGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        FinanceBoxOps.formatToman(item.amountToman),
                        color = accent,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = FinDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تاریخ شمسی: ${item.jalaliDate}", color = FinSoftText, fontSize = 12.sp)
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
                    colors = ButtonDefaults.buttonColors(containerColor = FinGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ویرایش", color = FinBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("حذف", color = FinDanger, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun FinanceEntryFormDialog(
    room: AppRoom,
    defaultDate: String,
    editing: FinanceEntry?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingFinanceSave) -> Unit
) {
    var kind by remember(editing?.id) { mutableStateOf(editing?.kind ?: FinanceEntryKind.EXPENSE) }
    val suggestedCategories = remember(kind, room) { FinanceBoxDemoSeed.categoriesFor(kind, room) }
    var amountText by remember(editing?.id) { mutableStateOf(editing?.amountToman?.toString().orEmpty()) }
    var category by remember(editing?.id) { mutableStateOf(editing?.category ?: suggestedCategories.first()) }
    var jalaliDate by remember(editing?.id) { mutableStateOf(editing?.jalaliDate ?: defaultDate) }
    var note by remember(editing?.id) { mutableStateOf(editing?.note.orEmpty()) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (editing == null) "ثبت مالی (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
                else "ویرایش مالی (${if (room == AppRoom.BUSINESS) "کسب‌وکار" else "شخصی"})"
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(FinanceEntryKind.entries, key = { it.code }) { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = {
                                kind = option
                                if (editing == null) {
                                    category = FinanceBoxDemoSeed.categoriesFor(option, room).first()
                                }
                                errorText = null
                            },
                            label = { Text(option.titleFa, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FinGold,
                                selectedLabelColor = FinBg
                            )
                        )
                    }
                }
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
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(suggestedCategories, key = { it }) { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = {
                                category = cat
                                errorText = null
                            },
                            label = { Text(cat, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = FinGold,
                                selectedLabelColor = FinBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = {
                        category = it.take(FINANCE_MAX_CATEGORY)
                        errorText = null
                    },
                    label = { Text("دسته") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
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
                    onValueChange = { note = it.take(FINANCE_MAX_NOTE) },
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
                    val amount = FinanceBoxOps.parseAmount(amountText)
                    val cleanCategory = FinanceBoxOps.sanitizeSingleLine(category, FINANCE_MAX_CATEGORY)
                    val normalizedDate = FinanceBoxOps.normalizeJalaliDate(jalaliDate)
                    when {
                        amount == null -> errorText = "مبلغ معتبر به تومان وارد کن."
                        cleanCategory.isBlank() -> errorText = "لطفاً دسته را وارد کن."
                        normalizedDate == null -> errorText = "تاریخ شمسی معتبر نیست."
                        else -> onProceedToConfirm(
                            PendingFinanceSave(
                                editingId = editing?.id,
                                room = room,
                                kind = kind,
                                rawAmount = amount.toString(),
                                category = cleanCategory,
                                jalaliDate = normalizedDate,
                                note = FinanceBoxOps.sanitizeSingleLine(note, FINANCE_MAX_NOTE)
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = FinGold)
            ) {
                Text("ادامه و تأیید", color = FinBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
