package ir.baios.toolbox.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.modules.ModuleSelection
import ir.baios.toolbox.reminders.PersianReminderParser
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import ir.baios.toolbox.rooms.LocalRoomStateStore
import ir.baios.toolbox.modules.ModuleStore
import ir.baios.toolbox.modules.ModulesActivity
import ir.baios.toolbox.nava.Nava
import ir.baios.toolbox.nava.NavaBackdrop
import ir.baios.toolbox.ui.AuroraArt
import ir.baios.toolbox.ui.AuroraIllustration
import ir.baios.toolbox.nava.navaGlass
import ir.baios.toolbox.nava.navaInset
import ir.baios.toolbox.nava.navaRaised
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** Voice screen UI for [VoiceActivity], kept in its own file. */
@Composable
internal fun VoiceActivity.VoiceScreen() {
        var typed by remember { mutableStateOf("") }
        var showCommands by remember { mutableStateOf(false) }
        var lightOn by remember { mutableStateOf(false) }
        var musicOn by remember { mutableStateOf(false) }
        val nowFa = remember {
            val cal = Calendar.getInstance()
            val raw = String.format(
                Locale.US, "%02d:%02d",
                cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE)
            )
            raw.map { ch -> if (ch.isDigit()) "۰۱۲۳۴۵۶۷۸۹"[ch - '0'] else ch }
                .joinToString("")
        }
        Box(Modifier.fillMaxSize()) {
            // «نوا» warm dusk bokeh behind the glass, as in rosa's photo.
            NavaBackdrop()
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Top glass header: lime orb, name and live status.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navaGlass(24)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Nava.Primary, Nava.PrimaryContainer)
                                )
                            ),
                        contentAlignment = Alignment.Center
                    ) { Text("🎙️", fontSize = 20.sp) }
                    Column(Modifier.weight(1f)) {
                        Text(
                            "نوا — دستیار صوتی هوشمند",
                            fontSize = 16.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(8.dp)
                                    .background(Nava.PrimaryContainer, CircleShape)
                            )
                            Text(
                                when {
                                    listening -> "در حال گوش دادن"
                                    sessionActive -> "جلسه گفت‌وگو روشن است"
                                    else -> "آماده شنیدن"
                                },
                                fontSize = 12.sp, color = Nava.OnSurfaceVariant
                            )
                        }
                    }
                    // «؟» in the corner (rosa, 2026-12-29): every
                    // executable command as a tappable link, with
                    // the exact spoken format beside it.
                    NavaIconButton("؟", "فهرست فرمان‌های قابل اجرا") {
                        showCommands = true
                    }
                    NavaIconButton("⚙️", "انتخاب بخش‌ها") {
                        endSession(speak = false)
                        startActivity(Intent(this@VoiceScreen, ModulesActivity::class.java))
                    }
                }

                // Hero prompt and the glowing lime voice orb in its recessed ring.
                Box(Modifier.fillMaxWidth().height(132.dp), contentAlignment = Alignment.Center) {
                    AuroraIllustration(AuroraArt.NAVA, Modifier.size(132.dp))
                }
                Text(
                    "چطور می‌تونم کمکتون کنم؟",
                    fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface,
                    textAlign = TextAlign.Center, lineHeight = 40.sp
                )
                Box(
                    Modifier
                        .navaInset(99)
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .size(124.dp)
                            .shadow(16.dp, CircleShape)
                            .clip(CircleShape)
                            .background(Brush.radialGradient(listOf(Color(0xFF50225F), Color(0xFF17102F))))
                            .semantics {
                                contentDescription =
                                    if (sessionActive) "توقف جلسه گفت‌وگو" else "فرمان صوتی"
                                role = Role.Button
                                selected = sessionActive
                            }
                            .clickable { toggleSession() }
                            .testTag("voice-orb"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AuroraIllustration(AuroraArt.MIC, Modifier.size(if (listening || sessionActive) 64.dp else 86.dp))
                        if (listening || sessionActive) EqBars(active = true)
                        Text(
                            when {
                                listening -> "در حال گوش دادن"
                                sessionActive -> "جلسه روشن است"
                                else -> "ضربه بزنید"
                            },
                            fontSize = 11.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                    }
                }
                // Quick speech-model switch beside the microphone
                // (rosa, 2026-12-30): Google / phone default, TinyASR,
                // and every other recognition model installed on the
                // phone. The active model is green and ticked; the
                // choice is saved and used from the next listen.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navaGlass(24)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        "مدل تبدیل صدا به متن",
                        fontSize = 14.sp, fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface
                    )
                    speechEngineOptions.chunked(2).forEach { rowOptions ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowOptions.forEach { option ->
                                val active = selectedSpeechEngine?.id == option.id
                                Box(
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
                                        .clickable { selectSpeechEngine(option) }
                                        .padding(horizontal = 10.dp, vertical = 10.dp)
                                        .testTag("speech-engine-${option.id}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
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
                            }
                            if (rowOptions.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    Text(
                        "مدل فعال: ${selectedSpeechEngine?.labelFa ?: "گوگل / پیش‌فرض گوشی"}",
                        fontSize = 12.sp, color = Nava.OnSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Text(
                    "یک بار لمس کن تا جلسه گفت‌وگو شروع شود؛ پاسخ هر فرمان بزرگ روی صفحه نوشته می‌شود و خوانده نمی‌شود، بعد میکروفون برای فرمان بعدی باز می‌شود. بگو «بایوس چراغ‌قوه را روشن کن» و برای بستن بگو «تمام». شنود دائمی پس‌زمینه نداریم.",
                    fontSize = 13.sp, color = Nava.OnSurfaceVariant, lineHeight = 23.sp,
                    textAlign = TextAlign.Center
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .background(
                                when {
                                    listening -> Color(0xFFFF8A80)
                                    sessionActive -> Nava.PrimaryContainer
                                    else -> Color(0xFF8E937B)
                                },
                                CircleShape
                            )
                    )
                    Text(
                        when {
                            listening -> "در حال شنیدن — فرمان را بگو"
                            sessionActive -> "جلسه روشن است — پاسخ تمام شود، دوباره گوش می‌دهم"
                            else -> "میکروفون بسته است"
                        },
                        fontSize = 14.sp,
                        color = if (listening) Color(0xFFFFB4AB) else Nava.OnSurface
                    )
                }

                // «خلاصه امروز» card, like rosa's photo: sparkle title, time,
                // the heard query in a recessed well and the reply below.
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navaGlass(28)
                        .padding(20.dp)
                        .testTag("voice-summary-card"),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "✨ خلاصه امروز",
                            fontSize = 17.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        Text(nowFa, fontSize = 13.sp, color = Nava.OnSurfaceVariant)
                    }
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .navaInset(99)
                            .padding(horizontal = 18.dp, vertical = 12.dp)
                    ) {
                        Text(
                            if (heardState.value.isNotBlank())
                                "«${heardState.value}»"
                            else
                                "مثال: «بایوس چراغ‌قوه را روشن کن»",
                            fontSize = 14.sp, color = Nava.Secondary
                        )
                    }
                    Text(
                        status,
                        fontSize = 19.sp, fontWeight = FontWeight.Bold,
                        color = Nava.OnSurface, lineHeight = 33.sp
                    )
                }

                // Nearby executable commands when the heard phrase
                // matched nothing: tap to run, format shown so the
                // same command can be spoken next time.
                if (nearbyCommands.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navaGlass(24)
                            .padding(16.dp)
                            .testTag("voice-nearby-commands"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "منظورت این‌ها بود؟ یکی را لمس کن تا اجرا شود",
                            fontSize = 15.sp, fontWeight = FontWeight.Bold,
                            color = Nava.OnSurface
                        )
                        nearbyCommands.forEach { entry ->
                            VoiceCommandLinkRow(entry) {
                                runTappedCommand(entry.executablePhraseFa)
                            }
                        }
                    }
                }

                // Quick suggestion chips, like the photo. Alarm, weather and
                // messages have no real source yet, so they answer honestly
                // instead of showing invented data.
                Column(
                    Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NavaChip("⏰", "تنظیم آلارم") {
                            status = "تنظیم آلارم هنوز به ساعت گوشی وصل نیست؛ برای یادآور بگو «ده دقیقه بعد یادم بنداز آب بخورم» یا از یادآور شمسی در خانه استفاده کن."
                        }
                        NavaChip("🌤️", "وضعیت آب‌وهوا") {
                            status = "آب‌وهوا هنوز به منبع واقعی وصل نیست و عدد ساختگی نشان نمی‌دهم؛ بگو «جستجو کن آب و هوای همدان» تا جستجو باز شود."
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        NavaChip("💬", "خلاصه پیام‌ها") {
                            status = "خواندن پیام‌ها در این نسخه نیست و به پیام‌هایت دسترسی ندارم؛ برای آماده کردن پیام بگو «پیام بفرست به ...» و دکمه ارسال نهایی با خودت است."
                        }
                    }
                }

                // Smart tiles from the photo, wired to real phone tools:
                // room light toggles the torch, music plays and pauses.
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    NavaTile(
                        emoji = "💡", title = "نور اتاق",
                        subtitle = if (lightOn) "روشن" else "چراغ‌قوه گوشی",
                        active = lightOn, accent = Nava.PrimaryContainer,
                        modifier = Modifier.weight(1f)
                    ) {
                        lightOn = !lightOn
                        runCommand(if (lightOn) "چراغ قوه روشن کن" else "چراغ قوه خاموش")
                    }
                    NavaTile(
                        emoji = "🎵", title = "پخش موسیقی",
                        subtitle = if (musicOn) "در حال پخش" else "پلی‌لیست عصر",
                        active = musicOn, accent = Nava.Secondary,
                        modifier = Modifier.weight(1f)
                    ) {
                        musicOn = !musicOn
                        runCommand(if (musicOn) "موسیقی را پخش کن" else "موسیقی را قطع کن")
                    }
                }

                // Auto-relisten toggle: real control over the continuous
                // conversation reopening the microphone after each reply.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navaGlass(20)
                        .padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("🔊", fontSize = 18.sp)
                    Text(
                        "ادامه شنیدن خودکار",
                        fontSize = 14.sp, color = Nava.OnSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = autoRelisten,
                        onCheckedChange = { autoRelisten = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Nava.OnPrimaryContainer,
                            checkedTrackColor = Nava.PrimaryContainer,
                            uncheckedThumbColor = Nava.OnSurface,
                            uncheckedTrackColor = Nava.SurfaceHighest
                        )
                    )
                }

                Text(
                    "میانبرهای انتخابی من — لمس میانبر انتخابی برنامه‌اش را باز می‌کند",
                    fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Nava.OnSurface,
                    modifier = Modifier.fillMaxWidth()
                )
                // Two balanced rows of three equal-width chips: six chips in
                // one row squeezed the last one («مخاطبین») vertical.
                ShortcutRow.rows().forEach { rowNames ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowNames.forEach { name ->
                            val selected = name in selectedShortcuts()
                            Text(
                                (if (selected) "✓ " else "") + name,
                                fontSize = 13.sp,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) Nava.OnPrimaryContainer else Nava.OnSurface,
                                modifier = Modifier
                                    .weight(1f)
                                    .then(
                                        if (selected) Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .background(Nava.PrimaryContainer)
                                        else Modifier.navaGlass(99)
                                    )
                                    .semantics {
                                        contentDescription = name
                                        role = Role.Button
                                        this.selected = selected
                                    }
                                    .clickable {
                                        when (ShortcutRow.tapAction(name, selectedShortcuts())) {
                                            ShortcutRow.Tap.OPEN -> {
                                                endSession(speak = false)
                                                status = if (tools.openShortcut(name))
                                                    "برنامه $name باز شد."
                                                else "برنامه $name روی این گوشی باز نشد."
                                            }
                                            ShortcutRow.Tap.SELECT -> {
                                                val cur = selectedShortcuts().toMutableSet()
                                                cur.add(name)
                                                prefs().edit().putStringSet("shortcuts", cur).apply()
                                                status = "«$name» به میانبرها اضافه شد؛ دوباره لمسش کن تا باز شود."
                                            }
                                        }
                                    }
                                    .padding(horizontal = 8.dp, vertical = 12.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NavaChip("🔦", "روشن", Modifier.weight(1f)) {
                        lightOn = true; runCommand("چراغ قوه روشن کن")
                    }
                    NavaChip("🌑", "خاموش", Modifier.weight(1f)) {
                        lightOn = false; runCommand("چراغ قوه خاموش")
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    NavaChip("📳", "ویبره", Modifier.weight(1f)) { runCommand("ویبره کن") }
                    NavaChip("🔋", "باتری", Modifier.weight(1f)) { runCommand("باتری چقدر مانده") }
                    NavaChip("🕐", "ساعت", Modifier.weight(1f)) { runCommand("ساعت چنده") }
                }

                // Bottom glass dock from the design: type or tap the mic.
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navaGlass(99)
                        .padding(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        Modifier
                            .weight(1f)
                            .navaInset(99)
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        TextField(
                            value = typed,
                            onValueChange = { typed = it },
                            placeholder = {
                                Text(
                                    "بپرسید یا تایپ کنید...",
                                    fontSize = 14.sp, color = Nava.OnSurfaceVariant
                                )
                            },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedTextColor = Nava.OnSurface,
                                unfocusedTextColor = Nava.OnSurface,
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent,
                                cursorColor = Nava.PrimaryContainer
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .semantics { contentDescription = "نوشتن فرمان صوتی" }
                        )
                    }
                    Box(
                        Modifier
                            .size(48.dp)
                            .shadow(10.dp, CircleShape)
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Nava.Primary, Nava.PrimaryContainer)
                                )
                            )
                            .semantics {
                                contentDescription = "ارسال یا ضبط صدا"
                                role = Role.Button
                            }
                            .clickable {
                                if (typed.isNotBlank()) {
                                    runCommand(typed)
                                    typed = ""
                                } else {
                                    toggleSession()
                                }
                            }
                            .testTag("voice-dock-mic"),
                        contentAlignment = Alignment.Center
                    ) { Text("🎙️", fontSize = 22.sp) }
                }

                OutlinedButton(
                    onClick = { finish() },
                    border = BorderStroke(1.dp, Nava.GlassBorder),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(50.dp)
                ) {
                    Text("بازگشت به جعبه‌ابزار", color = Nava.OnSurface)
                }
                Spacer(Modifier.height(8.dp))
            }
        }
        if (showCommands) {
            AlertDialog(
                onDismissRequest = { showCommands = false },
                title = { Text("فرمان‌های قابل اجرا") },
                text = {
                    Column(
                        modifier = Modifier
                            .height(520.dp)
                            .verticalScroll(rememberScrollState())
                            .testTag("voice-commands-list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            "روی هر فرمان لمس کن تا اجرا شود. قالب گفتن هر فرمان کنارش نوشته شده؛ " +
                                "فرمان‌های زرد اول پیش‌نمایش می‌شوند و فقط با تأیید لمسی ادامه پیدا می‌کنند.",
                            fontSize = 13.sp, color = Nava.OnSurfaceVariant, lineHeight = 22.sp
                        )
                        VoiceCommandsGuideOps.executable().forEach { entry ->
                            VoiceCommandLinkRow(entry) {
                                showCommands = false
                                runTappedCommand(entry.executablePhraseFa)
                            }
                        }
                    }
                },
                confirmButton = {
                    OutlinedButton(onClick = {
                        showCommands = false
                        endSession(speak = false)
                        startActivity(Intent(this@VoiceScreen, VoiceCommandsGuideActivity::class.java))
                    }) { Text("راهنمای کامل") }
                },
                dismissButton = {
                    OutlinedButton(onClick = { showCommands = false }) { Text("بستن") }
                }
            )
        }
        pending?.let { cmd ->
            AlertDialog(
                onDismissRequest = { cancelPending() },
                title = { Text("پیش‌نمایش فرمان حساس") },
                text = {
                    Text(
                        if (cmd.action == "call_prepare") {
                            "تماس با: ${cmd.target}\n" +
                                "شماره: ${cmd.body}\n" +
                                "با تأیید لمسی، شماره‌گیر گوشی با همین شماره آماده باز می‌شود؛ " +
                                "تماس خودکار برقرار نمی‌شود و دکمه تماس را خودت می‌زنی."
                        } else {
                            "شنیده شد: «${cmd.text}»\n" +
                                (if (cmd.target.isNotBlank()) "گیرنده یا مقصد: ${cmd.target}\n" else "") +
                                (if (cmd.body.isNotBlank()) "متن یا نشانی: ${cmd.body}\n" else "") +
                                "هیچ پیام یا تماسی خودکار انجام نمی‌شود؛ فقط برنامه مربوط با متن آماده باز می‌شود و دکمه نهایی را خودت می‌زنی."
                        }
                    )
                },
                confirmButton = {
                    Button(onClick = { confirmPending(cmd) }) { Text("تأیید لمسی و ادامه") }
                },
                dismissButton = {
                    OutlinedButton(onClick = { cancelPending() }) { Text("لغو") }
                }
            )
        }
        if (contactChoices.isNotEmpty()) {
            AlertDialog(
                onDismissRequest = { cancelContactChoices() },
                title = { Text("کدام مخاطب؟") },
                text = {
                    Column {
                        Text("چند مخاطب شبیه «$contactChoicesFor» پیدا شد؛ یکی را انتخاب کن:")
                        Spacer(Modifier.height(8.dp))
                        contactChoices.forEach { candidate ->
                            OutlinedButton(
                                onClick = { chooseContact(candidate) },
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            ) {
                                Text("${candidate.name} — ${candidate.number}")
                            }
                        }
                    }
                },
                confirmButton = {},
                dismissButton = {
                    OutlinedButton(onClick = { cancelContactChoices() }) { Text("لغو") }
                }
            )
        }
    }

/** One tappable command link: title, exact spoken format beside it,
 *  and the risk boundary in plain words. Used by the «؟» list and
 *  by the nearby-commands list under an unmatched phrase. */
@Composable
internal fun VoiceCommandLinkRow(entry: VoiceGuideEntry, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .navaGlass(16)
            .semantics {
                contentDescription = "اجرای فرمان ${entry.titleFa}"
                role = Role.Button
            }
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 10.dp)
            .testTag("voice-command-${entry.id}"),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                entry.titleFa,
                fontSize = 15.sp, fontWeight = FontWeight.Bold,
                color = Nava.PrimaryContainer,
                modifier = Modifier.weight(1f)
            )
            Text(
                if (entry.risk == VoiceRisk.YELLOW) "پیش‌نمایش و تأیید لمسی" else "اجرا روی گوشی",
                fontSize = 11.sp, color = Nava.OnSurfaceVariant
            )
        }
        Text(
            "بگو: «${entry.samplePhraseFa}»",
            fontSize = 13.sp, color = Nava.OnSurface, lineHeight = 21.sp
        )
    }
}
