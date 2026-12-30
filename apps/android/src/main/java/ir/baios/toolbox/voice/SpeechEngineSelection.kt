package ir.baios.toolbox.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionService
import ir.baios.toolbox.tinyasr.TinyAsrStore

/** One selectable speech-to-text engine beside the microphone.
 * [id] is stable for persistence: "default", "tinyasr", or a flattened
 * Android RecognitionService component for another installed model. */
data class SpeechEngineOption(
    val id: String,
    val labelFa: String,
    val detailFa: String,
    val component: ComponentName? = null,
    val ready: Boolean = true,
)

object SpeechEngineSelection {
    const val DEFAULT_ID = "default"
    const val TINYASR_ID = "tinyasr"
    private const val PREF_KEY = "speech_engine_id"

    /** Pure resolution used by unit tests and the activity. A saved
     * engine that was uninstalled falls back to the phone default;
     * with no saved choice, a ready TinyASR keeps its old behaviour. */
    fun resolve(savedId: String?, availableIds: List<String>, tinyReady: Boolean): String = when {
        savedId != null && savedId in availableIds -> savedId
        savedId == null && tinyReady && TINYASR_ID in availableIds -> TINYASR_ID
        else -> DEFAULT_ID
    }

    fun options(context: Context): List<SpeechEngineOption> {
        val tiny = TinyAsrStore(context)
        val result = mutableListOf(
            SpeechEngineOption(
                id = DEFAULT_ID,
                labelFa = "گوگل / پیش‌فرض گوشی",
                detailFa = "تشخیص گفتار پیش‌فرض همین گوشی",
            ),
            SpeechEngineOption(
                id = TINYASR_ID,
                labelFa = "TinyASR فارسی",
                detailFa = if (tiny.isInstalled()) "روی همین گوشی" else "مدلش هنوز کامل نصب نیست",
                ready = tiny.isInstalled(),
            ),
        )
        val intent = Intent(RecognitionService.SERVICE_INTERFACE)
        val services = runCatching {
            context.packageManager.queryIntentServices(intent, PackageManager.MATCH_ALL)
        }.getOrDefault(emptyList())
        services
            .mapNotNull { it.serviceInfo }
            .distinctBy { it.packageName + "/" + it.name }
            .sortedBy { it.loadLabel(context.packageManager).toString().lowercase() }
            .forEach { info ->
                val component = ComponentName(info.packageName, info.name)
                val label = info.loadLabel(context.packageManager).toString()
                    .ifBlank { info.packageName }
                result += SpeechEngineOption(
                    id = component.flattenToString(),
                    labelFa = label,
                    detailFa = "مدل نصب‌شده روی گوشی",
                    component = component,
                )
            }
        return result
    }

    fun savedId(context: Context): String? =
        context.getSharedPreferences("baios-voice", Context.MODE_PRIVATE)
            .getString(PREF_KEY, null)

    fun save(context: Context, id: String) {
        context.getSharedPreferences("baios-voice", Context.MODE_PRIVATE)
            .edit().putString(PREF_KEY, id).apply()
        if (id == TINYASR_ID) TinyAsrStore(context).enabled = true
    }

    fun selected(context: Context, options: List<SpeechEngineOption>): SpeechEngineOption {
        val tinyReady = TinyAsrStore(context).isReady()
        val id = resolve(savedId(context), options.map { it.id }, tinyReady)
        return options.firstOrNull { it.id == id } ?: options.first()
    }
}
