package ir.baios.toolbox.dwp

import kotlin.math.roundToLong

/** مرحله دوم DWP: فقط قرارداد آزمایشی نسخه ۱ و داده ساختگی عمومی.
 * بانک شناسنامه خصوصی هرگز در مخزن عمومی قرار نمی‌گیرد؛ فهرست عمومی
 * فقط کارت‌های تأییدشده برای نمایش عمومی را نشان می‌دهد.
 * موتور محاسباتی و Backend متعلق به دات است و اینجا بازسازی نمی‌شود؛
 * برآورد فرم فقط پیش‌نمایش محلی برای تأیید کاربر پیش از ارسال است. */

enum class DwpCooperationState { NOT_HIRED, PENDING_REVIEW, ACTIVE, SUSPENDED, ENDED }

data class DwpAccessGrant(
    val readCostInputs: Boolean = false,
    val saveDraft: Boolean = false,
    val shareResultWithOwner: Boolean = false
) {
    val anyGranted: Boolean get() = readCostInputs || saveDraft || shareResultWithOwner
}

data class DwpCooperation(
    val employeeId: String,
    val state: DwpCooperationState = DwpCooperationState.NOT_HIRED,
    val access: DwpAccessGrant = DwpAccessGrant(),
    val missionId: String? = null,
    val idempotencyKey: String? = null
) {
    fun requestHiring(ready: Boolean, access: DwpAccessGrant): DwpCooperation =
        if (!ready || !access.anyGranted) copy(state = DwpCooperationState.PENDING_REVIEW, access = access)
        else copy(state = DwpCooperationState.ACTIVE, access = access)

    fun suspend(): DwpCooperation =
        if (state == DwpCooperationState.ACTIVE) copy(state = DwpCooperationState.SUSPENDED) else this

    fun resume(): DwpCooperation =
        if (state == DwpCooperationState.SUSPENDED && access.anyGranted)
            copy(state = DwpCooperationState.ACTIVE) else this

    fun end(): DwpCooperation = copy(
        state = DwpCooperationState.ENDED, access = DwpAccessGrant(), missionId = null
    )
}

enum class DwpMissionState { DRAFT, READY, DISCONNECTED, RECOVERED, COMPLETED_MOCK, CANCELLED }

data class DwpMissionSession(
    val missionId: String,
    val idempotencyKey: String,
    val state: DwpMissionState = DwpMissionState.DRAFT,
    val productNameFa: String = "",
    val updatedAtEpochMs: Long = 0L
) {
    fun disconnect(): DwpMissionSession =
        if (state == DwpMissionState.READY) copy(state = DwpMissionState.DISCONNECTED) else this

    /** بازیابی همان مأموریت با همان کلید یکتایی؛ اجرای دوباره ساخته نمی‌شود. */
    fun recover(): DwpMissionSession =
        if (state == DwpMissionState.DISCONNECTED) copy(state = DwpMissionState.RECOVERED) else this
}

data class DwpIngredientRow(
    val nameFa: String = "",
    val quantity: Double = 0.0,
    val unitFa: String = "کیلوگرم",
    val unitPriceToman: Long = 0L
) {
    val lineCostToman: Long get() = (quantity.coerceAtLeast(0.0) * unitPriceToman.coerceAtLeast(0L)).roundToLong()
    val isComplete: Boolean get() = nameFa.isNotBlank() && quantity > 0.0 && unitPriceToman >= 0L
}

data class DwpCostForm(
    val productNameFa: String = "",
    val outputQuantity: Double = 0.0,
    val ingredients: List<DwpIngredientRow> = listOf(DwpIngredientRow()),
    val laborHours: Double = 0.0,
    val hourlyWageToman: Long = 0L,
    val packagingToman: Long = 0L,
    val energyToman: Long = 0L,
    val transportToman: Long = 0L,
    val wastePercent: Double = 0.0,
    val otherToman: Long = 0L,
    val salePricePerUnitToman: Long = 0L
) {
    val missingFa: List<String> get() = buildList {
        if (productNameFa.isBlank()) add("نام محصول")
        if (outputQuantity <= 0.0) add("تعداد تولید")
        if (ingredients.none { it.isComplete }) add("دست‌کم یک ماده اولیه کامل")
        if (salePricePerUnitToman <= 0L) add("قیمت فروش فرضی")
    }
    val isReadyForReview: Boolean get() = missingFa.isEmpty()

    /** پیش‌نمایش محلی برای تأیید کاربر؛ نتیجه رسمی از موتور دات می‌آید. */
    fun preview(): DwpCostPreview {
        val materials = ingredients.sumOf { it.lineCostToman }
        val labor = (laborHours.coerceAtLeast(0.0) * hourlyWageToman.coerceAtLeast(0L)).roundToLong()
        val overhead = packagingToman.coerceAtLeast(0L) + energyToman.coerceAtLeast(0L) +
            transportToman.coerceAtLeast(0L) + otherToman.coerceAtLeast(0L)
        val subtotal = materials + labor + overhead
        val waste = (subtotal * wastePercent.coerceIn(0.0, 100.0) / 100.0).roundToLong()
        val total = subtotal + waste
        val unit = if (outputQuantity > 0.0) (total / outputQuantity).roundToLong() else 0L
        val profit = salePricePerUnitToman - unit
        val margin = if (salePricePerUnitToman > 0L) profit * 100.0 / salePricePerUnitToman else 0.0
        val markup = if (unit > 0L) profit * 100.0 / unit else 0.0
        return DwpCostPreview(materials, labor, overhead, waste, total, unit,
            salePricePerUnitToman, profit, margin, markup, missingFa)
    }
}

data class DwpCostPreview(
    val materialsToman: Long, val laborToman: Long, val overheadToman: Long,
    val wasteToman: Long, val totalCostToman: Long, val unitCostToman: Long,
    val salePricePerUnitToman: Long, val profitPerUnitToman: Long,
    val marginPercent: Double, val markupPercent: Double, val missingFa: List<String>
) {
    val warningsFa: List<String> get() = buildList {
        if (missingFa.isNotEmpty()) add("داده ناقص است: " + missingFa.joinToString("، "))
        if (unitCostToman > 0L && salePricePerUnitToman in 1 until unitCostToman)
            add("قیمت فروش کمتر از بهای تمام‌شده است؛ زیان احتمالی.")
        add("این پیش‌نمایش محلی است؛ نتیجه رسمی پس از اتصال به موتور دات صادر می‌شود.")
    }
}

/** مسیرهای رسمی قرارداد دات نسخه ۱؛ تا تحویل سرویس واقعی فقط Mock.
 * منبع: baios-digital-workforce شاخه dev/dwp-contract-v1،
 * contracts/dwp/openapi.json نسخه 1.0.0، مسیر پایه /dwp/v1. */
object DwpApiV1 {
    const val CONTRACT_VERSION = "1.0.0"
    const val BASE_PATH = "/dwp/v1"
    const val HEALTH = "$BASE_PATH/health"
    const val EMPLOYEES = "$BASE_PATH/employees"
    fun employee(employeeId: String) = "$EMPLOYEES/$employeeId"
    const val SKILLS = "$BASE_PATH/skills"
    const val DISCOVERY = "$BASE_PATH/discovery"
    const val HIRES = "$BASE_PATH/hires"
    fun hire(hireId: String) = "$HIRES/$hireId"
    fun hireTransition(hireId: String) = "$HIRES/$hireId/transition"
    fun hirePermission(hireId: String) = "$HIRES/$hireId/permission"
    const val MISSIONS = "$BASE_PATH/missions"
    fun mission(missionId: String) = "$MISSIONS/$missionId"
    fun missionTransition(missionId: String) = "$MISSIONS/$missionId/transition"
    fun missionExecute(missionId: String) = "$MISSIONS/$missionId/execute"
    fun result(resultId: String) = "$BASE_PATH/results/$resultId"
    const val EVENTS = "$BASE_PATH/events"
    const val METRICS = "$BASE_PATH/metrics"
    const val TARIFFS = "$BASE_PATH/tariffs"

    /** متد رسمی هر مسیر در OpenAPI نسخه ۱؛ کلید، قالب مسیر بدون شناسه واقعی است. */
    val METHODS: Map<String, Set<String>> = mapOf(
        HEALTH to setOf("GET"),
        EMPLOYEES to setOf("GET"),
        "$EMPLOYEES/{employee_id}" to setOf("GET"),
        SKILLS to setOf("GET"),
        DISCOVERY to setOf("POST"),
        HIRES to setOf("GET", "POST"),
        "$HIRES/{hire_id}" to setOf("GET"),
        "$HIRES/{hire_id}/transition" to setOf("POST"),
        "$HIRES/{hire_id}/permission" to setOf("GET"),
        MISSIONS to setOf("GET", "POST"),
        "$MISSIONS/{mission_id}" to setOf("GET"),
        "$MISSIONS/{mission_id}/transition" to setOf("POST"),
        "$MISSIONS/{mission_id}/execute" to setOf("POST"),
        "$BASE_PATH/results/{result_id}" to setOf("GET"),
        EVENTS to setOf("GET"),
        METRICS to setOf("GET"),
        TARIFFS to setOf("GET")
    )

    /** فیلدهای الزامی بدنه درخواست طبق Schema رسمی قرارداد. */
    val REQUIRED_REQUEST_FIELDS: Map<String, List<String>> = mapOf(
        DISCOVERY to listOf("query", "channel", "requested_skill", "language", "business_scope", "max_results"),
        HIRES to listOf("employee_id", "employee_version", "employment_type", "allowed_skills",
            "allowed_actions", "allowed_data", "duration_seconds", "cost_limit",
            "execution_limit", "idempotency_key"),
        "$HIRES/{hire_id}/transition" to listOf("action", "expected_revision",
            "idempotency_key", "confirm", "duration_seconds"),
        MISSIONS to listOf("hire_id", "employee_id", "skill_id", "skill_version",
            "correlation_id", "idempotency_key", "input_reference", "expected_output",
            "priority", "ttl_seconds", "budget_limit", "permission_scope", "input"),
        "$MISSIONS/{mission_id}/transition" to listOf("action", "expected_revision",
            "idempotency_key", "confirm"),
        "$MISSIONS/{mission_id}/execute" to listOf("expected_revision", "idempotency_key")
    )
}

interface DwpTransport {
    val isMock: Boolean
    fun request(method: String, path: String, idempotencyKey: String?): DwpTransportResult
}

data class DwpTransportResult(val ok: Boolean, val mode: String, val messageFa: String)

/** Mock هم‌شکل قرارداد؛ هیچ درخواست شبکه‌ای ارسال نمی‌شود. */
class DwpMockTransport : DwpTransport {
    override val isMock: Boolean = true
    override fun request(method: String, path: String, idempotencyKey: String?): DwpTransportResult =
        DwpTransportResult(true, "contract_mock", "پاسخ آزمایشگاهی قرارداد نسخه ۱؛ اثر واقعی مجاز نیست.")
}
