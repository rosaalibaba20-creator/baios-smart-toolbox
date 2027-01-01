package ir.baios.toolbox.dwp

/**
 * کلاینت قرارداد DWP نسخه ۱ در حالت آزمایشگاهی.
 * فقط داده ساختگی بسته مستقل قرارداد؛ هیچ اتصال واقعی، هزینه،
 * استخدام عملیاتی یا داده خصوصی در این لایه وجود ندارد.
 * پاسخ‌ها همیشه mode=contract_mock و effect_authorized=false هستند.
 */
data class DwpEmployee(
    val id: String,
    val nameFa: String,
    val titleFa: String,
    val skillFa: String,
    val ready: Boolean,
    val sampleRequestFa: String
)

data class DwpCostResult(
    val unitCostToman: Long,
    val totalCostToman: Long,
    val profitPerUnitToman: Long,
    val marginPercent: Double,
    val assumptionsFa: List<String>
)

interface DwpClient {
    val mode: String
    val effectAuthorized: Boolean
    fun employees(): List<DwpEmployee>
    fun discover(queryFa: String): List<DwpEmployee>
    fun costReference(): DwpCostResult
}

/** پیاده‌سازی Mock داخل برنامه؛ هم‌شکل قرارداد مستقل DWP V1. */
class DwpMockClient : DwpClient {
    override val mode: String = "contract_mock"
    override val effectAuthorized: Boolean = false

    private val catalog = listOf(
        DwpEmployee(
            id = "spec-20261219-03",
            nameFa = "الهام بهایاب",
            titleFa = "متخصص محاسبه هزینه تولید",
            skillFa = "محاسبه بهای تمام‌شده هر واحد",
            ready = true,
            sampleRequestFa = "بهای تولید شیرینی من را حساب کن"
        ),
        DwpEmployee(
            id = "mock-employee-02",
            nameFa = "کارمند نمونه دوم",
            titleFa = "شناسنامه ساختگی آزمایشگاهی",
            skillFa = "در حال آماده‌سازی",
            ready = false,
            sampleRequestFa = "نمونه درخواست ساختگی"
        )
    )

    override fun employees(): List<DwpEmployee> = catalog

    override fun discover(queryFa: String): List<DwpEmployee> {
        val q = queryFa.trim()
        if (q.isEmpty()) return catalog.filter { it.ready }
        return catalog.filter {
            it.ready && (q.contains("بها") || q.contains("هزینه") || q.contains("شیرینی") ||
                it.nameFa in q || it.skillFa in q)
        }
    }

    /** پاسخ ثابت نمونه قرارداد برای ورودی مرجع؛ محاسبه واقعی نیست. */
    override fun costReference(): DwpCostResult = DwpCostResult(
        unitCostToman = 80_000,
        totalCostToman = 800_000,
        profitPerUnitToman = 20_000,
        marginPercent = 20.0,
        assumptionsFa = listOf(
            "این پاسخ ثابت Mock است؛ برای ورودی مرجع فقط.",
            "مقادیر ساختگی به تومان هستند."
        )
    )
}
