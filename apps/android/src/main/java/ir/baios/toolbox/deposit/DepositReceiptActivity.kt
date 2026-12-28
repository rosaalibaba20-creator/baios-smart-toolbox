package ir.baios.toolbox.deposit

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

private val DepBg = AuroraPalette.Ink
private val DepCard = AuroraPalette.ReadingPanel
private val DepDeep = AuroraPalette.Inset
private val DepGold = AuroraPalette.Lime
private val DepSoftText = AuroraPalette.Text
private val DepSaved = AuroraPalette.PaleLime
private val DepWarn = Color(0xFFFFD180)
private val DepDanger = Color(0xFFFFB4B4)

private data class PendingReceiptSave(
    val editingId: String?,
    val rawAmount: String,
    val jalaliDate: String,
    val description: String,
    val status: ReceiptStatus
)

private data class PendingDecision(
    val receipt: DepositReceipt,
    val targetStatus: ReceiptStatus
)

/**
 * Local-only business screen for «رسید واریز با تأیید مالک».
 * Every approve/reject decision requires explicit touch confirmation and is recorded in local history.
 * Zero real payments, bank SMS, account access, messages, calls, shop connections, or server uploads.
 */
class DepositReceiptActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                DepositReceiptScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun DepositReceiptScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        DepositReceiptContent(context = context, onBack = onBack)
    }
}

@Composable
private fun DepositReceiptContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    val todayLabel = remember { JalaliCalendar.today().formatNumericFa() }
    var receipts by remember { mutableStateOf(LocalDepositReceiptStore.load(context)) }
    var selectedStatus by remember { mutableStateOf<ReceiptStatus?>(null) }

    var showAddForm by remember { mutableStateOf(false) }
    var editingReceipt by remember { mutableStateOf<DepositReceipt?>(null) }
    var pendingSave by remember { mutableStateOf<PendingReceiptSave?>(null) }
    var pendingDecision by remember { mutableStateOf<PendingDecision?>(null) }
    var pendingDelete by remember { mutableStateOf<DepositReceipt?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleReceipts = remember(receipts, selectedStatus) {
        DepositReceiptOps.filterReceipts(receipts, selectedStatus)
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
                        "رسید واریز با تأیید مالک",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = DepGold
                    )
                    Text(
                        "ثبت رسیدهای نمایشی و تأیید یا رد لمسی مالک با سابقه محلی روی همین گوشی.",
                        fontSize = 12.sp,
                        color = DepSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = DepGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = DepGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, DepGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی و جدا از بخش شخصی — هیچ پرداخت واقعی، پیامک بانکی، دسترسی به حساب، پیام، تماس، اتصال به مغازه یا ارسال به سرور وجود ندارد. تأیید یا رد فقط با تأیید لمسی مالک انجام می‌شود و نمونه‌های اولیه برچسب «نمایشی» دارند.",
                    color = DepGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            SummaryStrip(receipts = receipts)

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = DepDeep,
                    border = BorderStroke(1.dp, DepGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = DepGold)
            ) {
                Text("ثبت رسید نمایشی تازه", color = DepBg, fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = selectedStatus == null,
                        onClick = { selectedStatus = null },
                        label = { Text("همه (${DepositReceiptOps.countLabel(receipts.size)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DepGold,
                            selectedLabelColor = DepBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(ReceiptStatus.entries, key = { it.code }) { status ->
                    val count = receipts.count { it.status == status }
                    FilterChip(
                        selected = selectedStatus == status,
                        onClick = { selectedStatus = status },
                        label = { Text("${status.titleFa} (${DepositReceiptOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = DepGold,
                            selectedLabelColor = DepBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleReceipts.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = DepCard,
                    border = BorderStroke(1.dp, DepGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedStatus == null) "هنوز رسیدی ثبت نشده است."
                            else "در وضعیت «${selectedStatus?.titleFa.orEmpty()}» رسیدی وجود ندارد.",
                            color = DepSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedStatus == null) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, DepGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = DepGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                visibleReceipts.forEach { item ->
                    DepositReceiptCard(
                        item = item,
                        onApprove = { pendingDecision = PendingDecision(item, ReceiptStatus.APPROVED) },
                        onReject = { pendingDecision = PendingDecision(item, ReceiptStatus.REJECTED) },
                        onEdit = { editingReceipt = item },
                        onDelete = { pendingDelete = item }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        ReceiptFormDialog(
            defaultDate = todayLabel,
            editing = null,
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { save ->
                showAddForm = false
                pendingSave = save
            }
        )
    }

    editingReceipt?.let { editing ->
        ReceiptFormDialog(
            defaultDate = todayLabel,
            editing = editing,
            onDismiss = { editingReceipt = null },
            onProceedToConfirm = { save ->
                editingReceipt = null
                pendingSave = save
            }
        )
    }

    pendingSave?.let { req ->
        val isEdit = req.editingId != null
        val formatted = DepositReceiptOps.parseAmount(req.rawAmount)?.let { DepositReceiptOps.formatToman(it) }.orEmpty()
        AlertDialog(
            onDismissRequest = { pendingSave = null },
            title = { Text(if (isEdit) "تأیید لمسی ویرایش رسید" else "تأیید لمسی ثبت رسید نمایشی") },
            text = {
                Text(
                    "مبلغ: $formatted\n" +
                        "تاریخ شمسی: ${req.jalaliDate}\n" +
                        "وضعیت: ${req.status.titleFa}\n" +
                        "توضیح: ${req.description}\n\n" +
                        "ذخیره فقط در فضای کسب‌وکار روی همین گوشی انجام می‌شود؛ هیچ پرداخت واقعی یا ارسال به سرور وجود ندارد."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (isEdit) {
                            val ok = LocalDepositReceiptStore.updateReceipt(
                                context = context,
                                receiptId = req.editingId!!,
                                rawAmount = req.rawAmount,
                                rawJalaliDate = req.jalaliDate,
                                description = req.description,
                                status = req.status,
                                decisionDate = todayLabel
                            )
                            receipts = LocalDepositReceiptStore.load(context)
                            feedback = if (ok) "رسید با تأیید لمسی ویرایش شد." else "اطلاعات معتبر نبود؛ تغییری ذخیره نشد."
                        } else {
                            val created = LocalDepositReceiptStore.addReceipt(
                                context = context,
                                rawAmount = req.rawAmount,
                                rawJalaliDate = req.jalaliDate,
                                description = req.description,
                                status = req.status
                            )
                            receipts = LocalDepositReceiptStore.load(context)
                            feedback = if (created != null) {
                                "رسید نمایشی ${DepositReceiptOps.formatToman(created.amountToman)} با تأیید لمسی ثبت شد."
                            } else {
                                "اطلاعات معتبر نبود؛ رسیدی ثبت نشد."
                            }
                        }
                        pendingSave = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DepGold)
                ) {
                    Text(if (isEdit) "تأیید و ویرایش" else "تأیید و ثبت", color = DepBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingSave = null }) { Text("انصراف") }
            }
        )
    }

    pendingDecision?.let { decision ->
        OwnerDecisionConfirmDialog(
            decision = decision,
            onDismiss = { pendingDecision = null },
            onConfirm = { note ->
                LocalDepositReceiptStore.applyOwnerDecision(
                    context = context,
                    receiptId = decision.receipt.id,
                    newStatus = decision.targetStatus,
                    decisionDate = todayLabel,
                    reasonNote = note
                )
                receipts = LocalDepositReceiptStore.load(context)
                feedback = "تصمیم مالک ثبت شد: «${decision.targetStatus.titleFa}» (${DepositReceiptOps.formatToman(decision.receipt.amountToman)})."
                pendingDecision = null
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("تأیید لمسی حذف رسید") },
            text = {
                Text("آیا رسید ${DepositReceiptOps.formatToman(item.amountToman)} (${item.jalaliDate}) از روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalDepositReceiptStore.removeReceipt(context, item.id)
                        receipts = LocalDepositReceiptStore.load(context)
                        feedback = "رسید از روی همین گوشی حذف شد."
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
            text = { Text("آیا نمونه‌های نمایشی رسید واریز فقط روی همین گوشی افزوده شوند؟") },
            confirmButton = {
                Button(
                    onClick = {
                        receipts = LocalDepositReceiptStore.restoreDemoStarters(context)
                        feedback = "نمونه‌های نمایشی با تأیید لمسی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = DepGold)
                ) {
                    Text("تأیید و افزودن", color = DepBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun SummaryStrip(receipts: List<DepositReceipt>) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = DepCard),
        border = BorderStroke(1.5.dp, DepGold.copy(alpha = 0.5f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatusSummaryBox(
                label = "در انتظار (${DepositReceiptOps.countLabel(receipts.count { it.status == ReceiptStatus.PENDING })})",
                amount = DepositReceiptOps.formatToman(DepositReceiptOps.totalAmountFor(receipts, ReceiptStatus.PENDING)),
                color = DepWarn,
                modifier = Modifier.weight(1f)
            )
            StatusSummaryBox(
                label = "تأییدشده (${DepositReceiptOps.countLabel(receipts.count { it.status == ReceiptStatus.APPROVED })})",
                amount = DepositReceiptOps.formatToman(DepositReceiptOps.totalAmountFor(receipts, ReceiptStatus.APPROVED)),
                color = DepSaved,
                modifier = Modifier.weight(1f)
            )
            StatusSummaryBox(
                label = "ردشده (${DepositReceiptOps.countLabel(receipts.count { it.status == ReceiptStatus.REJECTED })})",
                amount = DepositReceiptOps.formatToman(DepositReceiptOps.totalAmountFor(receipts, ReceiptStatus.REJECTED)),
                color = DepDanger,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun StatusSummaryBox(label: String, amount: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = DepDeep,
        modifier = modifier
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, color = DepSoftText, fontSize = 10.sp)
            Text(amount, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DepositReceiptCard(
    item: DepositReceipt,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val accent = when (item.status) {
        ReceiptStatus.PENDING -> DepWarn
        ReceiptStatus.APPROVED -> DepSaved
        ReceiptStatus.REJECTED -> DepDanger
    }
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = DepCard),
        border = BorderStroke(1.3.dp, accent.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(item.status.titleFa, color = accent, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Text(
                        DepositReceiptOps.formatToman(item.amountToman),
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (item.isDemo) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = DepGold.copy(alpha = 0.22f)
                    ) {
                        Text(
                            RECEIPT_DEMO_LABEL,
                            color = DepGold,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = DepDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("تاریخ شمسی: ${item.jalaliDate}", color = DepSoftText, fontSize = 12.sp)
                    Text(item.description, color = Color.White, fontSize = 12.sp)
                }
            }

            if (item.decisionHistory.isNotEmpty()) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = DepDeep,
                    border = BorderStroke(1.dp, DepGold.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text("سابقه تصمیم روی گوشی:", color = DepGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        item.decisionHistory.forEach { entry ->
                            Text("• $entry", color = DepSoftText, fontSize = 11.sp)
                        }
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (item.status != ReceiptStatus.APPROVED) {
                    Button(
                        onClick = onApprove,
                        colors = ButtonDefaults.buttonColors(containerColor = DepGold),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("تأیید مالک", color = DepBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
                if (item.status != ReceiptStatus.REJECTED) {
                    OutlinedButton(
                        onClick = onReject,
                        border = BorderStroke(1.dp, DepDanger),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("رد رسید", color = DepDanger, fontSize = 12.sp)
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onEdit,
                    border = BorderStroke(1.dp, DepGold.copy(alpha = 0.65f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ویرایش", color = DepGold, fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("حذف", color = DepDanger, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun ReceiptFormDialog(
    defaultDate: String,
    editing: DepositReceipt?,
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingReceiptSave) -> Unit
) {
    var amountText by remember(editing?.id) {
        mutableStateOf(editing?.amountToman?.toString().orEmpty())
    }
    var jalaliDate by remember(editing?.id) { mutableStateOf(editing?.jalaliDate ?: defaultDate) }
    var description by remember(editing?.id) { mutableStateOf(editing?.description.orEmpty()) }
    var status by remember(editing?.id) { mutableStateOf(editing?.status ?: ReceiptStatus.PENDING) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (editing == null) "ثبت رسید واریز نمایشی" else "ویرایش رسید واریز") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                    value = description,
                    onValueChange = {
                        description = it.take(RECEIPT_MAX_DESCRIPTION)
                        errorText = null
                    },
                    label = { Text("توضیح کوتاه") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(ReceiptStatus.entries, key = { it.code }) { option ->
                        FilterChip(
                            selected = status == option,
                            onClick = { status = option },
                            label = { Text(option.titleFa, fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = DepGold,
                                selectedLabelColor = DepBg
                            )
                        )
                    }
                }
                errorText?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val amount = DepositReceiptOps.parseAmount(amountText)
                    val normalizedDate = DepositReceiptOps.normalizeJalaliDate(jalaliDate)
                    val cleanDesc = DepositReceiptOps.sanitizeSingleLine(description, RECEIPT_MAX_DESCRIPTION)
                    when {
                        amount == null -> errorText = "مبلغ معتبر به تومان وارد کن."
                        normalizedDate == null -> errorText = "تاریخ شمسی معتبر نیست."
                        cleanDesc.isBlank() -> errorText = "لطفاً توضیح کوتاه بنویس."
                        else -> onProceedToConfirm(
                            PendingReceiptSave(
                                editingId = editing?.id,
                                rawAmount = amount.toString(),
                                jalaliDate = normalizedDate,
                                description = cleanDesc,
                                status = status
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = DepGold)
            ) {
                Text("ادامه و تأیید", color = DepBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun OwnerDecisionConfirmDialog(
    decision: PendingDecision,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var note by remember { mutableStateOf("") }
    val approve = decision.targetStatus == ReceiptStatus.APPROVED

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(if (approve) "تأیید لمسی مالک — تأیید رسید" else "تأیید لمسی مالک — رد رسید")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "مبلغ: ${DepositReceiptOps.formatToman(decision.receipt.amountToman)}\n" +
                        "تاریخ: ${decision.receipt.jalaliDate}\n" +
                        "توضیح: ${decision.receipt.description}"
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(RECEIPT_MAX_NOTE) },
                    label = { Text("یادداشت تصمیم مالک (اختیاری)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "این تصمیم فقط روی همین گوشی ثبت می‌شود و هیچ پرداخت، پیام یا ارسال به سروری انجام نمی‌شود.",
                    fontSize = 11.sp,
                    color = DepSoftText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(note) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (approve) DepGold else Color(0xFFB33A3A)
                )
            ) {
                Text(
                    if (approve) "تأیید لمسی و ثبت تأیید" else "تأیید لمسی و رد",
                    color = if (approve) DepBg else Color.White
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
