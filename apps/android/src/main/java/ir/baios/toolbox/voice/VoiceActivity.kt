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
import android.speech.tts.TextToSpeech
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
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
import java.util.Date
import java.util.Locale

/** Voice command center for the customer toolbox (board cards 3 and 7).
 *  Green commands run with the result shown; yellow commands only prepare
 *  an intent after a full preview and a touch confirmation; red commands
 *  are refused. The microphone opens only when the user taps the mic
 *  button, and a typed-command box always works as a fallback. */
class VoiceActivity : ComponentActivity() {
    private val tools by lazy { PhoneTools(this) }
    private var recognizer: SpeechRecognizer? = null
    private var tts: TextToSpeech? = null
    private val statusState = mutableStateOf(
        "بگو یا بنویس: «چراغ‌قوه‌ام را روشن کن»، «ساعت چنده»، «یادت باشه نان بخرم»، «ده دقیقه بعد خبرم کن»"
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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        tts = TextToSpeech(this) { code ->
            if (code == TextToSpeech.SUCCESS) tts?.language = Locale("fa", "IR")
        }
        setContent {
            MaterialTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    VoiceScreen()
                }
            }
        }
    }

    override fun onDestroy() {
        recognizer?.destroy()
        tts?.shutdown()
        super.onDestroy()
    }

    private fun say(text: String) {
        status = text
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "baios-voice")
    }

    private fun startListening() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO)
            != PackageManager.PERMISSION_GRANTED
        ) {
            ActivityCompat.requestPermissions(
                this, arrayOf(Manifest.permission.RECORD_AUDIO), 41
            )
            status = "برای فرمان صوتی مجوز میکروفون لازم است؛ اگر ندادی، فرمان را در کادر بنویس."
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            status = "تشخیص گفتار روی این گوشی در دسترس نیست؛ فرمان را در کادر بنویس."
            return
        }
        recognizer?.destroy()
        val sr = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                listening = false
                val heard = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull().orEmpty()
                if (heard.isBlank()) status = "چیزی شنیده نشد؛ دوباره بگو یا بنویس."
                else runCommand(heard)
            }
            override fun onError(error: Int) {
                listening = false
                status = "شنیده نشد (کد $error)؛ دوباره بگو یا فرمان را بنویس."
            }
            override fun onReadyForSpeech(params: Bundle?) { listening = true }
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { listening = false }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(
                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM
            )
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "فرمانت را بگو")
        }
        status = "گوش می‌دهم… میکروفون فقط برای همین فرمان روشن است."
        sr.startListening(intent)
    }

    private fun runCommand(raw: String) {
        val cmd = VoiceCommandParser.parse(raw)
        when (cmd.risk) {
            VoiceRisk.RED ->
                say("«${cmd.text}» در دامنه اولیه با فرمان صوتی انجام نمی‌شود.")
            VoiceRisk.YELLOW -> pending = cmd
            VoiceRisk.GREEN -> executeGreen(cmd)
        }
    }

    private fun executeGreen(cmd: VoiceCommand) {
        when (cmd.action) {
            "flashlight_on" ->
                say(if (tools.setFlashlight(true)) "چراغ‌قوه روشن شد؛ دکمه خاموش در همین صفحه است."
                    else "چراغ دوربین این گوشی در دسترس نشد.")
            "flashlight_off" -> { tools.setFlashlight(false); say("چراغ‌قوه خاموش شد.") }
            "vibrate" -> { tools.vibrate(); say("ویبره انجام شد.") }
            "volume_up" -> { tools.adjustVolume(true); say("صدای رسانه بیشتر شد.") }
            "volume_down" -> { tools.adjustVolume(false); say("صدای رسانه کمتر شد.") }
            "battery" -> {
                val b = tools.batteryPercent()
                say(if (b == null) "وضعیت باتری خوانده نشد."
                    else "شارژ باتری ${b.first} درصد است${if (b.second) " و در حال شارژ است" else ""}.")
            }
            "time_now" -> say(
                "ساعت " + SimpleDateFormat("HH:mm", Locale("fa", "IR")).format(Date()) + " است."
            )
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
                        tools.vibrate(longArrayOf(0, 400, 200, 400))
                        say("وقتش شد؛ یادآوری ${minutes} دقیقه‌ای تمام شد.")
                    }, minutes * 60_000L)
                    say("یادآوری ${minutes} دقیقه‌ای تنظیم شد؛ تا وقتی اپ باز است خبرت می‌کنم.")
                }
            }
            "camera_open" -> { tools.openCamera(false); status = "دوربین باز شد." }
            "camera_selfie" -> { tools.openCamera(true); status = "دوربین سلفی باز شد." }
            "music_play" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PLAY); say("فرمان پخش موسیقی فرستاده شد.") }
            "music_pause" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PAUSE); say("فرمان توقف موسیقی فرستاده شد.") }
            "music_next" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_NEXT); say("فرمان آهنگ بعدی فرستاده شد.") }
            "music_prev" -> { tools.mediaKey(android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS); say("فرمان آهنگ قبلی فرستاده شد.") }
            "offers_show" -> say("پیشنهادها در بخش «محله من» دیده می‌شوند؛ فقط از مغازه‌هایی که خودت دنبال می‌کنی.")
            "wallet_show" -> say("کارت عضویت و پیشنهاد ذخیره‌شده در بخش «کیف من» است.")
            "help" -> say("می‌توانی بگویی: چراغ‌قوه روشن کن، ساعت چنده، باتری چقدر مانده، یادت باشه نان بخرم، ده دقیقه بعد خبرم کن.")
            else -> say("«${cmd.text}» را نفهمیدم و حدس نمی‌زنم؛ از دکمه‌ها استفاده کن یا بگو راهنما.")
        }
    }

    private fun confirmPending(cmd: VoiceCommand) {
        pending = null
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
                "میکروفون فقط وقتی دکمه را می‌زنی روشن می‌شود؛ شنود دائمی نداریم.",
                fontSize = 13.sp, color = Color(0xFF5B665F)
            )
            Button(
                onClick = { startListening() },
                modifier = Modifier.size(96.dp),
                shape = CircleShape,
                colors = ButtonDefaults.buttonColors(containerColor = gold)
            ) { Text(if (listening) "…" else "🎙", fontSize = 36.sp) }
            Text(status, fontSize = 16.sp, color = green)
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
                onDismissRequest = { pending = null },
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
                    OutlinedButton(onClick = { pending = null }) { Text("لغو") }
                }
            )
        }
    }
}
