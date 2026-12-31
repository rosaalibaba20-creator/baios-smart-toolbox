package ir.baios.toolbox.saleslab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * آزمایشگاه فروش هفت‌روزه در اتاق کسب‌وکار؛ کاملاً محلی.
 * انتشار تبلیغ، ارسال پیام، پرداخت و کمپین واقعی در آن نیست.
 */
class SalesLabActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { SalesLabScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun SalesLabScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var experiment by remember { mutableStateOf(SalesLabModel.load(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var demoTitle by remember { mutableStateOf<String?>(null) }

    fun persist(next: SalesExperiment) {
        experiment = next
        // داده نمایشی هرگز روی آزمایش واقعی مغازه ذخیره نمی‌شود.
        if (next.kind == SalesDataKind.REAL_RECORDED) SalesLabModel.save(context, next)
    }

    val proposals = remember(experiment.goal, experiment.baseline) {
        SalesLabModel.proposalsFor(experiment.goal, experiment.baseline)
    }
    val selected = proposals.firstOrNull { it.id == experiment.proposalId }
    val metrics = remember(experiment) { SalesLabModel.metrics(experiment) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("آزمایشگاه فروش هفت‌روزه", fontSize = 23.sp,
                        fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "یک پیشنهاد را هفت روز بیازما و با عدد بسنج. همه‌چیز فقط روی همین گوشی است؛ " +
                            "تبلیغ، پیام، پرداخت یا کمپین واقعی فعال نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            demoTitle?.let {
                Text("در حال دیدن نمونه نمایشی هستی: $it — این داده واقعی مغازه تو نیست و ذخیره نمی‌شود.",
                    fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
            }

            // برچسب نوع داده‌ها همیشه دیده می‌شود.
            LabCard("برچسب داده‌ها") {
                SalesDataKind.entries.forEach { kind ->
                    Text("• ${kind.titleFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                Text("فرضیه پیش‌بینی قطعی نیست و از داده ناکافی نتیجه علت و معلولی گرفته نمی‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
            }

            LabCard("۱) هدف آزمایش") {
                Text("هدف را با لمس انتخاب کن یا با صدا بگو «بایوس آزمایشگاه فروش» تا همین صفحه باز شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                SalesGoal.entries.forEach { goal ->
                    TextButton(onClick = {
                        persist(experiment.copy(goal = goal, proposalId = null))
                    }) {
                        Text(
                            (if (experiment.goal == goal) "✓ " else "") + goal.titleFa,
                            color = if (experiment.goal == goal) Nava.PrimaryContainer else Nava.Primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                var note by remember(experiment.goalNote) { mutableStateOf(experiment.goalNote) }
                OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(),
                    label = { Text("هدف به زبان خودت (متن)") }, singleLine = false)
                TextButton(onClick = {
                    persist(experiment.copy(goalNote = note.trim().take(200)))
                    feedback = "هدف روی همین گوشی ثبت شد."
                }) { Text("ثبت هدف", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }

            BaselineCard(experiment.baseline) { baseline ->
                persist(experiment.copy(baseline = baseline))
                feedback = "وضعیت پایه دوره هفت‌روزه قابل مقایسه ثبت شد."
            }

            LabCard("۳) سه پیشنهاد آزمایشی با قواعد شفاف") {
                proposals.forEach { proposal ->
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(proposal.titleFa, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface)
                        Text(proposal.descriptionFa, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                        Text(proposal.hypothesisFa, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text("مشتری هدف: ${proposal.targetCustomerFa} • متغیر آزمایش: ${proposal.variableFa}",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text("سقف هزینه: ${faNumber(proposal.costCapToman)} تومان • شاخص اصلی: ${proposal.mainMetricFa}",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text("حداقل داده: ${faNumber(proposal.minDataDays.toLong())} روز • آستانه موفقیت: ${proposal.successThresholdFa}",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text(proposal.ruleFa, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        TextButton(onClick = {
                            persist(experiment.copy(proposalId = proposal.id))
                            feedback = "طرح «${proposal.titleFa}» برای هفت روز انتخاب شد."
                        }) {
                            Text(
                                if (experiment.proposalId == proposal.id) "✓ طرح منتخب" else "انتخاب این طرح",
                                color = Nava.Primary, fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            LabCard("۴) برنامه هفت‌روزه") {
                if (selected == null) {
                    Text("اول یکی از سه پیشنهاد بالا را انتخاب کن.", fontSize = 14.sp,
                        color = Nava.OnSurfaceVariant)
                } else {
                    Text("طرح منتخب: ${selected.titleFa} • هر روز نتیجه را دستی ثبت کن؛ اصلاح هر روز در تاریخچه همان روز می‌ماند.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("یادآوری اختیاری ثبت روزانه (فقط روی همین گوشی)",
                        fontSize = 13.sp, color = Nava.OnSurface, modifier = Modifier.weight(1f))
                    Switch(
                        checked = experiment.reminderOptIn,
                        onCheckedChange = { persist(experiment.copy(reminderOptIn = it)) }
                    )
                }
                experiment.days.forEach { day ->
                    DayCard(day) { entry ->
                        persist(SalesLabModel.recordDay(experiment, entry))
                        feedback = "روز ${faNumber(day.day.toLong())} ثبت شد."
                    }
                }
            }

            LabCard("۵) گزارش تصویری و مقایسه قبل و بعد") {
                val maxSales = (experiment.days.maxOfOrNull { it.salesToman } ?: 0)
                    .coerceAtLeast(experiment.baseline.salesToman / 7).coerceAtLeast(1)
                experiment.days.forEach { day ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("روز ${faNumber(day.day.toLong())}", fontSize = 12.sp,
                            color = Nava.OnSurfaceVariant)
                        Box(
                            Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                        ) {
                            val fraction = if (day.done) day.salesToman.toFloat() / maxSales else 0f
                            Box(
                                Modifier.fillMaxWidth(fraction.coerceIn(0f, 1f)).height(14.dp)
                                    .clip(RoundedCornerShape(7.dp)).background(Nava.Primary)
                            )
                        }
                        Text(
                            if (day.done) "${faNumber(day.salesToman)} تومان" else "ثبت نشده",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text("قبل (دوره پایه): فروش ${faNumber(experiment.baseline.salesToman)} تومان، " +
                    "مراجعه ${faNumber(experiment.baseline.visits.toLong())}، " +
                    "فاکتور ${faNumber(experiment.baseline.invoices.toLong())} — ${experiment.baseline.kind.titleFa}",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                Text("بعد (${faNumber(metrics.recordedDays.toLong())} روز ثبت‌شده): فروش ${faNumber(metrics.totalSalesToman)} تومان، " +
                    "مراجعه ${faNumber(metrics.totalVisits.toLong())}، فاکتور ${faNumber(metrics.totalInvoices.toLong())} — ${experiment.kind.titleFa}",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                Text("نرخ تبدیل: ${metrics.conversion?.let { faPercent(it) } ?: "نامشخص (مراجعه ثبت نشده)"}",
                    fontSize = 13.sp, color = Nava.OnSurface)
                Text("فروش افزوده نسبت به پایه: ${faNumber(metrics.addedSalesToman)} تومان",
                    fontSize = 13.sp, color = Nava.OnSurface)
                Text("هزینه اجرای پیشنهاد: ${faNumber(metrics.offerCostToman)} تومان",
                    fontSize = 13.sp, color = Nava.OnSurface)
                Text("سود افزوده برآوردی: ${metrics.addedProfitToman?.let { faNumber(it) + " تومان" } ?: "نامشخص (حاشیه سود پایه ثبت نشده)"}",
                    fontSize = 13.sp, color = Nava.OnSurface)
                Text("بازده هزینه: ${metrics.returnOnCost?.let { faPercent(it) } ?: "نامشخص (هزینه صفر یا سود نامشخص)"}",
                    fontSize = 13.sp, color = Nava.OnSurface)
                Text("نتیجه پیشنهادی: ${metrics.verdict.titleFa}", fontSize = 16.sp,
                    fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
                Text(metrics.verdict.explanationFa, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
            }

            LabCard("نمونه‌های فرضی برای دیدن روش کار") {
                SalesLabModel.demoScenarios().forEach { (title, demo) ->
                    TextButton(onClick = {
                        experiment = demo
                        demoTitle = title
                        feedback = null
                    }) { Text(title, color = Nava.Primary, fontWeight = FontWeight.Bold) }
                }
                if (demoTitle != null) {
                    TextButton(onClick = {
                        experiment = SalesLabModel.load(context)
                        demoTitle = null
                    }) { Text("برگرد به آزمایش واقعی من", color = Nava.Primary, fontWeight = FontWeight.Bold) }
                }
            }

            feedback?.let {
                Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun LabCard(title: String, content: @Composable () -> Unit) {
    Column(
        Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
        content()
    }
}

@Composable
private fun BaselineCard(baseline: SalesBaseline, onSave: (SalesBaseline) -> Unit) {
    var sales by remember(baseline) { mutableStateOf(baseline.salesToman.takeIf { it > 0 }?.toString() ?: "") }
    var visits by remember(baseline) { mutableStateOf(baseline.visits.takeIf { it > 0 }?.toString() ?: "") }
    var invoices by remember(baseline) { mutableStateOf(baseline.invoices.takeIf { it > 0 }?.toString() ?: "") }
    var avgBasket by remember(baseline) { mutableStateOf(baseline.avgBasketToman.takeIf { it > 0 }?.toString() ?: "") }
    var cost by remember(baseline) { mutableStateOf(baseline.costToman.takeIf { it > 0 }?.toString() ?: "") }
    var profit by remember(baseline) { mutableStateOf(baseline.profitToman.takeIf { it != 0L }?.toString() ?: "") }

    LabCard("۲) وضعیت پایه دوره قابل مقایسه (هفت روز گذشته)") {
        Text("این اعداد ${baseline.kind.titleFa}‌اند و مبنای مقایسه‌اند؛ مبلغ‌ها به تومان.",
            fontSize = 13.sp, color = Nava.OnSurfaceVariant)
        NumberField(sales, { sales = it }, "فروش دوره پایه (تومان)")
        NumberField(visits, { visits = it }, "تعداد مراجعه")
        NumberField(invoices, { invoices = it }, "تعداد فاکتور")
        NumberField(avgBasket, { avgBasket = it }, "میانگین خرید (تومان)")
        NumberField(cost, { cost = it }, "هزینه دوره پایه (تومان)")
        NumberField(profit, { profit = it }, "سود دوره پایه (تومان)")
        TextButton(onClick = {
            onSave(
                SalesBaseline(
                    salesToman = SalesLabModel.parseAmount(sales) ?: 0,
                    visits = (SalesLabModel.parseAmount(visits) ?: 0).toInt(),
                    invoices = (SalesLabModel.parseAmount(invoices) ?: 0).toInt(),
                    avgBasketToman = SalesLabModel.parseAmount(avgBasket) ?: 0,
                    costToman = SalesLabModel.parseAmount(cost) ?: 0,
                    profitToman = SalesLabModel.parseAmount(profit) ?: 0,
                    kind = baseline.kind
                )
            )
        }) { Text("ثبت وضعیت پایه", color = Nava.Primary, fontWeight = FontWeight.Bold) }
    }
}

@Composable
private fun DayCard(day: SalesDayEntry, onSave: (SalesDayEntry) -> Unit) {
    var sales by remember(day) { mutableStateOf(day.salesToman.takeIf { it > 0 }?.toString() ?: "") }
    var visits by remember(day) { mutableStateOf(day.visits.takeIf { it > 0 }?.toString() ?: "") }
    var invoices by remember(day) { mutableStateOf(day.invoices.takeIf { it > 0 }?.toString() ?: "") }
    var cost by remember(day) { mutableStateOf(day.costToman.takeIf { it > 0 }?.toString() ?: "") }
    var note by remember(day) { mutableStateOf(day.note) }

    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            "روز ${faNumber(day.day.toLong())}" +
                if (day.done) " • ثبت‌شده (${day.kind.titleFa})" else " • هنوز ثبت نشده",
            fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface
        )
        NumberField(sales, { sales = it }, "فروش امروز (تومان)")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) { NumberField(visits, { visits = it }, "مراجعه") }
            Box(Modifier.weight(1f)) { NumberField(invoices, { invoices = it }, "فاکتور") }
        }
        NumberField(cost, { cost = it }, "هزینه اجرای پیشنهاد امروز (تومان)")
        OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(),
            label = { Text("یادداشت روز") }, singleLine = false)
        day.history.forEach {
            Text(it, fontSize = 11.sp, color = Nava.OnSurfaceVariant)
        }
        TextButton(onClick = {
            onSave(
                day.copy(
                    salesToman = SalesLabModel.parseAmount(sales) ?: 0,
                    visits = (SalesLabModel.parseAmount(visits) ?: 0).toInt(),
                    invoices = (SalesLabModel.parseAmount(invoices) ?: 0).toInt(),
                    costToman = SalesLabModel.parseAmount(cost) ?: 0,
                    note = note.trim().take(200),
                    done = true
                )
            )
        }) {
            Text(if (day.done) "اصلاح و ثبت دوباره" else "ثبت نتیجه روز",
                color = Nava.Primary, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun NumberField(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(),
        label = { Text(label) }, singleLine = true)
}

private fun faNumber(value: Long): String {
    val grouped = "%,d".format(value)
    return grouped.map { ch -> if (ch.isDigit()) '۰' + (ch - '0') else if (ch == ',') '٬' else ch }
        .joinToString("")
}

private fun faPercent(value: Double): String {
    val percent = "%.1f".format(value * 100)
    return percent.map { ch -> if (ch.isDigit()) '۰' + (ch - '0') else if (ch == '.') '٫' else ch }
        .joinToString("") + "٪"
}
