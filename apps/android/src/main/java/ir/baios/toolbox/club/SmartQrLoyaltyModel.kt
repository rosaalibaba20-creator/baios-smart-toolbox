package ir.baios.toolbox.club

/**
 * Smart QR Loyalty pilot ledger (INN-20261229-PH-04).
 * Local/demo only: synthetic shops and customers, no server, payment,
 * real customer data, message or cross-shop point transfer.
 * Reuses ZeroInstallMembershipOps for joining and CustomerClubOps digits;
 * this file adds only the missing auditable points/reward ledger.
 */
data class LoyaltyShop(val id: String, val nameFa: String, val tradeFa: String, val areaFa: String) {
    /** Public join QR payload: shop id only, never personal data or a secret. */
    val joinQrPayload: String get() = "baios://club/join?shop=$id"
}

data class LoyaltyCustomer(val id: String, val labelFa: String)

enum class LoyaltyEventType { EARN, REDEEM, REVOKE_TOKEN, JOIN, LEAVE }
enum class LoyaltyFailure {
    UNKNOWN_SHOP, UNKNOWN_CUSTOMER, NOT_MEMBER, DUPLICATE_REQUEST,
    INVALID_AMOUNT, INSUFFICIENT_POINTS, INVALID_TOKEN, EXPIRED_TOKEN,
    TOKEN_USED, TOKEN_REVOKED, CROSS_SHOP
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
    val tokens: List<RedemptionToken> = emptyList()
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
        LoyaltyShop("pilot-cafe", "کافه آزمایشی بوعلی", "کافه", "خیابان بوعلی"),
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

    fun join(state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long): LoyaltyResult {
        if (shop(shopId) == null) return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_SHOP)
        if (customer(customerId) == null) return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_CUSTOMER)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        if (state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val event = LoyaltyEvent("ev-$requestKey", shopId, customerId, LoyaltyEventType.JOIN, 0, requestKey, nowMs, "عضویت آزمایشی با QR")
        return LoyaltyResult(state.copy(members = state.members + (shopId to customerId), events = state.events + event))
    }

    fun leave(state: LoyaltyState, shopId: String, customerId: String, requestKey: String, nowMs: Long): LoyaltyResult {
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val event = LoyaltyEvent("ev-$requestKey", shopId, customerId, LoyaltyEventType.LEAVE, 0, requestKey, nowMs, "لغو عضویت آزمایشی")
        return LoyaltyResult(state.copy(members = state.members - (shopId to customerId), events = state.events + event))
    }

    /** Earn points for one trial purchase. Same requestKey never earns twice. */
    fun earn(
        state: LoyaltyState, shopId: String, customerId: String,
        purchaseToman: Long, requestKey: String, nowMs: Long
    ): LoyaltyResult {
        if (shop(shopId) == null) return LoyaltyResult(state, LoyaltyFailure.UNKNOWN_SHOP)
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (purchaseToman <= 0) return LoyaltyResult(state, LoyaltyFailure.INVALID_AMOUNT)
        if (duplicate(state, requestKey)) return LoyaltyResult(state, LoyaltyFailure.DUPLICATE_REQUEST)
        val points = (purchaseToman / 10_000).toInt().coerceIn(1, 1_000)
        val event = LoyaltyEvent(
            "ev-$requestKey", shopId, customerId, LoyaltyEventType.EARN, points, requestKey, nowMs,
            "خرید آزمایشی؛ ${CustomerClubOps.numberFa(points)} امتیاز"
        )
        return LoyaltyResult(state.copy(events = state.events + event))
    }

    /** Issue a short-lived single-use redemption token. Points move only on redeem. */
    fun issueToken(
        state: LoyaltyState, shopId: String, customerId: String,
        rewardFa: String, tokenValue: String, nowMs: Long
    ): LoyaltyResult {
        if (!state.isMember(shopId, customerId)) return LoyaltyResult(state, LoyaltyFailure.NOT_MEMBER)
        if (tokenValue.isBlank() || state.tokens.any { it.token == tokenValue }) {
            return LoyaltyResult(state, LoyaltyFailure.INVALID_TOKEN)
        }
        if (state.balance(shopId, customerId) < REWARD_COST_POINTS) {
            return LoyaltyResult(state, LoyaltyFailure.INSUFFICIENT_POINTS)
        }
        val token = RedemptionToken(
            tokenValue, shopId, customerId,
            CustomerClubOps.sanitize(rewardFa, 60).ifBlank { "پاداش آزمایشی" },
            REWARD_COST_POINTS, nowMs + TOKEN_TTL_MS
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
            ?: return LoyaltyResult(state, LoyaltyFailure.INVALID_TOKEN)
        if (token.shopId != shopId) return LoyaltyResult(state, LoyaltyFailure.CROSS_SHOP)
        if (token.revoked) return LoyaltyResult(state, LoyaltyFailure.TOKEN_REVOKED)
        if (token.used) return LoyaltyResult(state, LoyaltyFailure.TOKEN_USED)
        if (nowMs > token.expiresAtEpochMs) return LoyaltyResult(state, LoyaltyFailure.EXPIRED_TOKEN)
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
    }
}
