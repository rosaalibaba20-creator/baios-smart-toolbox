package ir.baios.toolbox.campaignnetwork

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** شبکه همکاری تبلیغاتی محلی؛ نمونه نمایشی و کاملاً روی همین گوشی. */
enum class CampaignStatus(val titleFa: String) {
    DRAFT("پیش‌نویس"), ACTIVE("فعال نمایشی"), PAUSED("متوقف"), FINISHED("تمام‌شده")
}
enum class PartnerStatus(val titleFa: String) {
    INVITED("دعوت شبیه‌سازی‌شده"), ACCEPTED("شرایط را تأیید کرده"), DECLINED("رد کرده"), LEFT("خارج شده")
}
enum class ReferralStatus(val titleFa: String) {
    ISSUED("صادرشده"), USED("استفاده‌شده"), REVOKED("باطل‌شده"), EXPIRED("منقضی")
}

data class CampaignShop(
    val id: String, val nameFa: String, val categoryFa: String, val areaFa: String,
    val offerFa: String, val fitScore: Int
)
data class CampaignPartner(
    val shopId: String, val status: PartnerStatus = PartnerStatus.INVITED,
    val costSharePercent: Int = 0, val rewardFa: String = "", val maxUses: Int = 0,
    val commitmentCapToman: Long = 0, val expiryDay: Int = 0
)
data class ReferralCode(
    val code: String, val fromShopId: String, val toShopId: String,
    val issuedDay: Int, val expiryDay: Int, val rewardCostToman: Long,
    val attributedSaleToman: Long = 0, val status: ReferralStatus = ReferralStatus.ISSUED
)
data class LocalCampaign(
    val id: String = "campaign-1", val titleFa: String = "", val goalFa: String = "",
    val ownerShopId: String = "", val durationDays: Int = 14,
    val hypotheticalBudgetToman: Long = 0, val termsFa: String = "",
    val status: CampaignStatus = CampaignStatus.DRAFT, val todayDay: Int = 1,
    val partners: List<CampaignPartner> = emptyList(),
    val referrals: List<ReferralCode> = emptyList(),
    val historyFa: List<String> = emptyList()
)
data class ShopDashboard(
    val sent: Int, val received: Int, val successful: Int,
    val hypotheticalCostToman: Long, val attributedSalesToman: Long,
    val conversionPercent: Double?
)
data class AggregateDashboard(
    val partners: Int, val issued: Int, val successful: Int,
    val hypotheticalCostToman: Long, val attributedSalesToman: Long
)
sealed interface CampaignResult {
    data class Ok(val campaign: LocalCampaign, val messageFa: String) : CampaignResult
    data class Rejected(val messageFa: String) : CampaignResult
}

object CampaignNetworkModel {
    private const val PREFS = "campaign_network_q31"
    private const val KEY = "campaign"

    val demoShops = listOf(
        CampaignShop("clothing", "پوشاک نمونه بوعلی", "پوشاک", "خیابان بوعلی", "۱۰٪ تخفیف نمایشی", 92),
        CampaignShop("bag", "کیف نمونه بوعلی", "کیف", "خیابان بوعلی", "هدیه کوچک نمایشی", 90),
        CampaignShop("perfume", "عطر نمونه بوعلی", "عطر", "خیابان بوعلی", "نمونه عطر نمایشی", 88),
        CampaignShop("cafe", "کافه نمونه مهدیه", "کافه", "مهدیه", "نوشیدنی دوم نمایشی", 91),
        CampaignShop("book", "کتاب‌فروشی نمونه مهدیه", "کتاب‌فروشی", "مهدیه", "نشان کتاب نمایشی", 89),
        CampaignShop("market", "سوپرمارکت نمونه سعیدیه", "سوپرمارکت", "سعیدیه", "امتیاز نمایشی", 90),
        CampaignShop("fruit", "میوه‌فروشی نمونه سعیدیه", "میوه‌فروشی", "سعیدیه", "میوه فصل نمایشی", 87)
    )
    private val complements = mapOf(
        "پوشاک" to setOf("کیف", "عطر"), "کیف" to setOf("پوشاک", "عطر"),
        "عطر" to setOf("پوشاک", "کیف"), "کافه" to setOf("کتاب‌فروشی"),
        "کتاب‌فروشی" to setOf("کافه"), "سوپرمارکت" to setOf("میوه‌فروشی"),
        "میوه‌فروشی" to setOf("سوپرمارکت")
    )

    fun shop(id: String): CampaignShop? = demoShops.firstOrNull { it.id == id }

    /** پیشنهاد مکمل فقط از صنف، محدوده و تناسب ساختگی؛ بدون داده شخصی مشتری. */
    fun suggestPartners(ownerShopId: String): List<CampaignShop> {
        val owner = shop(ownerShopId) ?: return emptyList()
        val wanted = complements[owner.categoryFa].orEmpty()
        return demoShops.filter { it.id != owner.id && it.categoryFa in wanted }
            .sortedWith(compareByDescending<CampaignShop> { it.areaFa == owner.areaFa }
                .thenByDescending { it.fitScore })
    }

    fun createCampaign(
        titleFa: String, goalFa: String, ownerShopId: String, durationDays: Int,
        budgetToman: Long, termsFa: String
    ): CampaignResult {
        if (titleFa.isBlank() || goalFa.isBlank() || termsFa.isBlank())
            return CampaignResult.Rejected("عنوان، هدف و شرایط همکاری لازم است.")
        if (shop(ownerShopId) == null) return CampaignResult.Rejected("فروشگاه آغازکننده معتبر نیست.")
        if (durationDays !in 1..90) return CampaignResult.Rejected("مدت کمپین باید بین ۱ تا ۹۰ روز باشد.")
        if (budgetToman <= 0) return CampaignResult.Rejected("بودجه فرضی باید بیشتر از صفر باشد.")
        val partners = suggestPartners(ownerShopId).map { CampaignPartner(it.id) }
        return CampaignResult.Ok(
            LocalCampaign(titleFa = titleFa.trim().take(80), goalFa = goalFa.trim().take(160),
                ownerShopId = ownerShopId, durationDays = durationDays,
                hypotheticalBudgetToman = budgetToman, termsFa = termsFa.trim().take(300),
                partners = partners, historyFa = listOf("کمپین ساخته و دعوت‌ها شبیه‌سازی شد؛ پیام واقعی ارسال نشد.")),
            "کمپین ساخته شد و فروشگاه‌های مکمل پیشنهاد شدند."
        )
    }

    /** هر فروشگاه جداگانه شرایط خودش را تأیید می‌کند؛ تأیید دیگران کافی نیست. */
    fun decidePartner(
        campaign: LocalCampaign, shopId: String, accept: Boolean,
        costSharePercent: Int, rewardFa: String, maxUses: Int,
        commitmentCapToman: Long, expiryDay: Int
    ): CampaignResult {
        val partner = campaign.partners.firstOrNull { it.shopId == shopId }
            ?: return CampaignResult.Rejected("این فروشگاه در دعوت‌های کمپین نیست.")
        if (partner.status == PartnerStatus.LEFT) return CampaignResult.Rejected("فروشگاه خارج‌شده نمی‌تواند تأیید کند.")
        if (!accept) return ok(campaign.copy(partners = campaign.partners.map {
            if (it.shopId == shopId) it.copy(status = PartnerStatus.DECLINED) else it
        }), "رد دعوت ثبت شد.")
        if (costSharePercent !in 0..100 || rewardFa.isBlank() || maxUses <= 0 ||
            commitmentCapToman <= 0 || expiryDay !in campaign.todayDay..campaign.durationDays)
            return CampaignResult.Rejected("سهم هزینه، پاداش، تعداد، سقف تعهد یا تاریخ انقضا معتبر نیست.")
        val totalShare = campaign.partners.filter { it.shopId != shopId && it.status == PartnerStatus.ACCEPTED }
            .sumOf { it.costSharePercent } + costSharePercent
        if (totalShare > 100) return CampaignResult.Rejected("جمع سهم هزینه شریک‌ها از ۱۰۰٪ بیشتر می‌شود.")
        return ok(campaign.copy(partners = campaign.partners.map {
            if (it.shopId == shopId) CampaignPartner(shopId, PartnerStatus.ACCEPTED,
                costSharePercent, rewardFa.trim().take(120), maxUses, commitmentCapToman, expiryDay) else it
        }), "شرایط همین فروشگاه جداگانه تأیید شد.")
    }

    fun activate(campaign: LocalCampaign): CampaignResult {
        if (campaign.status != CampaignStatus.DRAFT && campaign.status != CampaignStatus.PAUSED)
            return CampaignResult.Rejected("کمپین در این وضعیت فعال نمی‌شود.")
        if (campaign.partners.none { it.status == PartnerStatus.ACCEPTED })
            return CampaignResult.Rejected("دست‌کم یک شریک باید شرایط خودش را تأیید کند.")
        return ok(campaign.copy(status = CampaignStatus.ACTIVE), "کمپین نمایشی فعال شد؛ انتشار واقعی انجام نشد.")
    }
    fun pause(campaign: LocalCampaign): CampaignResult =
        if (campaign.status == CampaignStatus.ACTIVE)
            ok(campaign.copy(status = CampaignStatus.PAUSED), "کمپین متوقف شد؛ کد تازه صادر نمی‌شود.")
        else CampaignResult.Rejected("فقط کمپین فعال متوقف می‌شود.")
    fun finish(campaign: LocalCampaign): CampaignResult =
        if (campaign.status == CampaignStatus.ACTIVE || campaign.status == CampaignStatus.PAUSED)
            ok(campaign.copy(status = CampaignStatus.FINISHED), "کمپین تمام شد.")
        else CampaignResult.Rejected("کمپین در این وضعیت تمام نمی‌شود.")
    /** بازگشت کنترل‌شده: فقط از توقف، با شریک تأییدشده و پیش از پایان مدت. */
    fun resume(campaign: LocalCampaign): CampaignResult {
        if (campaign.status != CampaignStatus.PAUSED) return CampaignResult.Rejected("فقط کمپین متوقف برمی‌گردد.")
        if (campaign.todayDay > campaign.durationDays) return CampaignResult.Rejected("مدت کمپین گذشته است.")
        return activate(campaign)
    }
    fun leavePartner(campaign: LocalCampaign, shopId: String): CampaignResult {
        if (campaign.partners.none { it.shopId == shopId }) return CampaignResult.Rejected("شریک پیدا نشد.")
        val next = campaign.copy(
            partners = campaign.partners.map { if (it.shopId == shopId) it.copy(status = PartnerStatus.LEFT) else it },
            referrals = campaign.referrals.map {
                if (it.toShopId == shopId && it.status == ReferralStatus.ISSUED)
                    it.copy(status = ReferralStatus.REVOKED) else it
            })
        return ok(next, "شریک خارج شد و کدهای استفاده‌نشده‌اش باطل شد.")
    }

    fun issueReferral(
        campaign: LocalCampaign, fromShopId: String, toShopId: String,
        rewardCostToman: Long, expiryDay: Int
    ): CampaignResult {
        if (campaign.status != CampaignStatus.ACTIVE) return CampaignResult.Rejected("کمپین فعال نیست.")
        val partner = campaign.partners.firstOrNull { it.shopId == toShopId && it.status == PartnerStatus.ACCEPTED }
            ?: return CampaignResult.Rejected("فروشگاه مقصد شرایط را تأیید نکرده یا خارج شده است.")
        if (fromShopId != campaign.ownerShopId && campaign.partners.none {
                it.shopId == fromShopId && it.status == PartnerStatus.ACCEPTED })
            return CampaignResult.Rejected("فروشگاه مبدأ مجوز ارجاع ندارد.")
        if (fromShopId == toShopId) return CampaignResult.Rejected("ارجاع به خود فروشگاه مجاز نیست.")
        if (rewardCostToman <= 0 || expiryDay !in campaign.todayDay..minOf(campaign.durationDays, partner.expiryDay))
            return CampaignResult.Rejected("هزینه پاداش یا تاریخ انقضای کد معتبر نیست.")
        val issuedForPartner = campaign.referrals.count { it.toShopId == toShopId && it.status != ReferralStatus.REVOKED }
        if (issuedForPartner >= partner.maxUses) return CampaignResult.Rejected("سقف تعداد قابل استفاده شریک پر شده است.")
        val committed = campaign.referrals.filter { it.toShopId == toShopId && it.status != ReferralStatus.REVOKED }
            .sumOf { it.rewardCostToman }
        if (committed + rewardCostToman > partner.commitmentCapToman)
            return CampaignResult.Rejected("سقف تعهد این فروشگاه رد می‌شود.")
        val totalCommitted = campaign.referrals.filter { it.status != ReferralStatus.REVOKED }
            .sumOf { it.rewardCostToman }
        if (totalCommitted + rewardCostToman > campaign.hypotheticalBudgetToman)
            return CampaignResult.Rejected("سقف بودجه فرضی کمپین رد می‌شود.")
        val serial = campaign.referrals.size + 1
        val code = "BAIOS-Q31-${campaign.id.takeLast(1)}-$serial-${(serial * 7919) % 10000}"
        if (campaign.referrals.any { it.code == code }) return CampaignResult.Rejected("کد تکراری ساخته نشد.")
        val referral = ReferralCode(code, fromShopId, toShopId, campaign.todayDay, expiryDay, rewardCostToman)
        return ok(campaign.copy(referrals = campaign.referrals + referral),
            "کد ارجاع آزمایشی $code ساخته شد؛ اطلاعات شخصی مشتری در آن نیست.")
    }

    fun redeem(campaign: LocalCampaign, code: String, attributedSaleToman: Long): CampaignResult {
        val referral = campaign.referrals.firstOrNull { it.code == code.trim() }
            ?: return CampaignResult.Rejected("کد ارجاع نامعتبر است.")
        if (referral.status == ReferralStatus.USED) return CampaignResult.Rejected("این کد قبلاً استفاده شده است.")
        if (referral.status == ReferralStatus.REVOKED) return CampaignResult.Rejected("این کد باطل شده است.")
        if (campaign.todayDay > referral.expiryDay || referral.status == ReferralStatus.EXPIRED)
            return CampaignResult.Rejected("این کد منقضی شده است.")
        if (campaign.status != CampaignStatus.ACTIVE) return CampaignResult.Rejected("کمپین فعال نیست.")
        if (campaign.partners.none { it.shopId == referral.toShopId && it.status == PartnerStatus.ACCEPTED })
            return CampaignResult.Rejected("فروشگاه مقصد دیگر شریک فعال نیست.")
        if (attributedSaleToman < 0) return CampaignResult.Rejected("فروش منتسب نمی‌تواند منفی باشد.")
        return ok(campaign.copy(referrals = campaign.referrals.map {
            if (it.code == referral.code) it.copy(status = ReferralStatus.USED,
                attributedSaleToman = attributedSaleToman) else it
        }), "استفاده آزمایشی کد ثبت شد؛ پرداخت یا تسویه واقعی انجام نشد.")
    }

    fun revoke(campaign: LocalCampaign, code: String): CampaignResult {
        val referral = campaign.referrals.firstOrNull { it.code == code.trim() }
            ?: return CampaignResult.Rejected("کد پیدا نشد.")
        if (referral.status != ReferralStatus.ISSUED) return CampaignResult.Rejected("فقط کد استفاده‌نشده باطل می‌شود.")
        return ok(campaign.copy(referrals = campaign.referrals.map {
            if (it.code == referral.code) it.copy(status = ReferralStatus.REVOKED) else it
        }), "کد باطل شد.")
    }

    fun advanceDay(campaign: LocalCampaign, day: Int): LocalCampaign {
        val nextDay = day.coerceAtLeast(campaign.todayDay)
        return campaign.copy(todayDay = nextDay, referrals = campaign.referrals.map {
            if (it.status == ReferralStatus.ISSUED && nextDay > it.expiryDay)
                it.copy(status = ReferralStatus.EXPIRED) else it
        })
    }

    fun dashboard(campaign: LocalCampaign, shopId: String): ShopDashboard {
        val sent = campaign.referrals.count { it.fromShopId == shopId }
        val receivedList = campaign.referrals.filter { it.toShopId == shopId }
        val used = receivedList.filter { it.status == ReferralStatus.USED }
        return ShopDashboard(sent, receivedList.size, used.size,
            used.sumOf { it.rewardCostToman }, used.sumOf { it.attributedSaleToman },
            if (receivedList.isEmpty()) null else used.size * 100.0 / receivedList.size)
    }
    /** داشبورد مشترک فقط عدد تجمیعی دارد؛ نام مشتری و تاریخچه خرید در مدل وجود ندارد. */
    fun aggregate(campaign: LocalCampaign): AggregateDashboard {
        val used = campaign.referrals.filter { it.status == ReferralStatus.USED }
        return AggregateDashboard(
            campaign.partners.count { it.status == PartnerStatus.ACCEPTED },
            campaign.referrals.size, used.size,
            used.sumOf { it.rewardCostToman }, used.sumOf { it.attributedSaleToman })
    }

    fun demoScenarios(): List<Pair<String, LocalCampaign>> = listOf(
        "پوشاک و کیف و عطر — بوعلی" to scenario("clothing", listOf("bag", "perfume")),
        "کافه و کتاب‌فروشی — مهدیه" to scenario("cafe", listOf("book")),
        "سوپرمارکت و میوه‌فروشی — سعیدیه" to scenario("market", listOf("fruit"))
    )
    private fun scenario(owner: String, partnerIds: List<String>): LocalCampaign {
        var c = (createCampaign("همکاری محله نمونه", "آشنایی مشتری با مغازه مکمل", owner,
            14, 2_000_000, "هر مغازه جداگانه تأیید می‌کند؛ داده شخصی ردوبدل نمی‌شود.") as CampaignResult.Ok).campaign
        partnerIds.forEachIndexed { i, id ->
            c = (decidePartner(c, id, true, 30, shop(id)?.offerFa ?: "پاداش نمایشی",
                20, 600_000, 14) as CampaignResult.Ok).campaign
        }
        c = (activate(c) as CampaignResult.Ok).campaign
        c = (issueReferral(c, owner, partnerIds.first(), 50_000, 14) as CampaignResult.Ok).campaign
        val code = c.referrals.first().code
        c = (redeem(c, code, 450_000) as CampaignResult.Ok).campaign
        return c
    }

    private fun ok(campaign: LocalCampaign, message: String): CampaignResult =
        CampaignResult.Ok(campaign.copy(historyFa = (campaign.historyFa + message).takeLast(30)), message)

    fun save(context: Context, campaign: LocalCampaign) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString(KEY, encode(campaign)).apply()
    }
    fun load(context: Context): LocalCampaign? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
            ?.let { runCatching { decode(it) }.getOrNull() }

    fun encode(c: LocalCampaign): String = JSONObject().apply {
        put("id", c.id); put("title", c.titleFa); put("goal", c.goalFa); put("owner", c.ownerShopId)
        put("duration", c.durationDays); put("budget", c.hypotheticalBudgetToman); put("terms", c.termsFa)
        put("status", c.status.name); put("today", c.todayDay)
        put("partners", JSONArray().apply { c.partners.forEach { p -> put(JSONObject().apply {
            put("shop", p.shopId); put("status", p.status.name); put("share", p.costSharePercent)
            put("reward", p.rewardFa); put("max", p.maxUses); put("cap", p.commitmentCapToman); put("expiry", p.expiryDay)
        }) } })
        put("referrals", JSONArray().apply { c.referrals.forEach { r -> put(JSONObject().apply {
            put("code", r.code); put("from", r.fromShopId); put("to", r.toShopId)
            put("issued", r.issuedDay); put("expiry", r.expiryDay); put("cost", r.rewardCostToman)
            put("sale", r.attributedSaleToman); put("status", r.status.name)
        }) } })
        put("history", JSONArray(c.historyFa))
    }.toString()

    fun decode(text: String): LocalCampaign {
        val o = JSONObject(text)
        val partners = o.optJSONArray("partners")?.let { arr -> List(arr.length()) { i ->
            val p = arr.getJSONObject(i)
            CampaignPartner(p.getString("shop"), PartnerStatus.valueOf(p.getString("status")),
                p.optInt("share"), p.optString("reward"), p.optInt("max"),
                p.optLong("cap"), p.optInt("expiry"))
        } }.orEmpty()
        val referrals = o.optJSONArray("referrals")?.let { arr -> List(arr.length()) { i ->
            val r = arr.getJSONObject(i)
            ReferralCode(r.getString("code"), r.getString("from"), r.getString("to"),
                r.optInt("issued", 1), r.optInt("expiry"), r.optLong("cost"),
                r.optLong("sale"), ReferralStatus.valueOf(r.getString("status")))
        } }.orEmpty()
        val history = o.optJSONArray("history")?.let { arr -> List(arr.length()) { arr.optString(it) } }.orEmpty()
        return LocalCampaign(o.optString("id", "campaign-1"), o.optString("title"), o.optString("goal"),
            o.optString("owner"), o.optInt("duration", 14), o.optLong("budget"), o.optString("terms"),
            CampaignStatus.valueOf(o.optString("status", "DRAFT")), o.optInt("today", 1),
            partners, referrals, history)
    }
}
