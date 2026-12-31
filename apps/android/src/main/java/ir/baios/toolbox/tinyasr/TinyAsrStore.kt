package ir.baios.toolbox.tinyasr

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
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
        val raw = appContext.contentResolver.openInputStream(uri)
            ?: error("فایل انتخاب‌شده خوانده نشد")
        val bytes = raw.use { input ->
            installTinyAsrFile(input, target,
                if (model) 70_000_000L else 6_000_000L,
                if (model) TinyAsrModel::validModelSize else TinyAsrModel::validVadSize)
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

/** Bound decoded size before atomic replacement; never delete the old model first. */
internal fun installTinyAsrFile(
    input: InputStream, target: File, maxBytes: Long,
    validSize: (Long) -> Boolean,
    replace: (File, File) -> Unit = { temp, dest ->
        Files.move(temp.toPath(), dest.toPath(), StandardCopyOption.ATOMIC_MOVE,
            StandardCopyOption.REPLACE_EXISTING)
    }
): Long {
    val temp = File.createTempFile(target.name + ".", ".part", requireNotNull(target.parentFile))
    try {
        val buffered = input.buffered()
        buffered.mark(2)
        val first = buffered.read()
        val second = buffered.read()
        buffered.reset()
        val source = if (first == 0x1f && second == 0x8b) GZIPInputStream(buffered) else buffered
        var bytes = 0L
        source.use { decoded ->
            temp.outputStream().use { out ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = decoded.read(buffer)
                    if (count == -1) break
                    require(count.toLong() <= maxBytes - bytes) { "حجم فایل مدل بیش از حد مجاز است." }
                    out.write(buffer, 0, count)
                    bytes += count
                }
            }
        }
        require(validSize(bytes)) { "فایل مدل معتبر نیست یا کامل دانلود نشده است." }
        replace(temp, target)
        return bytes
    } finally {
        temp.delete()
    }
}
