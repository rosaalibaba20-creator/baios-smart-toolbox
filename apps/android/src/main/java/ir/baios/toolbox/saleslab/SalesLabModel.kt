package ir.baios.toolbox.saleslab

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * آزمایشگاه فروش هفت‌روزه (مأموریت BAIOS-Q36-V1).
 * کاملاً مستقل و محلی روی همین گوشی؛ بدون انتشار تبلیغ، ارسال پیام،
 * پرداخت یا فعال‌سازی واقعی کمپین. با «پیشنهاد امروز محله» تداخل ندارد.
 */

/** برچسب روشن نوع هر داده؛ این سه هرگز با هم قاطی نمی‌شوند. */
enum class SalesDataKind(val titleFa: String) {
    REAL_RECORDED("داده واقعی ثبت‌شده"),
    HYPOTHESIS("فرضیه"),
    DEMO("داده نمایشی")
}

enum class SalesGoal(val titleFa: String) {
    MORE_VISITS("افزایش مراجعه"),
    MORE_SALES("افزایش فروش"),
    STALE_STOCK("فروش کالای راکد"),
    REPEAT_BUY("افزایش خرید مجدد"),
    NEW_CUSTOMERS("جذب مشتری جدید")
}

/** وضعیت پایه دوره قابل مقایسه (هفت روز)؛ همه مبلغ‌ها تومان‌اند. */
data class SalesBaseline(
    val salesToman: Long = 0,
    val visits: Int = 0,
    val invoices: Int = 0,
    val avgBasketToman: Long = 0,
    val costToman: Long = 0,
    val profitToman: Long = 0,
    val kind: SalesDataKind = SalesDataKind.REAL_RECORDED
) {
    /** حاشیه سود پایه؛ اگر فروش صفر باشد نامشخص است، نه صفرِ ساختگی. */
    fun profitMargin(): Double? =
        if (salesToman <= 0) null else profitToman.toDouble() / salesToman.toDouble()

    fun conversion(): Double? =
        if (visits <= 0) null else invoices.toDouble() / visits.toDouble()
}

data class SalesProposal(
    val id: String,
    val titleFa: String,
    val descriptionFa: String,
    val hypothesisFa: String,
    val targetCustomerFa: String,
    val variableFa: String,
    val costCapToman: Long,
    val mainMetricFa: String,
    val minDataDays: Int,
    val successThresholdFa: String,
    val ruleFa: String
)

data class SalesDayEntry(
    val day: Int,
    val salesToman: Long = 0,
    val visits: Int = 0,
    val invoices: Int = 0,
    val costToman: Long = 0,
    val note: String = "",
    val done: Boolean = false,
    val kind: SalesDataKind = SalesDataKind.REAL_RECORDED,
    val history: List<String> = emptyList()
)

data class SalesExperiment(
    val goal: SalesGoal = SalesGoal.MORE_SALES,
    val goalNote: String = "",
    val baseline: SalesBaseline = SalesBaseline(),
    val proposalId: String? = null,
    val days: List<SalesDayEntry> = (1..7).map { SalesDayEntry(it) },
    val reminderOptIn: Boolean = false,
    val kind: SalesDataKind = SalesDataKind.REAL_RECORDED
)

enum class SalesVerdict(val titleFa: String, val explanationFa: String) {
    CONTINUE("ادامه بده", "داده ثبت‌شده از آستانه موفقیت گذشت؛ همین پیشنهاد را با همان یک متغیر ادامه بده."),
    CHANGE_ONE_VARIABLE("فقط یک متغیر را اصلاح کن", "فروش افزوده هست اما سود افزوده مثبت نیست؛ فقط یک متغیر را عوض کن و دوباره هفت روز بسنج."),
    STOP("متوقف کن", "در داده ثبت‌شده فروش افزوده‌ای دیده نشد؛ این پیشنهاد را متوقف کن و پیشنهاد دیگری را بیازما."),
    INSUFFICIENT("داده ناکافی است", "داده ثبت‌شده برای نتیجه‌گیری کافی نیست؛ از این اطلاعات نتیجه قطعی علت و معلولی گرفته نمی‌شود.")
}

data class SalesMetrics(
    val recordedDays: Int,
    val totalSalesToman: Long,
    val totalVisits: Int,
    val totalInvoices: Int,
    val conversion: Double?,
    val addedSalesToman: Long,
    val offerCostToman: Long,
    val addedProfitToman: Long?,
    val returnOnCost: Double?,
    val verdict: SalesVerdict
)

object SalesLabModel {
    private const val PREFS = "baios-sales-lab-q36"
    private const val KEY = "experiment-v1"
    const val MIN_DATA_DAYS = 5

    fun parseAmount(raw: String): Long? {
        val digits = raw.map { ch ->
            when (ch) {
                in '۰'..'۹' -> '0' + (ch - '۰')
                in '٠'..'٩' -> '0' + (ch - '٠')
                else -> ch
            }
        }.joinToString("").filter { it.isDigit() }
        return digits.toLongOrNull()?.takeIf { it in 0..1_000_000_000_000L }
    }

    /**
     * سه پیشنهاد آزمایشی با قواعد شفاف. سقف هزینه هر طرح درصدی روشن از
     * سود پایه است تا آزمایش از توان مغازه بیرون نزند؛ اگر سود پایه
     * ثبت نشده باشد سقف صفر می‌ماند و مغازه‌دار خودش آن را تعیین می‌کند.
     */
    fun proposalsFor(goal: SalesGoal, baseline: SalesBaseline): List<SalesProposal> {
        fun cap(percent: Long): Long =
            if (baseline.profitToman <= 0) 0 else baseline.profitToman * percent / 100
        val base = when (goal) {
            SalesGoal.MORE_VISITS -> listOf(
                Triple("پیشنهاد ساعت خلوت", "در ساعت‌های خلوت مغازه یک مزیت کوچک و روشن اعلام کن تا مراجعه همان ساعت بیشتر شود.", "مراجعه ساعت خلوت")
                    to ("مشتریان نزدیک مغازه" to "ساعت و نوع مزیت"),
                Triple("دعوت همسایه", "از مشتریان فعلی بخواه یک همسایه را همراه بیاورند؛ بدون پیام خودکار و فقط رو در رو.", "مراجعه همراه")
                    to ("همسایه‌های مشتریان فعلی" to "نوع دعوت رو در رو"),
                Triple("نشانه جلوی مغازه", "یک تابلوی ساده و خوانا جلوی مغازه بگذار که یک دلیل روشن برای ورود بدهد.", "ورود از خیابان")
                    to ("رهگذران همان خیابان" to "متن تابلو")
            )
            SalesGoal.MORE_SALES -> listOf(
                Triple("پیشنهاد کنار صندوق", "هنگام پرداخت، یک کالای مکمل ارزان و مرتبط پیشنهاد کن؛ فقط یک کالا.", "میانگین خرید")
                    to ("خریداران همان روز" to "کالای مکمل"),
                Triple("بسته دوتایی", "دو کالای مرتبط را با قیمت بسته روشن عرضه کن و قیمت جدا هم دیده شود.", "میانگین خرید")
                    to ("خریداران آن دسته" to "ترکیب بسته"),
                Triple("آستانه خرید", "برای خرید بالاتر از یک مبلغ روشن، یک مزیت کوچک بده؛ مبلغ آستانه نزدیک میانگین خرید باشد.", "میانگین خرید")
                    to ("خریداران نزدیک آستانه" to "مبلغ آستانه")
            )
            SalesGoal.STALE_STOCK -> listOf(
                Triple("میز کالای منتخب", "کالای راکد را روی یک میز جدا با برچسب قیمت روشن بگذار.", "فروش کالای راکد")
                    to ("مراجعه‌کنندگان مغازه" to "جای نمایش"),
                Triple("همراه کالای پرفروش", "کالای راکد را کنار کالای پرفروش همان دسته بچین.", "فروش کالای راکد")
                    to ("خریداران کالای پرفروش" to "همسایگی قفسه"),
                Triple("قیمت آزمایشی هفت‌روزه", "قیمت کالای راکد را فقط برای همین هفت روز شفاف پایین بیاور و تاریخ پایان را بنویس.", "فروش کالای راکد")
                    to ("خریداران حساس به قیمت" to "میزان کاهش قیمت")
            )
            SalesGoal.REPEAT_BUY -> listOf(
                Triple("یادآوری رو در رو", "هنگام خرید، زمان تقریبی خرید بعدی را رو در رو یادآوری کن؛ بدون پیام خودکار.", "خرید مجدد")
                    to ("مشتریان فعلی" to "متن یادآوری"),
                Triple("کارت خرید بعدی", "یک کارت ساده با مزیت خرید بعدی و تاریخ پایان روشن بده.", "خرید مجدد")
                    to ("مشتریان فعلی" to "مزیت کارت"),
                Triple("پیشنهاد مصرف تمام‌شونده", "برای کالای مصرفی، بسته بزرگ‌تر با قیمت واحد روشن پیشنهاد کن.", "خرید مجدد")
                    to ("خریداران کالای مصرفی" to "اندازه بسته")
            )
            SalesGoal.NEW_CUSTOMERS -> listOf(
                Triple("معرفی همسایه", "از هر مشتری بخواه مغازه را رو در رو به یک همسایه معرفی کند؛ بدون پیام خودکار.", "مشتری تازه")
                    to ("همسایه‌های مشتریان" to "نوع معرفی"),
                Triple("پیشنهاد اولین خرید", "برای اولین خرید یک مزیت کوچک و روشن با سقف هزینه مشخص بده.", "مشتری تازه")
                    to ("مشتریان تازه محله" to "مزیت اولین خرید"),
                Triple("همکاری مغازه مکمل", "با یک مغازه مکمل نزدیک، معرفی دوطرفه رو در رو را بیازما.", "مشتری تازه")
                    to ("مشتریان مغازه مکمل" to "مغازه همکار")
            )
        }
        val percents = listOf(5L, 10L, 15L)
        return base.mapIndexed { index, (head, tail) ->
            val (title, description, metric) = head
            val (target, variable) = tail
            SalesProposal(
                id = "${goal.name.lowercase()}-${index + 1}",
                titleFa = title,
                descriptionFa = description,
                hypothesisFa = "فرضیه: اگر «$variable» درست انتخاب شود، «$metric» در هفت روز نسبت به دوره پایه بهتر می‌شود. این فرضیه است، نه نتیجه قطعی.",
                targetCustomerFa = target,
                variableFa = variable,
                costCapToman = cap(percents[index]),
                mainMetricFa = metric,
                minDataDays = MIN_DATA_DAYS,
                successThresholdFa = "سود افزوده مثبت و دست‌کم $MIN_DATA_DAYS روز داده واقعی ثبت‌شده",
                ruleFa = "قاعده شفاف: سقف هزینه این طرح ${percents[index]}٪ سود دوره پایه است" +
                    if (baseline.profitToman <= 0) "؛ چون سود پایه ثبت نشده سقف صفر مانده و باید دستی تعیین شود." else "."
            )
        }
    }

    /** ثبت یا اصلاح یک روز؛ مقدار قبلی در تاریخچه همان روز می‌ماند. */
    fun recordDay(experiment: SalesExperiment, entry: SalesDayEntry): SalesExperiment {
        val days = experiment.days.map { old ->
            if (old.day != entry.day) old else {
                val correction = if (old.done && old != entry.copy(history = old.history)) {
                    listOf(
                        "اصلاح: فروش ${old.salesToman}، مراجعه ${old.visits}، فاکتور ${old.invoices}، هزینه ${old.costToman} تومان بود."
                    )
                } else emptyList()
                entry.copy(history = (old.history + correction).takeLast(20))
            }
        }
        return experiment.copy(days = days)
    }

    fun metrics(experiment: SalesExperiment): SalesMetrics {
        val recorded = experiment.days.filter { it.done }
        val totalSales = recorded.sumOf { it.salesToman }
        val totalVisits = recorded.sumOf { it.visits }
        val totalInvoices = recorded.sumOf { it.invoices }
        val offerCost = recorded.sumOf { it.costToman }
        // دوره پایه هفت‌روزه است؛ فروش افزوده فقط وقتی معنا دارد که
        // روزهای ثبت‌شده به حداقل داده رسیده باشند، وگرنه نتیجه ناکافی است.
        val addedSales = totalSales - experiment.baseline.salesToman
        val margin = experiment.baseline.profitMargin()
        val addedProfit = margin?.let { (addedSales * it).toLong() - offerCost }
        val verdict = when {
            recorded.size < MIN_DATA_DAYS || totalVisits <= 0 || margin == null ->
                SalesVerdict.INSUFFICIENT
            addedProfit != null && addedProfit > 0 -> SalesVerdict.CONTINUE
            addedSales > 0 -> SalesVerdict.CHANGE_ONE_VARIABLE
            else -> SalesVerdict.STOP
        }
        return SalesMetrics(
            recordedDays = recorded.size,
            totalSalesToman = totalSales,
            totalVisits = totalVisits,
            totalInvoices = totalInvoices,
            conversion = if (totalVisits <= 0) null else totalInvoices.toDouble() / totalVisits.toDouble(),
            addedSalesToman = addedSales,
            offerCostToman = offerCost,
            addedProfitToman = addedProfit,
            returnOnCost = if (offerCost <= 0 || addedProfit == null) null
                else addedProfit.toDouble() / offerCost.toDouble(),
            verdict = verdict
        )
    }

    /** سه فروشگاه فرضی با برچسب نمایشی: موفق، ناموفق و داده ناقص. */
    fun demoScenarios(): List<Pair<String, SalesExperiment>> {
        fun week(sales: List<Long>, visits: Int, invoices: Int, cost: Long) =
            sales.mapIndexed { i, s ->
                SalesDayEntry(i + 1, s, visits, invoices, cost, "روز نمایشی", true, SalesDataKind.DEMO)
            }
        val baseline = SalesBaseline(
            salesToman = 7_000_000, visits = 350, invoices = 210,
            avgBasketToman = 33_333, costToman = 5_600_000, profitToman = 1_400_000,
            kind = SalesDataKind.DEMO
        )
        return listOf(
            "سوپرمارکت فرضی — سناریوی موفق" to SalesExperiment(
                goal = SalesGoal.MORE_SALES, baseline = baseline, proposalId = "more_sales-1",
                days = week(List(7) { 1_250_000L }, 55, 36, 20_000), kind = SalesDataKind.DEMO
            ),
            "پوشاک فرضی — سناریوی ناموفق" to SalesExperiment(
                goal = SalesGoal.MORE_VISITS, baseline = baseline, proposalId = "more_visits-1",
                days = week(List(7) { 900_000L }, 48, 27, 30_000), kind = SalesDataKind.DEMO
            ),
            "کافه فرضی — داده ناقص" to SalesExperiment(
                goal = SalesGoal.NEW_CUSTOMERS, baseline = baseline, proposalId = "new_customers-1",
                days = (1..7).map {
                    if (it <= 2) SalesDayEntry(it, 1_100_000, 60, 40, 10_000, "روز نمایشی", true, SalesDataKind.DEMO)
                    else SalesDayEntry(it, kind = SalesDataKind.DEMO)
                },
                kind = SalesDataKind.DEMO
            )
        )
    }

    fun encode(experiment: SalesExperiment): String {
        val root = JSONObject()
        root.put("goal", experiment.goal.name)
        root.put("goalNote", experiment.goalNote)
        root.put("proposalId", experiment.proposalId ?: JSONObject.NULL)
        root.put("reminderOptIn", experiment.reminderOptIn)
        root.put("kind", experiment.kind.name)
        root.put("baseline", JSONObject().apply {
            val b = experiment.baseline
            put("sales", b.salesToman); put("visits", b.visits); put("invoices", b.invoices)
            put("avgBasket", b.avgBasketToman); put("cost", b.costToman); put("profit", b.profitToman)
            put("kind", b.kind.name)
        })
        root.put("days", JSONArray().apply {
            experiment.days.forEach { d ->
                put(JSONObject().apply {
                    put("day", d.day); put("sales", d.salesToman); put("visits", d.visits)
                    put("invoices", d.invoices); put("cost", d.costToman); put("note", d.note)
                    put("done", d.done); put("kind", d.kind.name)
                    put("history", JSONArray(d.history))
                })
            }
        })
        return root.toString()
    }

    fun decode(raw: String?): SalesExperiment {
        if (raw.isNullOrBlank()) return SalesExperiment()
        return runCatching {
            val root = JSONObject(raw)
            val b = root.optJSONObject("baseline") ?: JSONObject()
            fun kindOf(name: String) =
                runCatching { SalesDataKind.valueOf(name) }.getOrDefault(SalesDataKind.REAL_RECORDED)
            val daysArray = root.optJSONArray("days") ?: JSONArray()
            val days = (1..7).map { day ->
                var found: SalesDayEntry? = null
                for (i in 0 until daysArray.length()) {
                    val o = daysArray.optJSONObject(i) ?: continue
                    if (o.optInt("day") == day) {
                        val historyArray = o.optJSONArray("history") ?: JSONArray()
                        found = SalesDayEntry(
                            day = day,
                            salesToman = o.optLong("sales").coerceAtLeast(0),
                            visits = o.optInt("visits").coerceAtLeast(0),
                            invoices = o.optInt("invoices").coerceAtLeast(0),
                            costToman = o.optLong("cost").coerceAtLeast(0),
                            note = o.optString("note").take(200),
                            done = o.optBoolean("done"),
                            kind = kindOf(o.optString("kind")),
                            history = List(historyArray.length()) { historyArray.optString(it) }
                                .filter { it.isNotBlank() }.takeLast(20)
                        )
                    }
                }
                found ?: SalesDayEntry(day)
            }
            SalesExperiment(
                goal = runCatching { SalesGoal.valueOf(root.optString("goal")) }
                    .getOrDefault(SalesGoal.MORE_SALES),
                goalNote = root.optString("goalNote").take(200),
                baseline = SalesBaseline(
                    salesToman = b.optLong("sales").coerceAtLeast(0),
                    visits = b.optInt("visits").coerceAtLeast(0),
                    invoices = b.optInt("invoices").coerceAtLeast(0),
                    avgBasketToman = b.optLong("avgBasket").coerceAtLeast(0),
                    costToman = b.optLong("cost").coerceAtLeast(0),
                    profitToman = b.optLong("profit"),
                    kind = kindOf(b.optString("kind"))
                ),
                proposalId = if (root.isNull("proposalId")) null else root.optString("proposalId").ifBlank { null },
                days = days,
                reminderOptIn = root.optBoolean("reminderOptIn"),
                kind = kindOf(root.optString("kind"))
            )
        }.getOrDefault(SalesExperiment())
    }

    fun load(context: Context): SalesExperiment =
        decode(context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null))

    fun save(context: Context, experiment: SalesExperiment) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encode(experiment)).apply()
    }
}
