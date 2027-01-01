package ir.baios.toolbox.club

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

/**
 * محصول اول بایوس: باشگاه مشتریان QR.
 * پایلوت محلی و نمایشی با داده ساختگی؛ بدون سرور، پرداخت، پیام یا داده واقعی.
 * QR تصویری با ZXing ساخته و با دوربین خوانده می‌شود.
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

private fun qrBitmap(payload: String, sizePx: Int = 520): Bitmap? = try {
    val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx)
    Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
        for (x in 0 until sizePx) for (y in 0 until sizePx) {
            setPixel(x, y, if (matrix[x, y]) android.graphics.Color.BLACK else android.graphics.Color.WHITE)
        }
    }
} catch (_: Exception) {
    null
}

@Composable
private fun QrImage(payload: String, labelFa: String, sizeDp: Int = 168) {
    val bitmap = remember(payload) { qrBitmap(payload) }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
            Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(10.dp),
            contentAlignment = Alignment.Center
        ) {
            if (bitmap != null) {
                Image(bitmap.asImageBitmap(), contentDescription = labelFa, modifier = Modifier.size(sizeDp.dp))
            } else {
                Text(payload, fontSize = 11.sp, color = Color.Black, modifier = Modifier.size(sizeDp.dp))
            }
        }
        Text(labelFa, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
    }
}

@Composable
private fun ChipFa(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text, fontSize = 12.sp, fontWeight = FontWeight.Bold,
        color = if (selected) Color.White else Nava.OnSurface,
        modifier = Modifier.clip(RoundedCornerShape(50))
            .background(if (selected) Color(0xFF0B7A55) else Nava.SurfaceContainer.copy(alpha = 0.65f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(50))
            .clickable { onClick() }.padding(horizontal = 11.dp, vertical = 7.dp)
    )
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
}

private fun encodeState(state: LoyaltyState): String {
    val root = JSONObject()
    root.put("members", JSONArray(state.members.map { JSONArray(listOf(it.first, it.second)) }))
    root.put("consents", JSONArray(state.membershipConsents.map { JSONArray(listOf(it.first, it.second)) }))
    root.put("birthdayConsents", JSONArray(state.birthdayConsents.map { JSONArray(listOf(it.first, it.second)) }))
    root.put("referrals", JSONArray(state.referrals.map { JSONArray(listOf(it.first, it.second)) }))
    root.put("suspicious", JSONArray(state.suspiciousFa))
    root.put("events", JSONArray(state.events.map { e ->
        JSONObject().put("id", e.id).put("shop", e.shopId).put("customer", e.customerId)
            .put("type", e.type.name).put("points", e.pointsDelta).put("key", e.requestKey)
            .put("at", e.atEpochMs).put("note", e.noteFa)
    }))
    root.put("tokens", JSONArray(state.tokens.map { t ->
        JSONObject().put("token", t.token).put("shop", t.shopId).put("customer", t.customerId)
            .put("reward", t.rewardFa).put("cost", t.costPoints).put("expires", t.expiresAtEpochMs)
            .put("used", t.used).put("revoked", t.revoked)
    }))
    return root.toString()
}

private fun decodeState(raw: String?): LoyaltyState {
    if (raw.isNullOrBlank()) return LoyaltyState()
    return try {
        val root = JSONObject(raw)
        fun pairs(name: String): Set<Pair<String, String>> {
            val arr = root.optJSONArray(name) ?: return emptySet()
            return (0 until arr.length()).map {
                val pair = arr.getJSONArray(it); pair.getString(0) to pair.getString(1)
            }.toSet()
        }
        val eventsArr = root.optJSONArray("events") ?: JSONArray()
        val events = (0 until eventsArr.length()).map {
            val e = eventsArr.getJSONObject(it)
            LoyaltyEvent(
                e.getString("id"), e.getString("shop"), e.getString("customer"),
                LoyaltyEventType.valueOf(e.getString("type")), e.getInt("points"),
                e.getString("key"), e.getLong("at"), e.getString("note")
            )
        }
        val tokensArr = root.optJSONArray("tokens") ?: JSONArray()
        val tokens = (0 until tokensArr.length()).map {
            val t = tokensArr.getJSONObject(it)
            RedemptionToken(
                t.getString("token"), t.getString("shop"), t.getString("customer"),
                t.getString("reward"), t.getInt("cost"), t.getLong("expires"),
                t.optBoolean("used"), t.optBoolean("revoked")
            )
        }
        val suspiciousArr = root.optJSONArray("suspicious") ?: JSONArray()
        LoyaltyState(
            members = pairs("members"), events = events, tokens = tokens,
            membershipConsents = pairs("consents"), birthdayConsents = pairs("birthdayConsents"),
            referrals = pairs("referrals"),
            suspiciousFa = (0 until suspiciousArr.length()).map { suspiciousArr.getString(it) }
        )
    } catch (_: Exception) {
        LoyaltyState()
    }
}

@Composable
private fun SmartQrLoyaltyScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("baios-smart-qr-loyalty", Context.MODE_PRIVATE) }
    var shops by remember { mutableStateOf(SmartQrLoyaltyOps.pilotShops) }
    var shop by remember { mutableStateOf(SmartQrLoyaltyOps.pilotShops.first()) }
    var customer by remember { mutableStateOf(SmartQrLoyaltyOps.pilotCustomers.first()) }
    var state by remember { mutableStateOf(decodeState(prefs.getString("state", null))) }
    var tab by remember { mutableStateOf("مشتری") }
    var feedback by remember {
        mutableStateOf("پایلوت همدان: پنج مغازه و بیست مشتری ساختگی؛ هیچ داده واقعی یا پرداختی نیست.")
    }
    var lastToken by remember { mutableStateOf<RedemptionToken?>(null) }
    var consent by remember { mutableStateOf(false) }
    var birthdayConsent by remember { mutableStateOf(false) }
    var purchaseText by remember { mutableStateOf("۵۰۰۰۰۰") }
    var newShopName by remember { mutableStateOf("") }
    var newShopTrade by remember { mutableStateOf("") }
    var staffCanApprove by remember { mutableStateOf(true) }
    var staffCanReward by remember { mutableStateOf(false) }
    var proposalApproved by remember { mutableStateOf(false) }

    fun save(next: LoyaltyState) {
        state = next
        prefs.edit().putString("state", encodeState(next)).apply()
    }

    fun apply(result: LoyaltyResult, successFa: String) {
        save(result.state)
        if (result.ok) {
            if (result.token != null) lastToken = result.token
            feedback = successFa
        } else {
            feedback = SmartQrLoyaltyOps.failureFa(result.failure!!)
        }
    }

    fun now() = System.currentTimeMillis()
    fun key() = UUID.randomUUID().toString()

    fun handleScanned(payload: String?) {
        val parsed = payload?.let { SmartQrLoyaltyOps.parseQr(it) }
        if (parsed == null) {
            feedback = SmartQrLoyaltyOps.failureFa(LoyaltyFailure.INVALID_QR)
            return
        }
        when (parsed.kind) {
            "join" -> {
                val found = shops.firstOrNull { it.id == parsed.shopId }
                if (found == null) feedback = "این QR برای مغازه پایلوت نیست."
                else {
                    shop = found
                    apply(
                        SmartQrLoyaltyOps.join(state, found.id, customer.id, key(), now(), consent, birthdayConsent, found),
                        "QR خوانده شد و عضویت آزمایشی ${found.nameFa} ثبت شد؛ نصب اجباری لازم نبود."
                    )
                }
            }
            "redeem" -> apply(
                SmartQrLoyaltyOps.redeem(state, parsed.shopId!!, parsed.token!!, key(), now()),
                "QR پاداش خوانده و مصرف شد؛ مصرف دوباره ممکن نیست."
            )
            "member" -> {
                val found = SmartQrLoyaltyOps.pilotCustomers.firstOrNull { it.id == parsed.memberId }
                if (found == null) feedback = "کارت عضویت خوانا نیست."
                else {
                    customer = found
                    feedback = "کارت دیجیتال ${found.labelFa} خوانده شد."
                }
            }
        }
    }

    val scanLauncher = rememberLauncherForActivityResult(ScanContract()) { result ->
        handleScanned(result.contents)
    }

    fun scan() {
        scanLauncher.launch(
            ScanOptions().setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                .setPrompt("QR باشگاه بایوس را داخل کادر بگیر")
                .setBeepEnabled(false).setOrientationLocked(false)
        )
    }

    fun shareQr(titleFa: String, payload: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, titleFa)
            putExtra(Intent.EXTRA_TEXT, "$titleFa\n$payload")
        }
        context.startActivity(Intent.createChooser(intent, titleFa))
    }

    val balance = state.balance(shop.id, customer.id)
    val report = SmartQrLoyaltyOps.sellerReport(state, shop.id, now())

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Hero: first BAIOS product.
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF063B2E), Color(0xFF0B7A55), Color(0xFF7A5510))))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("محصول اول بایوس", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFFE7A8))
                        Text("باشگاه مشتریان QR", fontSize = 25.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Text(
                            "اسکن کن، عضو شو، امتیاز بگیر و پاداش را همان‌جا مصرف کن.",
                            fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                    TextButton(onClick = onBack) { Text("بازگشت", color = Color.White) }
                }
                Text(feedback, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color.White)
            }

            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("مشتری", "فروشنده", "کارمند دیجیتال", "پایلوت و امنیت").forEach { name ->
                    ChipFa(name, tab == name) { tab = name }
                }
            }

            if (tab == "مشتری") {
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("۱. مغازه را انتخاب یا QR آن را اسکن کن")
                    shops.forEach { candidate ->
                        TextButton(onClick = { shop = candidate }) {
                            Text(
                                (if (candidate == shop) "✓ " else "") +
                                    "${candidate.nameFa} · ${candidate.tradeFa} · ${candidate.areaFa}",
                                color = if (candidate == shop) Nava.PrimaryContainer else Nava.Primary
                            )
                        }
                    }
                    Text("مزیت عضویت: ${shop.benefitFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(consent, { consent = it })
                        Text("با عضویت آزمایشی و ثبت امتیاز روی همین گوشی موافقم.", fontSize = 13.sp, color = Nava.OnSurface)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(birthdayConsent, { birthdayConsent = it })
                        Text("پاداش تولد هم با رضایت من فعال شود.", fontSize = 13.sp, color = Nava.OnSurface)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { scan() }) { Text("اسکن QR با دوربین") }
                        OutlinedButton(onClick = {
                            apply(
                                SmartQrLoyaltyOps.join(state, shop.id, customer.id, key(), now(), consent, birthdayConsent, shop),
                                "عضویت آزمایشی ثبت شد؛ نصب اجباری لازم نبود."
                            )
                        }) { Text("عضویت سریع") }
                    }
                }

                // Digital membership card.
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(26.dp))
                        .background(Brush.linearGradient(listOf(Color(0xFF123B33), Color(0xFF0B7A55), Color(0xFFB8860B))))
                        .border(1.dp, Color.White.copy(alpha = 0.35f), RoundedCornerShape(26.dp))
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("کارت دیجیتال عضویت", fontSize = 13.sp, color = Color(0xFFFFE7A8), fontWeight = FontWeight.Bold)
                            Text(customer.labelFa, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            Text(
                                if (state.isMember(shop.id, customer.id)) "عضو ${shop.nameFa}" else "هنوز عضو این باشگاه نیست",
                                fontSize = 13.sp, color = Color.White.copy(alpha = 0.88f)
                            )
                            Text(
                                "امتیاز: ${CustomerClubOps.numberFa(balance)} · تا پاداش بعدی: " +
                                    "${CustomerClubOps.numberFa(SmartQrLoyaltyOps.pointsToNextReward(balance))}",
                                fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White
                            )
                        }
                        QrImage(customer.personalQrPayload, "QR شخصی عضویت", 104)
                    }
                    LinearProgressIndicator(
                        progress = { SmartQrLoyaltyOps.progressPercent(balance) / 100f },
                        modifier = Modifier.fillMaxWidth(), color = Color(0xFFFFE7A8)
                    )
                    TextButton(onClick = {
                        val idx = SmartQrLoyaltyOps.pilotCustomers.indexOf(customer)
                        customer = SmartQrLoyaltyOps.pilotCustomers[(idx + 1) % SmartQrLoyaltyOps.pilotCustomers.size]
                    }) { Text("مشتری ساختگی بعدی", color = Color.White) }
                }

                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SectionTitle("۲. امتیاز و پاداش")
                    OutlinedTextField(
                        purchaseText, { purchaseText = it },
                        label = { Text("مبلغ خرید آزمایشی به تومان") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true
                    )
                    Button(onClick = {
                        val amount = purchaseText.filter { it.isDigit() }.toLongOrNull() ?: 0L
                        apply(
                            SmartQrLoyaltyOps.earn(state, shop.id, customer.id, amount, key(), now(), shop),
                            "خرید آزمایشی با تأیید فروشنده ثبت و امتیاز اضافه شد."
                        )
                    }) { Text("ثبت خرید و دریافت امتیاز") }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChipFa("پاداش اولین خرید", false) {
                            apply(SmartQrLoyaltyOps.firstPurchaseBonus(state, shop.id, customer.id, key(), now()), "پاداش اولین خرید اضافه شد.")
                        }
                        ChipFa("مراجعه مجدد", false) {
                            apply(SmartQrLoyaltyOps.returnBonus(state, shop.id, customer.id, key(), now()), "پاداش مراجعه مجدد اضافه شد.")
                        }
                        ChipFa("تولد", false) {
                            apply(
                                SmartQrLoyaltyOps.birthdayBonus(state, shop.id, customer.id, customer.birthdayMonthDay, key(), now()),
                                "پاداش تولد با رضایت تو اضافه شد."
                            )
                        }
                    }
                    ChipFa("معرفی دوست ساختگی بعدی", false) {
                        val invited = SmartQrLoyaltyOps.pilotCustomers.firstOrNull {
                            it.id != customer.id && state.isMember(shop.id, it.id)
                        }
                        if (invited == null) feedback = "اول یک مشتری ساختگی دیگر را عضو همین باشگاه کن."
                        else apply(
                            SmartQrLoyaltyOps.referralBonus(state, shop.id, customer.id, invited.id, key(), now()),
                            "پاداش معرفی دوست ثبت شد؛ هر دوست فقط یک بار شمرده می‌شود."
                        )
                    }
                    Button(onClick = {
                        apply(
                            SmartQrLoyaltyOps.issueToken(
                                state, shop.id, customer.id, shop.rewardFa,
                                UUID.randomUUID().toString().take(12), now(), shop
                            ),
                            "کد پاداش یک‌بارمصرف با مهلت پنج دقیقه صادر شد."
                        )
                    }) { Text("صدور کوپن پاداش: ${shop.rewardFa}") }
                    lastToken?.let { token ->
                        QrImage(token.qrPayload, "QR مصرف پاداش؛ پنج دقیقه اعتبار", 150)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { scan() }) { Text("اسکن برای مصرف") }
                            OutlinedButton(onClick = {
                                apply(
                                    SmartQrLoyaltyOps.redeem(state, shop.id, token.token, key(), now()),
                                    "پاداش آزمایشی مصرف شد؛ مصرف دوباره ممکن نیست."
                                )
                            }) { Text("مصرف نزد فروشنده") }
                            OutlinedButton(onClick = {
                                apply(SmartQrLoyaltyOps.revokeToken(state, token.token, key(), now()), "کد پاداش باطل شد.")
                            }) { Text("ابطال") }
                        }
                    }
                    OutlinedButton(onClick = {
                        apply(SmartQrLoyaltyOps.leave(state, shop.id, customer.id, key(), now()), "عضویت و رضایت‌ها لغو شد؛ سابقه دفتر برای ممیزی ماند.")
                    }) { Text("لغو عضویت و مدیریت رضایت") }
                }

                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SectionTitle("تاریخچه امتیاز من در ${shop.nameFa}")
                    val mine = state.events.filter { it.shopId == shop.id && it.customerId == customer.id }
                    if (mine.isEmpty()) Text("هنوز رویدادی ثبت نشده است.", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    mine.takeLast(12).reversed().forEach { event ->
                        Text(
                            "${event.noteFa} · تغییر امتیاز: ${CustomerClubOps.numberFa(event.pointsDelta)}",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant
                        )
                    }
                    Text(
                        "عضویت در چند باشگاه ممکن است؛ امتیاز و داده هر مغازه جدا می‌ماند و منتقل نمی‌شود.",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant
                    )
                }
            }

            if (tab == "فروشنده") {
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("باشگاه ${shop.nameFa}")
                    QrImage(shop.printableQrPayload, "QR قابل چاپ عضویت مغازه", 190)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { shareQr("QR عضویت ${shop.nameFa}", shop.printableQrPayload) }) {
                            Text("اشتراک یا چاپ QR")
                        }
                        OutlinedButton(onClick = { scan() }) { Text("اسکن کارت مشتری") }
                    }
                    Text(
                        "قانون امتیاز: هر ۱۰ هزار تومان ${CustomerClubOps.numberFa(shop.pointsPerTenThousandToman)} امتیاز؛ " +
                            "پاداش با ${CustomerClubOps.numberFa(shop.rewardCostPoints)} امتیاز.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                    Text("پاداش: ${shop.rewardFa}", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("ساخت باشگاه آزمایشی تازه")
                    OutlinedTextField(newShopName, { newShopName = it }, label = { Text("نام مغازه ساختگی") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                    OutlinedTextField(newShopTrade, { newShopTrade = it }, label = { Text("صنف") },
                        modifier = Modifier.fillMaxWidth(), singleLine = true)
                    Button(onClick = {
                        val name = CustomerClubOps.sanitize(newShopName, 40)
                        if (name.isBlank()) feedback = "نام مغازه را بنویس."
                        else {
                            val created = LoyaltyShop(
                                "custom-${UUID.randomUUID().toString().take(8)}", name,
                                CustomerClubOps.sanitize(newShopTrade, 30).ifBlank { "کسب‌وکار محلی" }, "همدان"
                            )
                            shops = shops + created; shop = created
                            feedback = "باشگاه آزمایشی ساخته شد و QR اختصاصی آن آماده است."
                        }
                    }) { Text("ساخت باشگاه و QR") }
                }
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SectionTitle("گزارش فروشنده")
                    Text("اعضا: ${CustomerClubOps.numberFa(report.members)} · مراجعات ثبت‌شده: ${CustomerClubOps.numberFa(report.visits)}",
                        fontSize = 13.sp, color = Nava.OnSurface)
                    Text("امتیاز صادرشده: ${CustomerClubOps.numberFa(report.pointsIssued)} · مصرف‌شده: ${CustomerClubOps.numberFa(report.pointsRedeemed)}",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Text("پاداش مصرف‌شده: ${CustomerClubOps.numberFa(report.rewardsUsed)} · منقضی یا باطل: ${CustomerClubOps.numberFa(report.rewardsExpiredOrRevoked)}",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    Text("عملیات مشکوک ردشده: ${CustomerClubOps.numberFa(report.suspicious)}",
                        fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                    state.suspiciousFa.takeLast(5).reversed().forEach {
                        Text(it, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                    }
                    SectionTitle("اعضای این باشگاه")
                    val memberIds = state.members.filter { it.first == shop.id }.map { it.second }
                    if (memberIds.isEmpty()) Text("هنوز عضوی ثبت نشده است.", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    memberIds.forEach { id ->
                        val person = SmartQrLoyaltyOps.customer(id)
                        Text(
                            "${person?.labelFa ?: id} · ${CustomerClubOps.numberFa(state.balance(shop.id, id))} امتیاز",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant
                        )
                    }
                    SectionTitle("دسترسی کارکنان")
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("کارمند می‌تواند خرید را تأیید کند", Modifier.weight(1f), fontSize = 13.sp, color = Nava.OnSurface)
                        Switch(staffCanApprove, { staffCanApprove = it })
                    }
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("کارمند می‌تواند پاداش صادر کند", Modifier.weight(1f), fontSize = 13.sp, color = Nava.OnSurface)
                        Switch(staffCanReward, { staffCanReward = it })
                    }
                    Text("دسترسی‌ها فقط روی همین گوشی و برای پایلوت است؛ داده مغازه دیگر دیده نمی‌شود.",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                }
            }

            if (tab == "کارمند دیجیتال") {
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionTitle("کارمند دیجیتال باشگاه")
                    Text(
                        "پیشنهادها از دفتر همین مغازه ساخته می‌شوند؛ هیچ پیام، کمپین یا پاداشی خودکار اجرا نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                    SmartQrLoyaltyOps.suggestions(state, shop.id).forEach {
                        Text(it, fontSize = 13.sp, color = Nava.OnSurface)
                    }
                    Text(
                        "گزارش ساده: ${CustomerClubOps.numberFa(report.members)} عضو، " +
                            "${CustomerClubOps.numberFa(report.visits)} مراجعه و " +
                            "${CustomerClubOps.numberFa(report.rewardsUsed)} پاداش مصرف‌شده.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                    if (proposalApproved) {
                        Text("پیشنهاد با تأیید فروشنده ثبت شد؛ ارسال واقعی انجام نشد.",
                            fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Nava.PrimaryContainer)
                    } else {
                        Button(onClick = { proposalApproved = true }) { Text("تأیید فروشنده برای آماده‌سازی کمپین بازگشت") }
                    }
                }
            }

            if (tab == "پایلوت و امنیت") {
                Column(Modifier.fillMaxWidth().navaGlass(24).padding(14.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                    SectionTitle("پایلوت مشترک همدان")
                    Text(
                        "پنج مغازه و بیست مشتری ساختگی؛ مسیر کامل: جست‌وجوی کسب‌وکار محلی ← صفحه مغازه ← عضویت QR ← خرید آزمایشی ← پاداش.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                    SmartQrLoyaltyOps.pilotShops.forEach {
                        Text("${it.nameFa} · ${it.tradeFa} · ${it.areaFa}", fontSize = 13.sp, color = Nava.OnSurface)
                    }
                    SectionTitle("امنیت و ممیزی")
                    listOf(
                        "QR عمومی عضویت فقط شناسه مغازه را دارد؛ اطلاعات شخصی و کلید محرمانه ندارد.",
                        "هر خرید و مصرف با کلید یکتا ثبت می‌شود؛ اجرای دوباره امتیاز یا پاداش نمی‌سازد.",
                        "کد پاداش پنج دقیقه اعتبار دارد، یک‌بارمصرف و قابل ابطال است و در مغازه دیگر رد می‌شود.",
                        "داده و امتیاز هر مغازه جدا است؛ انتقال امتیاز بین مغازه‌ها نیست.",
                        "قطع اینترنت در پایلوت محلی چیزی را از بین نمی‌برد؛ دفتر روی همین گوشی ذخیره می‌شود.",
                        "داده واقعی، پرداخت واقعی و ارائه‌دهنده هزینه‌دار وجود ندارد."
                    ).forEach { Text(it, fontSize = 13.sp, color = Nava.OnSurfaceVariant) }
                    SectionTitle("دفتر ثبت قابل ممیزی")
                    if (state.events.isEmpty()) {
                        Text("هنوز رویدادی ثبت نشده است.", fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    } else {
                        state.events.takeLast(15).reversed().forEach { event ->
                            Text(
                                "${event.noteFa} · ${event.shopId} · تغییر امتیاز: ${CustomerClubOps.numberFa(event.pointsDelta)}",
                                fontSize = 12.sp, color = Nava.OnSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
