package ir.baios.toolbox.businesssearch

import android.content.Context

/**
 * Local/demo admin registration for «جست‌وجوی کسب‌وکار محلی».
 * Entries stay only on this phone. Nothing is sent to a server or a shop.
 * An entry appears in customer search only after admin approval.
 */
data class AdminBusinessEntry(
    val id: String,
    val nameFa: String,
    val category: BusinessCategory,
    val neighborhoodId: String,
    val offerTitleFa: String,
    val discountPercent: Int,
    val isVip: Boolean,
    val photoLabelFa: String,
    val approved: Boolean,
    val isTestSample: Boolean = false
)

object AdminBusinessOps {
    /** Exactly three clearly-labelled test samples for rosa to try. */
    fun seedTestSamples(): List<AdminBusinessEntry> = listOf(
        AdminBusinessEntry(
            id = "admin-test-1",
            nameFa = "نمونه تستی ۱ — رستوران آزمایشی بایوس",
            category = BusinessCategory.FOOD,
            neighborhoodId = "bouali",
            offerTitleFa = "تخفیف تستی غذای روز",
            discountPercent = 10,
            isVip = true,
            photoLabelFa = "عکس تستی رستوران",
            approved = true,
            isTestSample = true
        ),
        AdminBusinessEntry(
            id = "admin-test-2",
            nameFa = "نمونه تستی ۲ — تعمیرگاه موبایل آزمایشی بایوس",
            category = BusinessCategory.REPAIRS,
            neighborhoodId = "saeidieh",
            offerTitleFa = "عیب‌یابی تستی",
            discountPercent = 15,
            isVip = false,
            photoLabelFa = "عکس تستی تعمیرگاه",
            approved = true,
            isTestSample = true
        ),
        AdminBusinessEntry(
            id = "admin-test-3",
            nameFa = "نمونه تستی ۳ — پوشاک آزمایشی بایوس",
            category = BusinessCategory.CLOTHING,
            neighborhoodId = "mahdieh",
            offerTitleFa = "پیشنهاد تستی فصل",
            discountPercent = 20,
            isVip = false,
            photoLabelFa = "عکس تستی پوشاک",
            approved = true,
            isTestSample = true
        )
    )

    /** محله بیرون از فهرست شهر همدان قرنطینه است و به محله اول نگاشت نمی‌شود. */
    fun isQuarantined(entry: AdminBusinessEntry): Boolean =
        HamedanDemoData.neighborhoodById(entry.neighborhoodId) == null

    fun quarantineReasonFa(entry: AdminBusinessEntry): String? =
        if (isQuarantined(entry)) {
            "قرنطینه: محله «${entry.neighborhoodId}» در شهر همدان شناخته‌شده نیست؛ در جست‌وجو نمایش داده نمی‌شود."
        } else {
            null
        }

    fun toLocalBusiness(entry: AdminBusinessEntry): LocalBusiness? {
        val neighborhood = HamedanDemoData.neighborhoodById(entry.neighborhoodId)
            ?: return null
        val label = if (entry.isTestSample) "تستی و نمایشی" else "ثبت ادمین روی همین گوشی"
        return LocalBusiness(
            id = entry.id,
            nameFa = entry.nameFa,
            category = entry.category,
            neighborhoodId = neighborhood.id,
            neighborhoodNameFa = neighborhood.nameFa,
            x = neighborhood.x,
            y = neighborhood.y,
            rating = 0.0,
            reviewCount = 0,
            openHour = -1,
            closeHour = -1,
            hoursLabelFa = "ساعت کاری ثبت نشده است",
            descriptionFa = "این کسب‌وکار را ادمین در همین گوشی ثبت و تأیید کرده است ($label). " +
                "نشانی، تلفن و ساعت کاری در فرم فعلی ثبت نشده و حدس زده نمی‌شود. هیچ داده‌ای به سرور یا مغازه ارسال نمی‌شود.",
            isVip = entry.isVip,
            offers = if (entry.discountPercent > 0) {
                listOf(
                    DemoOffer(
                        id = entry.id + "-offer",
                        titleFa = entry.offerTitleFa.ifBlank { "پیشنهاد نمایشی" },
                        discountPercent = entry.discountPercent.coerceIn(0, 90),
                        code = "DEMO-" + entry.id.uppercase(),
                        expiresFa = "اعتبار زمانی ثبت نشده است",
                        isDemo = entry.isTestSample,
                        validUntilEpochMs = null
                    )
                )
            } else {
                emptyList()
            },
            reviews = emptyList(),
            digitalCatalog = emptyList(),
            isDemo = entry.isTestSample,
            sourceLabelFa = "منبع: ثبت ادمین روی همین گوشی",
            verificationLabelFa = if (entry.isTestSample) "تستی" else "تأییدشده توسط ادمین",
            imageLabelFa = entry.photoLabelFa.ifBlank { null },
            sourceDateLabelFa = "تاریخ منبع ثبت نشده است",
            reviewDateLabelFa = "تاریخ بررسی ثبت نشده است"
        )
    }

    private fun clean(value: String): String =
        value.replace("\u001f", " ").replace("\u001e", " ").trim()

    fun encode(entries: List<AdminBusinessEntry>): String = entries.joinToString("\u001e") { e ->
        listOf(
            clean(e.id), clean(e.nameFa), e.category.name, clean(e.neighborhoodId),
            clean(e.offerTitleFa), e.discountPercent.toString(), e.isVip.toString(),
            clean(e.photoLabelFa), e.approved.toString(), e.isTestSample.toString()
        ).joinToString("\u001f")
    }

    fun decode(raw: String?): List<AdminBusinessEntry> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\u001e").mapNotNull { row ->
            val p = row.split("\u001f")
            if (p.size < 10) return@mapNotNull null
            val category = BusinessCategory.entries.firstOrNull { it.name == p[2] }
                ?: return@mapNotNull null
            AdminBusinessEntry(
                id = p[0], nameFa = p[1], category = category, neighborhoodId = p[3],
                offerTitleFa = p[4], discountPercent = p[5].toIntOrNull() ?: 0,
                isVip = p[6].toBoolean(), photoLabelFa = p[7],
                approved = p[8].toBoolean(), isTestSample = p[9].toBoolean()
            )
        }
    }
}

object AdminBusinessStore {
    private const val PREFS = "baios-admin-business-registration"
    private const val KEY_ENTRIES = "entries"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    /** First open seeds exactly the three test samples, already approved. */
    fun load(context: Context): List<AdminBusinessEntry> {
        val raw = prefs(context).getString(KEY_ENTRIES, null)
        if (raw == null) {
            val seed = AdminBusinessOps.seedTestSamples()
            save(context, seed)
            return seed
        }
        return AdminBusinessOps.decode(raw)
    }

    fun save(context: Context, entries: List<AdminBusinessEntry>) {
        prefs(context).edit().putString(KEY_ENTRIES, AdminBusinessOps.encode(entries)).apply()
    }

    fun add(context: Context, entry: AdminBusinessEntry): List<AdminBusinessEntry> {
        val next = load(context) + entry
        save(context, next)
        return next
    }

    fun setApproved(
        context: Context,
        id: String,
        approved: Boolean
    ): List<AdminBusinessEntry> {
        val next = load(context).map {
            if (it.id == id) it.copy(approved = approved) else it
        }
        save(context, next)
        return next
    }
}
