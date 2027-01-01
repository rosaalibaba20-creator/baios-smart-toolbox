package ir.baios.toolbox.privacy

import android.content.Context
import ir.baios.toolbox.modules.MessageSilenceRule

const val PRIVACY_DEMO_LABEL = "نمایشی"

data class DemoMessage(
    val id: String,
    val title: String,
    val body: String,
    val categoryId: String,
    val categoryLabel: String,
    val shopId: String,
    val shopName: String,
    val reasonInterest: String,
    val reasonShop: String,
    val isDemo: Boolean = true
)

data class SilenceControlsState(
    val quietFromHour: Int = MessageSilenceRule.QUIET_FROM_HOUR,
    val quietToHour: Int = MessageSilenceRule.QUIET_TO_HOUR,
    val dailyCap: Int = MessageSilenceRule.MAX_PER_DAY,
    val mutedCategoryIds: Set<String> = emptySet(),
    val unfollowedShopIds: Set<String> = emptySet(),
    val hiddenMessageIds: Set<String> = emptySet()
)

/**
 * 100% synthetic demo messages for "این پیام چرا رسید؟".
 * Reuses [MessageSilenceRule] defaults from modules/ConsentProfile.kt without duplicating them.
 * Zero real merchants, zero network calls, zero data sent off the device.
 */
object WhyMessageDemoCatalog {
    val quietStartOptions: List<Int> = listOf(20, 21, 22, 23)
    val quietEndOptions: List<Int> = listOf(7, 8, 9, 10)
    val dailyCapOptions: List<Int> = listOf(0, 1, 2, 3, 5)

    val messages: List<DemoMessage> = listOf(
        DemoMessage(
            id = "msg-bakery-morning",
            title = "۱۰٪ تخفیف نمایشی سبد صبحانه",
            body = "پیشنهاد نمونه صبحگاهی برای بررسی تنظیمات سکوت و دلیل نمایش.",
            categoryId = "cat-bakery",
            categoryLabel = "نان و خواربار",
            shopId = "shop-bakery",
            shopName = "نانوایی نمونه آفتاب",
            reasonInterest = "علاقه نمایشی شما به دسته «نان و خواربار»",
            reasonShop = "مغازه دنبال‌شده نمایشی: نانوایی نمونه آفتاب"
        ),
        DemoMessage(
            id = "msg-cafe-evening",
            title = "۲۰٪ تخفیف نمایشی سفارش دوم",
            body = "یک پیام نمونه برای آزمایش خاموش کردن دسته یا لغو دنبال کردن مغازه.",
            categoryId = "cat-cafe",
            categoryLabel = "کافه و نوشیدنی",
            shopId = "shop-cafe",
            shopName = "کافه نمونه سرو",
            reasonInterest = "علاقه نمایشی شما به دسته «کافه و نوشیدنی»",
            reasonShop = "مغازه دنبال‌شده نمایشی: کافه نمونه سرو"
        ),
        DemoMessage(
            id = "msg-books-weekend",
            title = "۱۲٪ تخفیف نمایشی کتاب‌های منتخب",
            body = "نمونه آزمایشی برای دکمه «دیگر این را نشان نده» فقط روی گوشی.",
            categoryId = "cat-books",
            categoryLabel = "کتاب و لوازم‌التحریر",
            shopId = "shop-books",
            shopName = "کتاب‌فروشی نمونه برگ",
            reasonInterest = "علاقه نمایشی شما به دسته «کتاب و لوازم‌التحریر»",
            reasonShop = "مغازه دنبال‌شده نمایشی: کتاب‌فروشی نمونه برگ"
        ),
        DemoMessage(
            id = "msg-market-dairy",
            title = "۱۵٪ تخفیف نمایشی لبنیات محله",
            body = "پیام ساختگی دیگر تا اثر سقف روزانه و خاموشی دسته فوراً دیده شود.",
            categoryId = "cat-bakery",
            categoryLabel = "نان و خواربار",
            shopId = "shop-market",
            shopName = "سوپرمارکت نمونه سبز",
            reasonInterest = "علاقه نمایشی شما به دسته «نان و خواربار»",
            reasonShop = "مغازه دنبال‌شده نمایشی: سوپرمارکت نمونه سبز"
        )
    )

    fun messageById(id: String): DemoMessage? = messages.firstOrNull { it.id == id }
    fun sharedSilenceRuleLines(): List<String> = MessageSilenceRule.demoLines
}

/** Pure local state transitions for "این پیام چرا رسید؟" and quiet-hours controls. */
object WhyMessageOps {
    fun isInQuietHours(hour: Int, fromHour: Int, toHour: Int): Boolean {
        val h = ((hour % 24) + 24) % 24
        if (fromHour == MessageSilenceRule.QUIET_FROM_HOUR && toHour == MessageSilenceRule.QUIET_TO_HOUR) {
            return MessageSilenceRule.isQuietHour(h)
        }
        return if (fromHour < toHour) {
            h in fromHour until toHour
        } else {
            h >= fromHour || h < toHour
        }
    }

    fun visibleMessages(
        all: List<DemoMessage>,
        state: SilenceControlsState
    ): List<DemoMessage> = all.filter { msg ->
        msg.id !in state.hiddenMessageIds &&
            msg.categoryId !in state.mutedCategoryIds &&
            msg.shopId !in state.unfollowedShopIds
    }

    fun muteCategory(state: SilenceControlsState, categoryId: String): SilenceControlsState =
        state.copy(mutedCategoryIds = state.mutedCategoryIds + categoryId)

    fun unmuteCategory(state: SilenceControlsState, categoryId: String): SilenceControlsState =
        state.copy(mutedCategoryIds = state.mutedCategoryIds - categoryId)

    fun unfollowShop(state: SilenceControlsState, shopId: String): SilenceControlsState =
        state.copy(unfollowedShopIds = state.unfollowedShopIds + shopId)

    fun refollowShop(state: SilenceControlsState, shopId: String): SilenceControlsState =
        state.copy(unfollowedShopIds = state.unfollowedShopIds - shopId)

    fun hideMessage(state: SilenceControlsState, messageId: String): SilenceControlsState =
        state.copy(hiddenMessageIds = state.hiddenMessageIds + messageId)

    fun unhideMessage(state: SilenceControlsState, messageId: String): SilenceControlsState =
        state.copy(hiddenMessageIds = state.hiddenMessageIds - messageId)

    fun setQuietHours(state: SilenceControlsState, fromHour: Int, toHour: Int): SilenceControlsState =
        state.copy(
            quietFromHour = fromHour.coerceIn(0, 23),
            quietToHour = toHour.coerceIn(0, 23)
        )

    fun setDailyCap(state: SilenceControlsState, cap: Int): SilenceControlsState =
        state.copy(dailyCap = cap.coerceIn(0, 10))

    fun encodeSet(values: Set<String>): String =
        values.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeSet(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences store. Never uploads choices to any shop or server. */
object LocalSilenceControlsStore {
    private const val PREFS = "baios-why-message"
    private const val KEY_QUIET_FROM = "quiet-from"
    private const val KEY_QUIET_TO = "quiet-to"
    private const val KEY_DAILY_CAP = "daily-cap"
    private const val KEY_MUTED_CATS = "muted-categories"
    private const val KEY_UNFOLLOWED_SHOPS = "unfollowed-shops"
    private const val KEY_HIDDEN_MSGS = "hidden-messages"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): SilenceControlsState {
        val p = prefs(context)
        return SilenceControlsState(
            quietFromHour = p.getInt(KEY_QUIET_FROM, MessageSilenceRule.QUIET_FROM_HOUR),
            quietToHour = p.getInt(KEY_QUIET_TO, MessageSilenceRule.QUIET_TO_HOUR),
            dailyCap = p.getInt(KEY_DAILY_CAP, MessageSilenceRule.MAX_PER_DAY),
            mutedCategoryIds = WhyMessageOps.decodeSet(p.getString(KEY_MUTED_CATS, null)),
            unfollowedShopIds = WhyMessageOps.decodeSet(p.getString(KEY_UNFOLLOWED_SHOPS, null)),
            hiddenMessageIds = WhyMessageOps.decodeSet(p.getString(KEY_HIDDEN_MSGS, null))
        )
    }

    fun save(context: Context, state: SilenceControlsState) {
        prefs(context).edit()
            .putInt(KEY_QUIET_FROM, state.quietFromHour)
            .putInt(KEY_QUIET_TO, state.quietToHour)
            .putInt(KEY_DAILY_CAP, state.dailyCap)
            .putString(KEY_MUTED_CATS, WhyMessageOps.encodeSet(state.mutedCategoryIds))
            .putString(KEY_UNFOLLOWED_SHOPS, WhyMessageOps.encodeSet(state.unfollowedShopIds))
            .putString(KEY_HIDDEN_MSGS, WhyMessageOps.encodeSet(state.hiddenMessageIds))
            .apply()
    }

    fun reset(context: Context): SilenceControlsState {
        prefs(context).edit().clear().apply()
        return SilenceControlsState()
    }
}
