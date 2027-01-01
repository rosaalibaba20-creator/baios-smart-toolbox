package ir.baios.toolbox.club

/**
 * Smart QR Loyalty pilot ledger (INN-20261229-PH-04).
 * Local/demo only: synthetic shops and customers, no server, payment,
 * real customer data, message or cross-shop point transfer.
 * Reuses ZeroInstallMembershipOps for joining and CustomerClubOps digits;
 * this file adds only the missing auditable points/reward ledger.
 */
data class LoyaltyShop(
    val id: String, val nameFa: String, val tradeFa: String, val areaFa: String,
    val benefitFa: String = "امتیاز هر خرید و پاداش خرید بعدی",
    val rewardFa: String = "تخفیف آزمایشی خرید بعدی",
    val pointsPerTenThousandToman: Int = 1,
    val rewardCostPoints: Int = 100
) {
    /** Public join QR payload: shop id only, never personal data or a secret. */
    val joinQrPayload: String get() = "baios://club/join?shop=$id"
    val printableQrPayload: String get() = joinQrPayload
}

data class LoyaltyCustomer(
    val id: String, val labelFa: String,
    /** Synthetic month-day only, used solely after explicit birthday consent. */
    val birthdayMonthDay: String = "01-01"
) {
    val personalQrPayload: String get() = "baios://club/member?member=$id"
}

enum class LoyaltyEventType { EARN, REDEEM, REVOKE_TOKEN, JOIN, LEAVE, FIRST_PURCHASE_BONUS, BIRTHDAY_BONUS, REFERRAL_BONUS, RETURN_BONUS, CONSENT }
enum class LoyaltyFailure {
    UNKNOWN_SHOP, UNKNOWN_CUSTOMER, NOT_MEMBER, DUPLICATE_REQUEST,
    INVALID_AMOUNT, INSUFFICIENT_POINTS, INVALID_TOKEN, EXPIRED_TOKEN,
    TOKEN_USED, TOKEN_REVOKED, CROSS_SHOP, CONSENT_REQUIRED, INVALID_QR,
    BONUS_ALREADY_CLAIMED, REFERRAL_NOT_ALLOWED
}

data class LoyaltyEvent(
    val id: String,
    val shopId: String,
    val customerId: String,
    val type: LoyaltyEventType,
    val pointsDelta: Int,
    val requestKey: String,
    val atEpochMs: Long,
    val noteFa: String
)

data class RedemptionToken(
    val token: String,
    val shopId: String,
    val customerId: String,
    val rewardFa: String,
    val costPoints: Int,
    val expiresAtEpochMs: Long,
    val used: Boolean = false,
    val revoked: Boolean = false
) {
    val qrPayload: String get() = "baios://club/redeem?shop=$shopId&token=$token"
}

data class LoyaltyState(
    val members: Set<Pair<String, String>> = emptySet(), // shopId to customerId
    val events: List<LoyaltyEvent> = emptyList(),
    val tokens: List<RedemptionToken> = emptyList(),
    val membershipConsents: Set<Pair<String, String>> = emptySet(),
    val birthdayConsents: Set<Pair<String, String>> = emptySet(),
    val referrals: Set<Pair<String, String>> = emptySet(), // shopId to invited customerId
    val suspiciousFa: List<String> = emptyList()
) {
    fun balance(shopId: String, customerId: String): Int =
        events.filter { it.shopId == shopId && it.customerId == customerId }.sumOf { it.pointsDelta }

    fun isMember(shopId: String, customerId: String): Boolean = (shopId to customerId) in members
}

data class LoyaltyResult(val state: LoyaltyState, val failure: LoyaltyFailure? = null, val token: RedemptionToken? = null) {
    val ok: Boolean get() = failure == null
}

object SmartQrLoyaltyOps {
    const val REWARD_COST_POINTS = 100
    const val TOKEN_TTL_MS = 5 * 60 * 1000L

    val pilotShops: List<LoyaltyShop> = listOf(
        LoyaltyShop("pilot-cafe", "کافه آزمایشی بوعلی", "کافه", "خیابان بوعلی", "هر خرید امتیاز دارد؛ پاداش تولد با رضایت", "نوشیدنی آزمایشی بعدی"),
        LoyaltyShop("pilot-clothing", "پوشاک آزمایشی مهدیه", "پوشاک", "مهدیه"),
        LoyaltyShop("pilot-cosmetics", "آرایشی آزمایشی سعیدیه", "آرایشی و بهداشتی", "سعیدیه"),
        LoyaltyShop("pilot-book", "کتاب‌فروشی آزمایشی شهرک مدنی", "کتاب", "شهرک مدنی"),
        LoyaltyShop("pilot-market", "سوپرمارکت آزمایشی سرگذر", "مواد غذایی", "سرگذر")
    )

    val pilotCustomers: List<LoyaltyCustomer> =
        (1..20).map { LoyaltyCustomer("cust-%02d".format(it), "مشتری ساختگی ${CustomerClubOps.numberFa(it)}") }

    fun shop(id: String): LoyaltyShop? = pilotShops.firstOrNull { it.id == id }
    fun customer(id: String): LoyaltyCustomer? = pilotCustomers.firstOrNull { it.id == id }

    /** Distance to the next reward, for the progress bar. */
    fun pointsToNextReward(balance: Int): Int =
        if (balance >= REWARD_COST_POINTS) 0 else REWARD_COST_POINTS - balance

    fun progressPercent(balance: Int): Int =
        (balance.coerceIn(0, REWARD_COST_POINTS) * 100) / REWARD_COST_POINTS

    private fun duplicate(state: LoyaltyState, requestKey: String): Boolean =
        requestKey.isBlank() || state.events.any { it.requestKey == requestKey }

    fun join(
        state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long,
        consent: Boolean = true, birthdayConsent: Boolean = false, knownShop: LoyaltyShop? = null
    ): LoyaltyResult {
        if (!consent) return LoyaltyResult(state, LoyaltyFailure.CONSENT_REQUIRED)
        if (shop(shopId) == null && knownShop?.id != shopId) return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_SHOP)
        if (customer(customerId) == null) return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_CUSTOMER)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        if (state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val event = LoyaltyEvent("ev-$requestKey", shopId, customerId, LoyaltyEventType.JOIN, 0, requestKey, nowMs, "عضویت آزمایشی با QR")
        return LoyaltyResult(state.copy(
            members = state.members + (shopId to customerId),
            membershipConsents = state.membershipConsents + (shopId to customerId),
            birthdayConsents = if (birthdayConsent) state.birthdayConsents + (shopId to customerId) else state.birthdayConsents,
            events = state.events + event
        ))
    }

    fun leave(state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long): LoyaltyResult {
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val event = LoyaltyEvent("ev-$requestKey", shopId, customerId, LoyaltyEventType.LEAVE, 0, requestKey, nowMs, "لغو عضویت آزمایشی")
        return LoyaltyResult(state.copy(
            members = state.members - (shopId to customerId),
            membershipConsents = state.membershipConsents - (shopId to customerId),
            birthdayConsents = state.birthdayConsents - (shopId to customerId),
            // Leaving revokes every still-unused reward token for this shop/customer.
            tokens = state.tokens.map {
                if (it.shopId == shopId && it.customerId == customerId && !it.used) it.copy(revoked = true) else it
            },
            events = state.events + event
        ))
    }

    /** Earn points for one trial purchase. Same requestKey never earns twice. */
    fun earn(
        state: LoyaltyState, shopId: String, customerId: String,
        purchaseToman: Long, requestKey: String, nowMs: Long,
        knownShop: LoyaltyShop? = null
    ): LoyaltyResult {
        val loyaltyShop = shop(shopId) ?: knownShop?.takeIf { it.id == shopId }
            ?: return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_SHOP)
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (purchaseToman <= 0) return LoyaltyResult(state, LoyaltyFailure.INVALID_AMOUNT)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val points = ((purchaseToman / 10_000) * loyaltyShop.pointsPerTenThousandToman.coerceIn(1, 10)).toInt().coerceIn(1, 1_000)
        val event = LoyaltyEvent(
            "ev-$requestKey", shopId, customerId, LoyaltyEventType.EARN, points, requestKey, nowMs,
            "خرید آزمایشی؛ ${CustomerClubOps.numberFa(points)} امتیاز"
        )
        return LoyaltyResult(state.copy(events = state.events + event))
    }

    /** Issue a short-lived single-use redemption token. Points move only on redeem. */
    fun issueToken(
        state: LoyaltyState, shopId: String, customerId: String,
        rewardFa: String, tokenValue: String, nowMs: Long,
        knownShop: LoyaltyShop? = null
    ): LoyaltyResult {
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (tokenValue.isBlank() || state.tokens.any { it.token == tokenValue }) {
            return LoyaltyResult(state, LoyaltyFailure.INVALID_TOKEN)
        }
        val rewardCost = (shop(shopId) ?: knownShop?.takeIf { it.id == shopId })
            ?.rewardCostPoints?.coerceIn(10, 10_000) ?: REWARD_COST_POINTS
        if (state.balance(shopId, customerId) < rewardCost) {
            return LoyaltyResult(state, LoyaltyFailure.INSUFFICIENT_POINTS)
        }
        val token = RedemptionToken(
            tokenValue, shopId, customerId,
            CustomerClubOps.sanitize(rewardFa, 60).ifBlank { "پاداش آزمایشی" },
            rewardCost, nowMs + TOKEN_TTL_MS
        )
        return LoyaltyResult(state.copy(tokens = state.tokens + token), token = token)
    }

    fun revokeToken(state: LoyaltyState, tokenValue: String, requestKey: String, nowMs: Long): LoyaltyResult {
        val token = state.tokens.firstOrNull { it.token == tokenValue }
            ?: return LoyaltyResult(state, LoyaltyFailure.INVALID_TOKEN)
        if (token.used) return LoyaltyResult(state, LoyaltyFailure.TOKEN_USED)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val event = LoyaltyEvent(
            "ev-$requestKey", token.shopId, token.customerId, LoyaltyEventType.REVOKE_TOKEN,
            0, requestKey, nowMs, "ابطال کد پاداش"
        )
        return LoyaltyResult(
            state.copy(
                tokens = state.tokens.map { if (it.token == tokenValue) it.copy(revoked = true) else it },
                events = state.events + event
            )
        )
    }

    /** Redeem exactly once: expiry, replay, revocation and cross-shop use are rejected. */
    fun redeem(
        state: LoyaltyState, shopId: String, tokenValue: String,
        requestKey: String, nowMs: Long
    ): LoyaltyResult {
        val token = state.tokens.firstOrNull { it.token == tokenValue }
            ?: return suspicious(state, LoyaltyFailure.INVALID_TOKEN, "تلاش مصرف کد نامعتبر")
        if (token.shopId != shopId) return suspicious(state, LoyaltyFailure.CROSS_SHOP, "تلاش مصرف کد در مغازه دیگر")
        if (!state.isMember(shopId, token.customerId)) {
            return suspicious(state, LoyaltyFailure.NOT_MEMBER, "تلاش مصرف کد پس از لغو عضویت")
        }
        if (token.revoked) return suspicious(state, LoyaltyFailure.TOKEN_REVOKED, "تلاش مصرف کد باطل‌شده")
        if (token.used) return suspicious(state, LoyaltyFailure.TOKEN_USED, "تلاش مصرف دوباره پاداش")
        if (nowMs > token.expiresAtEpochMs) return suspicious(state, LoyaltyFailure.EXPIRED_TOKEN, "تلاش مصرف کد منقضی")
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        if (state.balance(shopId, token.customerId) < token.costPoints) {
            return LoyaltyResult(state, LoyaltyFailure.INSUFFICIENT_POINTS)
        }
        val event = LoyaltyEvent(
            "ev-$requestKey", shopId, token.customerId, LoyaltyEventType.REDEEM,
            -token.costPoints, requestKey, nowMs, "مصرف پاداش: ${token.rewardFa}"
        )
        return LoyaltyResult(
            state.copy(
                tokens = state.tokens.map { if (it.token == tokenValue) it.copy(used = true) else it },
                events = state.events + event
            ),
            token = token.copy(used = true)
        )
    }


    private fun suspicious(state: LoyaltyState, failure: LoyaltyFailure, noteFa: String): LoyaltyResult =
        LoyaltyResult(state.copy(suspiciousFa = (state.suspiciousFa + noteFa).takeLast(50)), failure)

    private fun bonus(
        state: LoyaltyState, shopId: String, customerId: String, type: LoyaltyEventType,
        points: Int, requestKey: String, nowMs: Long, noteFa: String
    ): LoyaltyResult {
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        if (state.events.any { it.shopId == shopId && it.customerId == customerId && it.type == type }) {
            return LoyaltyResult(state, LoyaltyFailure.BONUS_ALREADY_CLAIMED)
        }
        val event = LoyaltyEvent("ev-$requestKey", shopId, customerId, type, points, requestKey, nowMs, noteFa)
        return LoyaltyResult(state.copy(events = state.events + event))
    }

    fun firstPurchaseBonus(state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long): LoyaltyResult {
        val hasPurchase = state.events.any {
            it.shopId == shopId && it.customerId == customerId && it.type == LoyaltyEventType.EARN
        }
        if (!hasPurchase) return LoyaltyResult(state, LoyaltyFailure.BONUS_ALREADY_CLAIMED)
        return bonus(state, shopId, customerId, LoyaltyEventType.FIRST_PURCHASE_BONUS, 20, requestKey, nowMs, "پاداش اولین خرید آزمایشی")
    }

    fun birthdayBonus(
        state: LoyaltyState, shopId: String, customerId: String,
        todayMonthDay: String, requestKey: String, nowMs: Long
    ): LoyaltyResult {
        val person = customer(customerId) ?: return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_CUSTOMER)
        if ((shopId to customerId) !in state.birthdayConsents) {
            return LoyaltyResult(state, LoyaltyFailure.CONSENT_REQUIRED)
        }
        if (person.birthdayMonthDay != todayMonthDay) {
            return LoyaltyResult(state, LoyaltyFailure.BONUS_ALREADY_CLAIMED)
        }
        return bonus(state, shopId, customerId, LoyaltyEventType.BIRTHDAY_BONUS, 30, requestKey, nowMs, "پاداش تولد با رضایت مشتری")
    }

    fun returnBonus(state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long): LoyaltyResult {
        val purchases = state.events.count {
            it.shopId == shopId && it.customerId == customerId && it.type == LoyaltyEventType.EARN
        }
        if (purchases < 2) return LoyaltyResult(state, LoyaltyFailure.BONUS_ALREADY_CLAIMED)
        return bonus(state, shopId, customerId, LoyaltyEventType.RETURN_BONUS, 15, requestKey, nowMs, "پاداش مراجعه مجدد آزمایشی")
    }

    /** Referral is one-time per invited member and never pays the same person twice. */
    fun referralBonus(
        state: LoyaltyState, shopId: String, inviterId: String, invitedId: String,
        requestKey: String, nowMs: Long
    ): LoyaltyResult {
        if (inviterId == invitedId || !state.isMember(shopId, inviterId) || !state.isMember(shopId, invitedId)) {
            return LoyaltyResult(state, LoyaltyFailure.REFERRAL_NOT_ALLOWED)
        }
        if ((shopId to invitedId) in state.referrals) {
            return LoyaltyResult(state, LoyaltyFailure.REFERRAL_NOT_ALLOWED)
        }
        val first = bonus(state, shopId, inviterId, LoyaltyEventType.REFERRAL_BONUS, 25, requestKey, nowMs, "پاداش معرفی دوست")
        if (!first.ok) return first
        val invitedEvent = LoyaltyEvent(
            "ev-$requestKey-invited", shopId, invitedId, LoyaltyEventType.REFERRAL_BONUS,
            10, "$requestKey-invited", nowMs, "هدیه عضویت با معرفی دوست"
        )
        return LoyaltyResult(first.state.copy(
            referrals = first.state.referrals + (shopId to invitedId),
            events = first.state.events + invitedEvent
        ))
    }

    data class ParsedQr(val kind: String, val shopId: String?, val token: String?, val memberId: String?)

    /** Parses only BAIOS club QR payloads; anything else is rejected, never guessed. */
    fun parseQr(payload: String): ParsedQr? {
        val clean = payload.trim()
        fun param(name: String): String? = clean.substringAfter('?', "")
            .split('&').firstOrNull { it.startsWith("$name=") }
            ?.substringAfter('=')?.takeIf { it.isNotBlank() }
        return when {
            clean.startsWith("baios://club/join?") -> param("shop")?.let { ParsedQr("join", it, null, null) }
            clean.startsWith("baios://club/redeem?") -> {
                val shopId = param("shop"); val token = param("token")
                if (shopId == null || token == null) null else ParsedQr("redeem", shopId, token, null)
            }
            clean.startsWith("baios://club/member?") -> param("member")?.let { ParsedQr("member", null, null, it) }
            else -> null
        }
    }

    data class SellerReport(
        val members: Int, val visits: Int, val pointsIssued: Int, val pointsRedeemed: Int,
        val rewardsUsed: Int, val rewardsExpiredOrRevoked: Int, val suspicious: Int
    )

    fun sellerReport(state: LoyaltyState, shopId: String, nowMs: Long): SellerReport {
        val shopEvents = state.events.filter { it.shopId == shopId }
        return SellerReport(
            members = state.members.count { it.first == shopId },
            visits = shopEvents.count { it.type == LoyaltyEventType.EARN },
            pointsIssued = shopEvents.filter { it.pointsDelta > 0 }.sumOf { it.pointsDelta },
            pointsRedeemed = -shopEvents.filter { it.pointsDelta < 0 }.sumOf { it.pointsDelta },
            rewardsUsed = state.tokens.count { it.shopId == shopId && it.used },
            rewardsExpiredOrRevoked = state.tokens.count {
                it.shopId == shopId && (it.revoked || (!it.used && nowMs > it.expiresAtEpochMs))
            },
            suspicious = state.suspiciousFa.size
        )
    }

    /** Digital-employee style suggestions: proposals only, never auto-sent. */
    fun suggestions(state: LoyaltyState, shopId: String): List<String> {
        val memberIds = state.members.filter { it.first == shopId }.map { it.second }
        val inactive = memberIds.count { id ->
            state.events.none { it.shopId == shopId && it.customerId == id && it.type == LoyaltyEventType.EARN }
        }
        val nearReward = memberIds.count { id ->
            val b = state.balance(shopId, id); b in 70 until REWARD_COST_POINTS
        }
        return listOf(
            "پیشنهاد کارمند دیجیتال باشگاه: ${CustomerClubOps.numberFa(inactive)} عضو هنوز خرید آزمایشی ثبت نکرده‌اند؛ کمپین بازگشت فقط با تأیید فروشنده.",
            "پیشنهاد کارمند دیجیتال باشگاه: ${CustomerClubOps.numberFa(nearReward)} عضو نزدیک پاداش‌اند؛ یادآوری فقط با رضایت و تأیید فروشنده.",
            "هیچ پیام، کمپین یا پاداش واقعی بدون تأیید فروشنده اجرا نمی‌شود."
        )
    }

    fun failureFa(failure: LoyaltyFailure): String = when (failure) {
        LoyaltyFailure.UNKNOWN_SHOP -> "مغازه آزمایشی پیدا نشد."
        LoyaltyFailure.UNKNOWN_CUSTOMER -> "مشتری ساختگی پیدا نشد."
        LoyaltyFailure.NOT_MEMBER -> "این مشتری عضو این باشگاه نیست."
        LoyaltyFailure.DUPLICATE_REQUEST -> "این درخواست قبلاً ثبت شده و دوباره اجرا نمی‌شود."
        LoyaltyFailure.INVALID_AMOUNT -> "مبلغ خرید آزمایشی معتبر نیست."
        LoyaltyFailure.INSUFFICIENT_POINTS -> "امتیاز برای این پاداش کافی نیست."
        LoyaltyFailure.INVALID_TOKEN -> "کد پاداش معتبر نیست."
        LoyaltyFailure.EXPIRED_TOKEN -> "مهلت کد پاداش تمام شده است."
        LoyaltyFailure.TOKEN_USED -> "این کد پاداش قبلاً مصرف شده است."
        LoyaltyFailure.TOKEN_REVOKED -> "این کد پاداش باطل شده است."
        LoyaltyFailure.CROSS_SHOP -> "این کد برای مغازه دیگری است."
        LoyaltyFailure.CONSENT_REQUIRED -> "برای عضویت یا پاداش تولد، رضایت روشن مشتری لازم است."
        LoyaltyFailure.INVALID_QR -> "این QR باشگاه بایوس نیست یا خوانا نیست."
        LoyaltyFailure.BONUS_ALREADY_CLAIMED -> "این پاداش هنوز قابل دریافت نیست یا قبلاً دریافت شده است."
        LoyaltyFailure.REFERRAL_NOT_ALLOWED -> "معرفی دوست در این حالت مجاز نیست؛ هر دوست فقط یک بار شمرده می‌شود."
    }
}
