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

    // The official Persian pack is about 34 MiB gzipped / 36 MB plain and
    // Silero VAD is about 2.3 MB. Ranges leave room for upstream updates
    // while rejecting a wrong or truncated file before it replaces a
    // working one.
    fun validModelSize(bytes: Long): Boolean = bytes in 20_000_000L..70_000_000L
    fun validVadSize(bytes: Long): Boolean = bytes in 1_000_000L..6_000_000L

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
