package ir.baios.toolbox.modules

/** Consent and interests at install (Dat template, unified 2026-12-24):
 *  the user may pick a neighbourhood and interests, both optional, and
 *  switch each section on or off separately; nothing is on by default.
 *  The profile stays on this phone. A shop never sees the neighbourhood,
 *  the interests, the switched-on sections or the user's DNA; it only
 *  ever receives one specific request the user explicitly confirmed.
 *  All names and offers here are fictional demo data. */
data class ConsentProfile(
    val area: String = "",
    val interests: Set<String> = emptySet(),
) {
    val isEmpty: Boolean get() = area.isEmpty() && interests.isEmpty()

    fun encode(): String =
        area + "\n" + ConsentCatalog.interests.filter { it in interests }
            .joinToString(",")

    companion object {
        fun decode(stored: String?): ConsentProfile {
            val lines = stored.orEmpty().lines()
            val area = lines.getOrNull(0)?.trim().orEmpty()
                .takeIf { it in ConsentCatalog.areas } ?: ""
            val interests = lines.getOrNull(1).orEmpty().split(",")
                .map { it.trim() }
                .filter { it in ConsentCatalog.interests }
                .toSet()
            return ConsentProfile(area, interests)
        }
    }
}

object ConsentCatalog {
    /** Fictional demo neighbourhoods; no exact location is ever taken. */
    val areas: List<String> = listOf("محله الف", "محله ب")

    val interests: List<String> = listOf(
        "خوراک و نان", "پوشاک", "خانه", "کتاب و فرهنگ", "خدمات محلی",
    )

    /** The four independent consent keys of the Dat template, mapped to
     *  the six board sections already on this page. */
    val fourKeys: List<String> =
        listOf("shop_discounts", "news", "auctions", "group_buying")
}

/** One demo offer with the tags the on-phone matching uses. */
data class DemoOffer(
    val id: String,
    val moduleId: String,
    val shopName: String,
    val area: String,
    val interest: String,
    val title: String,
    val text: String,
) {
    fun label(): String {
        val section = ModuleCatalog.byId(moduleId)?.title ?: moduleId
        return "«$section» — نمایشی: $title، $text ($shopName)"
    }
}

object DemoOffers {
    val all: List<DemoOffer> = listOf(
        DemoOffer(
            "D-101", "shop_discounts", "نان خوب (مغازه فرضی)",
            "محله الف", "خوراک و نان",
            "تخفیف نان تازه", "۱۰٪ تخفیف آزمایشی",
        ),
        DemoOffer(
            "N-201", "news", "نوشین (مغازه فرضی)",
            "محله ب", "خدمات محلی",
            "خبر خدمات جدید", "اطلاعیه آزمایشی",
        ),
        DemoOffer(
            "S-301", "auctions", "نوشین (مغازه فرضی)",
            "محله ب", "پوشاک",
            "حراج پوشاک", "حراج آزمایشی",
        ),
        DemoOffer(
            "G-401", "group_buying", "نان خوب (مغازه فرضی)",
            "محله الف", "خوراک و نان",
            "خرید گروهی نان", "پیشنهاد آزمایشی",
        ),
        DemoOffer(
            "Q-501", "need_announce", "مغازه فرضی محله",
            "محله الف", "خانه",
            "پاسخ اعلام نیاز", "پاسخ آزمایشی به نیاز اعلام‌شده",
        ),
        DemoOffer(
            "E-601", "education", "آموزش فرضی بایوس",
            "محله ب", "کتاب و فرهنگ",
            "آموزش کوتاه", "آموزش نمایشی کوتاه",
        ),
    )

    /** Matching happens on the phone: a switched-on section, and the
     *  chosen neighbourhood and interests when the user picked any. */
    fun matching(enabled: Set<String>, profile: ConsentProfile): List<DemoOffer> =
        all.filter { offer ->
            offer.moduleId in enabled &&
                (profile.area.isEmpty() || profile.area == offer.area) &&
                (profile.interests.isEmpty() || offer.interest in profile.interests)
        }
}

/** The only thing a shop may ever receive: one confirmed request. */
data class ShopRequest(val offerId: String, val shopName: String) {
    fun encode(): String = "$offerId|$shopName"

    /** Exactly what the shop sees; nothing about the user is in here. */
    fun shopPayload(): String =
        "شناسه پیشنهاد: $offerId | درخواست: مایل به دریافت جزئیات این پیشنهاد هستم."

    companion object {
        fun decode(stored: String?): ShopRequest? {
            val parts = stored.orEmpty().split("|", limit = 2)
            if (parts.size != 2 || parts[0].isBlank() || parts[1].isBlank()) return null
            if (DemoOffers.all.none { it.id == parts[0] }) return null
            return ShopRequest(parts[0], parts[1])
        }
    }
}

object ConsentText {
    /** Shown to the user verbatim: what a shop does not see. */
    val shopNeverSees: List<String> = listOf(
        "محله انتخابی تو",
        "علاقه‌مندی‌های تو",
        "بخش‌هایی که روشن کرده‌ای",
        "شماره تماس تو",
        "سابقه خرید تو",
        "DNA تو؛ نزد بایوس می‌ماند و به مغازه نمی‌رسد",
    )
}
