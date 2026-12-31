package ir.baios.toolbox.repeatradar

import android.content.Intent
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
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
import ir.baios.toolbox.businesssearch.LocalBusinessSearchActivity
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.voice.SpeechCapture

/**
 * رادار خرید تکراری در اتاق زندگی شخصی؛ کاملاً محلی.
 * گرافیک، رنگ و آیکون‌های تصویب‌شده تغییر نکرده‌اند.
 */
class RepeatRadarActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent { GlassScreen { RepeatRadarScreen(onBack = { finish() }) } }
    }
}

@Composable
private fun RepeatRadarScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val today = remember { JalaliCalendar.today() }
    var state by remember { mutableStateOf(RepeatRadarModel.load(context)) }
    var name by remember { mutableStateOf("") }
    var quantity by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    var cycle by remember { mutableStateOf("") }
    var lead by remember { mutableStateOf("۲") }
    var category by remember { mutableStateOf(RepeatCategory.FOOD) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var selected by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var confirmShopping by remember { mutableStateOf(false) }
    var pendingDelete by remember { mutableStateOf<RepeatItem?>(null) }
    var confirmClearAll by remember { mutableStateOf(false) }
    var shopFor by remember { mutableStateOf<RepeatItem?>(null) }
    var listening by remember { mutableStateOf(false) }

    fun persist(next: RepeatState) {
        state = next
        RepeatRadarModel.save(context, next, today)
    }

    val speechCapture = remember {
        SpeechCapture(
            context = context,
            onResult = { heard ->
                listening = false
                val (parsedName, parsedCategory, parsedCycle) =
                    RepeatRadarModel.parseSpoken(heard)
                name = parsedName
                category = parsedCategory
                if (parsedCycle != null) cycle = parsedCycle.toString()
                feedback = "شنیدم: «$heard» — پیش از ثبت، نام و دوره را بررسی کن."
            },
            onStatus = { listening = true },
            onError = { message ->
                listening = false
                feedback = message
            }
        )
    }
    DisposableEffect(Unit) { onDispose { speechCapture.destroy() } }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier.fillMaxSize().safeDrawingPadding().verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("رادار خرید تکراری", fontSize = 23.sp,
                        fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "موعد خرید بعدی از فاصله خریدهای قبلی حدس زده می‌شود. " +
                            "همه‌چیز فقط روی همین گوشی است؛ خرید خودکار، اتصال بانکی " +
                            "و پیام تبلیغاتی وجود ندارد و سابقه‌ات به فروشگاه داده نمی‌شود.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            // نمای تقویمی چهارده روز آینده
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("تقویم موعدها — چهارده روز آینده", fontSize = 16.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary)
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (0 until 14).forEach { offset ->
                        val date = today.plusDays(offset)
                        val dueCount = state.items.count {
                            !it.muted && RepeatRadarModel.predict(it, today).nextDate == date
                        }
                        Column(
                            Modifier.weight(1f).clip(RoundedCornerShape(10.dp))
                                .background(
                                    if (dueCount > 0) Nava.PrimaryContainer.copy(alpha = 0.35f)
                                    else Nava.SurfaceContainer.copy(alpha = 0.45f)
                                )
                                .padding(vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(faNumber(date.day.toLong()), fontSize = 12.sp,
                                fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                            Text(if (dueCount > 0) "●".repeat(minOf(dueCount, 3)) else "·",
                                fontSize = 10.sp, color = Nava.Primary)
                        }
                    }
                }
                Text("نقطه یعنی موعد تخمینی خرید در آن روز شمسی است.",
                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
            }

            // ثبت کالا با متن یا گفتار
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("کالای تازه", fontSize = 17.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary)
                OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(),
                    label = { Text("نام کالا") }, singleLine = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(quantity, { quantity = it }, Modifier.weight(1f),
                        label = { Text("مقدار (مثلاً ۲ لیتر)") }, singleLine = true)
                    OutlinedTextField(price, { price = it }, Modifier.weight(1f),
                        label = { Text("قیمت اختیاری به تومان") }, singleLine = true)
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    RepeatCategory.entries.forEach { option ->
                        TextButton(onClick = { category = option }) {
                            Text(
                                (if (category == option) "✓ " else "") + option.titleFa,
                                fontSize = 12.sp,
                                color = if (category == option) Nava.PrimaryContainer
                                else Nava.Primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(cycle, { cycle = it }, Modifier.weight(1f),
                        label = { Text("مدت مصرف تقریبی (روز)") }, singleLine = true)
                    OutlinedTextField(lead, { lead = it }, Modifier.weight(1f),
                        label = { Text("یادآوری چند روز پیش از موعد") }, singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        if (listening) {
                            speechCapture.stop(); listening = false
                        } else {
                            listening = true
                            speechCapture.start("نام کالا و دوره مصرف را بگویید؛ مثلاً شیر هر هفت روز")
                        }
                    }) {
                        Text(if (listening) "■ توقف شنیدن" else "🎙 ثبت با گفتار",
                            color = Nava.Primary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = {
                        val cycleDays = RepeatRadarModel.parsePositiveInt(cycle)
                            ?: category.defaultCycleDays
                        val leadDays = RepeatRadarModel.parsePositiveInt(lead, 30) ?: 2
                        if (RepeatRadarModel.cleanName(name).isEmpty()) {
                            feedback = "نام کالا را بنویس یا با گفتار بگو."
                        } else {
                            val item = RepeatItem(
                                id = System.currentTimeMillis(),
                                name = name,
                                quantityLabel = quantity.trim().take(40),
                                category = category,
                                lastPurchase = today,
                                priceToman = RepeatRadarModel.parseAmount(price),
                                suggestedCycleDays = cycleDays,
                                reminderLeadDays = leadDays
                            )
                            val next = RepeatRadarModel.add(state, item)
                            if (next == null) {
                                feedback = "ثبت نشد؛ سقف ${RepeatRadarModel.MAX_ITEMS} کالا پر شده است."
                            } else {
                                persist(next)
                                name = ""; quantity = ""; price = ""; cycle = ""
                                feedback = "«${item.name.trim()}» روی همین گوشی ثبت شد؛ " +
                                    "موعد تخمینی ${RepeatRadarModel.predict(item, today).nextDate.formatLongFa()} است."
                            }
                        }
                    }) { Text("ثبت کالا", color = Nava.Primary, fontWeight = FontWeight.Bold) }
                }
            }

            // فهرست خرید مشترک
            val shopping = RepeatRadarModel.shoppingList(state)
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("فهرست خرید مشترک (${faNumber(shopping.size.toLong())})",
                    fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                if (shopping.isEmpty()) {
                    Text("از کارت‌های زیر انتخاب کن و با تأیید خودت به فهرست اضافه کن.",
                        fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                }
                shopping.forEach { item ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text("• ${item.name}" +
                            if (item.quantityLabel.isNotBlank()) " — ${item.quantityLabel}" else "",
                            fontSize = 14.sp, color = Nava.OnSurface,
                            modifier = Modifier.weight(1f))
                        TextButton(onClick = {
                            persist(RepeatRadarModel.removeFromShoppingList(state, item.id))
                        }) { Text("برداشتن", color = Nava.Primary) }
                    }
                }
                if (selected.isNotEmpty()) {
                    TextButton(onClick = { confirmShopping = true }) {
                        Text("افزودن ${faNumber(selected.size.toLong())} کالای انتخاب‌شده به فهرست",
                            color = Nava.Primary, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // کارت‌های هوشمند
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("کالاهای من (${faNumber(state.items.size.toLong())})",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                if (state.items.isEmpty()) {
                    Text("هنوز کالایی ثبت نشده است.", fontSize = 14.sp,
                        color = Nava.OnSurfaceVariant)
                }
                RepeatRadarModel.sortedItems(state, today).forEach { item ->
                    val prediction = RepeatRadarModel.predict(item, today)
                    Column(
                        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = item.id in selected,
                                onCheckedChange = { checked ->
                                    selected = if (checked) selected + item.id
                                    else selected - item.id
                                }
                            )
                            Column(Modifier.weight(1f)) {
                                Text(item.name +
                                    if (item.quantityLabel.isNotBlank()) " — ${item.quantityLabel}" else "",
                                    fontSize = 15.sp, fontWeight = FontWeight.Bold,
                                    color = Nava.OnSurface)
                                Text("${item.category.titleFa} • آخرین خرید ${item.lastPurchase.formatLongFa()}" +
                                    (item.priceToman?.let { " • ${faNumber(it)} تومان" } ?: ""),
                                    fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                            }
                            Text(prediction.status.titleFa, fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = when (prediction.status) {
                                    RepeatStatus.DUE -> Nava.PrimaryContainer
                                    RepeatStatus.RUNNING_LOW -> Nava.Primary
                                    else -> Nava.OnSurfaceVariant
                                })
                        }
                        // نوار باقی‌مانده تخمینی
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.weight(1f).height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Nava.SurfaceContainer)
                            ) {
                                Box(
                                    Modifier.fillMaxHeight()
                                        .fillMaxWidth(prediction.remainingPercentEstimate / 100f)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(Nava.Primary)
                                )
                            }
                            Spacer(Modifier.width(8.dp))
                            Text("باقی‌مانده تخمینی ${faNumber(prediction.remainingPercentEstimate.toLong())}٪",
                                fontSize = 12.sp, color = Nava.OnSurfaceVariant)
                        }
                        Text(
                            "موعد تخمینی ${prediction.nextDate.formatLongFa()} • " +
                                when {
                                    prediction.daysLeft > 0 ->
                                        "${faNumber(prediction.daysLeft)} روز مانده"
                                    prediction.daysLeft == 0L -> "امروز"
                                    else -> "${faNumber(-prediction.daysLeft)} روز گذشته"
                                } +
                                " • دوره ${faNumber(prediction.cycleDays.toLong())} روز " +
                                "(${prediction.sourceFa}) • ${prediction.confidence.titleFa}",
                            fontSize = 12.sp, color = Nava.OnSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = {
                                persist(RepeatRadarModel.markBought(state, item.id, today))
                                selected = selected - item.id
                                feedback = "خرید «${item.name}» امروز ثبت شد."
                            }) { Text("خریدم", color = Nava.Primary, fontWeight = FontWeight.Bold) }
                            TextButton(onClick = {
                                persist(RepeatRadarModel.stillAvailable(state, item.id, today))
                                feedback = "«${item.name}» سه روز آرام شد."
                            }) { Text("هنوز موجود", color = Nava.Primary) }
                            TextButton(onClick = {
                                persist(RepeatRadarModel.remindLater(state, item.id, today))
                                feedback = "یادآوری «${item.name}» به فردا افتاد."
                            }) { Text("بعداً یادآوری کن", color = Nava.Primary) }
                            TextButton(onClick = {
                                persist(RepeatRadarModel.setMuted(state, item.id, !item.muted))
                                feedback = if (item.muted) "یادآوری «${item.name}» برگشت."
                                else "دیگر برای «${item.name}» یادآوری نمی‌شود."
                            }) {
                                Text(if (item.muted) "یادآوری کن" else "دیگر یادآوری نکن",
                                    color = Nava.Primary)
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = { shopFor = item }) {
                                Text("فروشگاه نزدیک؟", color = Nava.Primary)
                            }
                            TextButton(onClick = {
                                val corrected = (prediction.cycleDays - 1).coerceAtLeast(1)
                                persist(RepeatRadarModel.correctCycle(state, item.id, corrected))
                                feedback = "دوره «${item.name}» دستی ${faNumber(corrected.toLong())} روز شد."
                            }) { Text("دوره −۱", color = Nava.Primary) }
                            TextButton(onClick = {
                                val corrected = (prediction.cycleDays + 1).coerceAtMost(365)
                                persist(RepeatRadarModel.correctCycle(state, item.id, corrected))
                                feedback = "دوره «${item.name}» دستی ${faNumber(corrected.toLong())} روز شد."
                            }) { Text("دوره +۱", color = Nava.Primary) }
                            if (item.manualCycleDays != null) {
                                TextButton(onClick = {
                                    persist(RepeatRadarModel.correctCycle(state, item.id, null))
                                    feedback = "«${item.name}» به دوره یادگرفته‌شده برگشت."
                                }) { Text("برگشت به یادگیری", color = Nava.Primary) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                            TextButton(onClick = {
                                persist(RepeatRadarModel.setLearning(
                                    state, item.id, !item.learningEnabled))
                                feedback = if (item.learningEnabled)
                                    "یادگیری «${item.name}» متوقف شد؛ سابقه تازه‌ای ساخته نمی‌شود."
                                else "یادگیری «${item.name}» دوباره روشن شد."
                            }) {
                                Text(if (item.learningEnabled) "توقف یادگیری" else "شروع یادگیری",
                                    color = Nava.Primary)
                            }
                            TextButton(onClick = {
                                persist(RepeatRadarModel.clearHistory(state, item.id))
                                feedback = "سابقه خرید «${item.name}» از همین گوشی پاک شد."
                            }) { Text("حذف سابقه", color = Nava.Primary) }
                            TextButton(onClick = { pendingDelete = item }) {
                                Text("حذف کالا", color = Nava.Primary)
                            }
                        }
                    }
                }
            }

            // اعلان‌ها: پیش‌فرض خاموش، قابل زمان‌بندی و لغو، با سقف تعداد
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("اعلان‌ها", fontSize = 16.sp,
                    fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(
                    if (state.settings.notificationsEnabled)
                        "روشن است: ساعت ${faNumber(state.settings.notificationHour.toLong())}، " +
                            "حداکثر ${faNumber(state.settings.maxNotificationsPerWeek.toLong())} اعلان در هفته، " +
                            "از یادآور اتاق شخصی همین گوشی."
                    else "خاموش است (پیش‌فرض). تا خودت روشن نکنی هیچ اعلانی ساخته نمی‌شود.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = {
                        val next = state.copy(settings = state.settings.copy(
                            notificationsEnabled = !state.settings.notificationsEnabled))
                        persist(next)
                        feedback = if (next.settings.notificationsEnabled)
                            "اعلان رادار روشن شد؛ اگر گوشی اجازه اعلان خواست، آن را بده."
                        else "اعلان رادار خاموش و یادآورهایش لغو شد."
                    }) {
                        Text(if (state.settings.notificationsEnabled) "خاموش‌کردن اعلان"
                        else "روشن‌کردن اعلان",
                            color = Nava.Primary, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = {
                        persist(state.copy(settings = state.settings.copy(
                            notificationHour = (state.settings.notificationHour + 1) % 24)))
                    }) { Text("ساعت +۱", color = Nava.Primary) }
                    TextButton(onClick = {
                        persist(state.copy(settings = state.settings.copy(
                            maxNotificationsPerWeek =
                            (state.settings.maxNotificationsPerWeek + 1).coerceAtMost(14))))
                    }) { Text("سقف هفته +۱", color = Nava.Primary) }
                    TextButton(onClick = {
                        persist(state.copy(settings = state.settings.copy(
                            maxNotificationsPerWeek =
                            (state.settings.maxNotificationsPerWeek - 1).coerceAtLeast(0))))
                    }) { Text("سقف هفته −۱", color = Nava.Primary) }
                }
                if (state.items.isNotEmpty()) {
                    TextButton(onClick = { confirmClearAll = true }) {
                        Text("حذف کامل همه سابقه‌ها و کالاها", color = Nava.Primary)
                    }
                }
            }

            feedback?.let {
                Text(it, fontSize = 13.sp, fontWeight = FontWeight.Bold,
                    color = Nava.PrimaryContainer)
            }
            Spacer(Modifier.height(8.dp))
        }
    }

    if (confirmShopping) {
        AlertDialog(
            onDismissRequest = { confirmShopping = false },
            title = { Text("افزودن به فهرست خرید؟") },
            text = { Text("${faNumber(selected.size.toLong())} کالا به فهرست خرید مشترک همین گوشی اضافه می‌شود؛ چیزی خریده یا ارسال نمی‌شود.") },
            confirmButton = {
                TextButton(onClick = {
                    persist(RepeatRadarModel.addToShoppingList(state, selected))
                    feedback = "به فهرست خرید مشترک اضافه شد."
                    selected = emptySet()
                    confirmShopping = false
                }) { Text("اضافه کن") }
            },
            dismissButton = {
                TextButton(onClick = { confirmShopping = false }) { Text("لغو") }
            }
        )
    }

    pendingDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("حذف کالا؟") },
            text = { Text("«${item.name}» و سابقه‌اش از همین گوشی حذف می‌شود.") },
            confirmButton = {
                TextButton(onClick = {
                    persist(RepeatRadarModel.remove(state, item.id))
                    selected = selected - item.id
                    feedback = "«${item.name}» حذف شد."
                    pendingDelete = null
                }) { Text("حذف کن") }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text("لغو") }
            }
        )
    }

    if (confirmClearAll) {
        AlertDialog(
            onDismissRequest = { confirmClearAll = false },
            title = { Text("حذف کامل سابقه‌ها؟") },
            text = { Text("همه کالاها و سابقه خریدشان از همین گوشی پاک می‌شود و برنمی‌گردد.") },
            confirmButton = {
                TextButton(onClick = {
                    persist(RepeatRadarModel.clearAll(state))
                    selected = emptySet()
                    feedback = "همه سابقه‌ها از همین گوشی پاک شد."
                    confirmClearAll = false
                }) { Text("پاک کن") }
            },
            dismissButton = {
                TextButton(onClick = { confirmClearAll = false }) { Text("لغو") }
            }
        )
    }

    shopFor?.let { item ->
        val suggestions = RepeatRadarModel.demoShopSuggestions(item.category)
        AlertDialog(
            onDismissRequest = { shopFor = null },
            title = { Text("فروشگاه نزدیک برای «${item.name}»") },
            text = {
                Text(
                    (if (suggestions.isEmpty())
                        "در داده نمایشی محلی فروشگاهی برای این دسته نیست."
                    else suggestions.joinToString("\n") { "• $it" }) +
                        "\n\nاین پیشنهاد فقط از داده نمایشی همین گوشی است؛ " +
                        "سابقه مصرف و اطلاعات شخصی تو به هیچ فروشگاهی داده نمی‌شود."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    shopFor = null
                    context.startActivity(
                        Intent(context, LocalBusinessSearchActivity::class.java))
                }) { Text("جست‌وجوی محلی") }
            },
            dismissButton = {
                TextButton(onClick = { shopFor = null }) { Text("بستن") }
            }
        )
    }
}

private fun faNumber(value: Long): String {
    val grouped = "%,d".format(value)
    return grouped.map { ch ->
        if (ch.isDigit()) '۰' + (ch - '0') else if (ch == ',') '٬' else ch
    }.joinToString("")
}
