package ir.baios.toolbox.voice

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.speech.RecognitionService
import android.speech.SpeechRecognizer
import ir.baios.toolbox.tinyasr.TinyAsrStore

/** One selectable speech-to-text engine in Settings.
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

    /** Pure resolution used by unit tests. [availableIds] contains only
     * ready engines. A saved engine that was uninstalled or disconnected
     * falls back to the next ready engine; with no saved choice, a ready
     * TinyASR keeps its old behaviour. */
    fun resolve(savedId: String?, availableIds: List<String>, tinyReady: Boolean): String = when {
        savedId != null && savedId in availableIds -> savedId
        savedId == null && tinyReady && TINYASR_ID in availableIds -> TINYASR_ID
        DEFAULT_ID in availableIds -> DEFAULT_ID
        else -> availableIds.firstOrNull() ?: DEFAULT_ID
    }

    /** Automatic fallback order for every microphone in the app. The
     * Settings choice is first when ready; if it is unavailable or fails,
     * the next ready model is used without asking the user again. */
    fun fallbackOrder(
        selectedId: String,
        options: List<SpeechEngineOption>,
        failedIds: Set<String> = emptySet(),
    ): List<SpeechEngineOption> {
        val ready = options.filter { it.ready && it.id !in failedIds }
        val selected = ready.firstOrNull { it.id == selectedId }
        val rest = ready.filter { it.id != selectedId }
        val orderedRest = when (selectedId) {
            DEFAULT_ID -> rest.sortedBy { if (it.id == TINYASR_ID) 0 else 1 }
            TINYASR_ID -> rest.sortedBy { if (it.id == DEFAULT_ID) 0 else 1 }
            else -> rest.sortedBy {
                when (it.id) {
                    DEFAULT_ID -> 0
                    TINYASR_ID -> 1
                    else -> 2
                }
            }
        }
        return listOfNotNull(selected) + orderedRest
    }

    fun fallbackOrder(
        context: Context,
        options: List<SpeechEngineOption> = options(context),
        failedIds: Set<String> = emptySet(),
    ): List<SpeechEngineOption> {
        val selectedId = resolve(
            savedId(context),
            options.filter { it.ready }.map { it.id },
            TinyAsrStore(context).isInstalled(),
        )
        // If the saved model is not ready, start from that saved id so
        // fallbackOrder still prefers the intended next model.
        return fallbackOrder(savedId(context) ?: selectedId, options, failedIds)
    }

    fun options(context: Context): List<SpeechEngineOption> {
        val tiny = TinyAsrStore(context)
        val result = mutableListOf(
            SpeechEngineOption(
                id = DEFAULT_ID,
                labelFa = "گوگل / پیش‌فرض گوشی",
                detailFa = if (SpeechRecognizer.isRecognitionAvailable(context)) {
                    "تشخیص گفتار پیش‌فرض همین گوشی"
                } else {
                    "فعلاً روی این گوشی در دسترس نیست"
                },
                ready = SpeechRecognizer.isRecognitionAvailable(context),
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
        TinyAsrStore(context).enabled = id == TINYASR_ID
    }

    fun selected(context: Context, options: List<SpeechEngineOption>): SpeechEngineOption =
        fallbackOrder(context, options).firstOrNull()
            ?: options.firstOrNull { it.id == savedId(context) }
            ?: options.first()
}
