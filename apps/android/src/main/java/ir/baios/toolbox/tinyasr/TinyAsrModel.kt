package ir.baios.toolbox.tinyasr

/** Official TinyASR Persian pack, kept outside the APK as an optional
 *  prerequisite. The engine itself is bundled as WebAssembly; the model
 *  and Silero VAD are downloaded/imported by the user and stay in the
 *  app-private folder. Audio is processed on the phone only. */
object TinyAsrModel {
    const val MODEL_FILE = "fa.tzf"
    const val VAD_FILE = "silero_vad.onnx"
    const val MODEL_DOWNLOAD_URL =
        "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/fa.tzf.gz?download=true"
    const val VAD_DOWNLOAD_URL =
        "https://huggingface.co/TelegramMessenger/TinyASR/resolve/main/models/silero_vad.onnx.gz?download=true"
    const val SOURCE_URL = "https://huggingface.co/TelegramMessenger/TinyASR"
    const val ENGINE_SOURCE_URL = "https://github.com/dkaraush/tinyasr"
    const val LICENSE_FA =
        "موتور و مدل رسمی TinyASR با مجوز Apache 2.0؛ متن مجوز داخل برنامه نگه داشته شده است. " +
            "مدل بهبودیافته Persian Lombalo فعلاً به‌علت مجوز GPL استفاده نمی‌شود."

    // Pinned official files (dkaraush/tinyasr c2e03f26442ab2e4b9e14c3919a85eede2f86d84,
    // same packs linked from TelegramMessenger/TinyASR). Authenticity is the
    // SHA-256 of the decompressed file; an upstream update is rejected until
    // these pins are deliberately refreshed, never silently trusted.
    const val MODEL_BYTES = 40_114_515L
    const val VAD_BYTES = 2_204_103L
    const val MODEL_SHA256 = "a80a02ad9ebf8d07b44ab748f7117a76406dab060b4db24d919095e4aab18d8e"
    const val VAD_SHA256 = "f6f4407b41e05e277e7f5cfd9b9ae957b1dfe763c6076a934734c0b448e09b31"
    fun validModelSize(bytes: Long): Boolean = bytes == MODEL_BYTES
    fun validVadSize(bytes: Long): Boolean = bytes == VAD_BYTES
    fun validModelHash(sha256: String): Boolean = sha256.equals(MODEL_SHA256, ignoreCase = true)
    fun validVadHash(sha256: String): Boolean = sha256.equals(VAD_SHA256, ignoreCase = true)

    fun statusFa(modelBytes: Long, vadBytes: Long, enabled: Boolean): String = when {
        !validModelSize(modelBytes) && !validVadSize(vadBytes) ->
            "مدل فارسی و فایل تشخیص سکوت هنوز نصب نشده‌اند؛ تشخیص صدای فعلی گوشی استفاده می‌شود."
        !validModelSize(modelBytes) ->
            "فایل تشخیص سکوت نصب است؛ مدل فارسی هنوز کامل نیست و روش فعلی گوشی استفاده می‌شود."
        !validVadSize(vadBytes) ->
            "مدل فارسی نصب است؛ فایل تشخیص سکوت هنوز کامل نیست و روش فعلی گوشی استفاده می‌شود."
        enabled ->
            "TinyASR آماده و روشن است؛ صدا فقط روی همین گوشی به متن تبدیل می‌شود."
        else ->
            "TinyASR نصب است اما خاموش است؛ تشخیص صدای فعلی گوشی استفاده می‌شود."
    }
}
