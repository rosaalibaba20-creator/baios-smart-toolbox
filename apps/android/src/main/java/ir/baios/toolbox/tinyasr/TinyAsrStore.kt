package ir.baios.toolbox.tinyasr

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.util.zip.GZIPInputStream

/** App-private storage for the optional TinyASR prerequisite files. */
class TinyAsrStore(context: Context) {
    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences("baios-tinyasr", Context.MODE_PRIVATE)
    private val dir = File(appContext.filesDir, "tinyasr").apply { mkdirs() }

    val modelFile: File get() = File(dir, TinyAsrModel.MODEL_FILE)
    val vadFile: File get() = File(dir, TinyAsrModel.VAD_FILE)

    var enabled: Boolean
        get() = prefs.getBoolean("enabled", false)
        set(value) { prefs.edit().putBoolean("enabled", value).apply() }

    fun isInstalled(): Boolean =
        TinyAsrModel.validModelSize(modelFile.length()) &&
            TinyAsrModel.validVadSize(vadFile.length())

    fun isReady(): Boolean = enabled && isInstalled()

    fun statusFa(): String =
        TinyAsrModel.statusFa(modelFile.length(), vadFile.length(), enabled)

    /** Import a downloaded .gz or plain file into the chosen slot.
     *  A bad/truncated file never replaces the previous working file. */
    fun import(uri: Uri, model: Boolean): Result<Long> = runCatching {
        val target = if (model) modelFile else vadFile
        val temp = File(dir, target.name + ".part")
        temp.delete()
        val raw = appContext.contentResolver.openInputStream(uri)
            ?: error("فایل انتخاب‌شده خوانده نشد")
        raw.use { input ->
            val buffered = input.buffered()
            buffered.mark(2)
            val first = buffered.read()
            val second = buffered.read()
            buffered.reset()
            val source: InputStream =
                if (first == 0x1f && second == 0x8b) GZIPInputStream(buffered) else buffered
            source.use { decoded ->
                temp.outputStream().use { out -> decoded.copyTo(out) }
            }
        }
        val bytes = temp.length()
        val valid = if (model) TinyAsrModel.validModelSize(bytes)
        else TinyAsrModel.validVadSize(bytes)
        if (!valid) {
            temp.delete()
            error(
                if (model) "این فایل مدل فارسی معتبر نیست یا کامل دانلود نشده است."
                else "این فایل تشخیص سکوت معتبر نیست یا کامل دانلود نشده است."
            )
        }
        if (target.exists() && !target.delete()) {
            temp.delete()
            error("فایل قبلی جایگزین نشد؛ دوباره تلاش کن.")
        }
        if (!temp.renameTo(target)) {
            temp.copyTo(target, overwrite = true)
            temp.delete()
        }
        if (isInstalled()) enabled = true
        bytes
    }

    fun deleteAll() {
        modelFile.delete()
        vadFile.delete()
        File(dir, TinyAsrModel.MODEL_FILE + ".part").delete()
        File(dir, TinyAsrModel.VAD_FILE + ".part").delete()
        enabled = false
    }
}
