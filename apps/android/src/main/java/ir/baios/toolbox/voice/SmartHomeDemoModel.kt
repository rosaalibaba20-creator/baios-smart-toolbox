package ir.baios.toolbox.voice

import android.content.Context

data class SmartHomeDemoDevice(
    val id: String,
    val titleFa: String,
    val roomLabelFa: String,
    val isOn: Boolean = false,
    val isDemo: Boolean = true
)

/**
 * Pure Kotlin model for «خانه هوشمند (نمایشی)».
 * Strictly local demo state — NEVER controls real hardware, locks, alarms, or heaters.
 */
object SmartHomeDemoOps {
    val defaultDevices: List<SmartHomeDemoDevice> = listOf(
        SmartHomeDemoDevice("living-lamp", "چراغ پذیرایی", "پذیرایی (نمایشی)", isOn = false),
        SmartHomeDemoDevice("room-lamp", "چراغ اتاق", "اتاق (نمایشی)", isOn = false),
        SmartHomeDemoDevice("demo-fan", "پنکه نمایشی", "پذیرایی (نمایشی)", isOn = false),
        SmartHomeDemoDevice("demo-curtain", "پرده برقی نمایشی", "اتاق (نمایشی)", isOn = false)
    )

    fun toggle(
        devices: List<SmartHomeDemoDevice>,
        deviceId: String,
        targetOn: Boolean
    ): Pair<List<SmartHomeDemoDevice>, Boolean> {
        var changed = false
        val updated = devices.map { d ->
            if (d.id == deviceId) {
                changed = d.isOn != targetOn
                d.copy(isOn = targetOn)
            } else {
                d
            }
        }
        return updated to changed
    }

    fun encodeOnIds(devices: List<SmartHomeDemoDevice>): String =
        devices.filter { it.isOn }.map { it.id }.sorted().joinToString(",")

    fun decodeDevices(rawOnIds: String?): List<SmartHomeDemoDevice> {
        val onSet = rawOnIds.orEmpty().split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
        return defaultDevices.map { it.copy(isOn = it.id in onSet) }
    }
}

object LocalSmartHomeDemoStore {
    private const val PREFS = "baios-smart-home-demo"
    private const val KEY_ON = "on-ids-v1"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<SmartHomeDemoDevice> =
        SmartHomeDemoOps.decodeDevices(prefs(context).getString(KEY_ON, ""))

    fun save(context: Context, devices: List<SmartHomeDemoDevice>) {
        prefs(context).edit().putString(KEY_ON, SmartHomeDemoOps.encodeOnIds(devices)).apply()
    }
}
