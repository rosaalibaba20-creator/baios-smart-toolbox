package ir.baios.toolbox.tinyasr

import android.content.Context
import android.net.Uri
import java.io.File
import java.io.InputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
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
        verified(modelFile, TinyAsrModel.MODEL_BYTES, TinyAsrModel.MODEL_SHA256, "model-sha256") &&
            verified(vadFile, TinyAsrModel.VAD_BYTES, TinyAsrModel.VAD_SHA256, "vad-sha256")

    /** Exact size plus pinned SHA-256. A legacy official file is hashed once
     *  and cached; a tampered or merely same-sized file is never ready. */
    private fun verified(file: File, bytes: Long, sha256: String, pref: String): Boolean {
        if (file.length() != bytes) return false
        if (prefs.getString(pref, null) == sha256) return true
        val actual = runCatching { sha256Hex(file) }.getOrNull() ?: return false
        if (actual != sha256) return false
        prefs.edit().putString(pref, sha256).apply()
        return true
    }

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
                if (model) TinyAsrModel.MODEL_BYTES else TinyAsrModel.VAD_BYTES,
                if (model) TinyAsrModel::validModelSize else TinyAsrModel::validVadSize,
                if (model) TinyAsrModel.MODEL_SHA256 else TinyAsrModel.VAD_SHA256)
        }
        prefs.edit().putString(
            if (model) "model-sha256" else "vad-sha256",
            if (model) TinyAsrModel.MODEL_SHA256 else TinyAsrModel.VAD_SHA256
        ).apply()
        if (isInstalled()) enabled = true
        bytes
    }

    fun deleteAll() {
        modelFile.delete()
        vadFile.delete()
        File(dir, TinyAsrModel.MODEL_FILE + ".part").delete()
        File(dir, TinyAsrModel.VAD_FILE + ".part").delete()
        prefs.edit().remove("model-sha256").remove("vad-sha256").apply()
        enabled = false
    }
}

internal fun sha256Hex(file: File): String {
    val digest = MessageDigest.getInstance("SHA-256")
    file.inputStream().use { input ->
        val buffer = ByteArray(8192)
        while (true) {
            val count = input.read(buffer)
            if (count == -1) break
            digest.update(buffer, 0, count)
        }
    }
    return digest.digest().joinToString("") { "%02x".format(it) }
}

/** Bound decoded size before atomic replacement; never delete the old model first. */
internal fun installTinyAsrFile(
    input: InputStream, target: File, maxBytes: Long,
    validSize: (Long) -> Boolean,
    expectedSha256: String? = null,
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
        val digest = MessageDigest.getInstance("SHA-256")
        source.use { decoded ->
            temp.outputStream().use { out ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = decoded.read(buffer)
                    if (count == -1) break
                    require(count.toLong() <= maxBytes - bytes) { "حجم فایل مدل بیش از حد مجاز است." }
                    out.write(buffer, 0, count)
                    digest.update(buffer, 0, count)
                    bytes += count
                }
            }
        }
        require(validSize(bytes)) { "فایل مدل معتبر نیست یا کامل دانلود نشده است." }
        if (expectedSha256 != null) {
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            require(actual.equals(expectedSha256, ignoreCase = true)) {
                "اصالت فایل مدل تأیید نشد؛ فقط فایل رسمی TinyASR را وارد کنید."
            }
        }
        replace(temp, target)
        return bytes
    } finally {
        temp.delete()
    }
}
