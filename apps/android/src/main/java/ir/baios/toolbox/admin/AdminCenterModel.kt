package ir.baios.toolbox.admin

import android.content.Context

/**
 * مرحله اول «مرکز مدیریت بایوس» داخل همان اپ.
 *
 * تا وقتی احراز هویت و مجوز واقعی سمت سرور نداریم، این مرکز فقط
 * آزمایشگاهی است: داده ساختگی، بدون شبکه و بدون تغییر هیچ فهرست واقعی.
 * پنهان‌کردن دکمه امنیت نیست؛ عملیات واقعی عمداً fail-closed می‌ماند.
 */
enum class AdminReviewStatus(val labelFa: String) {
    PENDING("منتظر بررسی"),
    APPROVED("تأیید آزمایشگاهی"),
    QUARANTINED("قرنطینه"),
    HIDDEN("پنهان آزمایشگاهی")
}

data class AdminReviewFixture(
    val id: String,
    val nameFa: String,
    val categoryFa: String,
    val neighborhoodFa: String,
    val sourceFa: String,
    val sourceComplete: Boolean,
    val insideHamedan: Boolean,
    val status: AdminReviewStatus
)

data class AdminAuditEvent(
    val actionFa: String,
    val subjectFa: String,
    val epochMs: Long
)

object AdminCenterOps {
    fun fixtures(): List<AdminReviewFixture> = listOf(
        AdminReviewFixture(
            id = "lab-review-1",
            nameFa = "کافه نمونه بوعلی",
            categoryFa = "غذا و کافه",
            neighborhoodFa = "خیابان بوعلی",
            sourceFa = "منبع ساختگی کامل",
            sourceComplete = true,
            insideHamedan = true,
            status = AdminReviewStatus.PENDING
        ),
        AdminReviewFixture(
            id = "lab-review-2",
            nameFa = "پوشاک نمونه مهدیه",
            categoryFa = "پوشاک",
            neighborhoodFa = "مهدیه",
            sourceFa = "منبع ساختگی کامل",
            sourceComplete = true,
            insideHamedan = true,
            status = AdminReviewStatus.APPROVED
        ),
        AdminReviewFixture(
            id = "lab-review-3",
            nameFa = "نمونه بدون منبع کامل",
            categoryFa = "خدمات",
            neighborhoodFa = "سعیدیه",
            sourceFa = "منبع ناقص",
            sourceComplete = false,
            insideHamedan = true,
            status = AdminReviewStatus.PENDING
        ),
        AdminReviewFixture(
            id = "lab-review-4",
            nameFa = "نمونه بیرون محدوده",
            categoryFa = "سایر",
            neighborhoodFa = "بیرون شهر همدان",
            sourceFa = "منبع ساختگی",
            sourceComplete = true,
            insideHamedan = false,
            status = AdminReviewStatus.QUARANTINED
        )
    )

    fun canApprove(item: AdminReviewFixture): Boolean =
        item.sourceComplete && item.insideHamedan

    fun approveReasonFa(item: AdminReviewFixture): String = when {
        !item.insideHamedan -> "بیرون شهر همدان است؛ تأیید ممکن نیست."
        !item.sourceComplete -> "منبع کامل نیست؛ تأیید ممکن نیست."
        else -> "منبع کامل و داخل همدان است."
    }

    fun transition(
        items: List<AdminReviewFixture>,
        id: String,
        status: AdminReviewStatus
    ): List<AdminReviewFixture> = items.map { item ->
        if (item.id != id) {
            item
        } else if (status == AdminReviewStatus.APPROVED && !canApprove(item)) {
            item
        } else {
            item.copy(status = status)
        }
    }

    fun count(items: List<AdminReviewFixture>, status: AdminReviewStatus): Int =
        items.count { it.status == status }

    fun encodeAudit(events: List<AdminAuditEvent>): String =
        events.joinToString("\u001e") { event ->
            listOf(
                event.actionFa.replace("\u001f", " ").replace("\u001e", " "),
                event.subjectFa.replace("\u001f", " ").replace("\u001e", " "),
                event.epochMs.toString()
            ).joinToString("\u001f")
        }

    fun decodeAudit(raw: String?): List<AdminAuditEvent> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split("\u001e").mapNotNull { row ->
            val parts = row.split("\u001f")
            if (parts.size < 3) return@mapNotNull null
            AdminAuditEvent(parts[0], parts[1], parts[2].toLongOrNull() ?: 0L)
        }
    }
}

object AdminAuditStore {
    private const val PREFS = "baios-admin-center-lab"
    private const val KEY_AUDIT = "audit-events"
    private const val MAX_EVENTS = 100

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<AdminAuditEvent> =
        AdminCenterOps.decodeAudit(prefs(context).getString(KEY_AUDIT, null))

    fun append(context: Context, event: AdminAuditEvent): List<AdminAuditEvent> {
        val next = (listOf(event) + load(context)).take(MAX_EVENTS)
        prefs(context).edit()
            .putString(KEY_AUDIT, AdminCenterOps.encodeAudit(next))
            .apply()
        return next
    }
}
