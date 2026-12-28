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

/** Voice command center for the customer toolbox (board cards 3 and 7).
 *  Green commands run with the result shown; yellow commands only prepare
 *  an intent after a full preview and a touch confirmation; red commands
 *  are refused.
 *
 *  Continuous conversation (rosa, 2026-12-23): one tap on the voice bar
 *  opens a session; after each command and its on-screen text reply the
 *  microphone reopens by itself for the next command, which may start
 *  with the address word «بایوس». Saying «تمام» or «بایوس تمام», a few
 *  seconds of silence, or tapping again closes the session. This is not
 *  background listening: the session lives only on this screen, the
 *  listening state is always shown, and leaving the screen ends it.
 *  A typed-command box always works as a fallback. */
class VoiceActivity : ComponentActivity() {
    private val tools by lazy { PhoneTools(this) }
    private var recognizer: SpeechRecognizer? = null
    private val heardState = mutableStateOf("")
    private val statusState = mutableStateOf(
        "دکمه میکروفون را یک بار لمس کن و بگو: «بایوس چراغ‌قوه را روشن کن»، بعد «ساعت چنده»، و برای بستن «تمام»"
    )
    private var status: String
        get() = statusState.value
        set(value) { statusState.value = value }
    private val pendingState = mutableStateOf<VoiceCommand?>(null)
    private var pending: VoiceCommand?
        get() = pendingState.value
        set(value) { pendingState.value = value }
    private val listeningState = mutableStateOf(false)
    private var listening: Boolean
        get() = listeningState.value
        set(value) { listeningState.value = value }
    private val sessionState = mutableStateOf(false)
    private var sessionActive: Boolean
        get() = sessionState.value
        set(value) { sessionState.value = value }
    private val autoRelistenState = mutableStateOf(true)
    private var autoRelisten: Boolean
        get() = autoRelistenState.value
        set(value) { autoRelistenState.value = value }
    private val handler = Handler(Looper.getMainLooper())
    // Guards against callbacks from a recognizer that was already
    // replaced or cancelled when the session ended.
    private var listenGeneration = 0
    private var consecutiveMisses = 0
    private var relistenFallback: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    VoiceScreen()
                }
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 41 &&
            grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED
        ) {
            startSession()
        } else if (requestCode == 41) {
            status = "مجوز میکروفون داده نشد؛ فرمان را در کادر بنویس."
        }
    }

    override fun onPause() {
        // No background listening: leaving this screen ends the session.
        endSession(speak = false)
        super.onPause()
    }

    override fun onDestroy() {
        endSession(speak = false)
        recognizer?.destroy()
        super.onDestroy()
    }

    /** Text-first reply (rosa, 2026-12-23): Persian speech output is
     *  not supported reliably on her phone, so the answer is shown in
     *  large clear text on screen and is NOT read aloud. The session
     *  then reopens the microphone for the next command. */
    private fun say(text: String) {
        status = text
        listenGeneration++
        recognizer?.cancel()
        listening = false
        scheduleRelistenFallback()
    }

    private fun scheduleRelistenFallback(delayMs: Long = 1_400L) {
        relistenFallback?.let { handler.removeCallbacks(it) }
        if (!sessionActive || !autoRelisten) return
        val runnable = Runnable { maybeRelisten() }
        relistenFallback = runnable
        handler.postDelayed(runnable, delayMs)
    }

    private fun maybeRelisten() {
        relistenFallback?.let { handler.removeCallbacks(it) }
        relistenFallback = null
        if (!sessionActive || !autoRelisten || listening || pending != null) return
        handler.postDelayed({
            if (sessionActive && !listening && pending == null) startListening()
        }, 350)
    }

    private fun toggleSession() {
        if (sessionActive) endSession(speak = true) else startSession()
    }

    private fun startSession() {
        sessionActive = true
        consecutiveMisses = 0
        status = "جلسه گفت‌وگو روشن شد؛ فرمانت را بگو، مثلاً «بایوس چراغ‌قوه را روشن کن». برای بستن بگو «تمام» یا دوباره لمس کن."
        startListening()
    }

    private fun endSession(speak: Boolean, message: String = "جلسه گفت‌وگو تمام شد؛ میکروفون بسته است.") {
        val wasActive = sessionActive
        sessionActive = false
        listenGeneration++
        relistenFallback?.let { handler.removeCallbacks(it) }
        relistenFallback = null
        recognizer?.cancel()
        listening = false
        if (!wasActive) return
        if (speak) say(message) else status = message
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            sessionActive = false
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 41
            )
            status = "برای فرمان صوتی مجوز میکروفون لازم است؛ اگر ندادی، فرمان را در کادر بنویس."
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sessionActive = false
            status = "تشخیص گفتار روی این گوشی در دسترس نیست؛ فرمان را در کادر بنویس."
            return
        }
        listenGeneration++
        recognizer?.destroy()
        val sr = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = sr
        val generation = ++listenGeneration
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                if (generation != listenGeneration) return
                listening = false
                val heard = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                heardState.value = heard
                if (heard.isBlank()) {
                    onMiss("چیزی شنیده نشد")
                } else {
                    consecutiveMisses = 0
                    runCommand(heard)
                }
            }
            override fun onError(error: Int) {
                if (generation != listenGeneration) return
                listening = false
                when (error) {
                    // A few seconds of silence closes the session, as
                    // agreed; the recognizer reports it as a timeout.
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        endSession(speak = true, message = "چند ثانیه سکوت شد؛ جلسه گفت‌وگو بسته شد و میکروفون خاموش است.")
                    SpeechRecognizer.ERROR_NO_MATCH -> onMiss("فرمان فهمیده نشد")
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> {
                        // Restarting too fast after a reply; one retry.
                        if (sessionActive) {
                            handler.postDelayed({
                                if (sessionActive && !listening) startListening()
                            }, 800)
                        }
                    }
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> {
                        sessionActive = false
                        status = "مجوز میکروفون داده نشده است؛ فرمان را در کادر بنویس."
                    }
                    else -> {
                        if (sessionActive) {
                            endSession(speak = false)
                            status = "شنیده نشد (کد $error)؛ جلسه بسته شد، دوباره لمس کن یا فرمان را بنویس."
                        } else {
                            status = "شنیده نشد (کد $error)؛ دوباره بگو یا فرمان را بنویس."
                        }
                    }
                }
            }
            override fun onReadyForSpeech(params: Bundle?) {
                if (generation == listenGeneration) listening = true
            }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {
                if (generation == listenGeneration) listening = false
            }
            override fun onPartialResults(partialResults: Bundle?) {
                if (generation != listenGeneration) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (partial.isNotBlank()) status = "شنیدم: «$partial»…"
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "فرمانت را بگو")
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            // End-of-speech after roughly 2.5s of trailing silence;
            // a fully silent turn surfaces as ERROR_SPEECH_TIMEOUT
            // above and closes the session.
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_COMPLETE_SILENCE_LENGTH_MILLIS,
                2_500L,
            )
            putExtra(
                RecognizerIntent.EXTRA_SPEECH_INPUT_POSSIBLY_COMPLETE_SILENCE_LENGTH_MILLIS,
                1_800L,
            )
        }
        listening = true
        status = if (sessionActive) {
            "🔴 گوش می‌دهم… فرمان بعدی را بگو یا بگو «تمام»."
        } else {
            "گوش می‌دهم… میکروفون فقط برای همین فرمان روشن است."
        }
        sr.startListening(intent)
    }

    /** One unclear turn gets a spoken retry; a second in a row closes
     *  the session instead of looping forever. */
    private fun onMiss(reason: String) {
        consecutiveMisses++
        if (sessionActive && consecutiveMisses >= 2) {
            endSession(speak = true, message = "$reason؛ جلسه گفت‌وگو بسته شد و میکروفون خاموش است.")
        } else if (sessionActive) {
            say("$reason؛ دوباره بگو، یا بگو «تمام».")
        } else {
            status = "$reason؛ دوباره بگو یا بنویس."
        }
    }

    private fun runCommand(raw: String) {
        heardState.value = raw
        val cmd = VoiceCommandParser.parse(raw)
        when {
            cmd.action == "session_end" -> {
                if (sessionActive) endSession(speak = true)
                else status = "جلسه‌ای روشن نیست؛ برای شروع، دکمه میکروفون را لمس کن."
            }
            cmd.action == "session_prompt" ->
                say("بله، گوش می‌دهم؛ فرمانت را بگو، مثلاً «بایوس ساعت چنده».")
            cmd.risk == VoiceRisk.RED ->
                say("«${cmd.text}» در دامنه اولیه با فرمان صوتی انجام نمی‌شود.")
            cmd.risk == VoiceRisk.YELLOW -> {
                // Sensitive command: microphone closes while the
                // preview waits for a touch confirmation.
                listenGeneration++
                recognizer?.cancel()
                listening = false
                pending = cmd
                status = "پیش‌نمایش فرمان حساس آماده است؛ تأیید فقط با لمس انجام می‌شود."
            }
            else -> executeGreen(cmd)
        }
    }


    private fun prefs() = getSharedPreferences("baios-voice", MODE_PRIVATE)
    private fun storedList(key: String): List<String> =
        prefs().getString(key, "").orEmpty().lines().filter { it.isNotBlank() }
    private fun addToList(key: String, value: String): Boolean {
        val items = storedList(key)
        if (value in items) return false
        prefs().edit().putString(key, (items + value).joinToString("\n")).apply()
        return true
    }
    private fun selectedShortcuts(): Set<String> =
        prefs().getStringSet("shortcuts", setOf("ساعت", "ماشین حساب", "گالری", "تنظیمات")) ?: emptySet()

    private fun executeGreen(cmd: VoiceCommand) {
        when (cmd.action) {
            "flashlight_on" ->
                say(if (tools.setFlashlight(true)) "چراغ‌قوه روشن شد؛ دکمه خاموش در همین صفحه است."
                    else "چراغ دوربین این گوشی در دسترس نشد.")
            "flashlight_off" -> { tools.setFlashlight(false); say("چراغ‌قوه خاموش شد.") }
            "vibrate" -> {
                val (diag, sent) = tools.vibrateDiagnostic()
                // Extra path that ignores the global touch-vibration
                // setting, in case that setting muted the other paths.
                window.decorView.isHapticFeedbackEnabled = true
                window.decorView.performHapticFeedback(
                    HapticFeedbackConstants.LONG_PRESS,
                    HapticFeedbackConstants.FLAG_IGNORE_GLOBAL_SETTING,
                )
                say(
                    if (sent) "ویبره انجام شد. $diag"
                    else "$diag اگر باز هم حس نشد، در تنظیمات گوشی بخش صدا و ویبره، شدت ویبره را بیشتر کن و حالت بی‌صدا و مزاحم نشو را بررسی کن."
                )
            }
            "volume_up" -> { tools.adjustVolume(true); say("صدای رسانه بیشتر شد.") }
            "volume_down" -> { tools.adjustVolume(false); say("صدای رسانه کمتر شد.") }
            "battery" -> {
                val b = tools.batteryPercent()
                // Percent spelled in Persian words: digits were read in
                // another language or skipped by the phone voice.
                say(if (b == null) "وضعیت باتری خوانده نشد."
                    else PersianSpeech.battery(b.first, b.second))
            }
            "time_now" -> {
                val now = Calendar.getInstance()
                say(PersianSpeech.time(
                    now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE)
                ))
            }
            "date_now" -> say(
                "امروز " + SimpleDateFormat("EEEE d MMMM yyyy", Locale("fa", "IR"))
                    .format(Date()) + " است."
            )
            "note_add" -> {
                if (cmd.body.isBlank()) say("متن یادداشت را هم بگو؛ مثلاً: یادت باشه نان بخرم.")
                else {
                    val prefs = getSharedPreferences("baios-voice", MODE_PRIVATE)
                    val old = prefs.getString("notes", "").orEmpty()
                    prefs.edit().putString(
                        "notes", if (old.isEmpty()) cmd.body else "$old\n${cmd.body}"
                    ).apply()
                    say("یادداشت ذخیره شد: ${cmd.body}")
                }
            }
            "notes_show" -> {
                val notes = getSharedPreferences("baios-voice", MODE_PRIVATE)
                    .getString("notes", "").orEmpty()
                say(if (notes.isEmpty()) "یادداشتی ذخیره نشده است." else "یادداشت‌ها:\n$notes")
            }
            "smart_reminder_create" -> {
                val parsed = PersianReminderParser.parse(cmd.body, JalaliCalendar.today())
                if (parsed == null) {
                    say("یادآور را کامل نفهمیدم؛ مثلاً بگو: یک روز در میان ساعت ۸ صبح ورزش کنم.")
                } else {
                    if (android.os.Build.VERSION.SDK_INT >= 33 &&
                        ContextCompat.checkSelfPermission(
                            this, Manifest.permission.POST_NOTIFICATIONS
                        ) != PackageManager.PERMISSION_GRANTED
                    ) {
                        ActivityCompat.requestPermissions(
                            this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 41
                        )
                    }
                    val roomState = LocalRoomStateStore.load(this)
                    val room = if (roomState.activeRoom == AppRoom.BUSINESS &&
                        roomState.businessActivated
                    ) AppRoom.BUSINESS else AppRoom.LIFE
                    val created = RoomReminderStore.fromContext(this).addReminder(
                        room = room,
                        title = parsed.title,
                        rawJalaliDate = "${parsed.startDate.year}/${parsed.startDate.month}/${parsed.startDate.day}",
                        rawTime = parsed.timeLabel,
                        intervalDays = parsed.intervalDays,
                        endJalaliDate = parsed.endDate
                    )
                    if (created == null) {
                        say("یادآور ذخیره نشد؛ یک بار دیگر بگو.")
                    } else {
                        ReminderAlarmScheduler.schedule(this, created)
                        say(
                            "یادآور تنظیم شد: ${parsed.summaryFa()}؛ " +
                                "در تقویم شمسی «${room.titleFa}» هم دیده می‌شود."
                        )
                    }
                }
            }
            "reminder_minutes", "timer_minutes" -> {
                val minutes = cmd.minutes ?: 0
                if (minutes <= 0) say("زمان را هم بگو؛ مثلاً: ده دقیقه بعد خبرم کن.")
                else {
                    Handler(Looper.getMainLooper()).postDelayed({
                        tools.vibrate(longArrayOf(0, 500, 200, 500, 200, 800))
                        status = "⏰ وقتش شد" + if (cmd.body.isBlank()) "" else ": ${cmd.body}"
                    }, minutes * 60_000L)
                    say("یادآوری ${PersianSpeech.number(minutes)} دقیقه‌ای تنظیم شد" +
                        if (cmd.body.isBlank()) "؛ تا وقتی اپ باز است روی صفحه خبرت می‌کنم."
                        else " برای «${cmd.body}»؛ تا وقتی اپ باز است روی صفحه خبرت می‌کنم.")
                }
            }
            "camera_open" -> { endSession(speak = false); tools.openCamera(false); status = "دوربین باز شد؛ جلسه گفت‌وگو بسته شد." }
            "camera_selfie" -> { endSession(speak = false); tools.openCamera(true); status = "دوربین سلفی باز شد؛ جلسه گفت‌وگو بسته شد." }
            "music_play" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY); say("فرمان پخش موسیقی فرستاده شد.") }
            "music_pause" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); say("فرمان توقف موسیقی فرستاده شد.") }
            "music_next" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); say("فرمان آهنگ بعدی فرستاده شد.") }
            "music_prev" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); say("فرمان آهنگ قبلی فرستاده شد.") }
            "goal_add" -> {
                if (cmd.body.isBlank()) say("هدف را هم بگو؛ مثلاً: هدفم ورزش روزانه است.")
                else say(if (addToList("goals", cmd.body)) "هدف ذخیره شد: ${cmd.body}" else "این هدف قبلاً ذخیره شده است.")
            }
            "goals_show" -> {
                val g = storedList("goals")
                say(if (g.isEmpty()) "هدفی ذخیره نشده است؛ بگو: هدفم …" else "هدف‌ها:\n" + g.joinToString("\n") { "• $it" })
            }
            "task_add" -> {
                if (cmd.body.isBlank()) say("کار را هم بگو؛ مثلاً: کار اضافه کن خرید نان.")
                else say(if (addToList("tasks", cmd.body)) "کار ذخیره شد: ${cmd.body}" else "این کار قبلاً در فهرست است.")
            }
            "tasks_show" -> {
                val t = storedList("tasks")
                say(if (t.isEmpty()) "کاری در فهرست نیست؛ بگو: کار اضافه کن …" else "کارها:\n" + t.joinToString("\n") { "• $it" })
            }
            "address_show" -> {
                val a = prefs().getString("address-" + cmd.target, "").orEmpty()
                say(if (a.isBlank()) "نشانی ${cmd.target} ذخیره نشده است." else "نشانی ${cmd.target}: $a")
            }
            "shortcuts_show" -> say(
                "میانبرهای انتخابی تو: " + selectedShortcuts().joinToString("، ") +
                    ". هر شش میانبر با صدا باز می‌شود؛ بگو: گالری، تنظیمات، مخاطبین، ماشین حساب، ساعت را باز کن، یا برنامه تقویم گوشی را باز کن."
            )
            "shortcut_open" -> {
                val name = cmd.target.trim()
                when {
                    name.isBlank() -> say("نام برنامه را هم بگو؛ مثلاً: گالری را باز کن.")
                    // All six shortcuts open by voice, selected or
                    // not: selection only controls the chips. Rosa's
                    // phone test had «مخاطبین» unselected, so voice
                    // refused it while the other names worked.
                    name !in ShortcutRow.names ->
                        say("«$name» از میانبرهای گوشی نیست؛ بگو: ساعت، ماشین حساب، گالری، تنظیمات، تقویم گوشی یا مخاطبین.")
                    else -> {
                        endSession(speak = false)
                        status = if (tools.openShortcut(name)) "برنامه $name باز شد؛ جلسه گفت‌وگو بسته شد."
                            else "برنامه $name روی این گوشی باز نشد."
                    }
                }
            }
            "app_open" -> {
                endSession(speak = false)
                status = if (tools.openNamedApp(cmd.target)) "برنامه ${cmd.target} باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه ${cmd.target} روی این گوشی پیدا نشد؛ نصبش کن یا با لمس بازش کن."
            }
            "vpn_open" -> {
                endSession(speak = false)
                status = if (tools.openVpnSettings()) "تنظیمات فیلترشکن باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "تنظیمات فیلترشکن روی این گوشی باز نشد."
            }
            "music_random" -> {
                tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT)
                tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY)
                say("آهنگ دیگری پخش شد.")
            }
            "music_search" -> {
                endSession(speak = false)
                status = if (tools.playMusicSearch(cmd.body)) "پخش «${cmd.body}» به برنامه موسیقی سپرده شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه موسیقی روی این گوشی پیدا نشد."
            }
            "music_open" -> {
                endSession(speak = false)
                status = if (tools.openMusicApp()) "برنامه موسیقی باز شد؛ جلسه گفت‌وگو بسته شد."
                    else "برنامه موسیقی روی این گوشی پیدا نشد."
            }
            "screen_light" -> {
                val lp = window.attributes
                lp.screenBrightness = 1f
                window.attributes = lp
                say("نور صفحه بیشینه شد؛ چراغ صفحه روشن است.")
            }
            "volume_mute" -> { tools.adjustVolume(false); say("صدای رسانه کمتر شد؛ برای بی‌صدای کامل دکمه صدای گوشی را نگه دار.") }
            "compass", "lux", "level", "magnifier", "sound_level" ->
                say("این ابزار در بخش ابزارهای گوشی جعبه‌ابزار است؛ آنجا با لمس بازش کن تا عدد حسگر روی صفحه دیده شود.")
            "dues_show" -> say("سررسیدها در بخش ابزار سریع جعبه‌ابزار دیده می‌شوند؛ قسط و چک را آنجا ثبت کن.")
            "saved_offers_show" -> {
                val o = storedList("saved-offers")
                // A demo sample appears only when its section is on.
                val demo = ModuleSelection.demoOffers(ModuleStore.enabled(this))
                say(when {
                    o.isNotEmpty() ->
                        "پیشنهادهای ذخیره‌شده:\n" + o.joinToString("\n") { "• $it" }
                    demo.isNotEmpty() ->
                        "پیشنهاد ذخیره‌شده‌ای نیست. نمونه‌های بخش‌های فعال:\n" +
                            demo.joinToString("\n") { "• $it" }
                    else ->
                        "پیشنهاد ذخیره‌شده‌ای نیست و هیچ بخشی هم روشن نیست؛ " +
                            "از «انتخاب بخش‌ها» هر بخشی را خواستی روشن کن."
                })
            }
            "offer_save" -> {
                val offer = cmd.body.ifBlank { "پیشنهاد نمایشی مغازه محله" }
                say(if (addToList("saved-offers", offer)) "پیشنهاد در کیف من ذخیره شد: $offer"
                    else "این پیشنهاد قبلاً ذخیره شده است.")
            }
            "followed_shops_show" ->
                say(if ("shop_discounts" in ModuleStore.enabled(this))
                    "مغازه‌های دنبال‌شده (نمایشی): مغازه آزمایشی محله. در نسخه واقعی فقط مغازه‌هایی که خودت انتخاب کنی این‌جا می‌آیند."
                else
                    "بخش «تخفیف کسب‌وکار انتخابی» خاموش است، پس مغازه‌ای دنبال نمی‌شود. از «انتخاب بخش‌ها» می‌توانی روشنش کنی.")
            "modules_show" -> {
                // Like the camera commands: the session closes before
                // another screen opens, so the mic never listens behind it.
                endSession(speak = false)
                startActivity(Intent(this, ModulesActivity::class.java))
                status = "صفحه انتخاب بخش‌ها باز شد؛ هر بخش را خودت روشن و خاموش می‌کنی و دفتر اعتماد همان‌جاست. جلسه گفت‌وگو بسته شد."
            }
            "wallet_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.local.WalletActivity::class.java))
                status = "صفحه کیف عضویت (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_show" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.local.NeighborhoodActivity::class.java))
                status = "صفحه محله من (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "needs_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deals.NeedsActivity::class.java))
                status = "صفحه اعلام نیاز (نمایشی و محلی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "group_buy_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.deals.GroupBuyActivity::class.java))
                status = "صفحه خرید گروهی (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "plan_day_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.today.PlanMyDayActivity::class.java))
                status = "صفحه امروزم را بچین باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shop_reviews_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.reviews.ShopReviewsActivity::class.java))
                status = "صفحه امتیاز و نظر مشتری (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "trust_receipts_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.trust.TrustReceiptsActivity::class.java))
                status = "صفحه رسید اعتماد (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_map_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.trust.NeighborhoodMapActivity::class.java))
                status = "صفحه نقشه زنده محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "capacity_ticket_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.tickets.CapacityTicketActivity::class.java))
                status = "صفحه بلیت ظرفیت زنده (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "why_message_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.privacy.WhyThisMessageActivity::class.java))
                status = "صفحه «این پیام چرا رسید؟» و کنترل سکوت (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "my_week_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.week.MyWeekActivity::class.java))
                status = "صفحه هفته من (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shop_visibility_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.visibility.ShopVisibilityActivity::class.java))
                status = "صفحه «مغازه چه می‌بیند و چه نمی‌بیند؟» (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "open_slots_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.slots.OpenSlotsTodayActivity::class.java))
                status = "صفحه ظرفیت خالی امروز (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_baskets_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.baskets.NeighborBasketsActivity::class.java))
                status = "صفحه سبد همسایه‌ها (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "cafe_menu_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.cafe.CafeMenuActivity::class.java))
                status = "صفحه منوی سه‌بعدی کافه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "partner_shops_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.partners.PartnerShopsActivity::class.java))
                status = "صفحه مغازه‌های مکمل (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "shopping_goal_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.goals.ShoppingGoalActivity::class.java))
                status = "صفحه هدف خرید (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "discover_new_shop_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.discover.DiscoverNewShopActivity::class.java))
                status = "صفحه کشف مغازه تازه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_calendar_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.calendar.NeighborhoodCalendarActivity::class.java))
                status = "صفحه تقویم زنده محله (شمسی، نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "order_queue_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.orders.OrderQueueActivity::class.java))
                status = "صفحه صف سفارش محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_market_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.market.NeighborMarketActivity::class.java))
                status = "صفحه بازارچه همسایه‌ها (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighbor_service_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.services.NeighborServiceActivity::class.java))
                status = "صفحه خدمت همسایه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "lost_found_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.lostfound.LostFoundActivity::class.java))
                status = "صفحه گمشده و پیداشده محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "carpool_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.carpool.NeighborhoodCarpoolActivity::class.java))
                status = "صفحه همسفری محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_classes_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.classes.NeighborhoodClassesActivity::class.java))
                status = "صفحه کلاس و آموزش محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_kitchen_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.kitchen.NeighborhoodKitchenActivity::class.java))
                status = "صفحه آشپزخانه همسایه (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "neighborhood_sports_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.sports.NeighborhoodSportsActivity::class.java))
                status = "صفحه ورزش و بازی محله (نمایشی) باز شد. جلسه گفت‌وگو بسته شد."
            }
            "room_reminders_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.reminders.RoomRemindersActivity::class.java))
                status = "صفحه یادآورهای شمسی باز شد. جلسه گفت‌وگو بسته شد."
            }
            "room_calendar_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.roomcalendar.RoomCalendarActivity::class.java))
                status = "صفحه تقویم شمسی باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_orbit_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java))
                status = "صفحه «دنیای زندگی من» و منظومه باز شد. جلسه گفت‌وگو بسته شد."
            }
            "prayer_times_open" -> {
                endSession(speak = false)
                startActivity(
                    Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java)
                        .putExtra(
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_PAGE,
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.PAGE_CALENDAR
                        )
                )
                status = "صفحه تقویم و اوقات شرعی همدان باز شد. جلسه گفت‌وگو بسته شد."
            }
            "life_modules_open" -> {
                endSession(speak = false)
                startActivity(
                    Intent(this, ir.baios.toolbox.lifeorbit.LifeOrbitActivity::class.java)
                        .putExtra(
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.EXTRA_PAGE,
                            ir.baios.toolbox.lifeorbit.LifeOrbitActivity.PAGE_MODULES
                        )
                )
                status = "صفحه ماژول‌های زندگی باز شد. جلسه گفت‌وگو بسته شد."
            }
            "second_memory_open" -> {
                endSession(speak = false)
                startActivity(Intent(this, ir.baios.toolbox.secondmemory.SecondMemoryActivity::class.java))
                status = "صفحه حافظه دوم باز شد. جلسه گفت‌وگو بسته شد."
            }
            "offers_show" -> {
                // Demo offers only from sections the user switched on.
                val offers = ModuleSelection.demoOffers(ModuleStore.enabled(this))
                say(if (offers.isEmpty())
                    "هیچ بخشی روشن نیست، پس هیچ پیشنهادی هم نمی‌آید. از «انتخاب بخش‌ها» هر بخشی را خواستی روشن کن؛ پیام فقط از همان بخش می‌آید."
                else
                    "پیشنهادهای بخش‌های فعال (همه نمایشی‌اند):\n" +
                        offers.joinToString("\n") { "• $it" })
            }
            "wallet_show" -> {
                val o = storedList("saved-offers")
                say("کیف من: کارت عضویت نمایشی مغازه محله" +
                    if (o.isEmpty()) " و پیشنهاد ذخیره‌شده‌ای نیست." else " و ${o.size} پیشنهاد ذخیره‌شده.")
            }
            "help" -> say("می‌توانی بگویی: بایوس چراغ‌قوه را روشن کن، ساعت چنده، باتری چقدر مانده، یادت باشه نان بخرم، هدفم ورزش است، کار اضافه کن خرید نان، ده دقیقه بعد یادم بنداز آب بخورم، گالری، تنظیمات، مخاطبین، ماشین حساب، ساعت را باز کن، موسیقی را باز کن، تخفیف‌های محله را نشان بده، انتخاب بخش‌ها؛ برای بستن جلسه بگو تمام. پاسخ‌ها روی صفحه نوشته می‌شوند و خوانده نمی‌شوند.")
            else -> say("«${cmd.text}» را نفهمیدم و حدس نمی‌زنم؛ برای میانبرها بگو: گالری، تنظیمات، مخاطبین یا ماشین حساب؛ یا بگو راهنما.")
        }
    }

    private fun cancelPending() {
        pending = null
        if (sessionActive) {
            status = "لغو شد؛ جلسه گفت‌وگو ادامه دارد."
            maybeRelisten()
        } else {
            status = "لغو شد."
        }
    }

    private fun confirmPending(cmd: VoiceCommand) {
        pending = null
        // The confirmed action opens another app; the session does not
        // keep listening behind it.
        endSession(speak = false)
        when (cmd.action) {
            "message_prepare" -> {
                tools.prepareMessage(cmd.body)
                status = "برنامه پیام با متن آماده باز شد؛ گیرنده را انتخاب کن و دکمه ارسال را خودت بزن."
            }
            "call_prepare" -> {
                tools.prepareCall(cmd.target.filter { it.isDigit() || it == '+' })
                status = "شماره‌گیر باز شد؛ شماره را بررسی کن و دکمه تماس را خودت بزن."
            }
            "web_search" -> { tools.openWebSearch(cmd.body.ifBlank { cmd.text }); status = "جستجو باز شد؛ جلسه گفت‌وگو بسته شد." }
            "maps_search" -> { tools.openMapsSearch(cmd.body.ifBlank { cmd.text }); status = "نقشه باز شد؛ مسیر را خودت شروع کن. جلسه گفت‌وگو بسته شد." }
            "event_prepare" -> status =
                if (tools.prepareCalendarEvent(cmd.body.ifBlank { cmd.text }))
                    "فرم رویداد تقویم با عنوان آماده باز شد؛ تاریخ و ساعت را بررسی و خودت ذخیره کن."
                else "تقویم روی این گوشی باز نشد."
            "address_save" -> {
                val clean = cmd.body.trim().trim('،', ' ')
                if (clean.isBlank()) status = "نشانی گفته نشد؛ چیزی ذخیره نشد."
                else {
                    prefs().edit().putString("address-" + cmd.target, clean).apply()
                    status = "نشانی ${cmd.target} ذخیره شد: $clean"
                }
            }
            "business_card", "contact_save" -> {
                val name = cmd.target.ifBlank { "بدون نام" }
                val entry = name + if (cmd.body.isBlank()) "" else " — ${cmd.body}"
                status = if (addToList("cards", entry)) "کارت ذخیره شد: $entry"
                    else "این کارت قبلاً ذخیره شده است: $entry"
            }
            else -> status = "این فرمان در نسخه نخست فقط پس از آزمون گسترده فعال می‌شود."
        }
    }

    @Composable
    private fun VoiceScreen() {
        var typed by remember { mutableStateOf("") }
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
                    NavaIconButton("🕘", "راهنما") { runCommand("راهنما") }
                    NavaIconButton("⚙️", "انتخاب بخش‌ها") {
                        endSession(speak = false)
                        startActivity(Intent(this@VoiceActivity, ModulesActivity::class.java))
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
        pending?.let { cmd ->
            AlertDialog(
                onDismissRequest = { cancelPending() },
                title = { Text("پیش‌نمایش فرمان حساس") },
                text = {
                    Text(
                        "شنیده شد: «${cmd.text}»\n" +
                            (if (cmd.target.isNotBlank()) "گیرنده یا مقصد: ${cmd.target}\n" else "") +
                            (if (cmd.body.isNotBlank()) "متن یا نشانی: ${cmd.body}\n" else "") +
                            "هیچ پیام یا تماسی خودکار انجام نمی‌شود؛ فقط برنامه مربوط با متن آماده باز می‌شود و دکمه نهایی را خودت می‌زنی."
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
    }

    @Composable
    private fun NavaIconButton(emoji: String, label: String, onClick: () -> Unit) {
        Box(
            Modifier
                .size(42.dp)
                .navaRaised(99)
                .semantics { contentDescription = label; role = Role.Button }
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) { Text(emoji, fontSize = 18.sp) }
    }

    @Composable
    private fun NavaChip(
        emoji: String,
        label: String,
        modifier: Modifier = Modifier,
        onClick: () -> Unit
    ) {
        Row(
            modifier
                .navaGlass(99)
                .semantics { contentDescription = label; role = Role.Button }
                .clickable { onClick() }
                .padding(horizontal = 16.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Text(emoji, fontSize = 15.sp)
            Spacer(Modifier.width(7.dp))
            Text(label, fontSize = 13.sp, color = Nava.OnSurface, maxLines = 1)
        }
    }

    @Composable
    private fun NavaTile(
        emoji: String,
        title: String,
        subtitle: String,
        active: Boolean,
        accent: Color,
        modifier: Modifier,
        onClick: () -> Unit
    ) {
        Column(
            modifier
                .navaRaised(24)
                .semantics {
                    contentDescription = title
                    role = Role.Button
                    selected = active
                }
                .clickable { onClick() }
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(emoji, fontSize = 22.sp)
                Box(
                    Modifier
                        .size(11.dp)
                        .background(
                            if (active) Nava.PrimaryContainer else Color(0xFF6B6655),
                            CircleShape
                        )
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                title, fontSize = 16.sp, fontWeight = FontWeight.Bold,
                color = Nava.OnSurface
            )
            Text(subtitle, fontSize = 12.sp, color = accent)
        }
    }

    /** Equaliser bars inside the lime orb, pulsing while listening. */
    @Composable
    private fun EqBars(active: Boolean) {
        val transition = rememberInfiniteTransition(label = "eq")
        val pulse by transition.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(550),
                repeatMode = RepeatMode.Reverse
            ),
            label = "eq-pulse"
        )
        val heights = listOf(20, 32, 24, 32, 16)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            heights.forEachIndexed { index, base ->
                val scale = if (active) {
                    val phase = ((pulse + index * 0.13f) % 1f)
                    0.45f + 0.55f * phase
                } else 0.35f
                Box(
                    Modifier
                        .width(6.dp)
                        .height((base * scale).dp)
                        .clip(RoundedCornerShape(99.dp))
                        .background(Nava.OnPrimaryContainer)
                )
            }
        }
    }
}
