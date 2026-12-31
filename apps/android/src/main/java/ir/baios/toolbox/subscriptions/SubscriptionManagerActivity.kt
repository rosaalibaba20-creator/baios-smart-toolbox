package ir.baios.toolbox.subscriptions

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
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
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/** مدیر اشتراک‌های شخصی؛ داده فقط روی همین گوشی می‌ماند. */
class SubscriptionManagerActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { SubscriptionScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun SubscriptionScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val today = remember { JalaliCalendar.today() }
    var items by remember { mutableStateOf(SubscriptionModel.load(context)) }
    var name by remember { mutableStateOf("") }
    var amount by remember { mutableStateOf("") }
    var day by remember { mutableStateOf(today.day.toString()) }
    var month by remember { mutableStateOf(today.month.toString()) }
    var cycle by remember { mutableStateOf(SubscriptionCycle.MONTHLY) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<Subscription?>(null) }

    fun persist(next: List<Subscription>) {
        items = next
        SubscriptionModel.save(context, next)
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("مدیر اشتراک‌ها", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("اشتراک‌های شخصی را اینجا نگه دار؛ همه‌چیز فقط روی همین گوشی است و پرداختی انجام نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("جمع ماهانه اشتراک‌های فعال", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text("${faNumber(SubscriptionModel.activeMonthlyTotal(items))} تومان",
                    fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                val upcoming = SubscriptionModel.upcoming(items, today)
                Text(
                    if (upcoming.isEmpty()) "در ۳۰ روز آینده تمدیدی ثبت نشده است."
                    else "نزدیک‌ترین تمدید: ${upcoming.first().first.name} در ${upcoming.first().second.formatLongFa()}",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اشتراک تازه", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text("نام اشتراک") }, singleLine = true)
                OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(),
                    label = { Text("مبلغ به تومان") }, singleLine = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    SubscriptionCycle.entries.forEach { option ->
                        TextButton(onClick = { cycle = option }) {
                            Text(
                                (if (cycle == option) "✓ " else "") + option.titleFa,
                                color = if (cycle == option) Nava.PrimaryContainer else Nava.Primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(day, { day = it }, Modifier.weight(1f),
                        label = { Text("روز تمدید شمسی") }, singleLine = true)
                    if (cycle == SubscriptionCycle.YEARLY) {
                        OutlinedTextField(month, { month = it }, Modifier.weight(1f),
                            label = { Text("ماه تمدید شمسی") }, singleLine = true)
                    }
                }
                TextButton(onClick = {
                    val parsedAmount = SubscriptionModel.parseAmount(amount)
                    val parsedDay = parseFaInt(day)?.takeIf { it in 1..31 }
                    val parsedMonth = if (cycle == SubscriptionCycle.YEARLY) parseFaInt(month)?.takeIf { it in 1..12 } else null
                    if (SubscriptionModel.cleanName(name).isEmpty() || parsedAmount == null || parsedDay == null ||
                        (cycle == SubscriptionCycle.YEARLY && parsedMonth == null)) {
                        feedback = "نام، مبلغ درست و روز تمدید شمسی را وارد کن."
                    } else {
                        val item = Subscription(
                            id = System.currentTimeMillis(), name = name, amountToman = parsedAmount,
                            cycle = cycle, renewalDay = parsedDay, renewalMonth = parsedMonth
                        )
                        val next = SubscriptionModel.add(items, item)
                        if (next == null) feedback = "ثبت نشد؛ سقف ${SubscriptionModel.MAX_ITEMS} اشتراک پر شده است."
                        else {
                            persist(next); name = ""; amount = ""
                            feedback = "«${item.name.trim()}» روی همین گوشی ثبت شد."
                        }
                    }
                }) { Text("ثبت اشتراک", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("اشتراک‌های من (${faNumber(items.size.toLong())})",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                if (items.isEmpty()) {
                    Text("هنوز اشتراکی ثبت نشده است.", fontSize = 14.sp, color = Nava.OnSurfaceVariant)
                }
                items.sortedWith(compareByDescending<Subscription> { it.active }.thenBy { it.nextRenewal(today) })
                    .forEach { item ->
                        Column(
                            Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(item.name, fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = Nava.OnSurface, modifier = Modifier.weight(1f))
                                Text(if (item.active) "فعال" else "متوقف", fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (item.active) Nava.PrimaryContainer else Nava.OnSurfaceVariant)
                            }
                            Text("${faNumber(item.amountToman)} تومان • ${item.cycle.titleFa} • تمدید بعدی ${item.nextRenewal(today).formatLongFa()}",
                                fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                TextButton(onClick = {
                                    persist(SubscriptionModel.toggle(items, item.id))
                                    feedback = if (item.active) "«${item.name}» متوقف شد." else "«${item.name}» فعال شد."
                                }) { Text(if (item.active) "توقف" else "فعال‌کردن", color = Nava.Primary) }
                                TextButton(onClick = { pendingDelete = item }) {
                                    Text("حذف", color = Nava.Primary)
                                }
                            }
                        }
                    }
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف اشتراک؟") },
            text = { Text("«${item.name}» از همین گوشی حذف می‌شود.") },
            confirmButton = {
                TextButton(onClick = {
                    persist(SubscriptionModel.remove(items, item.id))
                    feedback = "«${item.name}» حذف شد."
                    pendingDelete = null
                }) { Text("حذف کن") }
            },
            dismissButton = { TextButton(onClick = { pendingDelete = null }) { Text("لغو") } }
        )
    }
}

private fun parseFaInt(raw: String): Int? = raw.map { ch ->
    when (ch) {
        in '۰'..'۹' -> '0' + (ch - '۰')
        in '٠'..'٩' -> '0' + (ch - '٠')
        else -> ch
    }
}.joinToString("").filter { it.isDigit() }.toIntOrNull()

private fun faNumber(value: Long): String {
    val grouped = "%,d".format(value)
    return grouped.map { ch -> if (ch.isDigit()) '۰' + (ch - '0') else if (ch == ',') '٬' else ch }
        .joinToString("")
}
