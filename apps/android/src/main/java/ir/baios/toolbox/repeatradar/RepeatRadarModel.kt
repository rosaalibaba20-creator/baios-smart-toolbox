package ir.baios.toolbox.repeatradar

import android.content.Context
import ir.baios.toolbox.businesssearch.BusinessCategory
import ir.baios.toolbox.businesssearch.HamedanDemoData
import ir.baios.toolbox.calendar.JalaliDate
import ir.baios.toolbox.reminders.ReminderAlarmScheduler
import ir.baios.toolbox.reminders.RoomReminderStore
import ir.baios.toolbox.rooms.AppRoom
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs

/**
 * رادار خرید تکراری (مأموریت BAIOS-Q16-V1) در اتاق زندگی شخصی.
 * کاملاً محلی روی همین گوشی: بدون خرید خودکار، اتصال بانکی، پیام تبلیغاتی
 * یا دادن سابقه مصرف و اطلاعات شخصی به هیچ فروشگاهی.
 * از تقویم شمسی، یادآور اتاق شخصی و داده نمایشی جست‌وجوی محلی موجود
 * دوباره استفاده می‌شود و قابلیت موجودی دوباره ساخته نشده است.
 */
enum class RepeatCategory(val titleFa: String, val defaultCycleDays: Int) {
    FOOD("مواد غذایی", 7),
    DETERGENT("شوینده", 30),
    HYGIENE("بهداشت", 30),
    HOME("لوازم منزل", 45),
    CAR("مصرف خودرو", 90),
    PERSONAL("اقلام شخصی", 30)
}

enum class RepeatStatus(val titleFa: String) {
    RUNNING_LOW("احتمالاً رو به پایان"),
    DUE("موعد خرید"),
    STILL_AVAILABLE("هنوز موجود"),
    MUTED("دیگر یادآوری نکن")
}

enum class RepeatConfidence(val titleFa: String) {
    HIGH("اطمینان زیاد"), MEDIUM("اطمینان متوسط"), LOW("اطمینان کم")
}

data class RepeatItem(
    val id: Long,
    val name: String,
    val quantityLabel: String = "",
    val category: RepeatCategory = RepeatCategory.FOOD,
    val lastPurchase: JalaliDate,
    /** روزهای خرید قبلی (epochDay شمسی)؛ فقط برای یادگیری دوره مصرف. */
    val purchaseHistoryEpochDays: List<Long> = emptyList(),
    val priceToman: Long? = null,
    val suggestedCycleDays: Int = category.defaultCycleDays,
    val reminderLeadDays: Int = 2,
    /** اصلاح دستی کاربر؛ بر دوره یادگرفته‌شده مقدم است. */
    val manualCycleDays: Int? = null,
    val snoozeUntilEpochDay: Long? = null,
    val muted: Boolean = false,
    val learningEnabled: Boolean = true,
    val inShoppingList: Boolean = false
)

data class RepeatPrediction(
    val cycleDays: Int,
    val nextDate: JalaliDate,
    val daysLeft: Long,
    val remainingPercentEstimate: Int,
    val confidence: RepeatConfidence,
    val sourceFa: String,
    val status: RepeatStatus
)

data class RepeatSettings(
    /** اعلان‌ها پیش‌فرض خاموش‌اند و فقط با روشن‌کردن کاربر فعال می‌شوند. */
    val notificationsEnabled: Boolean = false,
    val notificationHour: Int = 9,
    val maxNotificationsPerWeek: Int = 3
)

data class RepeatState(
    val items: List<RepeatItem> = emptyList(),
    val settings: RepeatSettings = RepeatSettings()
)

object RepeatRadarModel {
    const val MAX_ITEMS = 200
    private const val PREFS = "baios-repeat-radar-personal"
    private const val KEY = "state-v1"
    const val REMINDER_TITLE_PREFIX = "رادار خرید: "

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

    fun parsePositiveInt(raw: String, max: Int = 365): Int? {
        val digits = raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("").filter { it.isDigit() }
        return digits.toIntOrNull()?.takeIf { it in 1..max }
    }

    /** فاصله‌های خرید قبلی؛ خرید زودتر از موعد هم یک فاصله واقعی است. */
    fun intervals(item: RepeatItem): List<Int> {
        val days = (item.purchaseHistoryEpochDays + item.lastPurchase.epochDay())
            .distinct().sorted()
        return days.zipWithNext { a, b -> (b - a).toInt() }.filter { it > 0 }
    }

    fun median(values: List<Int>): Int? {
        if (values.isEmpty()) return null
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 1) sorted[mid]
        else ((sorted[mid - 1] + sorted[mid]) / 2.0).let { kotlin.math.round(it).toInt() }
    }

    fun predict(item: RepeatItem, today: JalaliDate): RepeatPrediction {
        val gaps = intervals(item)
        val learned = median(gaps)
        val cycle: Int
        val source: String
        val confidence: RepeatConfidence
        when {
            item.manualCycleDays != null -> {
                cycle = item.manualCycleDays; source = "اصلاح دستی شما"
                confidence = RepeatConfidence.MEDIUM
            }
            learned != null && gaps.size >= 4 -> {
                cycle = learned; source = "میانه ${gaps.size} فاصله خرید قبلی"
                val spread = gaps.max() - gaps.min()
                confidence = if (spread <= maxOf(3, cycle / 3)) RepeatConfidence.HIGH
                else RepeatConfidence.MEDIUM
            }
            learned != null && gaps.size >= 2 -> {
                cycle = learned; source = "میانه ${gaps.size} فاصله خرید قبلی"
                confidence = RepeatConfidence.MEDIUM
            }
            learned != null -> {
                cycle = learned; source = "تنها یک فاصله خرید قبلی"
                confidence = RepeatConfidence.LOW
            }
            else -> {
                cycle = item.suggestedCycleDays.coerceIn(1, 365)
                source = "دوره پیشنهادی خودتان؛ سابقه کافی نیست"
                confidence = RepeatConfidence.LOW
            }
        }
        val safeCycle = cycle.coerceIn(1, 365)
        val next = item.lastPurchase.plusDays(safeCycle)
        val daysLeft = today.daysUntil(next)
        val elapsed = item.lastPurchase.daysUntil(today).coerceAtLeast(0)
        val remaining = (100 - (elapsed * 100 / safeCycle)).toInt().coerceIn(0, 100)
        val snoozed = (item.snoozeUntilEpochDay ?: Long.MIN_VALUE) >= today.epochDay()
        val status = when {
            item.muted -> RepeatStatus.MUTED
            snoozed -> RepeatStatus.STILL_AVAILABLE
            daysLeft <= 0 -> RepeatStatus.DUE
            daysLeft <= item.reminderLeadDays || remaining <= 20 -> RepeatStatus.RUNNING_LOW
            else -> RepeatStatus.STILL_AVAILABLE
        }
        return RepeatPrediction(safeCycle, next, daysLeft, remaining, confidence, source, status)
    }

    fun add(state: RepeatState, item: RepeatItem): RepeatState? {
        if (state.items.size >= MAX_ITEMS || cleanName(item.name).isEmpty()) return null
        if (state.items.any { it.id == item.id }) return null
        return state.copy(items = state.items + item.copy(name = cleanName(item.name)))
    }

    private fun update(state: RepeatState, id: Long, change: (RepeatItem) -> RepeatItem): RepeatState =
        state.copy(items = state.items.map { if (it.id == id) change(it) else it })

    /** «خریدم»: خرید امروز ثبت می‌شود؛ اگر یادگیری متوقف است سابقه بزرگ نمی‌شود. */
    fun markBought(state: RepeatState, id: Long, today: JalaliDate): RepeatState =
        update(state, id) { item ->
            val history = if (item.learningEnabled) {
                (item.purchaseHistoryEpochDays + item.lastPurchase.epochDay())
                    .distinct().sorted().takeLast(24)
            } else item.purchaseHistoryEpochDays
            item.copy(
                lastPurchase = today, purchaseHistoryEpochDays = history,
                snoozeUntilEpochDay = null, inShoppingList = false
            )
        }

    /** «هنوز موجود»: چند روز عقب می‌افتد و در این مدت کارت آرام است. */
    fun stillAvailable(state: RepeatState, id: Long, today: JalaliDate, days: Int = 3): RepeatState =
        update(state, id) { it.copy(snoozeUntilEpochDay = today.plusDays(days).epochDay()) }

    /** «بعداً یادآوری کن». */
    fun remindLater(state: RepeatState, id: Long, today: JalaliDate, days: Int = 1): RepeatState =
        update(state, id) { it.copy(snoozeUntilEpochDay = today.plusDays(days).epochDay()) }

    fun setMuted(state: RepeatState, id: Long, muted: Boolean): RepeatState =
        update(state, id) { it.copy(muted = muted) }

    fun setLearning(state: RepeatState, id: Long, enabled: Boolean): RepeatState =
        update(state, id) { it.copy(learningEnabled = enabled) }

    /** اصلاح پیش‌بینی با دست کاربر؛ null یعنی برگشت به دوره یادگرفته‌شده. */
    fun correctCycle(state: RepeatState, id: Long, cycleDays: Int?): RepeatState =
        update(state, id) { it.copy(manualCycleDays = cycleDays?.coerceIn(1, 365)) }

    /** حذف کامل سابقه یک کالا، بدون حذف خود کالا. */
    fun clearHistory(state: RepeatState, id: Long): RepeatState =
        update(state, id) {
            it.copy(purchaseHistoryEpochDays = emptyList(), manualCycleDays = null)
        }

    fun remove(state: RepeatState, id: Long): RepeatState =
        state.copy(items = state.items.filterNot { it.id == id })

    /** حذف کامل همه سابقه‌ها و کالاها از همین گوشی. */
    fun clearAll(state: RepeatState): RepeatState = state.copy(items = emptyList())

    /** افزودن چند کالا به فهرست خرید مشترک؛ فقط با انتخاب و تأیید کاربر در رابط. */
    fun addToShoppingList(state: RepeatState, ids: Set<Long>): RepeatState =
        state.copy(items = state.items.map {
            if (it.id in ids) it.copy(inShoppingList = true) else it
        })

    fun removeFromShoppingList(state: RepeatState, id: Long): RepeatState =
        update(state, id) { it.copy(inShoppingList = false) }

    fun shoppingList(state: RepeatState): List<RepeatItem> =
        state.items.filter { it.inShoppingList }.sortedBy { it.name }

    /**
     * نامزدهای اعلان: فقط وقتی کاربر اعلان را روشن کرده، با سقف هفتگی،
     * بدون کالای خاموش یا عقب‌افتاده. پیش‌فرض همیشه خالی است.
     */
    fun notificationCandidates(state: RepeatState, today: JalaliDate): List<RepeatItem> {
        if (!state.settings.notificationsEnabled) return emptyList()
        return state.items
            .map { it to predict(it, today) }
            .filter {
                it.second.status == RepeatStatus.DUE ||
                    it.second.status == RepeatStatus.RUNNING_LOW
            }
            .sortedBy { it.second.daysLeft }
            .take(state.settings.maxNotificationsPerWeek.coerceIn(0, 14))
            .map { it.first }
    }

    /** حدس دسته و دوره از گفتار، مثل «شیر هر هفت روز» یا «پودر لباسشویی هر ۳۰ روز». */
    fun parseSpoken(raw: String): Triple<String, RepeatCategory, Int?> {
        val text = cleanName(raw)
        val wordNumbers = mapOf(
            "یک" to 1, "دو" to 2, "سه" to 3, "چهار" to 4, "پنج" to 5,
            "شش" to 6, "هفت" to 7, "هشت" to 8, "نه" to 9, "ده" to 10,
            "چهارده" to 14, "پانزده" to 15, "بیست" to 20, "سی" to 30
        )
        val cycle = Regex("(\\d+|[۰-۹]+)\\s*روز").find(text)
            ?.groupValues?.get(1)?.let { parsePositiveInt(it) }
            ?: wordNumbers.entries.firstOrNull { (word, _) ->
                Regex("هر\\s+$word\\s+روز").containsMatchIn(text)
            }?.value
        val name = text
            .replace(Regex("هر\\s*(\\d+|[۰-۹]+|یک|دو|سه|چهار|پنج|شش|هفت|هشت|نه|ده|چهارده|پانزده|بیست|سی)\\s*روز"), "")
            .replace(Regex("^(خریدم|بخر|ثبت کن|اضافه کن)\\s+"), "")
            .trim().ifEmpty { text }
        val category = when {
            listOf("پودر", "مایع ظرف", "شوینده", "سفیدکننده", "نرم‌کننده").any { it in text } ->
                RepeatCategory.DETERGENT
            listOf("شامپو", "صابون", "خمیر دندان", "مسواک", "دستمال").any { it in text } ->
                RepeatCategory.HYGIENE
            listOf("روغن موتور", "ضدیخ", "لاستیک", "باتری خودرو").any { it in text } ->
                RepeatCategory.CAR
            listOf("لامپ", "باتری", "فیلتر", "کیسه زباله").any { it in text } ->
                RepeatCategory.HOME
            listOf("عطر", "کرم", "تیغ", "لوازم آرایش").any { it in text } ->
                RepeatCategory.PERSONAL
            else -> RepeatCategory.FOOD
        }
        return Triple(cleanName(name), category, cycle)
    }

    /**
     * پیشنهاد فروشگاه نزدیک فقط از داده نمایشی مجاز محلی و فقط وقتی رابط
     * پس از درخواست صریح کاربر صدا می‌زند؛ هیچ سابقه‌ای به فروشگاه نمی‌رود.
     */
    fun demoShopSuggestions(category: RepeatCategory): List<String> {
        val businessCategory = when (category) {
            RepeatCategory.FOOD -> BusinessCategory.FOOD
            RepeatCategory.DETERGENT, RepeatCategory.HYGIENE, RepeatCategory.PERSONAL ->
                BusinessCategory.BEAUTY
            RepeatCategory.HOME -> BusinessCategory.HOME_SERVICES
            RepeatCategory.CAR -> BusinessCategory.REPAIRS
        }
        return HamedanDemoData.businesses
            .filter { it.category == businessCategory }
            .sortedByDescending { it.rating }
            .take(3)
            .map { "${it.nameFa} — ${it.neighborhoodNameFa} (نمایشی)" }
    }

    fun encode(state: RepeatState): String {
        val items = JSONArray()
        state.items.forEach { item ->
            items.put(JSONObject().apply {
                put("id", item.id); put("name", item.name)
                put("quantity", item.quantityLabel); put("category", item.category.name)
                put("last", JSONArray(listOf(item.lastPurchase.year, item.lastPurchase.month, item.lastPurchase.day)))
                put("history", JSONArray(item.purchaseHistoryEpochDays))
                put("price", item.priceToman ?: JSONObject.NULL)
                put("suggested", item.suggestedCycleDays); put("lead", item.reminderLeadDays)
                put("manual", item.manualCycleDays ?: JSONObject.NULL)
                put("snooze", item.snoozeUntilEpochDay ?: JSONObject.NULL)
                put("muted", item.muted); put("learning", item.learningEnabled)
                put("inList", item.inShoppingList)
            })
        }
        return JSONObject().apply {
            put("items", items)
            put("settings", JSONObject().apply {
                put("notifications", state.settings.notificationsEnabled)
                put("hour", state.settings.notificationHour)
                put("cap", state.settings.maxNotificationsPerWeek)
            })
        }.toString()
    }

    fun decode(raw: String?): RepeatState {
        if (raw.isNullOrBlank()) return RepeatState()
        return runCatching {
            val root = JSONObject(raw)
            val array = root.optJSONArray("items") ?: JSONArray()
            val items = buildList {
                for (i in 0 until minOf(array.length(), MAX_ITEMS)) {
                    val o = array.optJSONObject(i) ?: continue
                    val name = cleanName(o.optString("name"))
                    val category = runCatching {
                        RepeatCategory.valueOf(o.optString("category"))
                    }.getOrNull() ?: continue
                    val lastArray = o.optJSONArray("last") ?: continue
                    if (lastArray.length() != 3) continue
                    val last = JalaliDate(
                        lastArray.optInt(0), lastArray.optInt(1), lastArray.optInt(2)
                    )
                    if (name.isEmpty() || !last.isValid()) continue
                    val historyArray = o.optJSONArray("history") ?: JSONArray()
                    val history = buildList {
                        for (j in 0 until minOf(historyArray.length(), 24)) {
                            val day = historyArray.optLong(j, Long.MIN_VALUE)
                            if (day != Long.MIN_VALUE) add(day)
                        }
                    }.distinct() // preserve stored purchase-history order on round-trip
                    add(
                        RepeatItem(
                            id = o.optLong("id", i.toLong() + 1),
                            name = name,
                            quantityLabel = o.optString("quantity").take(40),
                            category = category,
                            lastPurchase = last,
                            purchaseHistoryEpochDays = history,
                            priceToman = if (o.isNull("price")) null
                            else o.optLong("price").takeIf { it > 0 },
                            suggestedCycleDays = o.optInt("suggested", category.defaultCycleDays)
                                .coerceIn(1, 365),
                            reminderLeadDays = o.optInt("lead", 2).coerceIn(0, 30),
                            manualCycleDays = if (o.isNull("manual")) null
                            else o.optInt("manual").takeIf { it in 1..365 },
                            snoozeUntilEpochDay = if (o.isNull("snooze")) null
                            else o.optLong("snooze"),
                            muted = o.optBoolean("muted", false),
                            learningEnabled = o.optBoolean("learning", true),
                            inShoppingList = o.optBoolean("inList", false)
                        )
                    )
                }
            }.distinctBy { it.id }
            val s = root.optJSONObject("settings")
            RepeatState(
                items = items,
                settings = RepeatSettings(
                    notificationsEnabled = s?.optBoolean("notifications", false) ?: false,
                    notificationHour = (s?.optInt("hour", 9) ?: 9).coerceIn(0, 23),
                    maxNotificationsPerWeek = (s?.optInt("cap", 3) ?: 3).coerceIn(0, 14)
                )
            )
        }.getOrDefault(RepeatState())
    }

    fun load(context: Context): RepeatState =
        decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, state: RepeatState, today: JalaliDate) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encode(state.copy(items = state.items.take(MAX_ITEMS)))).apply()
        syncReminders(context, state, today)
    }

    /**
     * اعلان اختیاری از یادآور موجود اتاق شخصی استفاده می‌کند؛ یادآورهای
     * قبلی رادار اول پاک می‌شوند تا تکراری ساخته نشود و با خاموش‌کردن
     * اعلان همه لغو می‌شوند.
     */
    fun syncReminders(context: Context, state: RepeatState, today: JalaliDate) {
        val store = RoomReminderStore.fromContext(context)
        store.reminders(AppRoom.LIFE)
            .filter { it.title.startsWith(REMINDER_TITLE_PREFIX) }
            .forEach { old ->
                ReminderAlarmScheduler.cancel(context, old)
                store.deleteReminder(AppRoom.LIFE, old.id)
            }
        notificationCandidates(state, today).forEach { item ->
            val prediction = predict(item, today)
            var remindDate = prediction.nextDate.plusDays(-item.reminderLeadDays)
            if (remindDate < today) remindDate = today
            val created = store.addReminder(
                room = AppRoom.LIFE,
                title = REMINDER_TITLE_PREFIX + item.name,
                rawJalaliDate = "${remindDate.year}/${remindDate.month}/${remindDate.day}",
                rawTime = "${state.settings.notificationHour}:00"
            )
            if (created != null) ReminderAlarmScheduler.schedule(context, created)
        }
    }

    /** فاصله تا موعد برای مرتب‌سازی کارت‌ها؛ کالای خاموش آخر می‌رود. */
    fun sortedItems(state: RepeatState, today: JalaliDate): List<RepeatItem> =
        state.items.sortedWith(
            compareBy<RepeatItem> { it.muted }
                .thenBy { predict(it, today).daysLeft }
                .thenBy { it.name }
        )

    fun absDaysLeft(prediction: RepeatPrediction): Long = abs(prediction.daysLeft)
}
