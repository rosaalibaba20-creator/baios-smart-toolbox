package ir.baios.toolbox.club

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import java.util.UUID

/**
 * پایلوت باشگاه مشتریان QR بایوس؛ محلی و نمایشی با داده ساختگی.
 * عضویت بدون نصب از نمونه موجود می‌آید؛ اینجا دفتر امتیاز و پاداش آزموده می‌شود.
 */
class SmartQrLoyaltyActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { SmartQrLoyaltyScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun SmartQrLoyaltyScreen(onBack: () -> Unit) {
    var shop by remember { mutableStateOf(SmartQrLoyaltyOps.pilotShops.first()) }
    var customer by remember { mutableStateOf(SmartQrLoyaltyOps.pilotCustomers.first()) }
    var state by remember { mutableStateOf(LoyaltyState()) }
    var feedback by remember { mutableStateOf("پایلوت همدان: پنج مغازه و بیست مشتری ساختگی؛ هیچ داده واقعی یا پرداختی نیست.") }
    var lastToken by remember { mutableStateOf<RedemptionToken?>(null) }

    fun apply(result: LoyaltyResult, successFa: String) {
        if (result.ok) {
            state = result.state
            if (result.token != null) lastToken = result.token
            feedback = successFa
        } else {
            feedback = SmartQrLoyaltyOps.failureFa(result.failure!!)
        }
    }

    val balance = state.balance(shop.id, customer.id)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(Modifier.fillMaxWidth()) {
                Column(Modifier.weight(1f)) {
                    Text("باشگاه مشتریان QR بایوس", fontSize = 23.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text("نمایشی و محلی؛ عضویت، امتیاز و پاداش آزمایشی روی همین گوشی.", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("مغازه آزمایشی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                SmartQrLoyaltyOps.pilotShops.forEach { candidate ->
                    TextButton(onClick = { shop = candidate }) {
                        Text(
                            (if (candidate == shop) "✓ " else "") + "${candidate.nameFa} · ${candidate.tradeFa} · ${candidate.areaFa}",
                            color = if (candidate == shop) Nava.PrimaryContainer else Nava.Primary
                        )
                    }
                }
                Text("متن QR عضویت مغازه (بدون اطلاعات شخصی): ${shop.joinQrPayload}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("کارت دیجیتال ${customer.labelFa}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(
                    if (state.isMember(shop.id, customer.id)) "عضو ${shop.nameFa}" else "هنوز عضو این باشگاه نیست",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                Text(
                    "امتیاز: ${CustomerClubOps.numberFa(balance)} · تا پاداش بعدی: " +
                        "${CustomerClubOps.numberFa(SmartQrLoyaltyOps.pointsToNextReward(balance))} امتیاز",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface
                )
                LinearProgressIndicator(
                    progress = { SmartQrLoyaltyOps.progressPercent(balance) / 100f },
                    modifier = Modifier.fillMaxWidth(),
                    color = Nava.PrimaryContainer
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val idx = SmartQrLoyaltyOps.pilotCustomers.indexOf(customer)
                        customer = SmartQrLoyaltyOps.pilotCustomers[(idx + 1) % SmartQrLoyaltyOps.pilotCustomers.size]
                    }) { Text("مشتری ساختگی بعدی", color = Nava.Primary) }
                }
                Text(feedback, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("مسیر آزمایشی مشتری و فروشنده", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                TextButton(onClick = {
                    apply(
                        SmartQrLoyaltyOps.join(state, shop.id, customer.id, UUID.randomUUID().toString(), System.currentTimeMillis()),
                        "عضویت آزمایشی ثبت شد؛ نصب اجباری لازم نبود."
                    )
                }) { Text("۱. عضویت با QR مغازه", color = Nava.Primary) }
                TextButton(onClick = {
                    apply(
                        SmartQrLoyaltyOps.earn(state, shop.id, customer.id, 500_000, UUID.randomUUID().toString(), System.currentTimeMillis()),
                        "خرید آزمایشی ثبت و امتیاز اضافه شد."
                    )
                }) { Text("۲. ثبت خرید آزمایشی ۵۰۰ هزار تومان", color = Nava.Primary) }
                TextButton(onClick = {
                    apply(
                        SmartQrLoyaltyOps.issueToken(
                            state, shop.id, customer.id, "تخفیف آزمایشی خرید بعدی",
                            UUID.randomUUID().toString().take(12), System.currentTimeMillis()
                        ),
                        "کد پاداش یک‌بارمصرف با مهلت پنج دقیقه صادر شد."
                    )
                }) { Text("۳. صدور کد پاداش", color = Nava.Primary) }
                lastToken?.let { token ->
                    Text("متن QR مصرف پاداش: ${token.qrPayload}", fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                }
                TextButton(onClick = {
                    val token = lastToken
                    if (token == null) feedback = "اول کد پاداش صادر کن."
                    else apply(
                        SmartQrLoyaltyOps.redeem(state, shop.id, token.token, UUID.randomUUID().toString(), System.currentTimeMillis()),
                        "پاداش آزمایشی مصرف شد؛ مصرف دوباره ممکن نیست."
                    )
                }) { Text("۴. مصرف پاداش نزد فروشنده", color = Nava.Primary) }
                TextButton(onClick = {
                    apply(
                        SmartQrLoyaltyOps.leave(state, shop.id, customer.id, UUID.randomUUID().toString(), System.currentTimeMillis()),
                        "عضویت آزمایشی لغو شد؛ سابقه دفتر برای ممیزی ماند."
                    )
                }) { Text("لغو عضویت", color = Nava.Primary) }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("پیشنهاد کارمند دیجیتال باشگاه", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                SmartQrLoyaltyOps.suggestions(state, shop.id).forEach {
                    Text(it, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
            }

            Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("دفتر ثبت قابل ممیزی", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                if (state.events.isEmpty()) {
                    Text("هنوز رویدادی ثبت نشده است.", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                } else {
                    state.events.takeLast(12).reversed().forEach { event ->
                        Text(
                            "${event.noteFa} · تغییر امتیاز: ${CustomerClubOps.numberFa(event.pointsDelta)}",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}
