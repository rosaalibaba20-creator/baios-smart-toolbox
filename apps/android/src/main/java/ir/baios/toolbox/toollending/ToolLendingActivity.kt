package ir.baios.toolbox.toollending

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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaInset

private data class PendingToolDraft(
    val name: String,
    val neighborhood: String,
    val loanDuration: String,
    val status: ToolLoanStatus
)

private val StatusAvailableColor = Nava.PrimaryContainer
private val StatusReservedColor = Color(0xFFFFD180)
private val CancelRed = Color(0xFFFFB4AB)

/**
 * Local demo screen for «ابزار امانت محله» mounted inside the «نوا» GlassScreen shell.
 * Neighbors can add demo tools for lending, search by name, filter by status, and
 * register/cancel local loan requests with touch confirmation.
 * Zero data is sent to any shop or server.
 */
class ToolLendingActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                ToolLendingScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun ToolLendingScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var allItems by remember { mutableStateOf(LocalToolLendingStore.items(context)) }
    var requestedIds by remember { mutableStateOf(LocalToolLendingStore.requestedIds(context)) }
    var searchQuery by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(TOOL_LENDING_FILTER_ALL) }

    var showAddForm by remember { mutableStateOf(false) }
    var nameInput by remember { mutableStateOf("") }
    var hoodInput by remember { mutableStateOf("") }
    var durationInput by remember { mutableStateOf("") }
    var statusInput by remember { mutableStateOf(ToolLoanStatus.AVAILABLE) }

    var pendingAdd by remember { mutableStateOf<PendingToolDraft?>(null) }
    var pendingBorrow by remember { mutableStateOf<SharedToolItem?>(null) }
    var pendingCancel by remember { mutableStateOf<SharedToolItem?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleItems = remember(allItems, searchQuery, statusFilter, requestedIds) {
        ToolLendingOps.filterItems(
            items = allItems,
            query = searchQuery,
            statusFilter = statusFilter,
            requestedIds = requestedIds
        )
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedTextColor = Nava.OnSurface,
        unfocusedTextColor = Nava.OnSurface,
        focusedBorderColor = Nava.PrimaryContainer,
        unfocusedBorderColor = Nava.OnSurface.copy(alpha = 0.25f),
        focusedLabelColor = Nava.Primary,
        unfocusedLabelColor = Nava.OnSurfaceVariant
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
                        "ابزار امانت محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary
                    )
                    Text(
                        "امانت نمایشی ابزار بین همسایه‌ها، فقط روی همین گوشی.",
                        fontSize = 12.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = Nava.Primary, fontSize = 15.sp)
                }
            }

            Column(
                Modifier
                    .fillMaxWidth()
                    .navaGlass(cornerDp = 18, alpha = 0.72f)
                    .padding(12.dp)
            ) {
                Text(
                    "نمایشی — ثبت ابزار و درخواست امانت فقط روی همین گوشی ذخیره می‌شود و هیچ داده‌ای به مغازه یا سرور ارسال نمی‌شود.",
                    color = Nava.Secondary,
                    fontSize = 12.sp,
                    lineHeight = 20.sp
                )
            }

            feedback?.let { msg ->
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaInset(cornerDp = 16)
                        .padding(12.dp)
                ) {
                    Text(msg, color = Nava.Primary, fontSize = 13.sp)
                }
            }

            if (showAddForm) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(cornerDp = 22, alpha = 0.78f)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        "گذاشتن ابزار نمایشی برای امانت",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Nava.Primary
                    )
                    OutlinedTextField(
                        value = nameInput,
                        onValueChange = { nameInput = it },
                        label = { Text("نام ابزار") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = hoodInput,
                        onValueChange = { hoodInput = it },
                        label = { Text("محله") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = durationInput,
                        onValueChange = { durationInput = it },
                        label = { Text("مدت امانت (مثلاً ۲ روز)") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("وضعیت اولیه:", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ToolLoanStatus.entries.forEach { st ->
                            FilterChip(
                                selected = statusInput == st,
                                onClick = { statusInput = st },
                                label = { Text(st.labelFa) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = Nava.PrimaryContainer,
                                    selectedLabelColor = Nava.OnPrimaryContainer,
                                    labelColor = Nava.OnSurface
                                )
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                when {
                                    nameInput.trim().isEmpty() ->
                                        feedback = "لطفاً نام ابزار نمایشی را وارد کنید."
                                    hoodInput.trim().isEmpty() ->
                                        feedback = "لطفاً نام محله را وارد کنید."
                                    durationInput.trim().isEmpty() ->
                                        feedback = "لطفاً مدت امانت را وارد کنید."
                                    else -> pendingAdd = PendingToolDraft(
                                        name = nameInput.trim(),
                                        neighborhood = hoodInput.trim(),
                                        loanDuration = durationInput.trim(),
                                        status = statusInput
                                    )
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ثبت نمایشی", color = Nava.OnPrimaryContainer, fontWeight = FontWeight.Bold)
                        }
                        OutlinedButton(
                            onClick = {
                                showAddForm = false
                                nameInput = ""
                                hoodInput = ""
                                durationInput = ""
                            },
                            border = BorderStroke(1.dp, Nava.GlassBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("بستن", color = Nava.OnSurface)
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showAddForm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "گذاشتن ابزار نمایشی برای امانت",
                        color = Nava.OnPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                label = { Text("جست‌وجو بر اساس نام ابزار") },
                singleLine = true,
                colors = fieldColors,
                modifier = Modifier
                    .fillMaxWidth()
                    .navaInset(cornerDp = 18)
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(ToolLendingDemoCatalog.statusFilterOptions, key = { it }) { option ->
                    val label = if (option == TOOL_LENDING_FILTER_MINE) {
                        "$option (${ToolLendingOps.toPersianDigits(requestedIds.size.toString())})"
                    } else {
                        option
                    }
                    FilterChip(
                        selected = statusFilter == option,
                        onClick = { statusFilter = option },
                        label = { Text(label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Nava.PrimaryContainer,
                            selectedLabelColor = Nava.OnPrimaryContainer,
                            labelColor = Nava.OnSurface
                        )
                    )
                }
            }

            if (visibleItems.isEmpty()) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .navaGlass(cornerDp = 20, alpha = 0.65f)
                        .padding(16.dp)
                ) {
                    Text(
                        "ابزار نمایشی مطابق جست‌وجو یا فیلتر پیدا نشد.",
                        color = Nava.OnSurfaceVariant,
                        fontSize = 13.sp
                    )
                }
            } else {
                visibleItems.forEach { item ->
                    ToolLoanCard(
                        item = item,
                        isRequestedByMe = item.id in requestedIds,
                        onRequestLoan = { pendingBorrow = item },
                        onCancelLoan = { pendingCancel = item }
                    )
                }
            }

            Text(
                "درخواست‌های امانت ثبت‌شده روی گوشی: ${ToolLendingOps.toPersianDigits(requestedIds.size.toString())} مورد نمایشی",
                fontSize = 12.sp,
                color = Nava.OnSurfaceVariant
            )
        }
    }

    pendingAdd?.let { draft ->
        AlertDialog(
            onDismissRequest = { pendingAdd = null },
            title = { Text("تأیید لمسی ثبت ابزار (نمایشی)") },
            text = {
                Text(
                    "آیا ابزار نمایشی «${draft.name}» در محله «${draft.neighborhood}» با مدت «${draft.loanDuration}» و وضعیت «${draft.status.labelFa}» فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ داده‌ای به مغازه یا سرور ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalToolLendingStore.createItem(
                            context = context,
                            name = draft.name,
                            neighborhood = draft.neighborhood,
                            loanDuration = draft.loanDuration,
                            status = draft.status
                        )
                        allItems = LocalToolLendingStore.items(context)
                        if (created != null) {
                            feedback = "ابزار نمایشی «${created.name}» فقط روی گوشی ثبت شد."
                            statusFilter = TOOL_LENDING_FILTER_ALL
                            searchQuery = ""
                            nameInput = ""
                            hoodInput = ""
                            durationInput = ""
                            showAddForm = false
                        }
                        pendingAdd = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = Nava.OnPrimaryContainer)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAdd = null }) { Text("انصراف") }
            }
        )
    }

    pendingBorrow?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingBorrow = null },
            title = { Text("تأیید لمسی درخواست امانت (نمایشی)") },
            text = {
                Text(
                    "آیا درخواست امانت نمایشی برای «${item.name}» (${item.loanDuration}) فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ داده‌ای به مغازه یا سرور ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalToolLendingStore.requestLoan(context, item.id)
                        requestedIds = LocalToolLendingStore.requestedIds(context)
                        feedback = "درخواست امانت «${item.name}» با برچسب نمایشی فقط روی گوشی ثبت شد."
                        pendingBorrow = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = Nava.OnPrimaryContainer)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBorrow = null }) { Text("انصراف") }
            }
        )
    }

    pendingCancel?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingCancel = null },
            title = { Text("تأیید لمسی لغو درخواست امانت (نمایشی)") },
            text = {
                Text("آیا درخواست امانت نمایشی «${item.name}» از روی همین گوشی لغو شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalToolLendingStore.cancelLoan(context, item.id)
                        requestedIds = LocalToolLendingStore.requestedIds(context)
                        feedback = "درخواست امانت نمایشی «${item.name}» لغو شد."
                        pendingCancel = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و لغو", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCancel = null }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun ToolLoanCard(
    item: SharedToolItem,
    isRequestedByMe: Boolean,
    onRequestLoan: () -> Unit,
    onCancelLoan: () -> Unit
) {
    val effectiveStatus = if (isRequestedByMe) ToolLoanStatus.RESERVED else item.status
    val statusColor = if (effectiveStatus == ToolLoanStatus.AVAILABLE) {
        StatusAvailableColor
    } else {
        StatusReservedColor
    }

    Column(
        Modifier
            .fillMaxWidth()
            .navaGlass(cornerDp = 22, alpha = if (isRequestedByMe) 0.78f else 0.66f)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                item.name,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = Nava.OnSurface,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = Nava.Secondary.copy(alpha = 0.2f)
            ) {
                Text(
                    TOOL_LENDING_DEMO_LABEL,
                    color = Nava.Secondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                )
            }
        }

        Column(
            Modifier
                .fillMaxWidth()
                .navaInset(cornerDp = 14)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("وضعیت:", color = Nava.OnSurfaceVariant, fontSize = 12.sp)
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = statusColor.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, statusColor.copy(alpha = 0.55f))
                ) {
                    Text(
                        effectiveStatus.labelFa,
                        color = statusColor,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }
            Text("محله: ${item.neighborhood}", color = Nava.OnSurface, fontSize = 12.sp)
            Text("مدت امانت: ${item.loanDuration}", color = Nava.OnSurfaceVariant, fontSize = 12.sp)
        }

        when {
            isRequestedByMe -> {
                Text(
                    "درخواست امانت نمایشی فقط روی همین گوشی ثبت شده است (بدون ارسال داده).",
                    fontSize = 12.sp,
                    color = Nava.Primary,
                    fontWeight = FontWeight.Medium
                )
                OutlinedButton(
                    onClick = onCancelLoan,
                    border = BorderStroke(1.dp, CancelRed.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("لغو درخواست امانت (نمایشی)", color = CancelRed)
                }
            }
            item.status == ToolLoanStatus.RESERVED -> {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("رزرو شده (نمایشی)", color = StatusReservedColor)
                }
            }
            else -> {
                Button(
                    onClick = onRequestLoan,
                    colors = ButtonDefaults.buttonColors(containerColor = Nava.PrimaryContainer),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "درخواست امانت روی گوشی",
                        color = Nava.OnPrimaryContainer,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
