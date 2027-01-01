package ir.baios.toolbox.modules

import ir.baios.toolbox.ui.AuroraPalette

import ir.baios.toolbox.AppVersion
import ir.baios.toolbox.nava.GlassScreen

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import ir.baios.toolbox.deals.NeedsActivity
import ir.baios.toolbox.reminders.RoomRemindersActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.slots.OpenSlotsTodayActivity
import ir.baios.toolbox.today.PlanMyDayActivity
import ir.baios.toolbox.voice.VoiceActivity
import ir.baios.toolbox.week.MyWeekActivity
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val DeepGreen = AuroraPalette.Ink
private val PanelGreen = AuroraPalette.ReadingPanel
private val Gold = AuroraPalette.Lime
private val Pearl = Color(0xFFF5EFE0)
private val Muted = AuroraPalette.Muted

/** «انتخاب بخش‌ها» — the modular choice page with the trust ledger.
 *  Every section starts off, each one switches separately, choices stay
 *  on this phone, and demo offers appear only for sections the user
 *  switched on, always with a clear «نمایشی» label. */
class ModulesActivity : ComponentActivity() {
    companion object {
        const val EXTRA_FOCUS_MODULE_ID = "ir.baios.toolbox.extra.FOCUS_MODULE_ID"
    }

    private fun openDepthRoute(route: ModuleDepthRoute, room: AppRoom) {
        val intent = when (route) {
            ModuleDepthRoute.PLAN_DAY -> Intent(this, PlanMyDayActivity::class.java)
            ModuleDepthRoute.MY_WEEK -> Intent(this, MyWeekActivity::class.java)
            ModuleDepthRoute.NEEDS -> Intent(this, NeedsActivity::class.java)
            ModuleDepthRoute.OPEN_SLOTS -> Intent(this, OpenSlotsTodayActivity::class.java)
            ModuleDepthRoute.VOICE -> Intent(this, VoiceActivity::class.java)
            ModuleDepthRoute.MODULES -> return
            ModuleDepthRoute.REMINDERS -> Intent(this, RoomRemindersActivity::class.java)
                .putExtra(RoomRemindersActivity.EXTRA_ROOM_ID, room.id)
        }
        startActivity(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val initialFocus = ModuleDepthCatalog.byId(intent?.getStringExtra(EXTRA_FOCUS_MODULE_ID))
        setContent {
            GlassScreen {
                ModulesScreen(
                    initialSoonModule = initialFocus?.takeIf { it.route == null },
                    onBack = { finish() }
                )
            }
        }
    }

    @OptIn(ExperimentalLayoutApi::class)
    @Composable
    private fun ModulesScreen(
        initialSoonModule: ModuleDepthEntry? = null,
        onBack: () -> Unit
    ) {
        var enabled by remember { mutableStateOf(ModuleStore.enabled(this)) }
        var ledger by remember { mutableStateOf(ModuleStore.ledger(this)) }
        var confirmClear by remember { mutableStateOf(false) }
        var savedProfile by remember { mutableStateOf(ModuleStore.profile(this)) }
        var draftArea by remember { mutableStateOf(savedProfile.area) }
        var draftInterests by remember { mutableStateOf(savedProfile.interests) }
        var shopRequest by remember { mutableStateOf(ModuleStore.shopRequest(this)) }
        var pendingOffer by remember { mutableStateOf<DemoOffer?>(null) }
        var shareConsent by remember { mutableStateOf(false) }
        var confirmDeleteAll by remember { mutableStateOf(false) }
        var statusText by remember { mutableStateOf("") }
        // First-use journey (Dat): 0 = closed, 1..3 = steps, 4 = done.
        var journeyStep by remember { mutableStateOf(0) }
        var offerActions by remember { mutableStateOf(ModuleStore.offerActions(this)) }
        var depthRoom by remember { mutableStateOf(AppRoom.LIFE) }
        var soonDialogModule by remember { mutableStateOf(initialSoonModule) }
        val dateFormat = remember {
            SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.US)
        }

        Column(
            Modifier
                .fillMaxSize()
                .background(Color.Transparent)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    "🧩 انتخاب بخش‌ها",
                    color = Pearl,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(onClick = onBack) {
                    Text("بازگشت", color = Gold)
                }
            }
            Text(
                AppVersion.label(this@ModulesActivity),
                color = Gold,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "خودت انتخاب می‌کنی کدام بخش فعال باشد. هیچ بخشی از پیش روشن نیست " +
                    "و پیام فقط از بخشی می‌آید که خودت روشن کرده‌ای. " +
                    "انتخاب‌ها فقط روی همین گوشی می‌مانند.",
                color = Muted,
                fontSize = 15.sp,
            )

            // First-use journey: three skippable steps, then the first
            // matching demo offer or the public list, with the privacy
            // boundary stated plainly. Nothing is on by default.
            if (journeyStep == 0) {
                OutlinedButton(
                    onClick = { journeyStep = 1 },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("✦ سفر اولین استفاده؛ سه گام کوتاه", color = Gold)
                }
            } else if (journeyStep in 1..3) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Gold, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "گام $journeyStep از ۳ — " + when (journeyStep) {
                            1 -> "کدام محله را دوست داری؟ (اختیاری)"
                            2 -> "به چه چیزهایی علاقه داری؟ (اختیاری)"
                            else -> "فقط بخش‌هایی را روشن کن که می‌خواهی"
                        },
                        color = Pearl, fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    when (journeyStep) {
                        1 -> {
                            Text(
                                "نه آدرس دقیق می‌خواهیم، نه مکان گوشی. " +
                                    "محله‌های نمونه ساختگی‌اند.",
                                color = Muted, fontSize = 14.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (area in ConsentCatalog.areas) {
                                    FilterChip(
                                        selected = draftArea == area,
                                        onClick = { draftArea = area },
                                        label = { Text("$area (ساختگی)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = DeepGreen,
                                            labelColor = Pearl,
                                        ),
                                    )
                                }
                            }
                        }
                        2 -> {
                            Text(
                                "هرچند مورد خواستی انتخاب کن؛ علاقه‌ها فقط " +
                                    "برای پیشنهادهای داخل بایوس‌اند.",
                                color = Muted, fontSize = 14.sp,
                            )
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                for (interest in ConsentCatalog.interests) {
                                    FilterChip(
                                        selected = interest in draftInterests,
                                        onClick = {
                                            draftInterests =
                                                if (interest in draftInterests) {
                                                    draftInterests - interest
                                                } else {
                                                    draftInterests + interest
                                                }
                                        },
                                        label = { Text(interest) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = Gold,
                                            selectedLabelColor = DeepGreen,
                                            labelColor = Pearl,
                                        ),
                                    )
                                }
                            }
                        }
                        else -> {
                            Text(
                                "چهار کلید مستقل؛ با تأیید فقط پیشنهادهای " +
                                    "انتخابی در بایوس فعال می‌شوند، داده‌ای به " +
                                    "مغازه نمی‌رسد و اعلان گوشی فعال نمی‌شود.",
                                color = Muted, fontSize = 14.sp,
                            )
                            for (key in ConsentCatalog.fourKeys) {
                                val module = ModuleCatalog.byId(key) ?: continue
                                Row(
                                    Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        module.title, color = Pearl,
                                        fontSize = 16.sp,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Switch(
                                        checked = key in enabled,
                                        onCheckedChange = { checked ->
                                            enabled = ModuleStore.setEnabled(
                                                this@ModulesActivity, key, checked
                                            )
                                            ledger = ModuleStore.ledger(
                                                this@ModulesActivity
                                            )
                                        },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = DeepGreen,
                                            checkedTrackColor = Gold,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                    Button(
                        onClick = {
                            if (journeyStep < 3) {
                                journeyStep += 1
                            } else {
                                val profile = ConsentProfile(draftArea, draftInterests)
                                ModuleStore.saveProfile(this@ModulesActivity, profile)
                                savedProfile = profile
                                ledger = ModuleStore.ledger(this@ModulesActivity)
                                journeyStep = 4
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            if (journeyStep < 3) "ثبت انتخاب و ادامه"
                            else "ثبت انتخاب و دیدن اولین پیشنهاد",
                            color = DeepGreen,
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            when (journeyStep) {
                                1 -> draftArea = ""
                                2 -> draftInterests = emptySet()
                            }
                            if (journeyStep < 3) {
                                journeyStep += 1
                            } else {
                                val profile = ConsentProfile(draftArea, draftInterests)
                                ModuleStore.saveProfile(this@ModulesActivity, profile)
                                savedProfile = profile
                                ledger = ModuleStore.ledger(this@ModulesActivity)
                                journeyStep = 4
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("رد این گام", color = Gold)
                    }
                    if (journeyStep > 1) {
                        OutlinedButton(
                            onClick = { journeyStep -= 1 },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("گام قبل", color = Gold)
                        }
                    }
                    OutlinedButton(
                        onClick = { journeyStep = 0 },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("بستن سفر", color = Gold)
                    }
                }
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Gold, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        "✦ اولین ارزش تو",
                        color = Pearl, fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    val firstOffers = DemoOffers.matching(enabled, savedProfile)
                    if (firstOffers.isNotEmpty()) {
                        Text(
                            "اولین پیشنهاد مرتبط تو: " + firstOffers.first().label(),
                            color = Pearl, fontSize = 15.sp,
                        )
                    } else {
                        Text(
                            "هنوز پیشنهاد مرتبطی فعال نیست؛ این فهرست عمومی " +
                                "نمایشی است و هر وقت بخشی را روشن کنی، " +
                                "پیشنهاد همان بخش می‌آید:",
                            color = Muted, fontSize = 14.sp,
                        )
                        for (offer in DemoOffers.all) {
                            Text("• " + offer.label(), color = Pearl, fontSize = 14.sp)
                        }
                    }
                    Text(
                        "🔐 مغازه از این سفر هیچ داده‌ای از تو دریافت نمی‌کند؛ " +
                            "فقط اطلاعات عمومی مغازه خودش را می‌بیند. محله، " +
                            "علاقه‌ها، کلیدهای روشن، شماره تماس، نشانی، " +
                            "سابقه و DNA تو را نمی‌بیند. اشتراک اطلاعات در " +
                            "آینده فقط با اجازه جداگانه و روشن توست.",
                        color = Muted, fontSize = 14.sp,
                    )
                    OutlinedButton(
                        onClick = { journeyStep = 0 },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("تمام؛ انتخاب‌ها پایین صفحه قابل ویرایش و حذف‌اند", color = Gold)
                    }
                }
            }

            // Consent and interests (Dat template, unified): optional
            // neighbourhood and interests, saved only on this phone.
            Text(
                "📍 محله دلخواه (اختیاری)",
                color = Pearl, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "برای پیشنهادهای نزدیک؛ بدون نشانی و بدون موقعیت دقیق. " +
                    "محله‌های این نمونه ساختگی‌اند.",
                color = Muted, fontSize = 14.sp,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = draftArea.isEmpty(),
                    onClick = { draftArea = "" },
                    label = { Text("انتخاب نمی‌کنم") },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = Gold,
                        selectedLabelColor = DeepGreen,
                        labelColor = Pearl,
                    ),
                )
                for (area in ConsentCatalog.areas) {
                    FilterChip(
                        selected = draftArea == area,
                        onClick = { draftArea = area },
                        label = { Text("$area (ساختگی)") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold,
                            selectedLabelColor = DeepGreen,
                            labelColor = Pearl,
                        ),
                    )
                }
            }
            Text(
                "💛 علاقه‌مندی‌ها (اختیاری)",
                color = Pearl, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "می‌توانی هیچ موردی را انتخاب نکنی. علاقه‌ها فقط روی گوشی " +
                    "می‌مانند و به هیچ مغازه‌ای نمی‌رسند.",
                color = Muted, fontSize = 14.sp,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                for (interest in ConsentCatalog.interests) {
                    FilterChip(
                        selected = interest in draftInterests,
                        onClick = {
                            draftInterests = if (interest in draftInterests) {
                                draftInterests - interest
                            } else {
                                draftInterests + interest
                            }
                        },
                        label = { Text(interest) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold,
                            selectedLabelColor = DeepGreen,
                            labelColor = Pearl,
                        ),
                    )
                }
            }
            val draftProfile = ConsentProfile(draftArea, draftInterests)
            if (draftProfile != savedProfile) {
                Button(
                    onClick = {
                        ModuleStore.saveProfile(this@ModulesActivity, draftProfile)
                        savedProfile = draftProfile
                        ledger = ModuleStore.ledger(this@ModulesActivity)
                        statusText = "انتخاب‌ها ذخیره شد؛ هیچ داده‌ای به مغازه ارسال نشد."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ذخیره محله و علاقه‌مندی‌ها", color = DeepGreen)
                }
                OutlinedButton(
                    onClick = {
                        draftArea = savedProfile.area
                        draftInterests = savedProfile.interests
                        statusText = "تغییرات ذخیره نشد."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("انصراف از ویرایش", color = Gold)
                }
            }
            Text(
                "انتخاب‌های ذخیره‌شده تو: محله " +
                    (savedProfile.area.ifEmpty { "انتخاب نشده" }) +
                    "؛ علاقه‌ها " +
                    (savedProfile.interests.joinToString("، ")
                        .ifEmpty { "انتخاب نشده" }) +
                    "؛ بخش‌های روشن " +
                    (ModuleSelection.enabledModules(enabled)
                        .joinToString("، ") { it.title }
                        .ifEmpty { "هیچ‌کدام" }) + ".",
                color = Pearl, fontSize = 14.sp,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(PanelGreen, RoundedCornerShape(12.dp))
                    .padding(12.dp),
            )
            if (statusText.isNotEmpty()) {
                Text(statusText, color = Gold, fontSize = 14.sp)
            }
            Text(
                "🔑 چهار کلید اصلی رضایت و دو بخش دیگر",
                color = Pearl, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "تخفیف، خبر، حراج و خرید گروهی چهار کلید مستقل‌اند؛ " +
                    "اعلام نیاز و آموزش هم جدا روشن و خاموش می‌شوند.",
                color = Muted, fontSize = 14.sp,
            )

            for (module in ModuleCatalog.modules) {
                val on = module.id in enabled
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(PanelGreen, RoundedCornerShape(16.dp))
                        .border(
                            1.dp,
                            if (on) Gold else Color.Transparent,
                            RoundedCornerShape(16.dp),
                        )
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            module.title,
                            color = Pearl,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(module.description, color = Muted, fontSize = 14.sp)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            if (on) "روشن است؛ پیام این بخش می‌تواند بیاید."
                            else "خاموش است؛ هیچ پیامی از این بخش نمی‌آید.",
                            color = if (on) Gold else Muted,
                            fontSize = 13.sp,
                        )
                    }
                    Switch(
                        checked = on,
                        onCheckedChange = { checked ->
                            enabled = ModuleStore.setEnabled(this@ModulesActivity, module.id, checked)
                            ledger = ModuleStore.ledger(this@ModulesActivity)
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepGreen,
                            checkedTrackColor = Gold,
                        ),
                    )
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "پیشنهادهای نمایشی بخش‌های فعال",
                color = Pearl,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            val offers = offerActions.visible(DemoOffers.matching(enabled, savedProfile))
            if (offers.isEmpty()) {
                Text(
                    "پیشنهاد نمایشی مرتبطی نیست. بخشی را روشن کن یا محله و " +
                        "علاقه‌مندی‌ها را تغییر بده؛ تطبیق فقط روی همین گوشی انجام می‌شود.",
                    color = Muted,
                    fontSize = 15.sp,
                )
            } else {
                for (offer in offers) {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .background(PanelGreen, RoundedCornerShape(12.dp))
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text("• " + offer.label(), color = Pearl, fontSize = 15.sp)
                        if (offer.isAd) {
                            Text("🏷 تبلیغ", color = Gold, fontSize = 13.sp)
                        }
                        if (offer.originalPrice.isNotEmpty()) {
                            Text(
                                "قیمت اصلی: " + offer.originalPrice +
                                    " ← قیمت نهایی: " + offer.finalPrice,
                                color = Pearl, fontSize = 14.sp,
                            )
                        }
                        if (offer.deadline.isNotEmpty()) {
                            Text("مهلت: " + offer.deadline, color = Muted, fontSize = 13.sp)
                        }
                        if (offer.capacity.isNotEmpty()) {
                            Text(offer.capacity, color = Muted, fontSize = 13.sp)
                        }
                        if (offer.conditions.isNotEmpty()) {
                            Text(offer.conditions, color = Muted, fontSize = 13.sp)
                        }
                        Text(
                            "چرا این را می‌بینم؟ " + offer.reasonShown(savedProfile),
                            color = Muted, fontSize = 13.sp,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                offerActions = offerActions.toggledSaved(offer.id)
                                ModuleStore.saveOfferActions(
                                    this@ModulesActivity, offerActions
                                )
                                statusText = if (offer.id in offerActions.saved) {
                                    "پیشنهاد روی گوشی ذخیره شد."
                                } else {
                                    "از ذخیره‌شده‌ها برداشته شد."
                                }
                            }) {
                                Text(
                                    if (offer.id in offerActions.saved) {
                                        "ذخیره‌شده ✓"
                                    } else {
                                        "ذخیره"
                                    },
                                    color = Gold,
                                )
                            }
                            OutlinedButton(onClick = {
                                offerActions = offerActions.rejectedOffer(offer.id)
                                ModuleStore.saveOfferActions(
                                    this@ModulesActivity, offerActions
                                )
                                statusText = "کارت رد شد؛ بازگرداندنش پایین همین بخش است."
                            }) {
                                Text("رد", color = Gold)
                            }
                            OutlinedButton(onClick = {
                                offerActions = offerActions.seeLess(offer.moduleId)
                                ModuleStore.saveOfferActions(
                                    this@ModulesActivity, offerActions
                                )
                                statusText = "از این بخش کمتر می‌بینی؛ لغوش پایین همین بخش است."
                            }) {
                                Text("کمتر ببینم", color = Gold)
                            }
                        }
                        OutlinedButton(onClick = {
                            pendingOffer = offer
                            shareConsent = false
                            statusText = "پیش‌نمایش درخواست؛ هنوز هیچ داده‌ای ارسال نشده است."
                        }) {
                            Text("بررسی درخواست جزئیات", color = Gold)
                        }
                    }
                }
                Text(
                    "این‌ها فقط نمونه نمایشی‌اند و پیشنهاد واقعی نیستند. " +
                        "مغازه نمی‌داند چرا این پیشنهاد را دیده‌ای.",
                    color = Gold,
                    fontSize = 13.sp,
                )
            }
            if (offerActions.saved.isNotEmpty()) {
                Text(
                    "ذخیره‌شده‌ها: " + DemoOffers.all
                        .filter { it.id in offerActions.saved }
                        .joinToString("، ") { it.title },
                    color = Pearl, fontSize = 14.sp,
                )
            }
            if (offerActions.rejected.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        offerActions = offerActions.undoReject()
                        ModuleStore.saveOfferActions(this@ModulesActivity, offerActions)
                        statusText = "آخرین رد بازگردانده شد."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("بازگرداندن آخرین رد", color = Gold)
                }
            }
            if (offerActions.seeLessModules.isNotEmpty()) {
                OutlinedButton(
                    onClick = {
                        offerActions = offerActions.cancelSeeLess()
                        ModuleStore.saveOfferActions(this@ModulesActivity, offerActions)
                        statusText = "انتخاب «کمتر ببینم» لغو شد."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("لغو انتخاب «کمتر ببینم»", color = Gold)
                }
            }
            val pending = pendingOffer
            if (pending != null) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .border(1.dp, Gold, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        "اجازه جداگانه برای همین درخواست",
                        color = Pearl, fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        "فقط اگر تأیید کنی، همین متن به " + pending.shopName +
                            " می‌رسد (شبیه‌سازی؛ ارسال واقعی نیست):",
                        color = Muted, fontSize = 14.sp,
                    )
                    Text(
                        ShopRequest(pending.id, pending.shopName).shopPayload(),
                        color = Pearl, fontSize = 14.sp,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = shareConsent,
                            onCheckedChange = { shareConsent = it },
                            colors = CheckboxDefaults.colors(checkedColor = Gold),
                        )
                        Text(
                            "موافقم فقط شناسه این پیشنهاد و پیام درخواست به مغازه نام‌برده برسد.",
                            color = Pearl, fontSize = 14.sp,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Button(
                        onClick = {
                            val request = ShopRequest(pending.id, pending.shopName)
                            ModuleStore.saveShopRequest(this@ModulesActivity, request)
                            shopRequest = request
                            ledger = ModuleStore.ledger(this@ModulesActivity)
                            pendingOffer = null
                            shareConsent = false
                            statusText = "فقط درخواست مشخص‌شده شبیه‌سازی شد؛ ارسال واقعی انجام نشد."
                        },
                        enabled = shareConsent,
                        colors = ButtonDefaults.buttonColors(containerColor = Gold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("تأیید ارسال آزمایشی", color = DeepGreen)
                    }
                    OutlinedButton(
                        onClick = {
                            pendingOffer = null
                            shareConsent = false
                            statusText = "درخواست ارسال نشد."
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("انصراف", color = Gold)
                    }
                }
            }

            // Message and silence rule: demo numbers, owner approval
            // is still needed before any pilot.
            Text(
                "🔕 قانون پیام و سکوت (نمایشی)",
                color = Pearl, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            )
            Text(
                "این عددها پیشنهادی‌اند و پیش از پایلوت به تأیید مالک " +
                    "نیاز دارند؛ الان فقط قانون نمایشی‌اند و پیام واقعی " +
                    "در کار نیست.",
                color = Gold, fontSize = 14.sp,
            )
            for (line in MessageSilenceRule.demoLines) {
                Text("• $line", color = Pearl, fontSize = 14.sp)
            }
            Button(
                onClick = {
                    enabled = ModuleStore.switchAllOff(this@ModulesActivity)
                    ledger = ModuleStore.ledger(this@ModulesActivity)
                    statusText = "همه بخش‌ها خاموش شد و در دفتر اعتماد ثبت شد."
                },
                colors = ButtonDefaults.buttonColors(containerColor = Gold),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("خاموشی همه با یک لمس", color = DeepGreen)
            }

            // Exactly what a shop sees and never sees.
            Text(
                "🔐 مغازه چه می‌بیند و چه نمی‌بیند؟",
                color = Pearl, fontSize = 19.sp, fontWeight = FontWeight.Bold,
            )
            val activeRequest = shopRequest
            if (activeRequest == null) {
                Text(
                    "مغازه الان هیچ اطلاعاتی از تو نمی‌بیند.",
                    color = Pearl, fontSize = 15.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelGreen, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                )
            } else {
                Text(
                    "مغازه فقط این را می‌بیند: " + activeRequest.shopPayload() +
                        " (گیرنده: " + activeRequest.shopName + ")",
                    color = Pearl, fontSize = 15.sp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(PanelGreen, RoundedCornerShape(12.dp))
                        .padding(12.dp),
                )
                OutlinedButton(
                    onClick = {
                        ModuleStore.saveShopRequest(this@ModulesActivity, null)
                        shopRequest = null
                        ledger = ModuleStore.ledger(this@ModulesActivity)
                        statusText = "اجازه لغو و درخواست فعال نمونه حذف شد."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("لغو اجازه و حذف درخواست فعال", color = Gold)
                }
            }
            Text(
                "گزارش مغازه فقط آمار تجمیعی دوره بسته است؛ ذخیره، رد و " +
                    "«کمتر ببینم» تو فقط روی گوشی می‌ماند و به مغازه نمی‌رسد.",
                color = Muted, fontSize = 14.sp,
            )
            Text("مغازه این‌ها را هرگز نمی‌بیند:", color = Muted, fontSize = 14.sp)
            for (item in ConsentText.shopNeverSees) {
                Text("• $item", color = Pearl, fontSize = 14.sp)
            }
            if (confirmDeleteAll) {
                Button(
                    onClick = {
                        ModuleStore.deleteAllChoices(this@ModulesActivity)
                        enabled = emptySet()
                        savedProfile = ConsentProfile()
                        draftArea = ""
                        draftInterests = emptySet()
                        shopRequest = null
                        offerActions = OfferActions()
                        pendingOffer = null
                        shareConsent = false
                        ledger = ModuleStore.ledger(this@ModulesActivity)
                        confirmDeleteAll = false
                        statusText = "همه انتخاب‌ها و اجازه‌های فعال حذف شدند."
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Gold),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("مطمئنم؛ همه انتخاب‌ها حذف شود", color = DeepGreen)
                }
                OutlinedButton(
                    onClick = { confirmDeleteAll = false },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("نه، نگهش دار", color = Gold)
                }
            } else {
                OutlinedButton(
                    onClick = { confirmDeleteAll = true },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("حذف همه انتخاب‌ها", color = Gold)
                }
            }

            Spacer(Modifier.height(4.dp))
            Text(
                "📒 دفتر اعتماد",
                color = Pearl,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "هر بار که بخشی را روشن یا خاموش کنی، این‌جا با تاریخ و ساعت ثبت می‌شود " +
                    "تا همیشه بدانی چه اجازه‌ای داده‌ای.",
                color = Muted,
                fontSize = 14.sp,
            )
            if (ledger.isEmpty()) {
                Text("دفتر اعتماد هنوز خالی است.", color = Muted, fontSize = 15.sp)
            } else {
                for (entry in ledger) {
                    Text(
                        "• " + entry.label(dateFormat.format(Date(entry.atMillis))),
                        color = Pearl,
                        fontSize = 14.sp,
                    )
                }
                if (confirmClear) {
                    Button(
                        onClick = {
                            ModuleStore.clearLedger(this@ModulesActivity)
                            ledger = emptyList()
                            confirmClear = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Gold),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("مطمئنم؛ دفتر اعتماد پاک شود", color = DeepGreen)
                    }
                    OutlinedButton(
                        onClick = { confirmClear = false },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("نه، نگهش دار", color = Gold)
                    }
                } else {
                    OutlinedButton(
                        onClick = { confirmClear = true },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("پاک کردن دفتر اعتماد", color = Gold)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                "🧭 عمق واقعی ماژول‌ها (۸ ماژول اصلی)",
                color = Pearl,
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
            )
            Text(
                "وضعیت واقعی هر ماژول بدون عدد یا نتیجه ساختگی؛ هیچ پیام، تماس، پرداخت، اتصال به مغازه یا ارسال به سروری فعال نیست. انتخاب بخش‌های بالا جداگانه و بدون پیش‌فعال‌سازی می‌ماند.",
                color = Muted,
                fontSize = 14.sp,
            )
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                for (room in AppRoom.entries) {
                    FilterChip(
                        selected = depthRoom == room,
                        onClick = { depthRoom = room },
                        label = {
                            Text(if (room == AppRoom.LIFE) "فضای شخصی" else "فضای کسب‌وکار")
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Gold,
                            selectedLabelColor = DeepGreen,
                            labelColor = Pearl,
                        ),
                    )
                }
            }
            for (entry in ModuleDepthCatalog.entries) {
                val badgeColor = when (entry.status) {
                    ModuleDepthStatus.BUILT -> Gold
                    ModuleDepthStatus.PARTIAL -> AuroraPalette.PaleLime
                    ModuleDepthStatus.SOON -> Color.White.copy(alpha = 0.22f)
                }
                val badgeTextColor = if (entry.status == ModuleDepthStatus.SOON) Pearl else DeepGreen
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(PanelGreen, RoundedCornerShape(16.dp))
                        .border(1.dp, AuroraPalette.Rim, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            entry.titleFa,
                            color = Pearl,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f),
                        )
                        Text(
                            entry.status.labelFa,
                            color = badgeTextColor,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier
                                .background(badgeColor, RoundedCornerShape(99.dp))
                                .padding(horizontal = 10.dp, vertical = 3.dp),
                        )
                    }
                    Text(
                        "مسیر واقعی: ${entry.routeLabelFa} · ${ModuleDepthCatalog.roomScopeLabelFa(entry, depthRoom)}",
                        color = Gold,
                        fontSize = 12.sp,
                    )
                    Text(entry.honestNoteFa, color = Muted, fontSize = 13.sp)
                    if (entry.route == ModuleDepthRoute.MODULES) {
                        Text(
                            "همین صفحه فعال است؛ کلیدهای مستقل بالا بدون پیش‌فعال‌سازی هستند.",
                            color = Pearl,
                            fontSize = 12.sp,
                        )
                    } else if (entry.route != null) {
                        OutlinedButton(
                            onClick = { openDepthRoute(entry.route, depthRoom) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("باز کردن ${entry.routeLabelFa}", color = Gold)
                        }
                    } else {
                        OutlinedButton(
                            onClick = { soonDialogModule = entry },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("مشاهده وضعیت صادقانه «به‌زودی»", color = Gold)
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        soonDialogModule?.let { soon ->
            AlertDialog(
                onDismissRequest = { soonDialogModule = null },
                title = { Text(soon.titleFa) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("وضعیت: ${soon.status.labelFa}", fontWeight = FontWeight.Bold)
                        Text("مسیر: ${soon.routeLabelFa}")
                        Text(soon.honestNoteFa)
                    }
                },
                confirmButton = {
                    TextButton(onClick = { soonDialogModule = null }) {
                        Text("باشه")
                    }
                },
            )
        }
    }
}
