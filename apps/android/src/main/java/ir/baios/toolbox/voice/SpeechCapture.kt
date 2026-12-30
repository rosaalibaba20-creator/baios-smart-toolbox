package ir.baios.toolbox.voice

import android.content.Context
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import ir.baios.toolbox.tinyasr.TinyAsrRecognizer
import ir.baios.toolbox.tinyasr.TinyAsrStore

/**
 * One-shot speech capture used by microphones outside the continuous
 * assistant. It reads the single Settings choice every time and, when that
 * model is unavailable or fails, automatically tries the next ready model.
 */
class SpeechCapture(
    context: Context,
    private val onResult: (String) -> Unit,
    private val onStatus: (String) -> Unit = {},
    private val onError: (String) -> Unit = {},
) {
    private val appContext = context.applicationContext
    private val handler = Handler(Looper.getMainLooper())
    private val failedIds = mutableSetOf<String>()
    private var generation = 0
    private var promptFa = "بگویید"
    private var recognizer: SpeechRecognizer? = null
    private var tinyAsr: TinyAsrRecognizer? = null

    fun start(promptFa: String = "بگویید") {
        this.promptFa = promptFa
        failedIds.clear()
        generation++
        startNext(generation)
    }

    fun stop() {
        generation++
        recognizer?.cancel()
        tinyAsr?.stop()
    }

    fun destroy() {
        stop()
        recognizer?.destroy()
        recognizer = null
        tinyAsr?.destroy()
        tinyAsr = null
    }

    private fun startNext(gen: Int) {
        if (gen != generation) return
        val options = SpeechEngineSelection.options(appContext)
        val option = SpeechEngineSelection.fallbackOrder(appContext, options, failedIds)
            .firstOrNull()
        if (option == null) {
            onError("هیچ مدل تبدیل صدا به متن در دسترس نیست؛ متن را بنویسید.")
            return
        }
        onStatus("با «${option.labelFa}» گوش می‌دهم…")
        if (option.id == SpeechEngineSelection.TINYASR_ID) startTiny(option, gen)
        else startAndroid(option, gen)
    }

    private fun failAndFallback(option: SpeechEngineOption, gen: Int, reason: String) {
        if (gen != generation) return
        failedIds += option.id
        val options = SpeechEngineSelection.options(appContext)
        val next = SpeechEngineSelection.fallbackOrder(appContext, options, failedIds)
            .firstOrNull()
        if (next == null) {
            onError("مدل «${option.labelFa}» پاسخ نداد ($reason) و مدل جایگزین در دسترس نیست؛ متن را بنویسید.")
            return
        }
        onStatus("مدل «${option.labelFa}» در دسترس نیست؛ خودکار با «${next.labelFa}» ادامه می‌دهم…")
        handler.postDelayed({ startNext(gen) }, 350)
    }

    private fun startTiny(option: SpeechEngineOption, gen: Int) {
        val store = TinyAsrStore(appContext)
        if (!store.isInstalled()) {
            failAndFallback(option, gen, "مدل کامل نصب نیست")
            return
        }
        // Settings/fallback is authoritative for this capture.
        store.enabled = true
        tinyAsr?.destroy()
        val rec = TinyAsrRecognizer(
            context = appContext,
            store = store,
            onPartial = { partial ->
                if (gen == generation && partial.isNotBlank()) onStatus("شنیدم: «$partial»…")
            },
            onFinal = { heard ->
                if (gen == generation) {
                    if (heard.isBlank()) onError("چیزی شنیده نشد؛ دوباره میکروفون را بزنید.")
                    else onResult(heard.trim())
                }
            },
            onError = { error ->
                if (gen == generation) {
                    if (error == "no_match" || error == "timeout") {
                        onError("چیزی شنیده نشد؛ دوباره میکروفون را بزنید.")
                    } else {
                        failAndFallback(option, gen, error)
                    }
                }
            },
        )
        tinyAsr = rec
        rec.start()
    }

    private fun startAndroid(option: SpeechEngineOption, gen: Int) {
        if (!SpeechRecognizer.isRecognitionAvailable(appContext)) {
            failAndFallback(option, gen, "تشخیص گفتار گوشی در دسترس نیست")
            return
        }
        recognizer?.destroy()
        val sr = runCatching {
            if (option.component != null) {
                SpeechRecognizer.createSpeechRecognizer(appContext, option.component)
            } else {
                SpeechRecognizer.createSpeechRecognizer(appContext)
            }
        }.getOrElse {
            failAndFallback(option, gen, it.message ?: "ساخته نشد")
            return
        }
        recognizer = sr
        sr.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle?) {
                if (gen != generation) return
                val heard = results
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (heard.isBlank()) onError("چیزی شنیده نشد؛ دوباره میکروفون را بزنید.")
                else onResult(heard)
            }
            override fun onError(error: Int) {
                if (gen != generation) return
                when (error) {
                    SpeechRecognizer.ERROR_NO_MATCH,
                    SpeechRecognizer.ERROR_SPEECH_TIMEOUT ->
                        onError("چیزی شنیده نشد؛ دوباره میکروفون را بزنید.")
                    SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS ->
                        onError("برای شنیدن صدا، اجازه میکروفون لازم است.")
                    SpeechRecognizer.ERROR_RECOGNIZER_BUSY ->
                        handler.postDelayed({ startNext(gen) }, 700)
                    else -> failAndFallback(option, gen, "کد $error")
                }
            }
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onPartialResults(partialResults: Bundle?) {
                if (gen != generation) return
                val partial = partialResults
                    ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    ?.firstOrNull()?.trim().orEmpty()
                if (partial.isNotBlank()) onStatus("شنیدم: «$partial»…")
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val intent = android.content.Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "fa-IR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, promptFa)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
        }
        runCatching { sr.startListening(intent) }
            .onFailure { failAndFallback(option, gen, it.message ?: "شروع نشد") }
    }
}
