package ir.baios.toolbox.carpool

import android.content.Context

const val CARPOOL_DEMO_LABEL = "نمایشی"
const val CARPOOL_FILTER_ALL = "همه"

data class CarpoolRoute(
    val id: String,
    val title: String,
    val originGeneral: String,
    val destinationGeneral: String,
    val departureTime: String,
    val periodLabel: String,
    val totalSeats: Int,
    val takenSeats: Int,
    val note: String,
    val isDemo: Boolean = true
) {
    val availableSeats: Int get() = (totalSeats - takenSeats).coerceAtLeast(0)
    val isFull: Boolean get() = availableSeats <= 0
}

/**
 * 100% synthetic demo catalog for «همسفری محله».
 * Shows general origin/destination, time, and capacity only.
 * Zero exact addresses, zero phone numbers, zero payments, and zero data sent outside the device.
 */
object CarpoolDemoCatalog {
    val periods: List<String> = listOf("صبح", "ظهر", "عصر")

    val filterPeriods: List<String> = listOf(CARPOOL_FILTER_ALL) + periods

    val routes: List<CarpoolRoute> = listOf(
        CarpoolRoute(
            id = "cp-morning-metro",
            title = "مسیر صبحگاهی به ایستگاه مترو",
            originGeneral = "محدوده میدان نمونه شمالی (نمایشی)",
            destinationGeneral = "اطراف ایستگاه مترو مرکزی نمونه (نمایشی)",
            departureTime = "۰۷:۳۰ (نمایشی)",
            periodLabel = "صبح",
            totalSeats = 3,
            takenSeats = 1,
            note = "بدون نمایش نشانی دقیق یا شماره تماس؛ درخواست فقط روی گوشی ثبت می‌شود (نمایشی)."
        ),
        CarpoolRoute(
            id = "cp-morning-uni",
            title = "مسیر صبح به سمت دانشگاه نمونه",
            originGeneral = "بوستان شرقی نمونه (نمایشی)",
            destinationGeneral = "محدوده پردیس دانشگاهی نمونه (نمایشی)",
            departureTime = "۰۸:۱۵ (نمایشی)",
            periodLabel = "صبح",
            totalSeats = 3,
            takenSeats = 2,
            note = "بدون پرداخت یا ارسال اطلاعات شخصی؛ صرفاً جهت نمایش ظرفیت همسفری (نمایشی)."
        ),
        CarpoolRoute(
            id = "cp-noon-bazaar",
            title = "مسیر ظهر به بازارچه مرکزی",
            originGeneral = "میدان نمونه جنوبی (نمایشی)",
            destinationGeneral = "اطراف بازارچه مرکزی نمونه (نمایشی)",
            departureTime = "۱۲:۳۰ (نمایشی)",
            periodLabel = "ظهر",
            totalSeats = 2,
            takenSeats = 0,
            note = "مبدأ و مقصد کلی هستند؛ هیچ داده‌ای به بیرون ارسال نمی‌شود (نمایشی)."
        ),
        CarpoolRoute(
            id = "cp-evening-return",
            title = "برگشت عصر از مرکز شهر نمونه",
            originGeneral = "چهارراه مرکزی نمونه (نمایشی)",
            destinationGeneral = "ورودی محله نمونه شمالی (نمایشی)",
            departureTime = "۱۷:۴۵ (نمایشی)",
            periodLabel = "عصر",
            totalSeats = 3,
            takenSeats = 1,
            note = "ثبت درخواست فقط با تأیید لمسی و روی همین گوشی انجام می‌شود (نمایشی)."
        ),
        CarpoolRoute(
            id = "cp-evening-park",
            title = "مسیر عصرانه به مجموعه ورزشی",
            originGeneral = "بلوک غربی نمونه (نمایشی)",
            destinationGeneral = "مجموعه ورزشی نمونه محله (نمایشی)",
            departureTime = "۱۸:۳۰ (نمایشی)",
            periodLabel = "عصر",
            totalSeats = 2,
            takenSeats = 2,
            note = "ظرفیت نمایشی این مسیر تکمیل شده است؛ بدون شماره تماس یا نشانی دقیق (نمایشی)."
        )
    )

    fun routeById(id: String): CarpoolRoute? = routes.firstOrNull { it.id == id }
}

/** Pure local logic for filtering demo carpool routes and managing on-device requests. */
object CarpoolOps {
    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun filterRoutes(
        routes: List<CarpoolRoute>,
        selectedPeriod: String = CARPOOL_FILTER_ALL,
        requestedOnly: Boolean = false,
        requestedIds: Set<String> = emptySet()
    ): List<CarpoolRoute> = routes.filter { route ->
        val periodOk = selectedPeriod == CARPOOL_FILTER_ALL || route.periodLabel == selectedPeriod
        val reqOk = !requestedOnly || route.id in requestedIds
        periodOk && reqOk
    }

    fun requestRide(requestedIds: Set<String>, routeId: String): Pair<Set<String>, Boolean> {
        val route = CarpoolDemoCatalog.routeById(routeId) ?: return requestedIds to false
        if (route.isFull || routeId in requestedIds) return requestedIds to false
        return (requestedIds + routeId) to true
    }

    fun cancelRequest(requestedIds: Set<String>, routeId: String): Pair<Set<String>, Boolean> {
        if (routeId !in requestedIds) return requestedIds to false
        return (requestedIds - routeId) to true
    }

    fun remainingSeatsLabel(route: CarpoolRoute, isRequested: Boolean): String {
        val left = (route.availableSeats - if (isRequested) 1 else 0).coerceAtLeast(0)
        val totalFa = toPersianDigits(route.totalSeats.toString())
        return if (left == 0) {
            "تکمیل ظرفیت از $totalFa نفر ($CARPOOL_DEMO_LABEL)"
        } else {
            "${toPersianDigits(left.toString())} صندلی خالی از $totalFa نفر ($CARPOOL_DEMO_LABEL)"
        }
    }

    fun encodeIds(ids: Set<String>): String =
        ids.filter { it.isNotBlank() }.sorted().joinToString("|")

    fun decodeIds(raw: String?): Set<String> =
        raw.orEmpty().split('|').map { it.trim() }.filter { it.isNotBlank() }.toSet()
}

/** Local-only SharedPreferences storage. Never uploads carpool requests outside the device. */
object LocalCarpoolStore {
    private const val PREFS = "baios-neighborhood-carpool"
    private const val KEY_REQUESTED = "requested-route-ids"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun requestedIds(context: Context): Set<String> =
        CarpoolOps.decodeIds(prefs(context).getString(KEY_REQUESTED, null))
            .filter { CarpoolDemoCatalog.routeById(it) != null }
            .toSet()

    fun requestRide(context: Context, routeId: String): Boolean {
        val (updated, changed) = CarpoolOps.requestRide(requestedIds(context), routeId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, CarpoolOps.encodeIds(updated))
                .apply()
        }
        return changed
    }

    fun cancelRequest(context: Context, routeId: String): Boolean {
        val (updated, changed) = CarpoolOps.cancelRequest(requestedIds(context), routeId)
        if (changed) {
            prefs(context).edit()
                .putString(KEY_REQUESTED, CarpoolOps.encodeIds(updated))
                .apply()
        }
        return changed
    }
}
