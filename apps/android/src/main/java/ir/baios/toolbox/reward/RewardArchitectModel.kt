package ir.baios.toolbox.reward

import ir.baios.toolbox.club.ClubMembership
import kotlin.math.ceil
import kotlin.math.min
import kotlin.math.roundToLong

/**
 * «طراح هوشمند پاداش» (BAIOS-W003-V1) — ماژول مستقل و قابل اتصال به باشگاه مشتریان.
 *
 * همه محاسبات با داده مصنوعی و واحد پول «تومان» است. هیچ پاداش یا اعتبار مالی
 * واقعی فعال نمی‌شود؛ خروجی فقط طرح و شبیه‌سازی برای تصمیم مغازه‌دار است.
 * نرخ بازگشت مشتری بدون داده واقعی، پیش‌بینی قطعی نیست و فقط سناریوی فرضی است.
 */

enum class RewardGoal(val titleFa: String) {
    RETENTION("نگه‌داشتن مشتری"),
    FREQUENCY("مراجعه بیشتر"),
    BASKET("سبد خرید بزرگ‌تر"),
    WINBACK("بازگرداندن مشتری غیرفعال"),
    REFERRAL("معرفی مشتری تازه")
}

data class ShopRewardProfile(
    val tradeFa: String,
    val avgBasketToman: Long,
    val grossMarginPercent: Int,
    val visitsPerMonth: Int,
    val monthlyBudgetToman: Long,
    val goal: RewardGoal
) {
    fun validateFa(): String? = when {
        tradeFa.isBlank() -> "صنف فروشگاه را وارد کن."
        avgBasketToman <= 0L -> "میانگین مبلغ خرید باید بیشتر از صفر باشد."
        avgBasketToman > MAX_BASKET_TOMAN -> "میانگین مبلغ خرید بیش از سقف مجاز نمونه است."
        grossMarginPercent !in 1..90 -> "حاشیه سود ناخالص باید بین ۱ تا ۹۰ درصد باشد."
        visitsPerMonth !in 1..60 -> "دفعات مراجعه ماهانه باید بین ۱ تا ۶۰ باشد."
        monthlyBudgetToman < 0L -> "سقف بودجه پاداش نمی‌تواند منفی باشد."
        monthlyBudgetToman > MAX_BUDGET_TOMAN -> "سقف بودجه بیش از سقف مجاز نمونه است."
        else -> null
    }

    companion object {
        const val MAX_BASKET_TOMAN = 1_000_000_000L
        const val MAX_BUDGET_TOMAN = 10_000_000_000L
        val SAMPLE = ShopRewardProfile("کافه", 250_000L, 35, 4, 5_000_000L, RewardGoal.FREQUENCY)
    }
}

/** هفت الگوی پاداش؛ هر الگو در طرح‌ها با قاعده شفاف به کار می‌رود. */
enum class RewardPattern(val titleFa: String, val ruleFa: String) {
    VISITS("پاداش مراجعه", "پس از هر چند مراجعه، یک پاداش ثابت داده می‌شود."),
    POINTS("امتیاز خرید", "به ازای هر ۱۰۰ هزار تومان خرید، امتیاز ثبت می‌شود."),
    NEXT_CREDIT("اعتبار خرید بعدی", "درصدی از خرید به‌صورت اعتبار خرید بعدی برمی‌گردد."),
    BIRTHDAY("هدیه تولد", "در ماه تولد، یک هدیه ثابت با سقف مشخص داده می‌شود."),
    WINBACK("بازگشت مشتری غیرفعال", "برای مشتری بدون خرید در بازه مشخص، پیشنهاد بازگشت ساخته می‌شود."),
    REFERRAL("معرفی مشتری", "معرف و مشتری تازه، هر دو پاداش سقف‌دار می‌گیرند."),
    TIERS("سطح‌های وفاداری", "برنزی، نقره‌ای، طلایی و ویژه بر اساس امتیاز انباشته‌اند.")
}

enum class RewardTier(val titleFa: String, val minPoints: Int, val bonusPercent: Int) {
    BRONZE("برنزی", 0, 0),
    SILVER("نقره‌ای", 100, 5),
    GOLD("طلایی", 300, 10),
    VIP("ویژه", 700, 15);

    companion object {
        fun forPoints(points: Int): RewardTier =
            entries.lastOrNull { points >= it.minPoints } ?: BRONZE
    }
}

data class RewardPlan(
    val id: String,
    val titleFa: String,
    val rewardRatePercent: Double,
    val pointsPer100kToman: Int,
    val visitRewardEvery: Int,
    val visitRewardToman: Long,
    val nextCreditPercent: Double,
    val birthdayGiftToman: Long,
    val winbackCreditToman: Long,
    val referralRewardToman: Long,
    val validityDays: Int,
    val capPerCustomerMonthlyToman: Long,
    val estimatedMonthlyCostToman: Long,
    val withinBudget: Boolean,
    val conditionsFa: String,
    val benefitsFa: String,
    val risksFa: String,
    val customerViewFa: String
)

data class RewardScenario(
    val redemptionPercent: Int,
    val monthlyRevenueToman: Long,
    val grossProfitToman: Long,
    val rewardCostToman: Long,
    val remainingProfitToman: Long,
    val breakEvenExtraVisits: Int,
    val noteFa: String
)

object RewardArchitect {
    const val SIMULATED_CUSTOMERS = 100
    /** فرض سناریویی مصرف پاداش برای برآورد هزینه؛ پیش‌بینی قطعی نیست. */
    const val BASE_REDEMPTION_PERCENT = 60

    private data class Strategy(
        val id: String, val titleFa: String, val marginShare: Double,
        val visitEvery: Int, val validityDays: Int,
        val benefitsFa: String, val risksFa: String
    )

    private val strategies = listOf(
        Strategy("safe", "طرح محتاط", 0.10, 8, 60,
            "هزینه کم و قابل پیش‌بینی؛ برای شروع و سنجش واکنش مشتری مناسب است.",
            "پاداش کوچک ممکن است انگیزه کافی نسازد."),
        Strategy("balanced", "طرح متعادل", 0.18, 6, 90,
            "تعادل انگیزه و هزینه؛ برای بیشتر مغازه‌ها نقطه شروع خوبی است.",
            "اگر مصرف پاداش بالا برود، هزینه به سقف بودجه نزدیک می‌شود."),
        Strategy("growth", "طرح رشد", 0.28, 5, 120,
            "انگیزه قوی‌تر برای مراجعه و معرفی؛ برای هدف رشد سریع‌تر است.",
            "هزینه بالاتر و حساسیت بیشتر به سوءاستفاده؛ سقف‌ها باید دقیق اجرا شوند.")
    )

    /** اتصال به باشگاه موجود: سطح عضو از امتیاز همان مدل باشگاه خوانده می‌شود. */
    fun tierForMember(member: ClubMembership): RewardTier = RewardTier.forPoints(member.points)

    fun monthlyRevenue(profile: ShopRewardProfile, customers: Int = SIMULATED_CUSTOMERS): Long =
        profile.avgBasketToman * profile.visitsPerMonth * customers

    fun grossProfit(profile: ShopRewardProfile, customers: Int = SIMULATED_CUSTOMERS): Long =
        (monthlyRevenue(profile, customers) * profile.grossMarginPercent / 100.0).roundToLong()

    /**
     * سه طرح شفاف می‌سازد. نرخ پاداش سهمی از حاشیه سود است و اگر هزینه برآوردی
     * از سقف بودجه بگذرد، نرخ آن‌قدر کم می‌شود تا داخل بودجه بماند.
     */
    fun designPlans(profile: ShopRewardProfile): List<RewardPlan> {
        require(profile.validateFa() == null) { profile.validateFa() ?: "پروفایل نامعتبر است." }
        val revenue = monthlyRevenue(profile).toDouble()
        return strategies.map { s ->
            var rate = profile.grossMarginPercent * s.marginShare
            // هدف فروشگاه، وزن الگوی مربوط را کمی بالا می‌برد؛ قاعده شفاف و ثابت است.
            rate *= when (profile.goal) {
                RewardGoal.BASKET -> 1.10
                RewardGoal.FREQUENCY -> 1.05
                else -> 1.0
            }
            var cost = estimatedCost(revenue, rate, BASE_REDEMPTION_PERCENT)
            if (profile.monthlyBudgetToman in 1 until cost) {
                val scale = profile.monthlyBudgetToman.toDouble() / cost
                rate *= scale
                cost = estimatedCost(revenue, rate, BASE_REDEMPTION_PERCENT)
            }
            val perCustomerCap = if (profile.monthlyBudgetToman > 0)
                maxOf(1_000L, profile.monthlyBudgetToman / SIMULATED_CUSTOMERS)
            else (profile.avgBasketToman * rate / 100.0).roundToLong().coerceAtLeast(1_000L)
            val visitReward = min(perCustomerCap, (profile.avgBasketToman * rate / 100.0).roundToLong())
                .coerceAtLeast(0L)
            RewardPlan(
                id = s.id,
                titleFa = s.titleFa,
                rewardRatePercent = round2(rate),
                pointsPer100kToman = maxOf(1, (rate * 2).toInt()),
                visitRewardEvery = s.visitEvery,
                visitRewardToman = visitReward,
                nextCreditPercent = round2(rate * 0.6),
                birthdayGiftToman = min(perCustomerCap, visitReward * 2),
                winbackCreditToman = if (profile.goal == RewardGoal.WINBACK) visitReward * 2 else visitReward,
                referralRewardToman = if (profile.goal == RewardGoal.REFERRAL) visitReward * 2 else visitReward,
                validityDays = s.validityDays,
                capPerCustomerMonthlyToman = perCustomerCap,
                estimatedMonthlyCostToman = cost,
                withinBudget = profile.monthlyBudgetToman == 0L || cost <= profile.monthlyBudgetToman,
                conditionsFa = "امتیاز از خرید ثبت می‌شود؛ پاداش مراجعه پس از ${s.visitEvery} مراجعه؛ " +
                    "اعتبار ${s.validityDays} روز؛ سقف ماهانه هر مشتری ${fa(perCustomerCap)} تومان؛ " +
                    "سطح‌ها: برنزی، نقره‌ای از ۱۰۰، طلایی از ۳۰۰ و ویژه از ۷۰۰ امتیاز.",
                benefitsFa = s.benefitsFa,
                risksFa = s.risksFa,
                customerViewFa = "با هر خرید امتیاز می‌گیری؛ هر ${s.visitEvery} مراجعه یک پاداش داری و " +
                    "اعتبارت ${s.validityDays} روز مهلت دارد. این نمونه نمایشی است و پاداش واقعی فعال نیست."
            )
        }
    }

    private fun estimatedCost(revenue: Double, ratePercent: Double, redemptionPercent: Int): Long =
        (revenue * ratePercent / 100.0 * redemptionPercent / 100.0).roundToLong()

    /** شبیه‌ساز ۱۰۰ مشتری ساختگی در سه سناریوی فرضی مصرف پاداش. */
    fun simulate(profile: ShopRewardProfile, plan: RewardPlan): List<RewardScenario> {
        val revenue = monthlyRevenue(profile)
        val profit = grossProfit(profile)
        val profitPerVisit = profile.avgBasketToman * profile.grossMarginPercent / 100.0
        return listOf(30, 60, 90).map { redemption ->
            val cost = estimatedCost(revenue.toDouble(), plan.rewardRatePercent, redemption)
            RewardScenario(
                redemptionPercent = redemption,
                monthlyRevenueToman = revenue,
                grossProfitToman = profit,
                rewardCostToman = cost,
                remainingProfitToman = profit - cost,
                breakEvenExtraVisits = if (profitPerVisit > 0) ceil(cost / profitPerVisit).toInt() else 0,
                noteFa = "سناریوی فرضی با مصرف $redemption٪ پاداش؛ نرخ بازگشت مشتری پیش‌بینی قطعی نیست."
            )
        }
    }

    private fun round2(v: Double): Double = (v * 100).roundToLong() / 100.0
    fun fa(value: Long): String = value.toString().map { if (it.isDigit()) '۰' + (it - '0') else it }.joinToString("")
}

/** یک تراکنش دفتر پاداش؛ شناسه یکتا جلوی مصرف دوباره را می‌گیرد. */
data class RewardEntry(
    val txId: String,
    val memberId: String,
    val deltaPoints: Int,
    val costToman: Long,
    val issuedEpochDay: Long,
    val expiresEpochDay: Long,
    val reversed: Boolean = false,
    val noteFa: String = ""
)

data class RewardLedger(
    val entries: List<RewardEntry> = emptyList(),
    val monthlyBudgetToman: Long = 0L
) {
    fun pointsOf(memberId: String, todayEpochDay: Long): Int =
        entries.filter { it.memberId == memberId && !it.reversed && it.expiresEpochDay >= todayEpochDay }
            .sumOf { it.deltaPoints }.coerceAtLeast(0)

    fun spentInMonth(monthStartEpochDay: Long, monthEndEpochDay: Long): Long =
        entries.filter { !it.reversed && it.issuedEpochDay in monthStartEpochDay..monthEndEpochDay }
            .sumOf { it.costToman }

    /**
     * ثبت تراکنش با کنترل‌ها: تکرار شناسه رد می‌شود، امتیاز منفی مجاز نیست،
     * انقضای گذشته رد می‌شود و سقف بودجه ماهانه رد نمی‌شود.
     * خروجی: دفتر تازه و پیام فارسی نتیجه.
     */
    fun post(entry: RewardEntry, todayEpochDay: Long, monthStartEpochDay: Long, monthEndEpochDay: Long):
        Pair<RewardLedger, String> {
        if (entry.txId.isBlank() || entry.memberId.isBlank()) return this to "شناسه تراکنش و عضو لازم است."
        if (entries.any { it.txId == entry.txId }) return this to "این تراکنش قبلاً ثبت شده است؛ مصرف دوباره مجاز نیست."
        if (entry.expiresEpochDay < todayEpochDay) return this to "پاداش منقضی شده است و ثبت نمی‌شود."
        if (entry.costToman < 0L) return this to "هزینه پاداش نمی‌تواند منفی باشد."
        val nextPoints = pointsOf(entry.memberId, todayEpochDay) + entry.deltaPoints
        if (nextPoints < 0) return this to "امتیاز مشتری منفی نمی‌شود."
        if (monthlyBudgetToman > 0 &&
            spentInMonth(monthStartEpochDay, monthEndEpochDay) + entry.costToman > monthlyBudgetToman
        ) return this to "سقف بودجه ماهانه پاداش پر شده است."
        return copy(entries = entries + entry) to "ثبت شد."
    }

    /** بازگشت عملیات اشتباه: تراکنش اصلی علامت می‌خورد و سابقه می‌ماند. */
    fun reverse(txId: String): Pair<RewardLedger, String> {
        val target = entries.firstOrNull { it.txId == txId }
            ?: return this to "تراکنش پیدا نشد."
        if (target.reversed) return this to "این تراکنش قبلاً برگشته است."
        return copy(entries = entries.map { if (it.txId == txId) it.copy(reversed = true) else it }) to
            "عملیات برگشت و در سابقه ماند."
    }

    /** امتیازهای منقضی در روز مشخص؛ برای گزارش و پاک‌سازی دوره‌ای. */
    fun expiredPoints(memberId: String, todayEpochDay: Long): Int =
        entries.filter { it.memberId == memberId && !it.reversed && it.expiresEpochDay < todayEpochDay && it.deltaPoints > 0 }
            .sumOf { it.deltaPoints }
}
