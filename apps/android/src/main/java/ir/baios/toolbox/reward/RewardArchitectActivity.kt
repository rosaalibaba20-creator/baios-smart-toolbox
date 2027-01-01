package ir.baios.toolbox.reward

import android.content.Context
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
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass

/**
 * «طراح هوشمند پاداش» در اتاق کسب‌وکار؛ نمونه نمایشی و محلی.
 * هیچ پاداش یا اعتبار مالی واقعی فعال نمی‌شود و داده‌ای از گوشی بیرون نمی‌رود.
 */
class RewardArchitectActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { RewardScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun RewardScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val sample = ShopRewardProfile.SAMPLE
    var trade by remember { mutableStateOf(sample.tradeFa) }
    var basket by remember { mutableStateOf(sample.avgBasketToman.toString()) }
    var margin by remember { mutableStateOf(sample.grossMarginPercent.toString()) }
    var visits by remember { mutableStateOf(sample.visitsPerMonth.toString()) }
    var budget by remember { mutableStateOf(sample.monthlyBudgetToman.toString()) }
    var goal by remember { mutableStateOf(sample.goal) }
    var plans by remember { mutableStateOf<List<RewardPlan>>(emptyList()) }
    var selected by remember { mutableStateOf<RewardPlan?>(null) }
    var feedback by remember { mutableStateOf<String?>(null) }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("طراح هوشمند پاداش", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("نمایشی و محلی؛ با داده مصنوعی و تومان. پاداش واقعی فعال نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("اطلاعات فروشگاه", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                OutlinedTextField(trade, { trade = it }, Modifier.fillMaxWidth(),
                    label = { Text("صنف فروشگاه") }, singleLine = true)
                OutlinedTextField(basket, { basket = it }, Modifier.fillMaxWidth(),
                    label = { Text("میانگین مبلغ خرید (تومان)") }, singleLine = true)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(margin, { margin = it }, Modifier.weight(1f),
                        label = { Text("حاشیه سود ناخالص ٪") }, singleLine = true)
                    OutlinedTextField(visits, { visits = it }, Modifier.weight(1f),
                        label = { Text("مراجعه ماهانه هر مشتری") }, singleLine = true)
                }
                OutlinedTextField(budget, { budget = it }, Modifier.fillMaxWidth(),
                    label = { Text("سقف بودجه پاداش ماهانه (تومان)") }, singleLine = true)
                Text("هدف فروشگاه", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                RewardGoal.entries.chunked(3).forEach { rowGoals ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowGoals.forEach { option ->
                            TextButton(onClick = { goal = option }) {
                                Text((if (goal == option) "✓ " else "") + option.titleFa,
                                    color = if (goal == option) Nava.PrimaryContainer else Nava.Primary,
                                    fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
                TextButton(onClick = {
                    val profile = ShopRewardProfile(
                        tradeFa = trade.trim(),
                        avgBasketToman = parseFaLong(basket) ?: -1L,
                        grossMarginPercent = parseFaLong(margin)?.toInt() ?: -1,
                        visitsPerMonth = parseFaLong(visits)?.toInt() ?: -1,
                        monthlyBudgetToman = parseFaLong(budget) ?: -1L,
                        goal = goal
                    )
                    val error = profile.validateFa()
                    if (error != null) {
                        feedback = error; plans = emptyList(); selected = null
                    } else {
                        plans = RewardArchitect.designPlans(profile)
                        selected = plans.getOrNull(1)
                        feedback = "سه طرح با قواعد شفاف ساخته شد. هزینه‌ها برآورد سناریویی‌اند، نه پیش‌بینی قطعی."
                    }
                }) { Text("طراحی سه طرح پاداش", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }

            if (plans.isNotEmpty()) {
                Text("مقایسه سه پیشنهاد", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                plans.forEach { plan ->
                    Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Text(plan.titleFa, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                                color = Nava.Primary, modifier = Modifier.weight(1f))
                            Text(if (plan.withinBudget) "داخل بودجه" else "بیرون بودجه",
                                fontSize = 12.sp, fontWeight = FontWeight.Bold,
                                color = if (plan.withinBudget) Nava.PrimaryContainer else Nava.OnSurfaceVariant)
                        }
                        Text("نرخ پاداش ${faDouble(plan.rewardRatePercent)}٪ خرید • ${faNum(plan.pointsPer100kToman.toLong())} امتیاز هر ۱۰۰ هزار تومان",
                            fontSize = 13.sp, color = Nava.OnSurface)
                        Text("پاداش مراجعه: هر ${faNum(plan.visitRewardEvery.toLong())} مراجعه ${faNum(plan.visitRewardToman)} تومان • اعتبار خرید بعدی ${faDouble(plan.nextCreditPercent)}٪",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                        Text("تولد ${faNum(plan.birthdayGiftToman)} تومان • بازگشت ${faNum(plan.winbackCreditToman)} تومان • معرفی ${faNum(plan.referralRewardToman)} تومان",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                        Text("اعتبار ${faNum(plan.validityDays.toLong())} روز • سقف ماهانه هر مشتری ${faNum(plan.capPerCustomerMonthlyToman)} تومان",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                        Text("هزینه برآوردی ماهانه برای ۱۰۰ مشتری ساختگی: ${faNum(plan.estimatedMonthlyCostToman)} تومان",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                        Text("شروط: ${plan.conditionsFa}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text("مزیت: ${plan.benefitsFa}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        Text("ریسک: ${plan.risksFa}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        TextButton(onClick = { selected = plan }) {
                            Text((if (selected?.id == plan.id) "✓ " else "") + "انتخاب این طرح",
                                color = Nava.Primary, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            selected?.let { plan ->
                val profile = ShopRewardProfile(
                    trade.trim(), parseFaLong(basket) ?: sample.avgBasketToman,
                    parseFaLong(margin)?.toInt() ?: sample.grossMarginPercent,
                    parseFaLong(visits)?.toInt() ?: sample.visitsPerMonth,
                    parseFaLong(budget) ?: sample.monthlyBudgetToman, goal
                )
                if (profile.validateFa() == null) {
                    Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("شبیه‌ساز ۱۰۰ مشتری ساختگی — ${plan.titleFa}",
                            fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                        RewardArchitect.simulate(profile, plan).forEach { s ->
                            Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                                .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Text("مصرف فرضی پاداش ${faNum(s.redemptionPercent.toLong())}٪",
                                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                                Text("فروش ماهانه ${faNum(s.monthlyRevenueToman)} تومان • سود ناخالص ${faNum(s.grossProfitToman)} تومان",
                                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                                Text("هزینه پاداش ${faNum(s.rewardCostToman)} تومان • سود باقی‌مانده ${faNum(s.remainingProfitToman)} تومان",
                                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                                Text("نقطه سربه‌سر: ${faNum(s.breakEvenExtraVisits.toLong())} مراجعه اضافه در ماه",
                                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                                Text(s.noteFa, fontSize = 11.sp, color = Nava.OnSurfaceVariant)
                            }
                        }
                        Text("نمای مشتری: ${plan.customerViewFa}", fontSize = 13.sp, color = Nava.OnSurface)
                        TextButton(onClick = {
                            context.getSharedPreferences("baios-reward-architect", Context.MODE_PRIVATE)
                                .edit().putString("approved-plan", plan.id)
                                .putString("approved-plan-title", plan.titleFa).apply()
                            feedback = "«${plan.titleFa}» روی همین گوشی تأیید شد؛ پاداش واقعی فعال نشد."
                        }) { Text("تأیید نهایی مغازه‌دار", color = Nava.Primary, fontWeight = FontWeight.Bold) }
                    }
                }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(5.dp)) {
                Text("الگوهای پاداش و کنترل‌ها", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                RewardPattern.entries.forEach { pattern ->
                    Text("• ${pattern.titleFa}: ${pattern.ruleFa}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                }
                Text("کنترل‌ها: مصرف دوباره با شناسه تراکنش رد می‌شود، امتیاز منفی مجاز نیست، " +
                    "انقضا دقیق است، سقف بودجه رد نمی‌شود، سابقه تغییرات می‌ماند و عملیات اشتباه برمی‌گردد.",
                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
            }
            feedback?.let { Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun parseFaLong(raw: String): Long? = raw.map { ch ->
    when (ch) {
        in '۰'..'۹' -> '0' + (ch - '۰')
        in '٠'..'٩' -> '0' + (ch - '٠')
        else -> ch
    }
}.joinToString("").filter { it.isDigit() }.toLongOrNull()

private fun faNum(value: Long): String {
    val grouped = "%,d".format(value)
    return grouped.map { ch -> if (ch.isDigit()) '۰' + (ch - '0') else if (ch == ',') '٬' else ch }
        .joinToString("")
}

private fun faDouble(value: Double): String =
    ("%.2f".format(value)).map { ch -> if (ch.isDigit()) '۰' + (ch - '0') else if (ch == '.') '٫' else ch }
        .joinToString("")
