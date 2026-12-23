package ir.baios.toolbox.voice

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.os.Handler
import android.media.AudioAttributes
import android.media.AudioManager
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.view.HapticFeedbackConstants
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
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
 *  opens a session; after each command and its spoken reply the
 *  microphone reopens by itself for the next command, which may start
 *  with the address word «بایوس». Saying «تمام» or «بایوس تمام», a few
 *  seconds of silence, or tapping again closes the session. This is not
 *  background listening: the session lives only on this screen, the
 *  listening state is always shown, and leaving the screen ends it.
 *  A typed-command box always works as a fallback. */
class VoiceActivity : ComponentActivity() {
    private val tools by lazy { PhoneTools(this) }
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var ttsPersianAvailable = false
    private var pendingSpeech: String? = null
    private val ttsMissingState = mutableStateOf(false)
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
    private val handler = Handler(Looper.getMainLooper())
    // Guards against callbacks from a recognizer that was already
    // replaced or cancelled when the session ended.
    private var listenGeneration = 0
    private var consecutiveMisses = 0
    private var relistenFallback: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { code ->
            if (code != TextToSpeech.SUCCESS) {
                ttsMissingState.value = true
                ttsReady = true
                pendingSpeech?.let { queued ->
                    pendingSpeech = null
                    speakNow(queued)
                }
                return@TextToSpeech
            }
            val engine = tts ?: return@TextToSpeech
            engine.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            engine.setSpeechRate(0.95f)
            // Real-phone report 2026-12-23: this phone's TTS engine has
            // no Persian voice and the install list does not offer one,
            // so "install Persian voice" was a dead end and every answer
            // stayed silent. Detect that honestly and fall back to
            // speaking the Persian sentence in Latin phonetics with
            // whatever voice the phone does have.
            var result = engine.setLanguage(Locale("fa", "IR"))
            if (result == TextToSpeech.LANG_MISSING_DATA ||
                result == TextToSpeech.LANG_NOT_SUPPORTED
            ) {
                result = engine.setLanguage(Locale("fa"))
            }
            ttsPersianAvailable =
                result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
            if (!ttsPersianAvailable) {
                // Any working voice can read the phonetic fallback.
                val fallback = engine.setLanguage(Locale.US)
                if (fallback == TextToSpeech.LANG_MISSING_DATA ||
                    fallback == TextToSpeech.LANG_NOT_SUPPORTED
                ) {
                    engine.setLanguage(Locale.getDefault())
                }
            }
            ttsMissingState.value = !ttsPersianAvailable
            engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {}
                override fun onDone(utteranceId: String?) {
                    // Reply finished: in a continuous session the
                    // microphone reopens for the next command.
                    runOnUiThread { maybeRelisten() }
                }
                override fun onError(utteranceId: String?, errorCode: Int) {
                    runOnUiThread {
                        status = "$status\nخواندن صوتی انجام نشد (کد $errorCode)؛ پاسخ روی صفحه نوشته شده است."
                        maybeRelisten()
                    }
                }
                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    onError(utteranceId, TextToSpeech.ERROR)
                }
            })
            ttsReady = true
            pendingSpeech?.let { queued ->
                pendingSpeech = null
                speakNow(queued)
            }
        }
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
        permissions: Array<out String>,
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
        tts?.shutdown()
        super.onDestroy()
    }

    private fun say(text: String) {
        status = text
        // Never let the recognizer hear our own reply, and ignore the
        // client-error callback that cancelling may still deliver.
        listenGeneration++
        recognizer?.cancel()
        listening = false
        // Answers asked before the engine finished starting were dropped
        // silently; queue the latest one and speak it once ready.
        if (!ttsReady) {
            pendingSpeech = text
            scheduleRelistenFallback(text)
            return
        }
        if (!speakNow(text)) {
            // Nothing will speak, so no utterance callback is coming;
            // reopen the microphone after a short pause instead.
            scheduleRelistenFallback(text, delayMs = 900)
        } else {
            scheduleRelistenFallback(text)
        }
    }

    /** Some TTS engines never fire the done callback. If the session is
     *  still open and nothing is listening after roughly the reply
     *  length, reopen the microphone anyway. */
    private fun scheduleRelistenFallback(text: String, delayMs: Long? = null) {
        relistenFallback?.let { handler.removeCallbacks(it) }
        if (!sessionActive) return
        val delay = delayMs ?: (2_500L + text.length * 90L).coerceAtMost(12_000L)
        val runnable = Runnable { maybeRelisten() }
        relistenFallback = runnable
        handler.postDelayed(runnable, delay)
    }

    private fun maybeRelisten() {
        relistenFallback?.let { handler.removeCallbacks(it) }
        relistenFallback = null
        if (!sessionActive || listening || pending != null) return
        handler.postDelayed({
            if (sessionActive && !listening && pending == null) startListening()
        }, 450)
    }

    private fun speakNow(text: String): Boolean {
        // A muted media stream makes even a working voice inaudible;
        // the user explicitly asked for a spoken answer, so lift a
        // zero volume to a moderate level and say so on screen.
        val audio = getSystemService(AUDIO_SERVICE) as AudioManager
        var volumeNote = ""
        if (audio.getStreamVolume(AudioManager.STREAM_MUSIC) == 0) {
            val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            audio.setStreamVolume(
                AudioManager.STREAM_MUSIC, (max / 3).coerceAtLeast(1), 0,
            )
            volumeNote = "\nصدای رسانه گوشی صفر بود و برای شنیدن پاسخ بیشتر شد."
        }
        val spoken = if (ttsPersianAvailable) text else PersianSpeech.phonetic(text)
        val result = tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "baios-voice")
        if (result == TextToSpeech.ERROR) {
            status = "$text\nخواندن صوتی انجام نشد؛ پاسخ روی صفحه نوشته شده است.$volumeNote"
            return false
        }
        if (volumeNote.isNotEmpty()) status = text + volumeNote
        return result == TextToSpeech.SUCCESS
    }

    private fun openTtsSettings() {
        try {
            startActivity(Intent("com.android.settings.TTS_SETTINGS"))
        } catch (e: Exception) {
            status = "تنظیمات صدای گوشی باز نشد؛ لازم نیست چیزی نصب کنی: پاسخ‌ها با تلفظ جایگزین خوانده می‌شوند."
        }
    }

    private fun toggleSession() {
        if (sessionActive) endSession(speak = true) else startSession()
    }

    private fun startSession() {
        tts?.stop()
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
            "reminder_minutes", "timer_minutes" -> {
                val minutes = cmd.minutes ?: 0
                if (minutes <= 0) say("زمان را هم بگو؛ مثلاً: ده دقیقه بعد خبرم کن.")
                else {
                    Handler(Looper.getMainLooper()).postDelayed({
                        tools.vibrate(longArrayOf(0, 500, 200, 500, 200, 800))
                        say("وقتش شد؛ یادآوری ${PersianSpeech.number(minutes)} دقیقه‌ای تمام شد.")
                    }, minutes * 60_000L)
                    say("یادآوری ${PersianSpeech.number(minutes)} دقیقه‌ای تنظیم شد؛ تا وقتی اپ باز است خبرت می‌کنم.")
                }
            }
            "camera_open" -> { endSession(speak = false); tools.openCamera(false); status = "دوربین باز شد؛ جلسه گفت‌وگو بسته شد." }
            "camera_selfie" -> { endSession(speak = false); tools.openCamera(true); status = "دوربین سلفی باز شد؛ جلسه گفت‌وگو بسته شد." }
            "music_play" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY); say("فرمان پخش موسیقی فرستاده شد.") }
            "music_pause" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); say("فرمان توقف موسیقی فرستاده شد.") }
            "music_next" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); say("فرمان آهنگ بعدی فرستاده شد.") }
            "music_prev" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); say("فرمان آهنگ قبلی فرستاده شد.") }
            "offers_show" -> say("پیشنهادها در بخش «محله من» دیده می‌شوند؛ فقط از مغازه‌هایی که خودت دنبال می‌کنی.")
            "wallet_show" -> say("کارت عضویت و پیشنهاد ذخیره‌شده در بخش «کیف من» است.")
            "help" -> say("می‌توانی بگویی: بایوس چراغ‌قوه را روشن کن، ساعت چنده، باتری چقدر مانده، یادت باشه نان بخرم؛ برای بستن جلسه بگو تمام.")
            else -> say("«${cmd.text}» را نفهمیدم و حدس نمی‌زنم؛ از دکمه‌ها استفاده کن یا بگو راهنما.")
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
                tools.prepareCall("")
                status = "شماره‌گیر باز شد؛ شماره را بررسی کن و دکمه تماس را خودت بزن."
            }
            "web_search" -> tools.openWebSearch(cmd.body.ifBlank { cmd.text })
            "maps_search" -> tools.openMapsSearch(cmd.body.ifBlank { cmd.text })
            else -> status = "این فرمان در نسخه نخست فقط پس از آزمون گسترده فعال می‌شود."
        }
    }

    @Composable
    private fun VoiceScreen() {
        var typed by remember { mutableStateOf("") }
        val green = Color(0xFF0B3D2E)
        val gold = Color(0xFFC9A227)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFFF4F1E6))
                .verticalScroll(rememberScrollState())
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text("فرمان صوتی ابزار هوشمند", fontSize = 22.sp, color = green)
            Text(
                "یک بار لمس کن تا جلسه گفت‌وگو شروع شود؛ بعد از هر پاسخ میکروفون برای فرمان بعدی باز می‌شود. بگو «بایوس چراغ‌قوه را روشن کن» و برای بستن بگو «تمام». شنود دائمی پس‌زمینه نداریم.",
                fontSize = 13.sp, color = Color(0xFF5B665F)
            )
            Button(
                onClick = { toggleSession() },
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (sessionActive) Color(0xFFB3261E) else gold
                )
            ) { Text(if (sessionActive) "■" else "🎙", fontSize = 36.sp) }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .background(
                            if (listening) Color(0xFFB3261E)
                            else if (sessionActive) gold
                            else Color(0xFF9AA39C),
                            CircleShape,
                        )
                )
                Text(
                    when {
                        listening -> "در حال شنیدن — فرمان را بگو"
                        sessionActive -> "جلسه روشن است — پاسخ تمام شود، دوباره گوش می‌دهم"
                        else -> "میکروفون بسته است"
                    },
                    fontSize = 14.sp,
                    color = if (listening) Color(0xFFB3261E) else green,
                )
            }
            Text(status, fontSize = 16.sp, color = green)
            if (ttsMissingState.value) {
                Text(
                    "صدای فارسی روی این گوشی نیست و در فهرست نصب هم نمی‌آید؛ لازم نیست چیزی نصب کنی. پاسخ ساعت و باتری با تلفظ جایگزین خوانده می‌شود تا واقعاً شنیده شود.",
                    fontSize = 13.sp, color = Color(0xFF5B665F),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = { runCommand("ساعت چنده") },
                        modifier = Modifier.weight(1f),
                    ) { Text("🔊 آزمایش صدا") }
                    OutlinedButton(
                        onClick = { openTtsSettings() },
                        modifier = Modifier.weight(1f),
                    ) { Text("تنظیمات صدای گوشی") }
                }
            }
            OutlinedTextField(
                value = typed,
                onValueChange = { typed = it },
                label = { Text("یا فرمان را بنویس") },
                modifier = Modifier.fillMaxWidth()
            )
            Button(
                onClick = { if (typed.isNotBlank()) runCommand(typed) },
                colors = ButtonDefaults.buttonColors(containerColor = green),
                modifier = Modifier.fillMaxWidth()
            ) { Text("اجرا کن") }
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(onClick = { runCommand("چراغ قوه روشن کن") }, modifier = Modifier.weight(1f),
                    colors = ButtonDefaults.buttonColors(containerColor = gold)) {
                    Text("🔦 روشن", color = green)
                }
                OutlinedButton(onClick = { runCommand("چراغ قوه خاموش") }, modifier = Modifier.weight(1f)) {
                    Text("خاموش")
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = { runCommand("ویبره کن") }, modifier = Modifier.weight(1f)) { Text("📳 ویبره") }
                OutlinedButton(onClick = { runCommand("باتری چقدر مانده") }, modifier = Modifier.weight(1f)) { Text("🔋 باتری") }
                OutlinedButton(onClick = { runCommand("ساعت چنده") }, modifier = Modifier.weight(1f)) { Text("🕐 ساعت") }
            }
            OutlinedButton(onClick = { finish() }, modifier = Modifier.fillMaxWidth()) {
                Text("بازگشت به جعبه‌ابزار")
            }
        }
        pending?.let { cmd ->
            AlertDialog(
                onDismissRequest = { cancelPending() },
                title = { Text("پیش‌نمایش فرمان حساس") },
                text = {
                    Text(
                        "شنیده شد: «${cmd.text}»\n" +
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
}
