package ir.baios.toolbox.nava

/** UI-only destinations. A menu item is a shortcut to an existing route,
 * never a new primary destination or a grant of business-room access. */
internal data class AuroraMenuItem(
    val id: String, val title: String, val icon: String, val section: String,
    val words: String = ""
)

internal fun auroraMenuItems(businessActivated: Boolean): List<AuroraMenuItem> = buildList {
    add(AuroraMenuItem("home", "خانه", "home", "اصلی", "صفحه اصلی"))
    add(AuroraMenuItem("voice", "دستیار هوشمند", "voice", "اصلی", "فرمان صوتی میکروفون نوا"))
    add(AuroraMenuItem("neighborhood", "محله من", "pin", "اصلی", "مغازه فروشگاه نزدیک"))
    add(AuroraMenuItem("wallet", "کیف من", "wallet", "اصلی", "عضویت پیشنهاد ذخیره"))
    add(AuroraMenuItem("tools", "جعبه ابزار", "grid", "اصلی", "۲۰۰ ابزار محاسبه سند عکس"))
    add(AuroraMenuItem("orbit", "منظومه زندگی", "orbit", "میانبرهای تو", "ده حوزه کاشی"))
    add(AuroraMenuItem("reminders", "یادآور شمسی", "clock", "میانبرهای تو", "یادآوری"))
    add(AuroraMenuItem("calendar", "تقویم شمسی", "calendar", "میانبرهای تو", "تاریخ برنامه"))
    add(AuroraMenuItem("memory", "حافظه دوم", "memory", "میانبرهای تو", "یادداشت"))
    add(AuroraMenuItem("cafe", "منوی سه‌بعدی کافه", "grid", "میانبرهای تو", "کافه منو سه بعدی میز سفارش"))
    if (businessActivated) {
        add(AuroraMenuItem("life", "زندگی هوشمند", "home", "فضاها"))
        add(AuroraMenuItem("business", "کسب‌وکار هوشمند", "brief", "فضاها"))
    }
}
internal fun auroraNormalize(s: String): String = s.lowercase()
    .replace('ي','ی').replace('ك','ک').replace('ى','ی')
    .replace('\u200c',' ').replace(Regex("\\s+"), " ").trim()
internal fun auroraFilter(items: List<AuroraMenuItem>, query: String): List<AuroraMenuItem> {
    val tokens = auroraNormalize(query).split(" ").filter { it.isNotEmpty() }
    return items.filter { item ->
        val haystack = auroraNormalize(item.title + " " + item.words)
        tokens.all { haystack.contains(it) }
    }
}
