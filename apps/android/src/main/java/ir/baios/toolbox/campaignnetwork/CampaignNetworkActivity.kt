package ir.baios.toolbox.campaignnetwork

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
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

/** نمونه همکاری تبلیغاتی چند فروشگاه؛ بدون پیام، انتشار، پرداخت یا تسویه واقعی. */
class CampaignNetworkActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { CampaignScreen { finish() } } }
    }
}

@Composable
private fun CampaignScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var campaign by remember { mutableStateOf(CampaignNetworkModel.load(context)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var ownerId by remember { mutableStateOf("clothing") }
    var title by remember { mutableStateOf("همکاری مغازه‌های محله") }
    var goal by remember { mutableStateOf("آشنایی مشتری با مغازه مکمل نزدیک") }
    var terms by remember { mutableStateOf("هر مغازه جداگانه تأیید می‌کند؛ اطلاعات شخصی مشتری ردوبدل نمی‌شود.") }
    var budget by remember { mutableStateOf("2000000") }
    var duration by remember { mutableStateOf("14") }
    var sale by remember { mutableStateOf("450000") }

    fun apply(result: CampaignResult) {
        when (result) {
            is CampaignResult.Ok -> {
                campaign = result.campaign
                CampaignNetworkModel.save(context, result.campaign)
                feedback = result.messageFa
            }
            is CampaignResult.Rejected -> feedback = result.messageFa
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("همکاری تبلیغاتی فروشگاه‌های محلی", fontSize = 22.sp,
                        fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("نمونه نمایشی روی همین گوشی. پیام واقعی، انتشار، پرداخت و تسویه ندارد. " +
                        "اطلاعات شخصی و تاریخچه خرید مشتری بین مغازه‌ها ردوبدل نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            Card("سه سناریوی ساختگی همدان") {
                CampaignNetworkModel.demoScenarios().forEach { (name, demo) ->
                    TextButton(onClick = {
                        campaign = demo; feedback = "سناریوی نمایشی «$name» باز شد."
                    }) { Text(name, color = Nava.Primary, fontWeight = FontWeight.Bold) }
                }
            }

            Card("۱) ساخت کمپین تازه") {
                Text("فروشگاه آغازکننده را انتخاب کن:", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                CampaignNetworkModel.demoShops.forEach { shop ->
                    TextButton(onClick = { ownerId = shop.id }) {
                        Text((if (ownerId == shop.id) "✓ " else "") +
                            "${shop.nameFa} • ${shop.categoryFa} • ${shop.areaFa}",
                            color = if (ownerId == shop.id) Nava.PrimaryContainer else Nava.Primary)
                    }
                }
                Field(title, { title = it }, "عنوان کمپین")
                Field(goal, { goal = it }, "هدف")
                Field(duration, { duration = it }, "مدت (روز)")
                Field(budget, { budget = it }, "بودجه فرضی (تومان)")
                Field(terms, { terms = it }, "شرایط همکاری")
                val suggestions = CampaignNetworkModel.suggestPartners(ownerId)
                Text("مکمل‌های پیشنهادی بر اساس صنف، محدوده و تناسب ساختگی: " +
                    suggestions.joinToString("، ") { "${it.nameFa} (${fa(it.fitScore.toLong())})" },
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                TextButton(onClick = {
                    apply(CampaignNetworkModel.createCampaign(title, goal, ownerId,
                        duration.toIntOrNull() ?: 0, budget.toLongOrNull() ?: 0, terms))
                }) { Text("ساخت کمپین و دعوت شبیه‌سازی‌شده", color = Nava.Primary, fontWeight = FontWeight.Bold) }
            }

            campaign?.let { c ->
                Card("۲) کمپین: ${c.titleFa}") {
                    Text("هدف: ${c.goalFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Text("وضعیت: ${c.status.titleFa} • روز ${fa(c.todayDay.toLong())} از ${fa(c.durationDays.toLong())} • " +
                        "بودجه فرضی ${fa(c.hypotheticalBudgetToman)} تومان",
                        fontSize = 13.sp, color = Nava.OnSurface)
                    Text("شرایط: ${c.termsFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Row {
                        TextButton(onClick = { apply(CampaignNetworkModel.activate(c)) }) {
                            Text("فعال‌سازی نمایشی", color = Nava.Primary) }
                        TextButton(onClick = { apply(CampaignNetworkModel.pause(c)) }) {
                            Text("توقف", color = Nava.Primary) }
                        TextButton(onClick = { apply(CampaignNetworkModel.resume(c)) }) {
                            Text("بازگشت کنترل‌شده", color = Nava.Primary) }
                        TextButton(onClick = { apply(CampaignNetworkModel.finish(c)) }) {
                            Text("اتمام", color = Nava.Primary) }
                    }
                }

                Card("۳) تأیید جداگانه هر شریک") {
                    c.partners.forEach { partner ->
                        val shop = CampaignNetworkModel.shop(partner.shopId)
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f)).padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("${shop?.nameFa ?: partner.shopId} • ${partner.status.titleFa}",
                                fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                            Text("پیشنهاد: ${shop?.offerFa ?: ""} • محدوده: ${shop?.areaFa ?: ""}",
                                fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                            if (partner.status == PartnerStatus.ACCEPTED) {
                                Text("سهم هزینه ${fa(partner.costSharePercent.toLong())}٪ • پاداش: ${partner.rewardFa} • " +
                                    "حداکثر ${fa(partner.maxUses.toLong())} استفاده • سقف تعهد ${fa(partner.commitmentCapToman)} تومان • " +
                                    "انقضا روز ${fa(partner.expiryDay.toLong())}",
                                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                            }
                            Row {
                                TextButton(onClick = {
                                    apply(CampaignNetworkModel.decidePartner(c, partner.shopId, true,
                                        30, shop?.offerFa ?: "پاداش نمایشی", 20, 600_000, c.durationDays))
                                }) { Text("تأیید شرایط من", color = Nava.Primary) }
                                TextButton(onClick = {
                                    apply(CampaignNetworkModel.decidePartner(c, partner.shopId, false,
                                        0, "", 0, 0, 0))
                                }) { Text("رد دعوت", color = Nava.Primary) }
                                TextButton(onClick = {
                                    apply(CampaignNetworkModel.leavePartner(c, partner.shopId))
                                }) { Text("خروج شریک", color = Nava.Primary) }
                            }
                        }
                    }
                }

                Card("۴) مسیر نمایشی مشتری") {
                    Text("مشتری پیشنهاد را می‌بیند، انتخاب می‌کند، کد یکتا می‌گیرد و استفاده آزمایشی ثبت می‌شود. " +
                        "نام، شماره و تاریخچه خرید او در کد یا داشبورد نیست.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    c.partners.filter { it.status == PartnerStatus.ACCEPTED }.forEach { partner ->
                        val shop = CampaignNetworkModel.shop(partner.shopId)
                        TextButton(onClick = {
                            apply(CampaignNetworkModel.issueReferral(c, c.ownerShopId, partner.shopId,
                                50_000, minOf(c.durationDays, partner.expiryDay)))
                        }) { Text("دریافت کد برای ${shop?.nameFa ?: partner.shopId}",
                            color = Nava.Primary, fontWeight = FontWeight.Bold) }
                    }
                    Field(sale, { sale = it }, "فروش منتسب نمایشی هنگام استفاده (تومان)")
                    c.referrals.forEach { referral ->
                        Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f)).padding(12.dp)) {
                            Text("کد ${referral.code} • ${referral.status.titleFa}",
                                fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                            Text("از ${CampaignNetworkModel.shop(referral.fromShopId)?.nameFa} به " +
                                "${CampaignNetworkModel.shop(referral.toShopId)?.nameFa} • انقضا روز ${fa(referral.expiryDay.toLong())}",
                                fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                            Row {
                                TextButton(onClick = {
                                    apply(CampaignNetworkModel.redeem(c, referral.code,
                                        sale.toLongOrNull() ?: -1))
                                }) { Text("استفاده آزمایشی", color = Nava.Primary) }
                                TextButton(onClick = {
                                    apply(CampaignNetworkModel.revoke(c, referral.code))
                                }) { Text("ابطال کد", color = Nava.Primary) }
                            }
                        }
                    }
                }

                Card("۵) داشبورد هر فروشگاه") {
                    (listOf(c.ownerShopId) + c.partners.map { it.shopId }).distinct().forEach { id ->
                        val d = CampaignNetworkModel.dashboard(c, id)
                        Text("${CampaignNetworkModel.shop(id)?.nameFa ?: id}: ارجاع ارسال‌شده ${fa(d.sent.toLong())}، " +
                            "دریافت‌شده ${fa(d.received.toLong())}، استفاده موفق ${fa(d.successful.toLong())}، " +
                            "هزینه فرضی ${fa(d.hypotheticalCostToman)} تومان، فروش منتسب ${fa(d.attributedSalesToman)} تومان، " +
                            "نرخ تبدیل ${d.conversionPercent?.let { faPercent(it) } ?: "نامشخص"}",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    }
                }
                Card("۶) داشبورد مشترک تجمیعی") {
                    val a = CampaignNetworkModel.aggregate(c)
                    Text("شریک تأییدشده ${fa(a.partners.toLong())} • کد صادرشده ${fa(a.issued.toLong())} • " +
                        "استفاده موفق ${fa(a.successful.toLong())} • هزینه فرضی ${fa(a.hypotheticalCostToman)} تومان • " +
                        "فروش منتسب ${fa(a.attributedSalesToman)} تومان",
                        fontSize = 13.sp, color = Nava.OnSurface)
                    Text("فقط عدد تجمیعی دیده می‌شود؛ اطلاعات شخصی مشتری وجود ندارد.",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                }
                Card("سابقه") {
                    c.historyFa.forEach { Text("• $it", fontSize = 12.sp, color = Nava.OnSurfaceVariant) }
                }
            }
            feedback?.let { Text(it, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer) }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun Card(title: String, content: @Composable () -> Unit) {
    Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(title, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
        content()
    }
}
@Composable
private fun Field(value: String, onChange: (String) -> Unit, label: String) {
    OutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = false)
}
private fun fa(value: Long): String = "%,d".format(value).map {
    if (it.isDigit()) '۰' + (it - '0') else if (it == ',') '٬' else it
}.joinToString("")
private fun faPercent(value: Double): String = "%.1f".format(value).map {
    if (it.isDigit()) '۰' + (it - '0') else if (it == '.') '٫' else it
}.joinToString("") + "٪"
