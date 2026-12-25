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
    val originalPrice: String = "",
    val finalPrice: String = "",
    val deadline: String = "",
    val capacity: String = "",
    val conditions: String = "",
    val isAd: Boolean = false,
) {
    /** «چرا این را می‌بینم؟» answered plainly, on the phone. */
    fun reasonShown(profile: ConsentProfile): String {
        val section = ModuleCatalog.byId(moduleId)?.title ?: moduleId
        val parts = mutableListOf("بخش «$section» را خودت روشن کرده‌ای")
        if (profile.area.isNotEmpty()) parts += "محله انتخابی‌ات $area است"
        if (interest in profile.interests) {
            parts += "به «$interest» علاقه نشان داده‌ای"
        }
        return parts.joinToString("؛ ") + "."
    }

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
            "۱۰۰٬۰۰۰ تومان", "۹۰٬۰۰۰ تومان", "تا پایان امروز (نمایشی)",
            "ظرفیت نمایشی: ۲۰ نفر", "شرایط نمایشی: فقط خرید حضوری", true,
        ),
        DemoOffer(
            "N-201", "news", "نوشین (مغازه فرضی)",
            "محله ب", "خدمات محلی",
            "خبر خدمات جدید", "اطلاعیه آزمایشی",
            "", "", "بدون مهلت خرید", "", "فقط اطلاع‌رسانی نمایشی", false,
        ),
        DemoOffer(
            "S-301", "auctions", "نوشین (مغازه فرضی)",
            "محله ب", "پوشاک",
            "حراج پوشاک", "حراج آزمایشی",
            "۵۰۰٬۰۰۰ تومان", "۳۵۰٬۰۰۰ تومان", "تا سه روز دیگر (نمایشی)",
            "ظرفیت نمایشی: تا پایان موجودی نمونه", "شرایط نمایشی: کالای منتخب", true,
        ),
        DemoOffer(
            "G-401", "group_buying", "نان خوب (مغازه فرضی)",
            "محله الف", "خوراک و نان",
            "خرید گروهی نان", "پیشنهاد آزمایشی",
            "۱۰۰٬۰۰۰ تومان", "۸۰٬۰۰۰ تومان", "تا فردا شب (نمایشی)",
            "ظرفیت نمایشی: ۳۰ نفر", "شرایط نمایشی: رسیدن به حد نصاب نمونه", true,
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


/** Save / reject / see-less choices on offer cards, kept on the phone.
 *  Rejecting is undoable; «کمتر ببینم» hides that section's cards until
 *  the user cancels it. None of this ever reaches a shop. */
data class OfferActions(
    val saved: Set<String> = emptySet(),
    val rejected: List<String> = emptyList(),
    val seeLessModules: Set<String> = emptySet(),
) {
    fun encode(): String = listOf(
        saved.joinToString(","),
        rejected.joinToString(","),
        seeLessModules.joinToString(","),
    ).joinToString("\n")

    fun toggledSaved(offerId: String): OfferActions =
        copy(saved = if (offerId in saved) saved - offerId else saved + offerId)

    fun rejectedOffer(offerId: String): OfferActions =
        copy(rejected = listOf(offerId) + rejected.filter { it != offerId })

    fun undoReject(): OfferActions =
        if (rejected.isEmpty()) this else copy(rejected = rejected.drop(1))

    fun seeLess(moduleId: String): OfferActions =
        copy(seeLessModules = seeLessModules + moduleId)

    fun cancelSeeLess(): OfferActions = copy(seeLessModules = emptySet())

    /** Cards the user still sees after their own choices. */
    fun visible(offers: List<DemoOffer>): List<DemoOffer> = offers.filter {
        it.id !in rejected && it.moduleId !in seeLessModules
    }

    companion object {
        fun decode(stored: String?): OfferActions {
            val lines = stored.orEmpty().lines()
            fun ids(index: Int): List<String> =
                lines.getOrNull(index).orEmpty().split(",")
                    .map { it.trim() }.filter { it.isNotEmpty() }
            val known = DemoOffers.all.map { it.id }.toSet()
            return OfferActions(
                saved = ids(0).filter { it in known }.toSet(),
                rejected = ids(1).filter { it in known },
                seeLessModules = ids(2)
                    .filter { ModuleCatalog.byId(it) != null }.toSet(),
            )
        }
    }
}

/** Message and silence rule (Dat proposal, demo only): the numbers are
 *  a proposal and need the owner's approval before any pilot. Shown in
 *  the app as a clearly labelled demo rule; no real message is sent.
 *  More money never bypasses the cap. */
object MessageSilenceRule {
    const val MAX_PER_DAY = 2
    const val MAX_PER_WEEK = 5
    const val QUIET_FROM_HOUR = 21
    const val QUIET_TO_HOUR = 9
    const val REJECTS_TO_REDUCE = 3
    const val REDUCED_PER_WEEK = 1

    fun isQuietHour(hour: Int): Boolean =
        hour >= QUIET_FROM_HOUR || hour < QUIET_TO_HOUR

    /** Weekly cap for one offer type after repeated different rejects. */
    fun weeklyCapForType(distinctRejects: Int): Int =
        if (distinctRejects >= REJECTS_TO_REDUCE) REDUCED_PER_WEEK
        else MAX_PER_WEEK

    fun maySend(
        hour: Int,
        sentLast24h: Int,
        sentLast7d: Int,
        sentTypeLast7d: Int,
        distinctRejectsOfType: Int,
        allOff: Boolean,
    ): Boolean {
        if (allOff) return false
        if (isQuietHour(hour)) return false
        if (sentLast24h >= MAX_PER_DAY) return false
        if (sentLast7d >= MAX_PER_WEEK) return false
        if (sentTypeLast7d >= weeklyCapForType(distinctRejectsOfType)) {
            return false
        }
        return true
    }

    val demoLines: List<String> = listOf(
        "حداکثر ۲ پیام در ۲۴ ساعت و ۵ پیام در ۷ روز، مجموع همه مغازه‌ها",
        "سکوت شبانه از ساعت ۲۱ تا ۹ صبح؛ در این ساعت‌ها پیامی نمی‌آید",
        "سه رد متفاوت از یک نوع پیشنهاد، سقف همان نوع را به یک پیام در هفته کم می‌کند",
        "خاموشی همه پیام‌ها با یک لمس و ثبت در دفتر اعتماد",
        "پول بیشتر مغازه سقف پیام را دور نمی‌زند",
    )
}
