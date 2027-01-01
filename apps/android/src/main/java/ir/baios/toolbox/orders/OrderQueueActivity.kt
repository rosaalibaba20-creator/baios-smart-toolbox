package ir.baios.toolbox.orders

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

private val OrdBg = AuroraPalette.Ink
private val OrdCard = AuroraPalette.ReadingPanel
private val OrdDeep = AuroraPalette.Inset
private val OrdGold = AuroraPalette.Lime
private val OrdSoftText = AuroraPalette.Text
private val OrdPreparing = Color(0xFFFFD180)
private val OrdReady = AuroraPalette.PaleLime
private val OrdDelivered = Color(0xFFB3C7BF)

/**
 * Local demo screen for «صف سفارش محله».
 * Shows synthetic neighborhood shop orders with clear statuses.
 * Creating or cancelling an order happens strictly on-device with explicit
 * touch confirmation, with zero payment and zero data sent to any shop.
 */
class OrderQueueActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                OrderQueueScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun OrderQueueScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var allOrders by remember { mutableStateOf(LocalOrderQueueStore.orders(context)) }
    var selectedFilter by remember { mutableStateOf(ORDER_FILTER_ALL) }
    var selectedShop by remember { mutableStateOf(OrderQueueDemoCatalog.demoShops.first()) }
    var itemInput by remember { mutableStateOf("") }
    var showCreateForm by remember { mutableStateOf(false) }
    var pendingCreate by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingCancel by remember { mutableStateOf<DemoShopOrder?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleOrders = remember(allOrders, selectedFilter) {
        OrderQueueOps.filterOrders(allOrders, selectedFilter)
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
                        "صف سفارش محله (نمایشی)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = OrdGold
                    )
                    Text(
                        "وضعیت سفارش‌های نمایشی مغازه‌های محله، فقط روی گوشی.",
                        fontSize = 12.sp,
                        color = OrdSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = OrdGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = OrdGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, OrdGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — همه سفارش‌ها و وضعیت‌ها مصنوعی هستند. هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود؛ ثبت و لغو فقط با تأیید لمسی و روی همین گوشی ذخیره می‌شود.",
                    color = OrdGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = OrdDeep,
                    border = BorderStroke(1.dp, OrdGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            if (showCreateForm) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = OrdCard),
                    border = BorderStroke(1.dp, OrdGold.copy(alpha = 0.6f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "ثبت سفارش نمایشی جدید (فقط روی گوشی)",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = OrdGold
                        )
                        Text("مغازه نمونه:", fontSize = 12.sp, color = OrdSoftText)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(OrderQueueDemoCatalog.demoShops, key = { it }) { shop ->
                                FilterChip(
                                    selected = selectedShop == shop,
                                    onClick = { selectedShop = shop },
                                    label = { Text(shop) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = OrdGold,
                                        selectedLabelColor = OrdBg,
                                        labelColor = Color.White
                                    )
                                )
                            }
                        }
                        OutlinedTextField(
                            value = itemInput,
                            onValueChange = { itemInput = it },
                            label = { Text("شرح سفارش نمایشی (مثلاً: یک عدد نان بربری)") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedBorderColor = OrdGold,
                                unfocusedBorderColor = OrdSoftText.copy(alpha = 0.6f),
                                focusedLabelColor = OrdGold,
                                unfocusedLabelColor = OrdSoftText
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = {
                                    if (itemInput.trim().isEmpty()) {
                                        feedback = "لطفاً شرح کوتاه سفارش نمایشی را بنویسید."
                                    } else {
                                        pendingCreate = selectedShop to itemInput.trim()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = OrdGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("ثبت نمایشی", color = OrdBg, fontWeight = FontWeight.SemiBold)
                            }
                            OutlinedButton(
                                onClick = {
                                    showCreateForm = false
                                    itemInput = ""
                                },
                                border = BorderStroke(1.dp, OrdSoftText.copy(alpha = 0.5f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("بستن", color = OrdSoftText)
                            }
                        }
                    }
                }
            } else {
                Button(
                    onClick = { showCreateForm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = OrdGold),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "ثبت سفارش نمایشی جدید روی گوشی",
                        color = OrdBg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(OrderQueueDemoCatalog.filterOptions, key = { it }) { filter ->
                    FilterChip(
                        selected = selectedFilter == filter,
                        onClick = { selectedFilter = filter },
                        label = { Text(filter) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = OrdGold,
                            selectedLabelColor = OrdBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (visibleOrders.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = OrdCard,
                    border = BorderStroke(1.dp, OrdGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "در این وضعیت سفارش نمایشی وجود ندارد.",
                        color = OrdSoftText,
                        fontSize = 13.sp,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            } else {
                visibleOrders.forEach { order ->
                    OrderCard(
                        order = order,
                        onRequestCancel = { pendingCancel = order }
                    )
                }
            }

            Text(
                "تعداد سفارش‌های نمایشی موجود روی گوشی: ${OrderQueueOps.toPersianDigits(allOrders.size.toString())} مورد",
                fontSize = 13.sp,
                color = OrdSoftText
            )
        }
    }

    pendingCreate?.let { (shop, item) ->
        AlertDialog(
            onDismissRequest = { pendingCreate = null },
            title = { Text("تأیید لمسی ثبت سفارش (نمایشی)") },
            text = {
                Text(
                    "آیا سفارش نمایشی «$item» از «$shop» فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ پرداختی انجام نمی‌شود و هیچ داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalOrderQueueStore.createOrder(context, shop, item)
                        allOrders = LocalOrderQueueStore.orders(context)
                        if (created != null) {
                            feedback = "سفارش نمایشی با شماره صف ${created.queueCode} فقط روی گوشی ثبت شد."
                            selectedFilter = ORDER_FILTER_ALL
                            itemInput = ""
                            showCreateForm = false
                        }
                        pendingCreate = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = OrdGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = OrdBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingCreate = null }) { Text("انصراف") }
            }
        )
    }

    pendingCancel?.let { order ->
        AlertDialog(
            onDismissRequest = { pendingCancel = null },
            title = { Text("تأیید لمسی لغو سفارش (نمایشی)") },
            text = {
                Text(
                    "آیا سفارش نمایشی «${order.itemSummary}» (${order.shopName} - صف ${order.queueCode}) از روی همین گوشی لغو شود؟\n\n" +
                        "هیچ پیامی یا داده‌ای به مغازه ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalOrderQueueStore.cancelOrder(context, order.id)
                        allOrders = LocalOrderQueueStore.orders(context)
                        feedback = "سفارش نمایشی صف ${order.queueCode} با تأیید لمسی از روی گوشی لغو شد."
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
private fun OrderCard(
    order: DemoShopOrder,
    onRequestCancel: () -> Unit
) {
    val statusColor = when (order.status) {
        OrderStatus.PREPARING -> OrdPreparing
        OrderStatus.READY -> OrdReady
        OrderStatus.DELIVERED -> OrdDelivered
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = OrdCard),
        border = BorderStroke(1.5.dp, statusColor.copy(alpha = 0.55f)),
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
                        "شماره صف نمایشی: ${order.queueCode}",
                        fontSize = 11.sp,
                        color = OrdGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        order.shopName,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = OrdGold.copy(alpha = 0.22f)
                ) {
                    Text(
                        ORDER_QUEUE_DEMO_LABEL,
                        color = OrdGold,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = OrdDeep,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("وضعیت:", color = OrdSoftText, fontSize = 12.sp)
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = statusColor.copy(alpha = 0.18f),
                            border = BorderStroke(1.dp, statusColor.copy(alpha = 0.6f))
                        ) {
                            Text(
                                order.status.labelFa,
                                color = statusColor,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        "اقلام: ${order.itemSummary}",
                        color = Color.White,
                        fontSize = 13.sp
                    )
                    Text(
                        order.note,
                        color = OrdSoftText,
                        fontSize = 11.sp
                    )
                }
            }

            if (order.status.canCancel) {
                OutlinedButton(
                    onClick = onRequestCancel,
                    border = BorderStroke(1.dp, Color(0xFFE57373)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("لغو سفارش نمایشی روی گوشی", color = Color(0xFFFFB4B4))
                }
            } else {
                Text(
                    "این سفارش نمایشی تحویل‌شده و قابل لغو نیست.",
                    fontSize = 12.sp,
                    color = OrdDelivered
                )
            }
        }
    }
}
