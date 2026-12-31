package ir.baios.toolbox.dwp

import android.content.Context
import org.json.JSONObject

/** Only synthetic operation identifiers; never persist a token or form. */
data class DwpLabCheckpoint(
    val baseUrl: String,
    val hireId: String? = null,
    val missionId: String? = null,
    val correlationId: String? = null,
    val resultId: String? = null,
    val receipt: String? = null,
    val lastPath: String? = null,
    val lastKey: String? = null,
    val executeKey: String? = null
) {
    fun encode(): String = JSONObject().put("v", 1).put("base", baseUrl)
        .put("hire", hireId).put("mission", missionId).put("correlation", correlationId)
        .put("result", resultId).put("receipt", receipt).put("path", lastPath)
        .put("key", lastKey).put("execute", executeKey).toString()

    companion object {
        fun decode(raw: String): DwpLabCheckpoint {
            val obj = JSONObject(raw)
            check(obj.getInt("v") == 1)
            val base = obj.getString("base")
            check(DwpLabConfig(base).isLabAddress)
            fun get(name: String): String? = obj.opt(name).let { value ->
                if (value == null || value == JSONObject.NULL) null
                else (value as? String)?.takeIf { it.isNotBlank() } ?: error("Invalid checkpoint")
            }
            return DwpLabCheckpoint(base, get("hire"), get("mission"), get("correlation"),
                get("result"), get("receipt"), get("path"), get("key"), get("execute"))
        }
    }
}

interface DwpLabJournal {
    fun load(): DwpLabCheckpoint?
    fun begin(checkpoint: DwpLabCheckpoint): Boolean
    fun save(checkpoint: DwpLabCheckpoint)
    fun clear()
}

class MemoryDwpLabJournal : DwpLabJournal {
    private var pending: DwpLabCheckpoint? = null
    @Synchronized override fun load() = pending
    @Synchronized override fun begin(checkpoint: DwpLabCheckpoint): Boolean {
        if (pending != null) return false
        pending = checkpoint
        return true
    }
    @Synchronized override fun save(checkpoint: DwpLabCheckpoint) { pending = checkpoint }
    @Synchronized override fun clear() { pending = null }
}

/** commit() is deliberate: no mutating network request before durable local state. */
class PrefsDwpLabJournal(
    context: Context,
    storageName: String = "dwp_lab_journal"
) : DwpLabJournal {
    private val prefs = context.applicationContext.getSharedPreferences(storageName, Context.MODE_PRIVATE)
    private companion object { val lock = Any(); const val KEY = "pending_v1" }
    override fun load(): DwpLabCheckpoint? = synchronized(lock) {
        prefs.getString(KEY, null)?.let { DwpLabCheckpoint.decode(it) }
    }
    override fun begin(checkpoint: DwpLabCheckpoint): Boolean = synchronized(lock) {
        if (load() != null) false else { save(checkpoint); true }
    }
    override fun save(checkpoint: DwpLabCheckpoint) = synchronized(lock) {
        check(prefs.edit().putString(KEY, checkpoint.encode()).commit()) { "ثبت پایدار مأموریت ناموفق بود." }
    }
    override fun clear() = synchronized(lock) {
        check(prefs.edit().remove(KEY).commit()) { "پاک کردن ثبت مأموریت ناموفق بود." }
    }
}
