package ir.baios.toolbox.subscriptions

import android.content.Context
import ir.baios.toolbox.calendar.JalaliCalendar
import ir.baios.toolbox.calendar.JalaliDate
import org.json.JSONArray
import org.json.JSONObject

/** مدیر اشتراک‌ها: فقط روی همین گوشی، بدون پرداخت، پیام یا اتصال بیرونی. */
enum class SubscriptionCycle(val titleFa: String, val months: Int) {
    MONTHLY("ماهانه", 1),
    YEARLY("سالانه", 12)
}

data class Subscription(
    val id: Long,
    val name: String,
    val amountToman: Long,
    val cycle: SubscriptionCycle,
    val renewalDay: Int,
    val renewalMonth: Int? = null,
    val active: Boolean = true
) {
    fun monthlyEquivalentToman(): Long =
        if (cycle == SubscriptionCycle.MONTHLY) amountToman else amountToman / 12

    fun nextRenewal(today: JalaliDate): JalaliDate {
        var year = today.year
        var month = if (cycle == SubscriptionCycle.YEARLY) (renewalMonth ?: today.month) else today.month
        fun candidate(y: Int, m: Int): JalaliDate =
            JalaliDate(y, m, renewalDay.coerceAtMost(JalaliCalendar.daysInMonth(y, m)))
        var result = candidate(year, month)
        if (result < today) {
            if (cycle == SubscriptionCycle.YEARLY) {
                year += 1
            } else {
                month += 1
                if (month > 12) { month = 1; year += 1 }
            }
            result = candidate(year, month)
        }
        return result
    }
}

object SubscriptionModel {
    const val MAX_ITEMS = 100
    private const val PREFS = "baios-subscriptions"
    private const val KEY = "items-v1"

    fun cleanName(raw: String): String = raw.trim().replace(Regex("\\s+"), " ").take(60)

    fun parseAmount(raw: String): Long? {
        val digits = raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("").filter { it.isDigit() }
        return digits.toLongOrNull()?.takeIf { it in 1..1_000_000_000_000L }
    }

    fun add(items: List<Subscription>, item: Subscription): List<Subscription>? {
        if (items.size >= MAX_ITEMS || cleanName(item.name).isEmpty()) return null
        if (items.any { it.id == item.id }) return null
        return (items + item.copy(name = cleanName(item.name)))
            .sortedWith(compareByDescending<Subscription> { it.active }.thenBy { it.name })
    }

    fun toggle(items: List<Subscription>, id: Long): List<Subscription> =
        items.map { if (it.id == id) it.copy(active = !it.active) else it }

    fun remove(items: List<Subscription>, id: Long): List<Subscription> =
        items.filterNot { it.id == id }

    fun activeMonthlyTotal(items: List<Subscription>): Long =
        items.filter { it.active }.sumOf { it.monthlyEquivalentToman() }

    fun upcoming(items: List<Subscription>, today: JalaliDate, withinDays: Int = 30): List<Pair<Subscription, JalaliDate>> =
        items.filter { it.active }
            .map { it to it.nextRenewal(today) }
            .filter { today.daysUntil(it.second) in 0..withinDays.toLong() }
            .sortedBy { it.second }

    fun encode(items: List<Subscription>): String {
        val array = JSONArray()
        items.forEach { item ->
            array.put(JSONObject().apply {
                put("id", item.id); put("name", item.name); put("amount", item.amountToman)
                put("cycle", item.cycle.name); put("day", item.renewalDay)
                put("month", item.renewalMonth ?: JSONObject.NULL); put("active", item.active)
            })
        }
        return array.toString()
    }

    fun decode(raw: String?): List<Subscription> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until minOf(array.length(), MAX_ITEMS)) {
                    val o = array.optJSONObject(i) ?: continue
                    val name = cleanName(o.optString("name"))
                    val amount = o.optLong("amount", 0)
                    val cycle = runCatching { SubscriptionCycle.valueOf(o.optString("cycle")) }.getOrNull() ?: continue
                    val day = o.optInt("day", 0)
                    val month = if (o.isNull("month")) null else o.optInt("month", 0).takeIf { it in 1..12 }
                    if (name.isEmpty() || amount <= 0 || day !in 1..31) continue
                    if (cycle == SubscriptionCycle.YEARLY && month == null) continue
                    add(Subscription(o.optLong("id", i.toLong() + 1), name, amount, cycle, day, month, o.optBoolean("active", true)))
                }
            }.distinctBy { it.id }
        }.getOrDefault(emptyList())
    }

    fun load(context: Context): List<Subscription> =
        decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, items: List<Subscription>) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encode(items.take(MAX_ITEMS))).apply()
    }
}
