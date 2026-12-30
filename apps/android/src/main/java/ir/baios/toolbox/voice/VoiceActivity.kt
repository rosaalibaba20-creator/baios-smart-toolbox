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
import ir.baios.toolbox.tinyasr.TinyAsrRecognizer
import ir.baios.toolbox.tinyasr.TinyAsrStore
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
    internal val tools by lazy { PhoneTools(this) }
    internal var recognizer: SpeechRecognizer? = null
    internal var tinyAsr: TinyAsrRecognizer? = null
    internal var tinyAsrFailedThisSession = false
    internal var speechFallbackThisSession = false
    internal val speechEngineOptionsState = mutableStateOf<List<SpeechEngineOption>>(emptyList())
    internal val selectedSpeechEngineState = mutableStateOf<SpeechEngineOption?>(null)
    internal val speechEngineOptions: List<SpeechEngineOption>
        get() = speechEngineOptionsState.value
    internal val selectedSpeechEngine: SpeechEngineOption?
        get() = selectedSpeechEngineState.value
    internal var tinyAsrGeneration = 0
    internal val heardState = mutableStateOf("")
    internal val statusState = mutableStateOf(
        "دکمه میکروفون را یک بار لمس کن و بگو: «بایوس چراغ‌قوه را روشن کن»، بعد «ساعت چنده»، و برای بستن «تمام»"
    )
    internal var status: String
        get() = statusState.value
        set(value) { statusState.value = value }
    internal val pendingState = mutableStateOf<VoiceCommand?>(null)
    internal var pending: VoiceCommand?
        get() = pendingState.value
        set(value) { pendingState.value = value }
    // «با روحام تماس بگیر»: when several contacts match, the user picks
    // one by touch; nothing is dialed automatically.
    internal val contactChoicesState = mutableStateOf<List<ContactCandidate>>(emptyList())
    internal var contactChoices: List<ContactCandidate>
        get() = contactChoicesState.value
        set(value) { contactChoicesState.value = value }
    internal var contactChoicesFor: String = ""
    // Nearby executable commands shown under the reply when a heard
    // phrase matches nothing (rosa, 2026-12-29); tapping one runs it.
    internal val nearbyCommandsState = mutableStateOf<List<VoiceGuideEntry>>(emptyList())
    internal var nearbyCommands: List<VoiceGuideEntry>
        get() = nearbyCommandsState.value
        set(value) { nearbyCommandsState.value = value }
    internal var awaitingContactPermission: VoiceCommand? = null
    internal val listeningState = mutableStateOf(false)
    internal var listening: Boolean
        get() = listeningState.value
        set(value) { listeningState.value = value }
    internal val sessionState = mutableStateOf(false)
    internal var sessionActive: Boolean
        get() = sessionState.value
        set(value) { sessionState.value = value }
    internal val autoRelistenState = mutableStateOf(true)
    internal var autoRelisten: Boolean
        get() = autoRelistenState.value
        set(value) { autoRelistenState.value = value }
    internal val handler = Handler(Looper.getMainLooper())
    // Guards against callbacks from a recognizer that was already
    // replaced or cancelled when the session ended.
    internal var listenGeneration = 0
    internal var consecutiveMisses = 0
    internal var relistenFallback: Runnable? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        refreshSpeechEngines()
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
        } else if (requestCode == 42) {
            val cmd = awaitingContactPermission
            awaitingContactPermission = null
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && cmd != null) {
                resolveContactCall(cmd)
            } else {
                status = "مجوز مخاطبین داده نشد؛ شماره‌ای پیدا نمی‌کنم و شماره‌گیر خالی هم باز نمی‌کنم. " +
                    "اگر خواستی، فرمان تماس را دوباره بگو و مجوز مخاطبین را بده."
            }
        }
    }

    override fun onPause() {
        // No background listening: leaving this screen ends the session.
        endSession(speak = false)
        super.onPause()
    }

    override fun onDestroy() {
        endSession(speak = false)
        tinyAsr?.destroy()
        recognizer?.destroy()
        super.onDestroy()
    }

    /** Text-first reply (rosa, 2026-12-23): Persian speech output is
     *  not supported reliably on her phone, so the answer is shown in
     *  large clear text on screen and is NOT read aloud. The session
     *  then reopens the microphone for the next command. */
    internal fun say(text: String) {
        status = text
        listenGeneration++
        tinyAsr?.stop()
        recognizer?.cancel()
        listening = false
        scheduleRelistenFallback()
    }

    internal fun scheduleRelistenFallback(delayMs: Long = 1_400L) {
        relistenFallback?.let { handler.removeCallbacks(it) }
        if (!sessionActive || !autoRelisten) return
        val runnable = Runnable { maybeRelisten() }
        relistenFallback = runnable
        handler.postDelayed(runnable, delayMs)
    }

    internal fun maybeRelisten() {
        relistenFallback?.let { handler.removeCallbacks(it) }
        relistenFallback = null
        if (!sessionActive || !autoRelisten || listening || pending != null || contactChoices.isNotEmpty()) return
        handler.postDelayed({
            if (sessionActive && !listening && pending == null && contactChoices.isEmpty()) startListening()
        }, 350)
    }

    internal fun refreshSpeechEngines() {
        val options = SpeechEngineSelection.options(this)
        speechEngineOptionsState.value = options
        selectedSpeechEngineState.value = SpeechEngineSelection.selected(this, options)
    }

    /** Quick model switch beside the microphone (rosa, 2026-12-30).
     * The choice is saved on this phone and used from the next listen;
     * switching while listening restarts only the current listen. */
    internal fun selectSpeechEngine(option: SpeechEngineOption) {
        SpeechEngineSelection.save(this, option.id)
        selectedSpeechEngineState.value = option
        tinyAsrFailedThisSession = false
        speechFallbackThisSession = false
        status = if (option.ready) {
            "مدل تبدیل صدا به متن: «${option.labelFa}» انتخاب شد."
        } else {
            "«${option.labelFa}» هنوز آماده نیست؛ تا کامل شدن نصبش از گوگل / پیش‌فرض گوشی استفاده می‌کنم."
        }
        if (sessionActive && pending == null && contactChoices.isEmpty()) {
            listenGeneration++
            tinyAsr?.stop()
            recognizer?.cancel()
            listening = false
            handler.postDelayed({ if (sessionActive && !listening) startListening() }, 350)
        }
    }

    internal fun toggleSession() {
        if (sessionActive) endSession(speak = true) else startSession()
    }

    internal fun startSession() {
        sessionActive = true
        tinyAsrFailedThisSession = false
        speechFallbackThisSession = false
        consecutiveMisses = 0
        status = "جلسه گفت‌وگو روشن شد؛ فرمانت را بگو، مثلاً «بایوس چراغ‌قوه را روشن کن». برای بستن بگو «تمام» یا دوباره لمس کن."
        startListening()
    }

    internal fun endSession(speak: Boolean, message: String = "جلسه گفت‌وگو تمام شد؛ میکروفون بسته است.") {
        val wasActive = sessionActive
        sessionActive = false
        listenGeneration++
        relistenFallback?.let { handler.removeCallbacks(it) }
        relistenFallback = null
        tinyAsr?.stop()
        recognizer?.cancel()
        listening = false
        if (!wasActive) return
        if (speak) say(message) else status = message
    }

    internal fun startListening() {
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
        refreshSpeechEngines()
        val selectedEngine = selectedSpeechEngine
        val tinyStore = TinyAsrStore(this)
        if (!tinyAsrFailedThisSession && !speechFallbackThisSession &&
            selectedEngine?.id == SpeechEngineSelection.TINYASR_ID && tinyStore.isInstalled()
        ) {
            tinyStore.enabled = true
            listenGeneration++
            val generation = listenGeneration
            tinyAsrGeneration = generation
            listening = true
            status = "🔴 با TinyASR روی گوشی گوش می‌دهم… فرمان را بگو یا بگو «تمام»."
            if (tinyAsr == null) {
                tinyAsr = TinyAsrRecognizer(
                    context = this,
                    store = tinyStore,
                    onPartial = { partial ->
                        if (tinyAsrGeneration == listenGeneration && sessionActive) {
                            heardState.value = partial
                            status = "شنیدم: «$partial»…"
                        }
                    },
                    onFinal = { heard ->
                        if (tinyAsrGeneration == listenGeneration && sessionActive) {
                            listening = false
                            heardState.value = heard
                            consecutiveMisses = 0
                            runCommand(heard)
                        }
                    },
                    onError = { error ->
                        if (tinyAsrGeneration == listenGeneration && sessionActive) {
                            listening = false
                            when (error) {
                                "timeout" -> endSession(
                                    speak = true,
                                    message = "چند ثانیه سکوت شد؛ جلسه گفت‌وگو بسته شد و میکروفون خاموش است."
                                )
                                "no_match" -> onMiss("فرمان فهمیده نشد")
                                else -> {
                                    // Honest fallback: one TinyASR failure
                                    // switches this session to Android's
                                    // recognizer instead of looping.
                                    tinyAsrFailedThisSession = true
                                    status = "TinyASR آماده نشد ($error)؛ با روش فعلی گوشی ادامه می‌دهم."
                                    handler.postDelayed({
                                        if (sessionActive && !listening) startListening()
                                    }, 500)
                                }
                            }
                        }
                    }
                )
            }
            tinyAsr?.start()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            sessionActive = false
            status = "تشخیص گفتار روی این گوشی در دسترس نیست؛ فرمان را در کادر بنویس."
            return
        }
        listenGeneration++
        recognizer?.destroy()
        val chosenComponent = if (speechFallbackThisSession) null else selectedEngine?.component
        val sr = runCatching {
            if (chosenComponent != null) {
                SpeechRecognizer.createSpeechRecognizer(this, chosenComponent)
            } else {
                SpeechRecognizer.createSpeechRecognizer(this)
            }
        }.getOrElse {
            speechFallbackThisSession = true
            SpeechRecognizer.createSpeechRecognizer(this)
        }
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
                        if (!speechFallbackThisSession &&
                            selectedEngine?.id != SpeechEngineSelection.DEFAULT_ID
                        ) {
                            // Honest fallback: the chosen installed model
                            // failed once, so this session continues with
                            // Google / the phone default instead of looping.
                            speechFallbackThisSession = true
                            status = "مدل «${selectedEngine?.labelFa}» پاسخ نداد (کد $error)؛ " +
                                "در همین جلسه با گوگل / پیش‌فرض گوشی ادامه می‌دهم."
                            if (sessionActive) {
                                handler.postDelayed({
                                    if (sessionActive && !listening) startListening()
                                }, 500)
                            }
                        } else if (sessionActive) {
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
        val engineLabel = if (speechFallbackThisSession || selectedEngine?.ready == false) {
            "گوگل / پیش‌فرض گوشی"
        } else {
            selectedEngine?.labelFa ?: "گوگل / پیش‌فرض گوشی"
        }
        status = if (sessionActive) {
            "🔴 با «$engineLabel» گوش می‌دهم… فرمان بعدی را بگو یا بگو «تمام»."
        } else {
            "با «$engineLabel» گوش می‌دهم… میکروفون فقط برای همین فرمان روشن است."
        }
        sr.startListening(intent)
    }

    /** One unclear turn gets a spoken retry; a second in a row closes
     *  the session instead of looping forever. */
    internal fun onMiss(reason: String) {
        consecutiveMisses++
        if (sessionActive && consecutiveMisses >= 2) {
            endSession(speak = true, message = "$reason؛ جلسه گفت‌وگو بسته شد و میکروفون خاموش است.")
        } else if (sessionActive) {
            say("$reason؛ دوباره بگو، یا بگو «تمام».")
        } else {
            status = "$reason؛ دوباره بگو یا بنویس."
        }
    }

    /** Run a command tapped in the «؟» list or the nearby list:
     *  close the microphone first so the tap is not competing with
     *  a live recognizer, then go through the exact same parser
     *  and risk rules as a spoken command. */
    internal fun runTappedCommand(phrase: String) {
        listenGeneration++
        tinyAsr?.stop()
        recognizer?.cancel()
        listening = false
        nearbyCommands = emptyList()
        runCommand(phrase)
    }

    internal fun runCommand(raw: String) {
        heardState.value = raw
        val cmd = VoiceCommandParser.parse(raw)
        if (cmd.action == "unknown") {
            // No matching command: do not guess, but show the
            // closest executable commands under the reply so the
            // user can tap one or learn its exact spoken format.
            nearbyCommands = VoiceCommandsGuideOps.nearby(raw)
            say(
                "«${cmd.text}» را نفهمیدم و حدس نمی‌زنم. " +
                    "نزدیک‌ترین فرمان‌های قابل اجرا را پایین صفحه گذاشتم؛ " +
                    "یکی را لمس کن تا اجرا شود، یا با همان قالب گفته شود."
            )
            return
        }
        nearbyCommands = emptyList()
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
                tinyAsr?.stop()
                recognizer?.cancel()
                listening = false
                if (cmd.action == "call_prepare") {
                    // Look the name up in contacts first; the preview
                    // then shows the real name + number for touch
                    // confirmation instead of an empty dialer.
                    prepareContactCall(cmd)
                } else {
                    pending = cmd
                    status = "پیش‌نمایش فرمان حساس آماده است؛ تأیید فقط با لمس انجام می‌شود."
                }
            }
            else -> executeGreen(cmd)
        }
    }


    internal fun prefs() = getSharedPreferences("baios-voice", MODE_PRIVATE)
    internal fun storedList(key: String): List<String> =
        prefs().getString(key, "").orEmpty().lines().filter { it.isNotBlank() }
    internal fun addToList(key: String, value: String): Boolean {
        val items = storedList(key)
        if (value in items) return false
        prefs().edit().putString(key, (items + value).joinToString("\n")).apply()
        return true
    }
    internal fun selectedShortcuts(): Set<String> =
        prefs().getStringSet("shortcuts", setOf("ساعت", "ماشین حساب", "گالری", "تنظیمات")) ?: emptySet()
}
