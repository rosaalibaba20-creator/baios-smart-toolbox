package ir.baios.toolbox.club

/** BAIOS-W002-V1 local demo rules. No real member, SMS, server or payment. */
data class ZeroInstallShop(
    val id: String, val nameFa: String, val categoryFa: String, val colorHex: String,
    val introFa: String, val benefitsFa: List<String>, val rulesFa: String
) {
    val membershipPath: String get() = "/join/$id"
    val qrPayload: String get() = "baios-demo://join/$id?token=demo-$id"
}

data class ZeroInstallMember(
    val shopId: String, val memberId: String, val identityKey: String,
    val points: Int, val marketingConsent: Boolean, val deleted: Boolean = false
) {
    val levelFa: String get() = when { points >= 200 -> "طلایی"; points >= 100 -> "نقره‌ای"; else -> "پایه" }
    val nextRewardFa: String get() = when { points >= 200 -> "پاداش ویژه عضو طلایی"; points >= 100 -> "رسیدن به سطح طلایی با ۲۰۰ امتیاز"; else -> "رسیدن به سطح نقره‌ای با ۱۰۰ امتیاز" }
}

enum class ZeroInstallEntry { QR, DIRECT_LINK, SIMULATED_SMS }
enum class ZeroInstallFailure { UNKNOWN_SHOP, INVALID_TOKEN, EXPIRED_LINK, CONSENT_REQUIRED, DUPLICATE, CROSS_SHOP }

data class ZeroInstallMetrics(
    val entries: Int = 0, val completed: Int = 0, val abandoned: Int = 0,
    val totalJoinSeconds: Long = 0, val failures: Map<ZeroInstallFailure, Int> = emptyMap()
)

object ZeroInstallMembershipOps {
    val shops = listOf(
        ZeroInstallShop("hamedan-market", "سوپرمارکت نمونه همدان", "سوپرمارکت", "#7CFC00", "خرید روزانه محله، ساده و سریع.", listOf("امتیاز هر خرید", "پیشنهاد هفتگی"), "عضویت نمونه است و خرید واقعی ثبت نمی‌شود."),
        ZeroInstallShop("hamedan-clothing", "پوشاک نمونه همدان", "پوشاک", "#FF7AC6", "پوشاک فصل برای خانواده.", listOf("اطلاع فروش ویژه", "امتیاز وفاداری"), "عضویت نمونه است و سفارش واقعی ثبت نمی‌شود."),
        ZeroInstallShop("hamedan-cafe", "کافه نمونه همدان", "کافه", "#FFB84D", "قهوه و دورهمی در مرکز شهر.", listOf("نوشیدنی جایزه پس از امتیاز کافی", "پیشنهاد روز"), "عضویت نمونه است و پرداخت واقعی انجام نمی‌شود."),
        ZeroInstallShop("hamedan-home", "لوازم‌خانگی نمونه همدان", "لوازم‌خانگی", "#4DD0E1", "لوازم خانه با راهنمایی خرید.", listOf("امتیاز خرید", "یادآوری گارانتی نمونه"), "عضویت نمونه است و فروش واقعی ثبت نمی‌شود.")
    )

    fun shop(id: String): ZeroInstallShop? = shops.firstOrNull { it.id == id }

    fun validateEntry(shopId: String, token: String, expiresAtEpochMs: Long, nowEpochMs: Long): ZeroInstallFailure? = when {
        shop(shopId) == null -> ZeroInstallFailure.UNKNOWN_SHOP
        token != "demo-$shopId" -> ZeroInstallFailure.INVALID_TOKEN
        expiresAtEpochMs < nowEpochMs -> ZeroInstallFailure.EXPIRED_LINK
        else -> null
    }

    fun normalizeIdentity(raw: String): String = CustomerClubOps.toLatinDigits(raw).filter { it.isDigit() }.takeLast(11)

    fun join(
        members: List<ZeroInstallMember>, shopId: String, rawIdentity: String,
        membershipConsent: Boolean, marketingConsent: Boolean
    ): Pair<List<ZeroInstallMember>, Result<ZeroInstallMember>> {
        if (shop(shopId) == null) return members to Result.failure(IllegalArgumentException(ZeroInstallFailure.UNKNOWN_SHOP.name))
        if (!membershipConsent) return members to Result.failure(IllegalArgumentException(ZeroInstallFailure.CONSENT_REQUIRED.name))
        val identity = normalizeIdentity(rawIdentity)
        if (identity.length < 10) return members to Result.failure(IllegalArgumentException(ZeroInstallFailure.INVALID_TOKEN.name))
        if (members.any { it.shopId == shopId && it.identityKey == identity && !it.deleted }) {
            return members to Result.failure(IllegalArgumentException(ZeroInstallFailure.DUPLICATE.name))
        }
        val member = ZeroInstallMember(shopId, "ZI-$shopId-${identity.takeLast(4)}", identity, 50, marketingConsent)
        return (members + member) to Result.success(member)
    }

    fun memberForShop(members: List<ZeroInstallMember>, shopId: String, memberId: String): ZeroInstallMember? =
        members.firstOrNull { it.shopId == shopId && it.memberId == memberId && !it.deleted }

    fun delete(members: List<ZeroInstallMember>, shopId: String, memberId: String): List<ZeroInstallMember> =
        members.map { if (it.shopId == shopId && it.memberId == memberId) it.copy(deleted = true) else it }

    fun recover(members: List<ZeroInstallMember>, shopId: String, rawIdentity: String): ZeroInstallMember? {
        val identity = normalizeIdentity(rawIdentity)
        return members.firstOrNull { it.shopId == shopId && it.identityKey == identity && !it.deleted }
    }
}
