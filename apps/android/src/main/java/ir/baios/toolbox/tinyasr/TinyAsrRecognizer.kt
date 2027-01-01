package ir.baios.toolbox.tinyasr

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import org.json.JSONObject
import java.io.ByteArrayInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.sqrt

/**
 * On-device TinyASR through its official WebAssembly build.
 *
 * The model is not in the APK: [TinyAsrStore] holds the user-imported
 * official Persian pack and Silero VAD in app-private storage. A local
 * WebView is only the WASM host; every request is intercepted and only
 * the bundled engine plus those two private files are served. No audio
 * or text leaves the phone. If loading fails, the caller falls back to
 * Android's recognizer.
 */
class TinyAsrRecognizer(
    context: Context,
    private val store: TinyAsrStore,
    private val onPartial: (String) -> Unit,
    private val onFinal: (String) -> Unit,
    private val onError: (String) -> Unit,
) {
    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private var webView: WebView? = null
    private var ready = false
    private var loading = false
    private var listening = false
    private var generation = 0
    private var audioThread: Thread? = null
    @Volatile private var stopAudio = false

    fun start() {
        if (!store.isReady()) {
            onError("مدل TinyASR آماده نیست")
            return
        }
        generation++
        val gen = generation
        ensureWebView()
        if (ready) beginUtterance(gen) else if (!loading) loadEngine(gen)
    }

    fun stop() {
        generation++
        stopAudio = true
        listening = false
        webView?.evaluateJavascript("window.baiosTinyAsr&&window.baiosTinyAsr.stop()", null)
    }

    fun destroy() {
        stop()
        webView?.destroy()
        webView = null
        ready = false
        loading = false
    }

    @SuppressLint("SetJavaScriptEnabled", "AddJavascriptInterface")
    private fun ensureWebView() {
        if (webView != null) return
        webView = WebView(appContext).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = false
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            settings.mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
            addJavascriptInterface(Bridge(), "BaiosTinyAsr")
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean = true

                override fun shouldInterceptRequest(
                    view: WebView,
                    request: WebResourceRequest,
                ): WebResourceResponse {
                    val uri = request.url
                    if (uri.host != "baios.local") return emptyResponse()
                    return when (uri.path) {
                        "/tinyasr.wasm.b64" -> assetResponse(
                            "tinyasr/tinyasr.wasm.b64", "text/plain"
                        )
                        "/fa.tzf" -> fileResponse(store.modelFile)
                        "/silero_vad.onnx" -> fileResponse(store.vadFile)
                        else -> emptyResponse()
                    }
                }
            }
            val html = appContext.assets.open("tinyasr/index.html")
                .bufferedReader().use { it.readText() }
            loadDataWithBaseURL("https://baios.local/", html, "text/html", "utf-8", null)
        }
    }

    private fun assetResponse(path: String, mime: String): WebResourceResponse =
        WebResourceResponse(mime, null, appContext.assets.open(path))

    private fun fileResponse(file: java.io.File): WebResourceResponse =
        if (file.isFile) WebResourceResponse(
            "application/octet-stream", null, file.inputStream()
        ) else emptyResponse()

    private fun emptyResponse(): WebResourceResponse =
        WebResourceResponse(
            "text/plain", "utf-8", 404, "Not found", emptyMap(),
            ByteArrayInputStream(ByteArray(0))
        )

    private fun loadEngine(gen: Int) {
        loading = true
        // The page script defines baiosTinyAsr synchronously; retry for a
        // short while in case loadDataWithBaseURL has not run it yet.
        var attempts = 0
        fun attempt() {
            if (gen != generation) { loading = false; return }
            webView?.evaluateJavascript(
                "!!(window.baiosTinyAsr&&window.baiosTinyAsr.load)"
            ) { value ->
                if (gen != generation) { loading = false; return@evaluateJavascript }
                if (value == "true") {
                    webView?.evaluateJavascript("window.baiosTinyAsr.load()", null)
                } else if (++attempts < 40) {
                    main.postDelayed({ attempt() }, 100)
                } else {
                    loading = false
                    onError("موتور TinyASR روی این گوشی شروع نشد")
                }
            }
        }
        attempt()
    }

    private fun beginUtterance(gen: Int) {
        if (gen != generation || listening) return
        listening = true
        stopAudio = false
        webView?.evaluateJavascript("window.baiosTinyAsr.start()", null)
        audioThread = Thread({ recordLoop(gen) }, "baios-tinyasr-audio").apply {
            isDaemon = true
            start()
        }
    }

    @SuppressLint("MissingPermission") // caller checks RECORD_AUDIO first
    private fun recordLoop(gen: Int) {
        val sampleRate = 16_000
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) {
            postError(gen, "میکروفون برای TinyASR آماده نشد")
            return
        }
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.VOICE_RECOGNITION,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                maxOf(minBuffer, sampleRate)
            )
        } catch (e: SecurityException) {
            postError(gen, "مجوز میکروفون داده نشده است")
            return
        }
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            postError(gen, "میکروفون برای TinyASR آماده نشد")
            return
        }
        val samples = ShortArray(1_600) // 100 ms at 16 kHz
        val startedAt = System.currentTimeMillis()
        var lastSpeechAt = 0L
        var heardSpeech = false
        try {
            recorder.startRecording()
            while (!stopAudio && gen == generation) {
                val read = recorder.read(samples, 0, samples.size)
                if (read <= 0) continue
                var sum = 0.0
                for (i in 0 until read) {
                    val v = samples[i] / 32768.0
                    sum += v * v
                }
                val rms = sqrt(sum / read)
                val now = System.currentTimeMillis()
                if (rms > 0.012) {
                    heardSpeech = true
                    lastSpeechAt = now
                }
                val bytes = ByteBuffer.allocate(read * 2)
                    .order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until read) bytes.putShort(samples[i])
                val encoded = Base64.encodeToString(bytes.array(), Base64.NO_WRAP)
                main.post {
                    if (!stopAudio && gen == generation) {
                        webView?.evaluateJavascript(
                            "window.baiosTinyAsr.audio('$encoded')", null
                        )
                    }
                }
                if (!heardSpeech && now - startedAt > 8_000) {
                    finishFromAudio(gen, timeout = true)
                    break
                }
                if (heardSpeech && now - lastSpeechAt > 2_500) {
                    finishFromAudio(gen, timeout = false)
                    break
                }
            }
        } catch (e: Exception) {
            postError(gen, "ضبط صدا برای TinyASR متوقف شد")
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private fun finishFromAudio(gen: Int, timeout: Boolean) {
        stopAudio = true
        main.post {
            if (gen != generation) return@post
            listening = false
            if (timeout) {
                webView?.evaluateJavascript("window.baiosTinyAsr.stop()", null)
                onError("timeout")
            } else {
                webView?.evaluateJavascript("window.baiosTinyAsr.finish()", null)
            }
        }
    }

    private fun postError(gen: Int, message: String) {
        main.post {
            if (gen != generation) return@post
            listening = false
            onError(message)
        }
    }

    private inner class Bridge {
        @JavascriptInterface
        fun post(json: String) {
            val obj = runCatching { JSONObject(json) }.getOrNull() ?: return
            main.post {
                when (obj.optString("type")) {
                    "ready" -> {
                        ready = true
                        loading = false
                        beginUtterance(generation)
                    }
                    "partial" -> obj.optString("text").takeIf { it.isNotBlank() }
                        ?.let(onPartial)
                    "final" -> {
                        stopAudio = true
                        listening = false
                        val text = obj.optString("text").trim()
                        if (text.isBlank()) onError("no_match") else onFinal(text)
                    }
                    "error" -> {
                        loading = false
                        listening = false
                        stopAudio = true
                        onError(obj.optString("text").ifBlank { "TinyASR خطا داد" })
                    }
                }
            }
        }
    }
}
