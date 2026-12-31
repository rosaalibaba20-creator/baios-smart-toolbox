package ir.baios.toolbox.dwp

import android.content.Context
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.BuildConfig
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.navaGlass

/**
 * «کارمندان دیجیتال من» — مرحله دوم قرارداد DWP نسخه ۱، حالت آزمایشگاهی.
 * فهرست عمومی فقط کارت‌های ساختگی تأییدشده برای نمایش عمومی است؛
 * بانک شناسنامه خصوصی در مخزن عمومی نیست. استخدام، دسترسی، پایان همکاری،
 * فرم هزینه و بازیابی مأموریت با Mock و داده روی همان گوشی کار می‌کنند.
 * گرافیک، رنگ و آیکون‌های تصویب‌شده تغییر نکرده‌اند.
 */
class DigitalEmployeesActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { DigitalEmployeesScreen(onBack = { finish() }) } }
    }
}

// Process-wide state holds no Activity reference; rotation cannot launch another flow.
private object DwpLabUiSession {
    var busy by mutableStateOf(false)
    var outcome by mutableStateOf<DwpLabOutcome?>(null)
}

private fun faNumber(value: Long): String =
    "%,d".format(value).replace(',', '٬')

@Composable
private fun DigitalEmployeesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val client = remember { DwpMockClient() }
    val transport = remember { DwpMockTransport() }
    val prefs = remember { context.getSharedPreferences("dwp_stage2", Context.MODE_PRIVATE) }

    var query by remember { mutableStateOf("بهای تولید شیرینی من را حساب کن") }
    var results by remember { mutableStateOf(client.employees()) }
    var cooperation by remember {
        mutableStateOf(
            DwpCooperation(
                employeeId = "spec-20261219-03",
                state = runCatching {
                    DwpCooperationState.valueOf(prefs.getString("state", "NOT_HIRED")!!)
                }.getOrDefault(DwpCooperationState.NOT_HIRED),
                access = DwpAccessGrant(
                    readCostInputs = prefs.getBoolean("acc_read", false),
                    saveDraft = prefs.getBoolean("acc_draft", false),
                    shareResultWithOwner = prefs.getBoolean("acc_share", false)
                )
            )
        )
    }
    var form by remember {
        mutableStateOf(
            DwpCostForm(
                productNameFa = prefs.getString("product", "شیرینی نمونه") ?: "شیرینی نمونه",
                outputQuantity = prefs.getString("output", "10")?.toDoubleOrNull() ?: 10.0,
                ingredients = listOf(
                    DwpIngredientRow("آرد نمونه", 2.0, "کیلوگرم", 50_000),
                    DwpIngredientRow("تخم‌مرغ نمونه", 3.0, "عدد", 10_000)
                ),
                laborHours = 4.0, hourlyWageToman = 100_000,
                packagingToman = 50_000, salePricePerUnitToman = 100_000
            )
        )
    }
    var mission by remember {
        mutableStateOf(
            DwpMissionSession(
                missionId = prefs.getString("mission_id", "mock-mission-001") ?: "mock-mission-001",
                idempotencyKey = prefs.getString("idem", "mock-idem-001") ?: "mock-idem-001",
                state = runCatching {
                    DwpMissionState.valueOf(prefs.getString("mission_state", "DRAFT")!!)
                }.getOrDefault(DwpMissionState.DRAFT),
                productNameFa = form.productNameFa
            )
        )
    }
    var showReport by remember { mutableStateOf(false) }
    var notice by remember { mutableStateOf("") }

    fun persist() {
        prefs.edit()
            .putString("state", cooperation.state.name)
            .putBoolean("acc_read", cooperation.access.readCostInputs)
            .putBoolean("acc_draft", cooperation.access.saveDraft)
            .putBoolean("acc_share", cooperation.access.shareResultWithOwner)
            .putString("product", form.productNameFa)
            .putString("output", form.outputQuantity.toString())
            .putString("mission_id", mission.missionId)
            .putString("idem", mission.idempotencyKey)
            .putString("mission_state", mission.state.name)
            .apply()
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            TextButton(onClick = onBack) { Text("بازگشت", color = Color.White) }
            Text("کارمندان دیجیتال من", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(
                "حالت آزمایشگاهی قرارداد نسخه ۱ • داده ساختگی • اثر واقعی فعال نیست",
                color = Color(0xFFFFD54F), fontSize = 14.sp
            )
            Text(
                "فهرست عمومی فقط کارت‌های تأییدشده برای نمایش عمومی را نشان می‌دهد؛ " +
                    "بانک شناسنامه خصوصی منتشر نمی‌شود.",
                color = Color.White, fontSize = 13.sp
            )
            if (notice.isNotBlank()) Text(notice, color = Color(0xFF69F0AE))

            OutlinedTextField(
                value = query, onValueChange = { query = it },
                label = { Text("چه کاری می‌خواهید انجام شود؟") },
                modifier = Modifier.fillMaxWidth()
            )
            TextButton(onClick = { results = client.discover(query) }) {
                Text("پیدا کردن متخصص", color = Color.White)
            }
            if (results.isEmpty()) {
                Text("متخصص آماده‌ای برای این درخواست در نمونه آزمایشگاهی نیست.", color = Color.White)
            }
            results.forEach { employee ->
                Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(52.dp).background(
                                if (employee.ready) Color(0xFF2E7D6B) else Color(0xFF6B5B95),
                                CircleShape
                            ),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(if (employee.ready) "بها" else "آماده‌سازی",
                                color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.size(10.dp))
                        Column {
                            Text(employee.nameFa, color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                            Text(employee.titleFa, color = Color.White)
                        }
                    }
                    Text(employee.skillFa, color = Color(0xFFB9C6FF))
                    Text(
                        if (employee.ready) "آماده در نمونه آزمایشگاهی" else "در حال آماده‌سازی؛ استخدام عملیاتی ممکن نیست",
                        color = if (employee.ready) Color(0xFF69F0AE) else Color(0xFFFFD54F)
                    )
                    Text("نمونه درخواست: ${employee.sampleRequestFa}", color = Color.White)
                }
            }

            // استخدام، مدیریت دسترسی و پایان همکاری (آزمایشگاهی)
            Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                Text("همکاری با الهام بهایاب", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("وضعیت: " + when (cooperation.state) {
                    DwpCooperationState.NOT_HIRED -> "هنوز به‌کار گرفته نشده"
                    DwpCooperationState.PENDING_REVIEW -> "در انتظار بازبینی"
                    DwpCooperationState.ACTIVE -> "فعال در نمونه آزمایشگاهی"
                    DwpCooperationState.SUSPENDED -> "تعلیق‌شده"
                    DwpCooperationState.ENDED -> "پایان‌یافته"
                }, color = Color.White)
                AccessRow("خواندن اطلاعات هزینه‌ای که خودم وارد می‌کنم", cooperation.access.readCostInputs) {
                    cooperation = cooperation.copy(access = cooperation.access.copy(readCostInputs = it)); persist()
                }
                AccessRow("ذخیره پیش‌نویس روی همین گوشی", cooperation.access.saveDraft) {
                    cooperation = cooperation.copy(access = cooperation.access.copy(saveDraft = it)); persist()
                }
                AccessRow("نمایش نتیجه فقط برای خودم", cooperation.access.shareResultWithOwner) {
                    cooperation = cooperation.copy(access = cooperation.access.copy(shareResultWithOwner = it)); persist()
                }
                Row {
                    TextButton(onClick = {
                        cooperation = cooperation.requestHiring(true, cooperation.access)
                        notice = if (cooperation.state == DwpCooperationState.ACTIVE)
                            "همکاری آزمایشگاهی فعال شد." else "برای فعال‌شدن دست‌کم یک دسترسی را انتخاب کنید."
                        persist()
                    }) { Text("به‌کارگیری برای یک کار", color = Color.White) }
                    TextButton(onClick = {
                        cooperation = if (cooperation.state == DwpCooperationState.SUSPENDED)
                            cooperation.resume() else cooperation.suspend()
                        persist()
                    }) { Text("تعلیق / ادامه", color = Color.White) }
                    TextButton(onClick = {
                        cooperation = cooperation.end(); showReport = false
                        notice = "همکاری پایان یافت و دسترسی‌ها لغو شد."; persist()
                    }) { Text("پایان همکاری", color = Color(0xFFFF8A80)) }
                }
            }

            // فرم پویای هزینه تولید
            Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                Text("فرم هزینه تولید", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                OutlinedTextField(form.productNameFa, { form = form.copy(productNameFa = it); persist() },
                    label = { Text("نام محصول") }, modifier = Modifier.fillMaxWidth())
                NumberField("تعداد تولید", form.outputQuantity.toString()) {
                    form = form.copy(outputQuantity = it.toDoubleOrNull() ?: 0.0); persist()
                }
                form.ingredients.forEachIndexed { index, row ->
                    Text("ماده اولیه ${index + 1}", color = Color(0xFFB9C6FF))
                    OutlinedTextField(row.nameFa, { v ->
                        form = form.copy(ingredients = form.ingredients.mapIndexed { i, r ->
                            if (i == index) r.copy(nameFa = v) else r })
                    }, label = { Text("نام ماده") }, modifier = Modifier.fillMaxWidth())
                    NumberField("مقدار مصرف", row.quantity.toString()) { v ->
                        form = form.copy(ingredients = form.ingredients.mapIndexed { i, r ->
                            if (i == index) r.copy(quantity = v.toDoubleOrNull() ?: 0.0) else r })
                    }
                    NumberField("قیمت هر واحد (تومان)", row.unitPriceToman.toString()) { v ->
                        form = form.copy(ingredients = form.ingredients.mapIndexed { i, r ->
                            if (i == index) r.copy(unitPriceToman = v.toLongOrNull() ?: 0L) else r })
                    }
                    Text("هزینه این سطر: ${faNumber(row.lineCostToman)} تومان", color = Color.White)
                    if (form.ingredients.size > 1) {
                        TextButton(onClick = {
                            form = form.copy(ingredients = form.ingredients.filterIndexed { i, _ -> i != index })
                        }) { Text("حذف این سطر", color = Color(0xFFFF8A80)) }
                    }
                }
                TextButton(onClick = {
                    form = form.copy(ingredients = form.ingredients + DwpIngredientRow())
                }) { Text("افزودن ماده اولیه", color = Color.White) }
                NumberField("ساعت کار", form.laborHours.toString()) {
                    form = form.copy(laborHours = it.toDoubleOrNull() ?: 0.0)
                }
                NumberField("دستمزد هر ساعت (تومان)", form.hourlyWageToman.toString()) {
                    form = form.copy(hourlyWageToman = it.toLongOrNull() ?: 0L)
                }
                NumberField("بسته‌بندی (تومان)", form.packagingToman.toString()) {
                    form = form.copy(packagingToman = it.toLongOrNull() ?: 0L)
                }
                NumberField("انرژی (تومان)", form.energyToman.toString()) {
                    form = form.copy(energyToman = it.toLongOrNull() ?: 0L)
                }
                NumberField("حمل (تومان)", form.transportToman.toString()) {
                    form = form.copy(transportToman = it.toLongOrNull() ?: 0L)
                }
                NumberField("ضایعات (درصد)", form.wastePercent.toString()) {
                    form = form.copy(wastePercent = it.toDoubleOrNull() ?: 0.0)
                }
                NumberField("هزینه‌های دیگر (تومان)", form.otherToman.toString()) {
                    form = form.copy(otherToman = it.toLongOrNull() ?: 0L)
                }
                NumberField("قیمت فروش فرضی هر واحد (تومان)", form.salePricePerUnitToman.toString()) {
                    form = form.copy(salePricePerUnitToman = it.toLongOrNull() ?: 0L)
                }
                if (form.missingFa.isNotEmpty()) {
                    Text("ناقص است: " + form.missingFa.joinToString("، "), color = Color(0xFFFFD54F))
                }
                TextButton(onClick = {
                    if (cooperation.state != DwpCooperationState.ACTIVE) {
                        notice = "اول همکاری آزمایشگاهی و دسترسی را فعال کنید."
                    } else if (!form.isReadyForReview) {
                        notice = "فرم هنوز ناقص است."
                    } else {
                        val result = transport.request("POST", DwpApiV1.MISSIONS, mission.idempotencyKey)
                        mission = mission.copy(state = DwpMissionState.READY, productNameFa = form.productNameFa)
                        showReport = true; notice = result.messageFa; persist()
                    }
                }) { Text("بررسی و مشاهده گزارش", color = Color.White) }
            }

            // وضعیت مأموریت و بازیابی پس از قطع ارتباط
            Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                Text("وضعیت مأموریت", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                Text("وضعیت: " + when (mission.state) {
                    DwpMissionState.DRAFT -> "پیش‌نویس"
                    DwpMissionState.READY -> "آماده در نمونه آزمایشگاهی"
                    DwpMissionState.DISCONNECTED -> "ارتباط قطع شد؛ پیش‌نویس روی گوشی مانده است"
                    DwpMissionState.RECOVERED -> "بازیابی شد؛ همان مأموریت، بدون اجرای دوباره"
                    DwpMissionState.COMPLETED_MOCK -> "نتیجه نمونه آماده است"
                    DwpMissionState.CANCELLED -> "لغو شده"
                }, color = Color.White)
                Row {
                    TextButton(onClick = { mission = mission.disconnect(); persist() }) {
                        Text("شبیه‌سازی قطع ارتباط", color = Color.White)
                    }
                    TextButton(onClick = {
                        mission = mission.recover()
                        notice = "مأموریت قبلی با همان شناسه بازیابی شد."; persist()
                    }) { Text("بازیابی مأموریت", color = Color.White) }
                    TextButton(onClick = {
                        mission = mission.copy(state = DwpMissionState.CANCELLED); showReport = false; persist()
                    }) { Text("لغو مأموریت", color = Color(0xFFFF8A80)) }
                }
            }

            if (showReport) {
                val preview = form.preview()
                Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                    Text("گزارش تصویری نتیجه الهام", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text("بهای تمام‌شده هر واحد: ${faNumber(preview.unitCostToman)} تومان",
                        color = Color(0xFF69F0AE), fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Text("هزینه کل: ${faNumber(preview.totalCostToman)} تومان", color = Color.White)
                    Text("قیمت فروش هر واحد: ${faNumber(preview.salePricePerUnitToman)} تومان", color = Color.White)
                    Text("سود هر واحد: ${faNumber(preview.profitPerUnitToman)} تومان", color = Color.White)
                    Text("حاشیه سود: ${"%.1f".format(preview.marginPercent)} درصد", color = Color.White)
                    Text("درصد سود روی هزینه: ${"%.1f".format(preview.markupPercent)} درصد", color = Color.White)
                    Spacer(Modifier.height(6.dp))
                    Text("توزیع هزینه‌ها", color = Color(0xFFB9C6FF), fontWeight = FontWeight.Bold)
                    CostBar("مواد اولیه", preview.materialsToman, preview.totalCostToman)
                    CostBar("دستمزد", preview.laborToman, preview.totalCostToman)
                    CostBar("بسته‌بندی و سربار", preview.overheadToman, preview.totalCostToman)
                    CostBar("ضایعات", preview.wasteToman, preview.totalCostToman)
                    preview.warningsFa.forEach { Text(it, color = Color(0xFFFFD54F)) }
                    Row {
                        TextButton(onClick = { showReport = false }) {
                            Text("اصلاح اطلاعات", color = Color.White)
                        }
                        TextButton(onClick = {
                            mission = mission.copy(state = DwpMissionState.COMPLETED_MOCK); persist()
                            notice = "مأموریت نمونه پایان یافت."
                        }) { Text("پایان مأموریت", color = Color.White) }
                    }
                }
            }
            // مرحله چهارم: اتصال واقعی آزمایشگاهی B2 دات — فقط Debug و محیط مجاز.
            // Mock برای آزمون مستقل بالا حفظ شده و شکست اتصال به آن برنمی‌گردد.
            if (BuildConfig.DEBUG) {
                var labBaseUrl by remember {
                    mutableStateOf(prefs.getString("lab_base_url", "http://127.0.0.1:8769")
                        ?: "http://127.0.0.1:8769")
                }
                var alternateScenario by remember { mutableStateOf(false) }
                val labJournal = remember { PrefsDwpLabJournal(context.applicationContext) }
                val labBusy = DwpLabUiSession.busy
                val labOutcome = DwpLabUiSession.outcome
                val pendingRead = runCatching { labJournal.load() }
                val pending = pendingRead.getOrNull()
                val blocked = pending != null || pendingRead.isFailure
                fun launchLab(recover: Boolean) {
                    if (DwpLabUiSession.busy) return
                    DwpLabUiSession.busy = true
                    DwpLabUiSession.outcome = null
                    val address = if (recover) pending?.baseUrl ?: labBaseUrl else labBaseUrl
                    val scenario = DwpLabScenario(variant = if (alternateScenario) 1 else 0)
                    val flow = DwpLabFlow(DwpLabTransport(DwpLabConfig(address)), labJournal)
                    prefs.edit().putString("lab_base_url", address).apply()
                    Thread {
                        val outcome = runCatching {
                            if (recover) flow.recoverPending() else flow.runFullFlow(scenario)
                        }.getOrElse {
                            DwpLabOutcome(false, "عملیات آزمایشگاهی متوقف شد؛ وضعیت ثبت را بررسی کنید.")
                        }
                        android.os.Handler(android.os.Looper.getMainLooper()).post {
                            DwpLabUiSession.outcome = outcome
                            DwpLabUiSession.busy = false
                        }
                    }.start()
                }
                Column(Modifier.fillMaxWidth().navaGlass().padding(14.dp)) {
                    Text("اتصال آزمایشگاهی B2 دات (فقط Debug)", color = Color.White,
                        fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    Text(
                        "سرویس B2 روی رایانه آزمایشگاه اجرا و با adb reverse به شبیه‌ساز وصل می‌شود. " +
                            "فقط داده ثابت مصنوعی ارسال می‌شود؛ فرم و عبارت جست‌وجوی شخصی شما ارسال نمی‌شوند.",
                        color = Color.White, fontSize = 13.sp
                    )
                    OutlinedTextField(labBaseUrl, { labBaseUrl = it }, enabled = !labBusy && !blocked,
                        label = { Text("نشانی پایه آزمایشگاهی") },
                        modifier = Modifier.fillMaxWidth())
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(alternateScenario, { alternateScenario = it }, enabled = !labBusy && !blocked)
                        Text("سناریوی مصنوعی دوم", color = Color.White)
                    }
                    TextButton(enabled = !labBusy && !blocked, onClick = { launchLab(false) }) {
                        Text(if (labBusy) "در حال اتصال به B2…" else "اجرای مأموریت نمونه روی B2",
                            color = Color.White)
                    }
                    if (blocked) {
                        Text("اجرای جدید تا تعیین تکلیف مأموریت قبلی مسدود است.", color = Color(0xFFFF8A80))
                        pending?.let {
                            Text("همکاری: " + (it.hireId ?: "نامشخص") +
                                " | مأموریت: " + (it.missionId ?: "نامشخص"), color = Color.White)
                            Text("کلید آخر: " + (it.lastKey ?: "نامشخص") +
                                " | کلید اجرا: " + (it.executeKey ?: "ارسال نشده"), color = Color.White)
                        }
                        TextButton(enabled = !labBusy && pending != null, onClick = { launchLab(true) }) {
                            Text("بررسی و بازیابی بدون اجرای مجدد", color = Color.White)
                        }
                    }
                    labOutcome?.let { outcome ->
                        if (outcome.ok) {
                            Text("بهای هر واحد از موتور دات: ${outcome.unitCost} تومان",
                                color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold)
                            Text("هزینه کل: ${outcome.totalCost} تومان", color = Color.White)
                            Text("سود هر واحد: ${outcome.profitPerUnit} تومان", color = Color.White)
                            outcome.marginPercent?.let {
                                Text("حاشیه سود: $it درصد", color = Color.White)
                            }
                            Text("رسید مأموریت تطبیق داده شد.", color = Color.White)
                            Text(
                                if (outcome.hireTerminated && outcome.permissionRevoked)
                                    "همکاری پایان یافت و مجوز لغو شد."
                                else "وضعیت پایان همکاری را در گزارش آزمون بررسی کنید.",
                                color = Color.White
                            )
                        } else {
                            Text(outcome.messageFa, color = Color(0xFFFF8A80))
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "صدا یا متن بدون مجوز به سرویس خارجی ارسال نمی‌شود؛ " +
                    "اتصال آزمایشگاهی فقط در نسخه Debug و محیط مجاز فعال است.",
                color = Color.White
            )
        }
    }
}

@Composable
private fun AccessRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Checkbox(checked = checked, onCheckedChange = onChange)
        Text(label, color = Color.White)
    }
}

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value, onValueChange = { onChange(it.filter { c -> c.isDigit() || c == '.' }) },
        label = { Text(label) }, modifier = Modifier.fillMaxWidth(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
    )
}

@Composable
private fun CostBar(label: String, amount: Long, total: Long) {
    val fraction = if (total > 0L) (amount.toFloat() / total.toFloat()).coerceIn(0f, 1f) else 0f
    Column {
        Text("$label: ${faNumber(amount)} تومان", color = Color.White, fontSize = 13.sp)
        Box(Modifier.fillMaxWidth().height(10.dp).background(Color(0xFF334155), CircleShape)) {
            Box(
                Modifier.fillMaxWidth(fraction).height(10.dp)
                    .background(Color(0xFF69F0AE), CircleShape)
            )
        }
    }
}
