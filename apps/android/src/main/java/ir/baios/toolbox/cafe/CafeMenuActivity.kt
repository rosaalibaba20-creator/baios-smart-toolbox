package ir.baios.toolbox.cafe

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

private val CafeCard = AuroraPalette.ReadingPanel
private val CafeDeep = AuroraPalette.Inset
private val CafeLime = AuroraPalette.Lime
private val CafeGold = AuroraPalette.Gold
private val CafeSoft = AuroraPalette.Text

class CafeMenuActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                CafeMenuScreen(onBack = { finish() })
            }
        }
    }
}

@Composable
private fun CafeMenuScreen(onBack: () -> Unit) {
    var table by remember { mutableIntStateOf(5) }
    var category by remember { mutableStateOf("همه") }
    var query by remember { mutableStateOf("") }
    var cart by remember { mutableStateOf<Map<String, Int>>(emptyMap()) }
    var orders by remember { mutableStateOf<List<CafeOrder>>(emptyList()) }
    var nextOrderId by remember { mutableIntStateOf(1) }
    var unavailable by remember { mutableStateOf<Set<String>>(emptySet()) }
    var panelOpen by remember { mutableStateOf(false) }
    var tableViewItem by remember { mutableStateOf<CafeItem?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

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
                        "منوی سه‌بعدی کافه ($CAFE_DEMO_LABEL)",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = CafeGold
                    )
                    Text(
                        "مدل هر آیتم را بچرخان، روی میز ببین و از همان میز سفارش بده.",
                        fontSize = 12.sp,
                        color = CafeSoft
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = CafeLime, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CafeLime.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, CafeLime.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "نمایشی — کافه، قیمت‌ها و سفارش‌ها ساختگی و فقط روی همین گوشی‌اند. " +
                        "در نسخه واقعی، مدل هر آیتم فایل سه‌بعدی است و «روی میز ببین» با دوربین گوشی روی میز واقعی می‌نشیند.",
                    color = CafeSoft,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            // میز و QR نمایشی آن
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CafeCard),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "میز $table",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                "در کافه واقعی، مشتری QR روی میز را اسکن می‌کند و منو بدون نصب اپ باز می‌شود.",
                                fontSize = 12.sp,
                                color = CafeSoft
                            )
                        }
                        DemoQr(table = table)
                    }
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        CafeDemoCatalog.tables.forEach { t ->
                            val selected = t == table
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) CafeLime else CafeDeep,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) CafeLime else Color.White.copy(alpha = 0.18f)
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { table = t }
                            ) {
                                Text(
                                    "$t",
                                    color = if (selected) AuroraPalette.OnLime else Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(vertical = 8.dp),
                                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                label = { Text("جست‌وجو در منو") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                CafeDemoCatalog.categories().forEach { cat ->
                    val selected = cat == category
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = if (selected) CafeLime else CafeDeep,
                        border = BorderStroke(
                            1.dp,
                            if (selected) CafeLime else Color.White.copy(alpha = 0.18f)
                        ),
                        modifier = Modifier.clickable { category = cat }
                    ) {
                        Text(
                            cat,
                            color = if (selected) AuroraPalette.OnLime else Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CafeDeep,
                    border = BorderStroke(1.dp, CafeLime.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            val visibleItems = CafeDemoCatalog.filter(category, query)
            if (visibleItems.isEmpty()) {
                Text("آیتمی با این جست‌وجو پیدا نشد.", color = CafeSoft, fontSize = 13.sp)
            }
            visibleItems.forEach { item ->
                val count = cart[item.id] ?: 0
                val isUnavailable = item.id in unavailable
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CafeCard),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "${item.emoji} ${item.title}",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(shape = RoundedCornerShape(8.dp), color = CafeGold.copy(alpha = 0.22f)) {
                                Text(
                                    CAFE_DEMO_LABEL,
                                    color = CafeGold,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(item.description, fontSize = 12.sp, color = CafeSoft)
                        CafeItem3d(item = item, modifier = Modifier.fillMaxWidth().height(170.dp))
                        Text(
                            "مدل را با انگشت بچرخان.",
                            fontSize = 11.sp,
                            color = CafeSoft
                        )
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                cafePriceFa(item.priceToman),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = CafeGold
                            )
                            if (isUnavailable) {
                                Text("تمام شده (نمایشی)", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = { tableViewItem = item },
                                border = BorderStroke(1.dp, CafeGold),
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("روی میز ببین", color = CafeGold)
                            }
                            if (count == 0) {
                                Button(
                                    onClick = {
                                        cart = CafeCartOps.add(cart, item.id, unavailable)
                                    },
                                    enabled = !isUnavailable,
                                    colors = ButtonDefaults.buttonColors(containerColor = CafeLime),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("افزودن به سبد", color = AuroraPalette.OnLime)
                                }
                            } else {
                                Row(
                                    Modifier.weight(1f),
                                    horizontalArrangement = Arrangement.SpaceEvenly,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = { cart = CafeCartOps.removeOne(cart, item.id) },
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                                    ) { Text("−", color = Color.White) }
                                    Text(
                                        "$count",
                                        color = Color.White,
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Button(
                                        onClick = {
                                            cart = CafeCartOps.add(cart, item.id, unavailable)
                                        },
                                        enabled = !isUnavailable,
                                        colors = ButtonDefaults.buttonColors(containerColor = CafeLime)
                                    ) { Text("+", color = AuroraPalette.OnLime) }
                                }
                            }
                        }
                    }
                }
            }

            // سبد و سفارش نمایشی
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = CafeCard),
                border = BorderStroke(1.dp, CafeLime.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "سبد میز $table ($CAFE_DEMO_LABEL)",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                    if (cart.isEmpty()) {
                        Text("سبد خالی است؛ از منو آیتم اضافه کن.", fontSize = 12.sp, color = CafeSoft)
                    } else {
                        cart.entries.forEach { (id, count) ->
                            val item = CafeDemoCatalog.item(id)
                            if (item != null) {
                                Row(
                                    Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${item.title} × $count", color = Color.White, fontSize = 13.sp)
                                    Text(
                                        cafePriceFa(item.priceToman * count),
                                        color = CafeSoft,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("جمع", color = Color.White, fontWeight = FontWeight.Bold)
                            Text(
                                cafePriceFa(CafeCartOps.totalToman(cart)),
                                color = CafeGold,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Button(
                        onClick = {
                            val order = CafeCartOps.toOrder(nextOrderId, table, cart)
                            if (order != null) {
                                orders = orders + order
                                nextOrderId += 1
                                cart = emptyMap()
                                feedback = "سفارش نمایشی میز ${order.table} ثبت شد و در پنل کافه دیده می‌شود."
                            }
                        },
                        enabled = cart.isNotEmpty(),
                        colors = ButtonDefaults.buttonColors(containerColor = CafeLime),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("ثبت سفارش نمایشی برای میز $table", color = AuroraPalette.OnLime)
                    }
                }
            }

            if (orders.isNotEmpty()) {
                Text(
                    "پیگیری سفارش‌های نمایشی",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                orders.forEach { order ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CafeDeep,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "سفارش ${order.id} — میز ${order.table} — ${order.status.labelFa}",
                                color = CafeLime,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(order.summaryFa(), color = Color.White, fontSize = 12.sp)
                            Text(cafePriceFa(order.totalToman), color = CafeSoft, fontSize = 12.sp)
                        }
                    }
                }
            }

            OutlinedButton(
                onClick = { panelOpen = !panelOpen },
                border = BorderStroke(1.dp, CafeGold),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    if (panelOpen) "بستن پنل کافه (نمایشی)" else "پنل کافه (نمایشی)",
                    color = CafeGold
                )
            }

            if (panelOpen) {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = CafeCard),
                    border = BorderStroke(1.dp, CafeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "پنل کافه ($CAFE_DEMO_LABEL)",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = CafeGold
                        )
                        Text(
                            "سفارش‌ها: ${orders.size} — فروش نمایشی: " +
                                cafePriceFa(orders.sumOf { it.totalToman }),
                            fontSize = 12.sp,
                            color = CafeSoft
                        )
                        if (orders.isEmpty()) {
                            Text("هنوز سفارش نمایشی ثبت نشده است.", fontSize = 12.sp, color = CafeSoft)
                        }
                        orders.forEach { order ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = CafeDeep,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        "میز ${order.table} — ${order.summaryFa()}",
                                        color = Color.White,
                                        fontSize = 13.sp
                                    )
                                    Text(
                                        "وضعیت: ${order.status.labelFa}",
                                        color = CafeLime,
                                        fontSize = 12.sp
                                    )
                                    if (order.status != CafeOrderStatus.DONE) {
                                        Button(
                                            onClick = {
                                                orders = orders.map {
                                                    if (it.id == order.id) {
                                                        it.copy(status = it.status.next())
                                                    } else {
                                                        it
                                                    }
                                                }
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = CafeLime)
                                        ) {
                                            Text(
                                                "مرحله بعد: ${order.status.next().labelFa}",
                                                color = AuroraPalette.OnLime
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Text(
                            "موجودی آیتم‌ها",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        CafeDemoCatalog.items.forEach { item ->
                            val isUnavailable = item.id in unavailable
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "${item.emoji} ${item.title}",
                                    color = Color.White,
                                    fontSize = 13.sp,
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedButton(
                                    onClick = {
                                        unavailable = if (isUnavailable) {
                                            unavailable - item.id
                                        } else {
                                            unavailable + item.id
                                        }
                                    },
                                    border = BorderStroke(
                                        1.dp,
                                        if (isUnavailable) CafeLime else Color(0xFFE57373)
                                    )
                                ) {
                                    Text(
                                        if (isUnavailable) "موجود کن" else "تمام شده کن",
                                        color = if (isUnavailable) CafeLime else Color(0xFFFFB4B4),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    tableViewItem?.let { item ->
        TableViewDialog(item = item, table = table, onDismiss = { tableViewItem = null })
    }
}

@Composable
private fun TableViewDialog(item: CafeItem, table: Int, onDismiss: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${item.title} روی میز $table") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(240.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color(0xFF4A2F22), Color(0xFF2B1B13))
                            ),
                            RoundedCornerShape(16.dp)
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    CafeItem3d(
                        item = item,
                        scale = scale,
                        modifier = Modifier.fillMaxWidth().height(220.dp)
                    )
                }
                Text("اندازه مدل روی میز", fontSize = 12.sp)
                Slider(
                    value = scale,
                    onValueChange = { scale = it },
                    valueRange = 0.6f..1.5f
                )
                Text(
                    "این شبیه‌سازی است؛ در نسخه واقعی با دوربین گوشی، مدل سه‌بعدی روی میز واقعی می‌نشیند.",
                    fontSize = 12.sp
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = CafeLime)
            ) {
                Text("بستن", color = AuroraPalette.OnLime)
            }
        }
    )
}

/** QR نمایشی هر میز؛ الگو از شماره میز ساخته می‌شود و به جایی وصل نیست. */
@Composable
private fun DemoQr(table: Int) {
    Canvas(
        Modifier
            .size(72.dp)
            .background(Color.White, RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        val cells = 9
        val cell = size.minDimension / cells
        var seed = table * 7919 + 13
        for (y in 0 until cells) {
            for (x in 0 until cells) {
                seed = (seed * 1103515245 + 12345) and 0x7fffffff
                val corner = (x < 3 && y < 3) || (x >= cells - 3 && y < 3) ||
                    (x < 3 && y >= cells - 3)
                val filled = if (corner) {
                    x == 0 || y == 0 || x == cells - 1 || y == cells - 1 ||
                        (x in 1..1 && y in 1..1) ||
                        (x == cells - 2 && y == 1) || (x == 1 && y == cells - 2)
                } else {
                    seed % 2 == 0
                }
                if (filled) {
                    drawRect(
                        color = Color.Black,
                        topLeft = Offset(x * cell, y * cell),
                        size = Size(cell, cell)
                    )
                }
            }
        }
    }
}

/**
 * مدل چرخان هر آیتم با رسم بومی روی گوشی: با انگشت می‌چرخد و خودش هم آرام
 * می‌چرخد. جای مدل واقعی GLB/USDZ در نسخه نهایی است.
 */
@Composable
private fun CafeItem3d(item: CafeItem, modifier: Modifier = Modifier, scale: Float = 1f) {
    var angle by remember(item.id) { mutableFloatStateOf(0.6f) }
    var dragging by remember { mutableStateOf(false) }
    LaunchedEffect(item.id) {
        while (true) {
            delay(50)
            if (!dragging) angle += 0.03f
        }
    }
    Canvas(
        modifier.pointerInput(item.id) {
            detectHorizontalDragGestures(
                onDragStart = { dragging = true },
                onDragEnd = { dragging = false },
                onDragCancel = { dragging = false }
            ) { _, dragAmount -> angle += dragAmount * 0.01f }
        }
    ) {
        val cx = size.width / 2f
        val baseY = size.height * 0.82f
        val unit = size.minDimension * 0.30f * scale
        val turn = cos(angle)
        val facing = abs(turn).coerceIn(0.25f, 1f)
        val light = 0.75f + 0.25f * sin(angle)

        // سایه و بشقاب
        drawOval(
            color = Color.Black.copy(alpha = 0.35f),
            topLeft = Offset(cx - unit * 1.15f, baseY - unit * 0.16f),
            size = Size(unit * 2.3f, unit * 0.32f)
        )
        drawOval(
            color = Color(0xFFF3E9D7),
            topLeft = Offset(cx - unit * 1.05f, baseY - unit * 0.24f),
            size = Size(unit * 2.1f, unit * 0.34f)
        )
        drawOval(
            color = Color(0xFFD9C6A5),
            topLeft = Offset(cx - unit * 0.8f, baseY - unit * 0.20f),
            size = Size(unit * 1.6f, unit * 0.24f)
        )

        fun shade(color: Color): Color = Color(
            red = (color.red * light).coerceIn(0f, 1f),
            green = (color.green * light).coerceIn(0f, 1f),
            blue = (color.blue * light).coerceIn(0f, 1f),
            alpha = color.alpha
        )

        when (item.kind) {
            CafeItemKind.HOT_DRINK, CafeItemKind.COLD_DRINK -> {
                val body = if (item.kind == CafeItemKind.HOT_DRINK) {
                    Color(0xFFFFFFFF)
                } else {
                    Color(0xFFBFE8FF).copy(alpha = 0.85f)
                }
                val drink = when (item.id) {
                    "mojito" -> Color(0xFF7ED957)
                    "iced-latte" -> Color(0xFFC98A4B)
                    else -> Color(0xFF8A5A33)
                }
                val w = unit * 0.95f * facing
                val topY = baseY - unit * 1.55f
                val path = Path().apply {
                    moveTo(cx - w, topY)
                    lineTo(cx + w, topY)
                    lineTo(cx + w * 0.78f, baseY - unit * 0.12f)
                    lineTo(cx - w * 0.78f, baseY - unit * 0.12f)
                    close()
                }
                drawPath(path, shade(body))
                drawPath(path, Color.White.copy(alpha = 0.5f), style = Stroke(2f))
                // سطح نوشیدنی
                drawOval(
                    color = shade(drink),
                    topLeft = Offset(cx - w, topY - unit * 0.14f),
                    size = Size(w * 2f, unit * 0.28f)
                )
                if (item.kind == CafeItemKind.HOT_DRINK) {
                    drawOval(
                        color = Color(0xFFFFF3E0),
                        topLeft = Offset(cx - w * 0.45f, topY - unit * 0.10f),
                        size = Size(w * 0.9f, unit * 0.18f)
                    )
                    // بخار
                    val steam = sin(angle * 2f) * unit * 0.08f
                    drawLine(
                        color = Color.White.copy(alpha = 0.55f),
                        start = Offset(cx - unit * 0.25f + steam, topY - unit * 0.35f),
                        end = Offset(cx - unit * 0.25f - steam, topY - unit * 0.75f),
                        strokeWidth = 5f
                    )
                    drawLine(
                        color = Color.White.copy(alpha = 0.4f),
                        start = Offset(cx + unit * 0.25f - steam, topY - unit * 0.35f),
                        end = Offset(cx + unit * 0.25f + steam, topY - unit * 0.7f),
                        strokeWidth = 5f
                    )
                } else {
                    // نی و یخ
                    drawLine(
                        color = Color(0xFFE94F7A),
                        start = Offset(cx + w * 0.3f, topY - unit * 0.75f),
                        end = Offset(cx + w * 0.1f, topY + unit * 0.25f),
                        strokeWidth = 9f
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.75f),
                        topLeft = Offset(cx - w * 0.55f, topY + unit * 0.35f),
                        size = Size(unit * 0.34f, unit * 0.34f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.6f),
                        topLeft = Offset(cx + w * 0.15f, topY + unit * 0.75f),
                        size = Size(unit * 0.3f, unit * 0.3f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            CafeItemKind.CAKE -> {
                val w = unit * 1.05f * facing
                val topY = baseY - unit * 1.05f
                val path = Path().apply {
                    moveTo(cx - w, baseY - unit * 0.12f)
                    lineTo(cx + w, baseY - unit * 0.12f)
                    lineTo(cx + w * 0.55f, topY)
                    lineTo(cx - w * 0.55f, topY)
                    close()
                }
                drawPath(path, shade(Color(0xFFFFE3EC)))
                drawLine(
                    color = Color(0xFFF7B1C8),
                    start = Offset(cx - w * 0.82f, baseY - unit * 0.45f),
                    end = Offset(cx + w * 0.82f, baseY - unit * 0.45f),
                    strokeWidth = 10f
                )
                drawOval(
                    color = shade(Color(0xFFFFF7FA)),
                    topLeft = Offset(cx - w * 0.55f, topY - unit * 0.13f),
                    size = Size(w * 1.1f, unit * 0.26f)
                )
                drawCircle(
                    color = Color(0xFFE94F7A),
                    radius = unit * 0.17f,
                    center = Offset(cx, topY - unit * 0.16f)
                )
                drawLine(
                    color = Color(0xFF3E7C4F),
                    start = Offset(cx, topY - unit * 0.3f),
                    end = Offset(cx + unit * 0.12f, topY - unit * 0.48f),
                    strokeWidth = 5f
                )
            }
            CafeItemKind.PASTRY -> {
                val w = unit * 1.15f * facing
                drawArc(
                    color = shade(Color(0xFFD98E3B)),
                    startAngle = 200f,
                    sweepAngle = 140f,
                    useCenter = false,
                    topLeft = Offset(cx - w, baseY - unit * 1.25f),
                    size = Size(w * 2f, unit * 1.5f),
                    style = Stroke(width = unit * 0.42f)
                )
                drawArc(
                    color = Color(0xFFB96F24),
                    startAngle = 225f,
                    sweepAngle = 90f,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.72f, baseY - unit * 1.12f),
                    size = Size(w * 1.44f, unit * 1.24f),
                    style = Stroke(width = unit * 0.16f)
                )
            }
            CafeItemKind.FOOD -> {
                val w = unit * 1.05f * facing
                // نان زیرین، گوشت، پنیر، نان رویی
                drawRoundRect(
                    color = shade(Color(0xFFE0A458)),
                    topLeft = Offset(cx - w, baseY - unit * 0.42f),
                    size = Size(w * 2f, unit * 0.3f),
                    cornerRadius = CornerRadius(unit * 0.14f, unit * 0.14f)
                )
                drawRoundRect(
                    color = shade(Color(0xFF7A4A2B)),
                    topLeft = Offset(cx - w * 0.95f, baseY - unit * 0.68f),
                    size = Size(w * 1.9f, unit * 0.28f),
                    cornerRadius = CornerRadius(unit * 0.12f, unit * 0.12f)
                )
                drawRoundRect(
                    color = Color(0xFFFFC93C),
                    topLeft = Offset(cx - w * 0.9f, baseY - unit * 0.82f),
                    size = Size(w * 1.8f, unit * 0.16f),
                    cornerRadius = CornerRadius(unit * 0.08f, unit * 0.08f)
                )
                drawArc(
                    color = shade(Color(0xFFF0B96A)),
                    startAngle = 180f,
                    sweepAngle = 180f,
                    useCenter = true,
                    topLeft = Offset(cx - w, baseY - unit * 1.55f),
                    size = Size(w * 2f, unit * 1.5f)
                )
                // کنجد
                val seedOffsets = listOf(-0.5f to -1.28f, 0f to -1.42f, 0.5f to -1.28f, -0.25f to -1.1f, 0.3f to -1.12f)
                seedOffsets.forEach { (dx, dy) ->
                    drawOval(
                        color = Color(0xFFFFF3D6),
                        topLeft = Offset(cx + dx * w - unit * 0.05f, baseY + dy * unit),
                        size = Size(unit * 0.1f, unit * 0.06f)
                    )
                }
            }
        }
    }
}
