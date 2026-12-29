package ir.baios.toolbox.onboarding

import android.content.Context

/** One short step inside the local «آموزش شروع کار» tour. */
data class OnboardingStep(
    val id: String,
    val stepNumberFa: String,
    val emoji: String,
    val titleFa: String,
    val summaryFa: String,
    val detailFa: String
)

enum class OnboardingStatus(val id: String, val labelFa: String) {
    NOT_STARTED("not_started", "شروع‌نشده"),
    SKIPPED("skipped", "ردشده"),
    COMPLETED("completed", "تکمیل‌شده");

    companion object {
        fun fromId(id: String?): OnboardingStatus =
            entries.firstOrNull { it.id == id } ?: NOT_STARTED
    }
}

data class OnboardingState(
    val status: OnboardingStatus = OnboardingStatus.NOT_STARTED,
    val lastStepIndex: Int = 0
)

/**
 * Pure state and step definitions for the local onboarding tour.
 * Covers the five main tabs: خانه، دستیار، برنامه، جعبه ابزار، بایوس.
 * No network, messaging, calls, payments, or shop connections.
 */
object OnboardingOps {
    val steps: List<OnboardingStep> = listOf(
        OnboardingStep(
            id = "home",
            stepNumberFa = "۱ از ۵",
            emoji = "🏠",
            titleFa = "صفحه خانه",
            summaryFa = "نقطه شروع روز تو با ابزارهای سریع و «دنیای زندگی من».",
            detailFa = "از خانه می‌توانی «امروزم را بچین» را باز کنی، یادداشت بنویسی و در صورت نیاز فضای جداگانه کسب‌وکار را فعال کنی. داده شخصی و کسب‌وکار همیشه جدا می‌مانند."
        ),
        OnboardingStep(
            id = "assistant",
            stepNumberFa = "۲ از ۵",
            emoji = "🎙️",
            titleFa = "دستیار صوتی (نوا)",
            summaryFa = "انجام کارهای روزمره با صدای فارسی روی همین گوشی.",
            detailFa = "کارهای ساده بلافاصله انجام می‌شوند، کارهای حساس فقط با پیش‌نمایش و تأیید لمسی باز می‌شوند و فرمان‌های خطرناک مثل پرداخت یا رمزها همیشه مسدودند."
        ),
        OnboardingStep(
            id = "schedule",
            stepNumberFa = "۳ از ۵",
            emoji = "📅",
            titleFa = "صفحه برنامه و یادآوری‌ها",
            summaryFa = "تقویم شمسی و یادآورهای واقعی روی گوشی.",
            detailFa = "یادآوری‌های شخصی و کسب‌وکار در حافظه جداگانه نگهداری می‌شوند و بدون اتصال به سرور کار می‌کنند."
        ),
        OnboardingStep(
            id = "toolbox",
            stepNumberFa = "۴ از ۵",
            emoji = "🧰",
            titleFa = "جعبه ابزار هوشمند",
            summaryFa = "مجموعه ابزارهای کاربردی روزمره، متن، محاسبه، عکس و سند.",
            detailFa = "همه ابزارها با جستجوی فارسی روی گوشی در دسترس هستند و هیچ فایلی از گوشی به سرور ارسال نمی‌شود."
        ),
        OnboardingStep(
            id = "baios",
            stepNumberFa = "۵ از ۵",
            emoji = "🧩",
            titleFa = "بایوس و قابلیت‌های آتی",
            summaryFa = "قابلیت‌های نهایی در «بایوس» و قابلیت‌های در راه در آیکون ششم «قابلیت‌های آتی».",
            detailFa = "هیچ قابلیتی از برنامه حذف نشده است. هر قابلیت پس از نهایی‌شدن و تصویب به صفحه بایوس منتقل و از «قابلیت‌های آتی» حذف می‌شود."
        )
    )

    val lastIndex: Int get() = (steps.size - 1).coerceAtLeast(0)

    fun stepAt(index: Int): OnboardingStep =
        steps[index.coerceIn(0, lastIndex)]

    fun next(state: OnboardingState): OnboardingState {
        val current = state.lastStepIndex.coerceIn(0, lastIndex)
        return if (current >= lastIndex) {
            state.copy(status = OnboardingStatus.COMPLETED, lastStepIndex = lastIndex)
        } else {
            state.copy(lastStepIndex = current + 1)
        }
    }

    fun previous(state: OnboardingState): OnboardingState =
        state.copy(lastStepIndex = (state.lastStepIndex - 1).coerceIn(0, lastIndex))

    fun goTo(state: OnboardingState, index: Int): OnboardingState =
        state.copy(lastStepIndex = index.coerceIn(0, lastIndex))

    fun skip(state: OnboardingState): OnboardingState =
        state.copy(status = OnboardingStatus.SKIPPED, lastStepIndex = state.lastStepIndex.coerceIn(0, lastIndex))

    fun complete(state: OnboardingState): OnboardingState =
        state.copy(status = OnboardingStatus.COMPLETED, lastStepIndex = lastIndex)

    fun restart(): OnboardingState =
        OnboardingState(status = OnboardingStatus.NOT_STARTED, lastStepIndex = 0)

    fun encode(state: OnboardingState): String =
        "v1|${state.status.id}|${state.lastStepIndex.coerceIn(0, lastIndex)}"

    fun decode(raw: String?): OnboardingState {
        val parts = raw?.trim()?.split('|') ?: return OnboardingState()
        if (parts.size != 3 || parts[0] != "v1") return OnboardingState()
        val status = OnboardingStatus.fromId(parts[1])
        val index = parts[2].toIntOrNull()?.coerceIn(0, lastIndex) ?: 0
        return OnboardingState(status = status, lastStepIndex = index)
    }
}

/** Local on-device storage for onboarding tour progress; never leaves the phone. */
object OnboardingStore {
    private const val PREFS = "baios-onboarding-tour"
    private const val KEY = "state"

    fun load(context: Context): OnboardingState =
        OnboardingOps.decode(
            context.applicationContext
                .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                .getString(KEY, null)
        )

    fun save(context: Context, state: OnboardingState) {
        context.applicationContext
            .getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY, OnboardingOps.encode(state))
            .apply()
    }
}
