package ir.baios.toolbox.settings

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.notifications.NotificationCenterActivity
import ir.baios.toolbox.profile.LocalProfileActivity
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.ui.AuroraAppearance
import ir.baios.toolbox.voice.SpeechEngineSelection

/** Local settings & persistent night mode screen. No server, SMS, call, or payment. */
class AppSettingsActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        val roomState = LocalRoomStateStore.load(this)
        val initialRoom = AppRoom.fromId(intent.getStringExtra(EXTRA_ROOM_ID) ?: roomState.activeRoom.id)
            .let { if (it == AppRoom.BUSINESS && !roomState.businessActivated) AppRoom.LIFE else it }
        setContent {
            GlassScreen {
                AppSettingsScreen(
                    initialRoom = initialRoom,
                    businessActivated = roomState.businessActivated,
                    onBack = { finish() },
                    onOpenProfile = { room ->
                        startActivity(
                            Intent(this, LocalProfileActivity::class.java)
                                .putExtra(LocalProfileActivity.EXTRA_ROOM_ID, room.id)
                        )
                    },
                    onOpenNotifications = { room ->
                        startActivity(
                            Intent(this, NotificationCenterActivity::class.java)
                                .putExtra(NotificationCenterActivity.EXTRA_ROOM_ID, room.id)
                        )
                    },
                    onOpenAccessibility = { startActivity(Intent(this, ir.baios.toolbox.accessibility.AccessibilityActivity::class.java)) },
                    onOpenTinyAsr = { startActivity(Intent(this, ir.baios.toolbox.tinyasr.TinyAsrActivity::class.java)) },
                    onOpenOnboarding = { startActivity(Intent(this, ir.baios.toolbox.onboarding.OnboardingTourActivity::class.java)) },
                    onOpenFeedback = { startActivity(Intent(this, ir.baios.toolbox.feedback.FeedbackActivity::class.java)) },
                    onOpenAbout = { startActivity(Intent(this, ir.baios.toolbox.about.AboutAppActivity::class.java)) },
                    onOpenAdminCenter = { startActivity(Intent(this, ir.baios.toolbox.admin.AdminCenterActivity::class.java)) },
                    onOpenBackup = { room ->
                        startActivity(
                            Intent(this, ir.baios.toolbox.backup.LocalBackupActivity::class.java)
                                .putExtra(ir.baios.toolbox.backup.LocalBackupActivity.EXTRA_ROOM_ID, room.id)
                        )
                    }
                )
            }
        }
    }

    companion object {
        const val EXTRA_ROOM_ID = "ir.baios.toolbox.extra.SETTINGS_ROOM_ID"
    }
}

@Composable
private fun AppSettingsScreen(
    initialRoom: AppRoom,
    businessActivated: Boolean,
    onBack: () -> Unit,
    onOpenProfile: (AppRoom) -> Unit,
    onOpenNotifications: (AppRoom) -> Unit,
    onOpenAccessibility: () -> Unit,
    onOpenTinyAsr: () -> Unit,
    onOpenOnboarding: () -> Unit,
    onOpenFeedback: () -> Unit,
    onOpenAbout: () -> Unit,
    onOpenAdminCenter: () -> Unit,
    onOpenBackup: (AppRoom) -> Unit
) {
    val context = LocalContext.current
    val store = remember(context) { RoomSettingsStore.fromContext(context) }
    val night by AuroraAppearance.observeNight()
    var activeRoom by remember { mutableStateOf(initialRoom) }
    var settings by remember(activeRoom) { mutableStateOf(store.load(activeRoom)) }
    var feedback by remember { mutableStateOf<String?>(null) }
    var speechOptions by remember(context) {
        mutableStateOf(SpeechEngineSelection.options(context))
    }
    var selectedSpeechEngine by remember(context) {
        mutableStateOf(SpeechEngineSelection.selected(context, speechOptions))
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Column(
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("تنظیمات و حالت شب", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
                    Text(
                        "همه تنظیمات فقط روی گوشی ذخیره می‌شوند و با قالب فعلی برنامه هماهنگ هستند.",
                        fontSize = 13.sp,
                        color = Nava.OnSurfaceVariant
                    )
                }
                TextButton(onClick = onBack) { Text("بازگشت", color = Nava.Primary) }
            }

            // Global persistent night mode card (shared with AuroraGlassMenu).
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("ظاهر برنامه", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                SettingsToggleRow(
                    title = "حالت شب ماندگار",
                    subtitle = if (night) "روشن — پس‌زمینه آرام‌تر در همه صفحه‌ها ذخیره شده است"
                    else "خاموش — نمای پیش‌فرض قالب شیشه‌ای در همه صفحه‌ها",
                    checked = night,
                    onCheckedChange = { enabled ->
                        AuroraAppearance.setNight(context, enabled)
                        feedback = if (enabled) "حالت شب روشن و روی گوشی ذخیره شد."
                        else "حالت شب خاموش و روی گوشی ذخیره شد."
                    }
                )
            }

            // Single speech-model setting for every microphone in the app
            // (rosa, 2026-12-30). It is set once here, never beside a mic;
            // if the chosen model is unavailable, the next ready model is
            // used automatically.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "مدل تبدیل صدا به متن",
                    fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary
                )
                Text(
                    "یک بار اینجا انتخاب کن؛ همه میکروفون‌های برنامه از همین مدل استفاده می‌کنند. اگر مدل انتخابی قطع یا در دسترس نباشد، برنامه خودکار به مدل آماده بعدی می‌رود.",
                    fontSize = 12.sp, color = Nava.OnSurfaceVariant
                )
                speechOptions.chunked(2).forEach { rowOptions ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowOptions.forEach { option ->
                            val active = selectedSpeechEngine.id == option.id
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(
                                        if (active) Nava.PrimaryContainer
                                        else Color.Transparent
                                    )
                                    .border(
                                        1.dp,
                                        if (active) Nava.PrimaryContainer else Nava.OutlineVariant,
                                        RoundedCornerShape(16.dp)
                                    )
                                    .semantics {
                                        contentDescription =
                                            "مدل ${option.labelFa}" +
                                                if (active) "، فعال" else ""
                                        role = Role.Button
                                        selected = active
                                    }
                                    .clickable {
                                        SpeechEngineSelection.save(context, option.id)
                                        speechOptions = SpeechEngineSelection.options(context)
                                        selectedSpeechEngine =
                                            speechOptions.firstOrNull { it.id == option.id }
                                                ?: SpeechEngineSelection.selected(context, speechOptions)
                                        feedback = if (option.ready) {
                                            "مدل تبدیل صدا به متن «${option.labelFa}» انتخاب و ذخیره شد."
                                        } else {
                                            "«${option.labelFa}» انتخاب شد؛ تا آماده شدنش برنامه خودکار از مدل آماده بعدی استفاده می‌کند."
                                        }
                                    }
                                    .padding(horizontal = 10.dp, vertical = 10.dp)
                                    .testTag("settings-speech-engine-${option.id}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    (if (active) "✓ " else "") + option.labelFa,
                                    fontSize = 13.sp, fontWeight = FontWeight.Bold,
                                    color = if (active) Nava.OnPrimaryContainer else Nava.OnSurface,
                                    textAlign = TextAlign.Center
                                )
                                Text(
                                    option.detailFa,
                                    fontSize = 11.sp,
                                    color = if (active) Nava.OnPrimaryContainer else Nava.OnSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
                Text(
                    "مدل فعال: ${selectedSpeechEngine.labelFa}",
                    fontSize = 12.sp, color = Nava.OnSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Room selector when business room is activated.
            if (businessActivated) {
                Row(
                    Modifier.fillMaxWidth().navaGlass(20).padding(6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(AppRoom.LIFE, AppRoom.BUSINESS).forEach { room ->
                        val selected = activeRoom == room
                        Row(
                            Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) Nava.PrimaryContainer
                                    else Nava.SurfaceContainer.copy(alpha = 0.45f)
                                )
                                .clickable {
                                    activeRoom = room
                                    feedback = null
                                }
                                .padding(vertical = 10.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            Text(
                                room.titleFa,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface
                            )
                        }
                    }
                }
            }

            // Room-isolated local settings.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "تنظیمات محلی فضای ${activeRoom.titleFa}",
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.Primary
                )
                Text(
                    "داده‌های شخصی و کسب‌وکار کاملاً جداگانه روی گوشی نگهداری می‌شوند.",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
                SettingsToggleRow(
                    title = "نمایش فشرده فهرست‌ها",
                    subtitle = "کارت‌های ساده‌تر و کوتاه‌تر برای مرور سریع‌تر در همین فضا",
                    checked = settings.compactCards,
                    onCheckedChange = { enabled ->
                        settings = settings.copy(compactCards = enabled)
                        store.save(settings)
                        feedback = "تنظیم نمایش فشرده برای ${activeRoom.titleFa} ذخیره شد."
                    }
                )
                SettingsToggleRow(
                    title = "نمایش توضیحات شفافیت و وضعیت",
                    subtitle = "نمایش برچسب‌های صادقانه «نمایشی» و «به‌زودی» در بخش‌های مرتبط",
                    checked = settings.showHonestHints,
                    onCheckedChange = { enabled ->
                        settings = settings.copy(showHonestHints = enabled)
                        store.save(settings)
                        feedback = "تنظیم توضیحات شفافیت برای ${activeRoom.titleFa} ذخیره شد."
                    }
                )
                SettingsToggleRow(
                    title = "مخفی‌کردن موردهای انجام‌شده در فهرست‌ها",
                    subtitle = "تمرکز روی کارها و یادآورهای باز در همین فضا",
                    checked = settings.hideCompletedInLists,
                    onCheckedChange = { enabled ->
                        settings = settings.copy(hideCompletedInLists = enabled)
                        store.save(settings)
                        feedback = "تنظیم مخفی‌کردن موردهای انجام‌شده برای ${activeRoom.titleFa} ذخیره شد."
                    }
                )
                TextButton(
                    onClick = {
                        settings = store.reset(activeRoom)
                        feedback = "تنظیمات فضای ${activeRoom.titleFa} به حالت پیش‌فرض بازگشت."
                    }
                ) {
                    Text("بازگردانی تنظیمات این فضا به پیش‌فرض", color = Nava.Secondary)
                }
            }

            // Local quick shortcuts.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("بخش‌های مرتبط", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                ShortcutItem(
                    title = "پروفایل (محلی و نمایشی)",
                    subtitle = "ویرایش نام و مشخصات روی گوشی؛ ورود و ثبت‌نام واقعی به‌زودی",
                    onClick = { onOpenProfile(activeRoom) }
                )
                ShortcutItem(
                    title = "اعلان‌ها",
                    subtitle = "روشن و خاموش‌کردن جداگانه اعلان یادآوری‌های واقعی روی گوشی",
                    onClick = { onOpenNotifications(activeRoom) }
                )
                ShortcutItem(
                    title = "دسترسی‌پذیری",
                    subtitle = "متن بزرگ‌تر، کنتراست بیشتر و دکمه لمسی بزرگ‌تر روی گوشی",
                    onClick = onOpenAccessibility
                )
                ShortcutItem(
                    title = "تشخیص صدای فارسی TinyASR",
                    subtitle = "مدل اختیاری جدا دانلود می‌شود؛ صدا روی گوشی می‌ماند و بدون آن روش فعلی کار می‌کند",
                    onClick = onOpenTinyAsr
                )
                ShortcutItem(
                    title = "آموزش شروع کار",
                    subtitle = "آشنایی کوتاه با خانه، دستیار، برنامه، جعبه ابزار و بایوس؛ امکان رد کردن یا مشاهده دوباره",
                    onClick = onOpenOnboarding
                )
                ShortcutItem(
                    title = "بازخورد و گزارش اشکال",
                    subtitle = "ثبت محلی بازخورد یا اشکال روی گوشی با پیش‌نمایش متن پیش از اشتراک‌گذاری دستی؛ بدون ارسال خودکار",
                    onClick = onOpenFeedback
                )
                ShortcutItem(
                    title = "پشتیبان‌گیری و بازیابی (محلی)",
                    subtitle = "تهیه و بازیابی نسخه پشتیبان روی گوشی با پیش‌نمایش و تأیید لمسی؛ بدون ارسال به سرور",
                    onClick = { onOpenBackup(activeRoom) }
                )
                ShortcutItem(
                    title = "مرکز مدیریت بایوس (آزمایشگاه)",
                    subtitle = "بررسی کسب‌وکار، داده و محیط آزمایش، نظارت QR و دفتر رخدادها؛ تا احراز هویت واقعی فقط داده ساختگی",
                    onClick = onOpenAdminCenter
                )
                ShortcutItem(
                    title = "درباره برنامه و نسخه",
                    subtitle = "نام برنامه، شماره نسخه فعلی، توضیح کوتاه فارسی و مرزهای نمایشی و محلی بخش‌ها",
                    onClick = onOpenAbout
                )
            }

            // Honest privacy summary.
            Column(
                Modifier.fillMaxWidth().navaGlass(24).padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text("حریم خصوصی و شفافیت", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
                Text(
                    "محلی روی گوشی — هیچ ارسال به سرور، پیام، تماس، پرداخت یا اتصال به مغازه‌ای در این صفحه وجود ندارد. حالت شب با منوی شیشه‌ای یکی است و پس از بستن برنامه هم ماندگار می‌ماند.",
                    fontSize = 12.sp,
                    color = Nava.OnSurfaceVariant
                )
            }

            if (feedback != null) {
                Text(
                    feedback.orEmpty(),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Nava.PrimaryContainer,
                    modifier = Modifier.padding(horizontal = 4.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .clickable(role = Role.Switch) { onCheckedChange(!checked) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
            Text(subtitle, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Nava.OnPrimaryContainer,
                checkedTrackColor = Nava.PrimaryContainer
            )
        )
    }
}

@Composable
private fun ShortcutItem(title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Nava.SurfaceContainer.copy(alpha = 0.55f))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface)
            Text(subtitle, fontSize = 12.sp, color = Nava.OnSurfaceVariant)
        }
        Text("باز کردن", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Nava.Primary)
    }
}
