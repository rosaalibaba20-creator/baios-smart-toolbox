package ir.baios.toolbox.dwp

import java.io.IOException
import java.io.InputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL

/**
 * مرحله سوم DWP: مسیر واقعی آزمایشگاهی کنار [DwpMockTransport].
 *
 * فقط برای Backend آزمایشگاهی دات با داده مصنوعی است؛ نشانی پایه باید
 * محلی/خصوصی باشد تا داده مصنوعی اشتباهی به سرویس عمومی نرود.
 * هیچ کلید واقعی، توکن یا داده خصوصی در این لایه نگهداری نمی‌شود.
 * پاسخ این مسیر mode=lab_backend است و هرگز با پاسخ Mock یکی نیست؛
 * در قطع ارتباط هم موفقیت جعلی ساخته نمی‌شود.
 */
data class DwpLabConfig(
    /** مثال شبیه‌ساز اندروید: http://10.0.2.2:8080 (بدون مسیر پایه قرارداد). */
    val baseUrl: String,
    val connectTimeoutMs: Int = 3_000,
    val readTimeoutMs: Int = 10_000
) {
    val normalizedBaseUrl: String get() = baseUrl.trim().trimEnd('/')

    val isLabAddress: Boolean get() {
        val url = runCatching { URL(normalizedBaseUrl) }.getOrNull() ?: return false
        if (url.protocol != "http" && url.protocol != "https") return false
        if (url.userInfo != null || url.query != null || url.ref != null || url.path.isNotEmpty()) return false
        val host = url.host.lowercase()
        if (host == "localhost" || host == "127.0.0.1" || host == "::1" || host == "10.0.2.2") return true
        val parts = host.split(".").map { it.toIntOrNull() }
        if (parts.size != 4 || parts.any { it == null || it !in 0..255 }) return false
        val a = parts[0]!!; val b = parts[1]!!
        return a == 10 || (a == 172 && b in 16..31) || (a == 192 && b == 168)
    }

    fun urlFor(path: String): String {
        require(path.startsWith(DwpApiV1.BASE_PATH)) { "مسیر خارج از قرارداد DWP نسخه ۱ است." }
        return normalizedBaseUrl + path
    }
}

data class DwpLabResult(
    val ok: Boolean,
    val statusCode: Int?,
    val body: String?,
    val mode: String,
    val messageFa: String
)

class DwpLabTransport(
    private val config: DwpLabConfig,
    private val opener: (URL) -> HttpURLConnection = { it.openConnection() as HttpURLConnection }
) : DwpTransport {
    override val isMock: Boolean = false
    internal val baseUrl: String get() = config.normalizedBaseUrl

    override fun request(method: String, path: String, idempotencyKey: String?): DwpTransportResult {
        val r = requestJson(method, path, null, idempotencyKey)
        return DwpTransportResult(r.ok, r.mode, r.messageFa)
    }

    /**
     * درخواست واقعی به Backend آزمایشگاهی. بدنه را صدا‌زننده طبق Schema
     * قرارداد 1.0.0 می‌سازد؛ این لایه فیلدی حدس نمی‌زند و اضافه نمی‌کند.
     * برای تلاش دوباره پس از قطع ارتباط، همان idempotencyKey باید بیاید
     * تا اجرای تکراری ساخته نشود.
     */
    fun requestJson(
        method: String, path: String, bodyJson: String?, idempotencyKey: String?,
        headers: Map<String, String> = emptyMap()
    ): DwpLabResult {
        if (!config.isLabAddress) return DwpLabResult(false, null, null, "lab_blocked",
            "نشانی آزمایشگاهی محلی نیست؛ درخواست ارسال نشد.")
        val verb = method.uppercase()
        if (!isAllowed(verb, path)) return DwpLabResult(false, null, null, "lab_blocked",
            "متد یا مسیر با قرارداد DWP نسخه ۱ نمی‌خواند؛ درخواست ارسال نشد.")
        var connection: HttpURLConnection? = null
        var responseCode: Int? = null
        return try {
            val opened = opener(URL(config.urlFor(path)))
            connection = opened
            opened.apply {
                requestMethod = verb
                // مرحله پنجم: تغییر مسیر خودکار خاموش؛ مقصد تازه هرگز خودکار دنبال نمی‌شود.
                instanceFollowRedirects = false
                connectTimeout = config.connectTimeoutMs
                readTimeout = config.readTimeoutMs
                setRequestProperty("Accept", "application/json")
                setRequestProperty("X-BAIOS-Lab", "synthetic")
                headers.forEach { (name, value) -> setRequestProperty(name, value) }
                if (!idempotencyKey.isNullOrBlank()) setRequestProperty("Idempotency-Key", idempotencyKey)
                if (bodyJson != null) {
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    val payload = bodyJson.toByteArray(Charsets.UTF_8)
                    // Streaming prevents transparent replay for authentication/redirect handling.
                    setFixedLengthStreamingMode(payload.size)
                    outputStream.use { it.write(payload) }
                }
            }
            val code = opened.responseCode
            responseCode = code
            if (code in 300..399) {
                val location = opened.getHeaderField("Location")
                val allowed = isRedirectDestinationAllowed(config, location)
                return DwpLabResult(false, code, null, "lab_redirect_blocked",
                    if (allowed) "Backend آزمایشگاهی تغییر مسیر خواست؛ تغییر مسیر خودکار خاموش است و مقصد مجاز هم خودکار دنبال نشد."
                    else "Backend آزمایشگاهی تغییر مسیر به مقصد غیرمجاز خواست؛ درخواست متوقف شد و مقصد دنبال نشد.")
            }
            val stream = if (code in 200..299) opened.inputStream else opened.errorStream
            val body = stream?.use { readDwpResponse(it) }
            if (code in 200..299) DwpLabResult(true, code, body, "lab_backend",
                "پاسخ واقعی Backend آزمایشگاهی دریافت شد.")
            else DwpLabResult(false, code, body, "lab_backend",
                "Backend آزمایشگاهی خطا برگرداند؛ نتیجه موفق ثبت نشد.")
        } catch (e: DwpResponseTooLarge) {
            DwpLabResult(false, responseCode, null, "lab_response_too_large",
                "حجم پاسخ Backend بیش از حد مجاز است؛ نتیجه پذیرفته نشد.")
        } catch (e: IOException) {
            DwpLabResult(false, null, null, "lab_disconnected",
                "ارتباط با Backend آزمایشگاهی قطع است؛ وضعیت درخواست نامشخص است و نباید اجرای تازه ساخته شود.")
        } finally {
            connection?.disconnect()
        }
    }

    companion object {
        /**
         * مقصد تغییر مسیر فقط وقتی مجاز است که همان میزبان و درگاه
         * آزمایشگاهی پیکربندی‌شده و مسیر قرارداد DWP نسخه ۱ باشد.
         * حتی مقصد مجاز هم خودکار دنبال نمی‌شود؛ فقط برای گزارش است.
         */
        fun isRedirectDestinationAllowed(config: DwpLabConfig, location: String?): Boolean {
            if (location.isNullOrBlank()) return false
            val base = runCatching { URL(config.normalizedBaseUrl) }.getOrNull() ?: return false
            val dest = runCatching { URL(base, location) }.getOrNull() ?: return false
            if (!DwpLabConfig(dest.protocol + "://" + dest.host +
                    if (dest.port != -1) ":" + dest.port else "").isLabAddress) return false
            if (dest.protocol != base.protocol || dest.host != base.host) return false
            val basePort = if (base.port != -1) base.port else base.defaultPort
            val destPort = if (dest.port != -1) dest.port else dest.defaultPort
            if (destPort != basePort) return false
            return dest.path.startsWith(DwpApiV1.BASE_PATH + "/") ||
                dest.path == DwpApiV1.BASE_PATH
        }

        /** تطبیق متد و قالب مسیر با جدول رسمی قرارداد؛ شناسه واقعی در مسیر مجاز است. */
        fun isAllowed(method: String, path: String): Boolean {
            if (path.contains('#')) return false
            val clean = path.substringBefore('?')
            return DwpApiV1.METHODS.any { (template, methods) ->
                method.uppercase() in methods && matches(template, clean)
            }
        }

        private fun matches(template: String, path: String): Boolean {
            val t = template.split('/'); val p = path.split('/')
            if (t.size != p.size) return false
            return t.zip(p).all { (a, b) -> a == b || (a.startsWith("{") && b != "." && b != ".." && b.matches(Regex("[A-Za-z0-9._-]{1,128}"))) }
        }
    }
}

/**
 * نگهبان اجرای یک‌باره مأموریت آزمایشگاهی: پس از ارسال اجرا، تلاش
 * دوباره فقط بازیابی همان مأموریت است، نه اجرای دوم. لغو پیش از
 * اجرا ممکن است؛ پس از اجرا لغو محلی نتیجه را جعل نمی‌کند.
 */
data class DwpLabMissionGuard(
    val missionId: String,
    val idempotencyKey: String,
    val executeSent: Boolean = false,
    val cancelled: Boolean = false
) {
    fun markExecuteSent(): DwpLabMissionGuard? =
        if (cancelled || executeSent) null else copy(executeSent = true)

    fun cancel(): DwpLabMissionGuard? =
        if (executeSent) null else copy(cancelled = true)

    /** در قطع ارتباط، بازیابی با همان شناسه و همان کلید یکتایی. */
    fun recoveryPath(): String = DwpApiV1.mission(missionId)
}

internal const val DWP_MAX_RESPONSE_BYTES = 1024 * 1024
internal class DwpResponseTooLarge : IOException()
internal fun readDwpResponse(input: InputStream, maxBytes: Int = DWP_MAX_RESPONSE_BYTES): String {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count == -1) break
        if (count > maxBytes - out.size()) throw DwpResponseTooLarge()
        out.write(buffer, 0, count)
    }
    return out.toByteArray().toString(Charsets.UTF_8)
}
