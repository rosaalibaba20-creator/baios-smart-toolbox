package ir.baios.toolbox.dwp

import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * مرحله چهارم DWP: جریان واقعی آزمایشگاهی نوا به Backend B2 دات.
 *
 * فقط نسخه Debug و محیط آزمایشگاهی مجاز (loopback شبیه‌ساز با adb reverse
 * یا نشانی خصوصی)؛ داده مصنوعی، نقش‌های آزمایشی ساختگی، بدون راز واقعی.
 * مسیر Mock برای آزمون مستقل حفظ شده و هنگام شکست اتصال واقعی هرگز
 * به Mock برگشته نمی‌شود؛ خطا صادقانه گزارش می‌شود.
 * شناسه یکتای هر درخواست داخل JSON است (idempotency_key و correlation_id)
 * و نسخه قرارداد در هر envelope کنترل می‌شود.
 */
object DwpLabActors {
    // نقش‌های آزمایشی بسته B2؛ رمز واقعی نیستند و فقط در Debug آزمایشگاهی‌اند.
    const val OWNER = "mock-a-owner"
    const val REVIEWER = "mock-a-reviewer"
    const val WORKER = "mock-a-worker"
}

data class DwpLabOutcome(
    val ok: Boolean,
    val messageFa: String,
    val hireId: String? = null,
    val missionId: String? = null,
    val resultId: String? = null,
    val correlationId: String? = null,
    val executionReceipt: String? = null,
    val inputDigest: String? = null,
    val outputDigest: String? = null,
    val unitCost: String? = null,
    val totalCost: String? = null,
    val profitPerUnit: String? = null,
    val marginPercent: String? = null,
    val hireTerminated: Boolean = false,
    val permissionRevoked: Boolean = false,
    /** چرخه کامل فقط با نتیجه معتبر، رسید منطبق، خاتمه استخدام و ابطال دسترسی. */
    val completeCycle: Boolean = false,
    /** نتیجه معتبر ولی خاتمه ناقص: وضعیت ناقص و نیازمند بازیابی. */
    val needsRecovery: Boolean = false,
    /** envelope خام نتیجه برای تطبیق رسید با ابزار دات؛ فقط داده مصنوعی. */
    val resultEnvelopeJson: String? = null
)

/** اعتبارسنجی envelope قرارداد: نسخه، حالت آزمایشگاهی و نبود اثر واقعی. */
fun dwpValidateEnvelope(body: String?): JSONObject? {
    if (body.isNullOrBlank()) return null
    val root = runCatching { JSONObject(body) }.getOrNull() ?: return null
    if (root.optString("contract_version") != DwpApiV1.CONTRACT_VERSION) return null
    if (root.optString("mode") != "local_sandbox") return null
    if (root.optBoolean("effect_authorized", true)) return null
    return root.optJSONObject("data")
}

/** رسید نتیجه باید با رسید مأموریت و شناسه‌ها یکی باشد؛ وگرنه نتیجه پذیرفته نیست. */
fun dwpReceiptMatches(
    missionReceipt: String?, resultReceipt: String?,
    missionId: String?, resultMissionId: String?,
    correlationId: String?, resultCorrelationId: String?
): Boolean =
    !missionReceipt.isNullOrBlank() && missionReceipt == resultReceipt &&
        !missionId.isNullOrBlank() && missionId == resultMissionId &&
        !correlationId.isNullOrBlank() && correlationId == resultCorrelationId

/** نگاشت فرم هزینه به CostInput قرارداد؛ نام‌ها برچسب «نمونه» می‌گیرند. */
fun dwpCostInputJson(form: DwpCostForm): JSONObject {
    fun synthetic(name: String): String =
        if (name.contains("نمونه") || name.contains("آزمایشی")) name else "$name نمونه"
    fun unit(fa: String): String = when (fa.trim()) {
        "گرم" -> "g"; "کیلوگرم", "کیلو" -> "kg"
        "میلی‌لیتر", "میلی لیتر" -> "ml"; "لیتر" -> "l"
        else -> "unit"
    }
    fun dec(v: Double): String =
        if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
    val materials = JSONArray()
    form.ingredients.filter { it.isComplete }.forEach { row ->
        materials.put(JSONObject()
            .put("name", synthetic(row.nameFa))
            .put("net_quantity", dec(row.quantity))
            .put("purchase_quantity", dec(row.quantity))
            .put("purchase_price", row.lineCostToman.toString())
            .put("unit", unit(row.unitFa))
            .put("purchase_unit", unit(row.unitFa)))
    }
    return JSONObject()
        .put("product_name", synthetic(form.productNameFa))
        .put("currency", "TOMAN")
        .put("materials", materials)
        .put("labor_minutes", dec(form.laborHours * 60.0))
        .put("hourly_wage", form.hourlyWageToman.toString())
        .put("energy", form.energyToman.toString())
        .put("packaging", form.packagingToman.toString())
        .put("transport", form.transportToman.toString())
        .put("overhead", form.otherToman.toString())
        .put("material_waste_percent", dec(form.wastePercent))
        .put("sellable_units", form.outputQuantity.toInt().coerceAtLeast(1))
        .put("assumed_sale_price", form.salePricePerUnitToman.toString())
}

/** حکم چرخه کامل مرحله پنجم؛ موفقیت بدون خاتمه کامل اعلام نمی‌شود. */
data class DwpCycleVerdict(val complete: Boolean, val needsRecovery: Boolean, val messageFa: String)

fun dwpCycleVerdict(
    resultValid: Boolean, receiptMatched: Boolean,
    hireTerminated: Boolean, permissionRevoked: Boolean
): DwpCycleVerdict = when {
    resultValid && receiptMatched && hireTerminated && permissionRevoked ->
        DwpCycleVerdict(true, false,
            "نتیجه واقعی Backend آزمایشگاهی B2 دریافت، رسید تطبیق و همکاری کامل خاتمه یافت.")
    resultValid && receiptMatched ->
        DwpCycleVerdict(false, true,
            "نتیجه معتبر و رسید منطبق است، ولی خاتمه همکاری ناقص ماند؛ " +
                "وضعیت ناقص و نیازمند بازیابی است و چرخه کامل اعلام نمی‌شود.")
    else -> DwpCycleVerdict(false, false,
        "نتیجه یا رسید معتبر نیست؛ چرخه کامل اعلام نمی‌شود.")
}

class DwpLabFlow(private val transport: DwpLabTransport) {
    private var seq = 0
    private val prefix = "nova-lab-" + UUID.randomUUID().toString().take(8)
    private fun key(): String = "$prefix-${++seq}"

    private class Step(val data: JSONObject, val raw: String?)

    private fun call(
        actor: String?, method: String, path: String, body: JSONObject?
    ): Step {
        val headers = if (actor == null) emptyMap()
            else mapOf("Authorization" to "Bearer $actor")
        val idem = body?.optString("idempotency_key")?.takeIf { it.isNotBlank() }
        val r = transport.requestJson(method, path, body?.toString(), idem, headers)
        if (!r.ok) throw IllegalStateException(r.messageFa)
        val data = dwpValidateEnvelope(r.body)
            ?: throw IllegalStateException(
                "پاسخ Backend با قرارداد نسخه ${DwpApiV1.CONTRACT_VERSION} نمی‌خواند؛ نتیجه پذیرفته نشد.")
        return Step(data, r.body)
    }

    /**
     * جریان کامل: health ← discovery الهام ← hire و گذارها ← permission ←
     * mission با ورودی فرم ← اجرا ← بازبینی ← نتیجه و تطبیق رسید ← پایان همکاری.
     * هر شکست، خطای صادقانه برمی‌گرداند؛ جایگزین Mock وجود ندارد.
     */
    fun runFullFlow(query: String, form: DwpCostForm): DwpLabOutcome {
        return try {
            val health = call(null, "GET", DwpApiV1.HEALTH, null).data
            if (health.optString("mode") != "local_sandbox" ||
                health.optBoolean("production_ready", true)
            ) throw IllegalStateException("سرویس آزمایشگاهی B2 نیست؛ اتصال متوقف شد.")

            val discovery = call(DwpLabActors.OWNER, "POST", DwpApiV1.DISCOVERY, JSONObject()
                .put("query", query).put("channel", "SMART_LIFE")
                .put("requested_skill", JSONObject.NULL).put("language", "fa")
                .put("business_scope", "business").put("max_results", 3)).data
            val match = discovery.optJSONArray("matches")?.optJSONObject(0)
                ?: throw IllegalStateException("الهام در بانک آزمایشگاهی پیدا نشد.")
            val employeeId = match.optString("employee_id")
            val skillId = match.optString("skill_id", "calculate_unit_cost_v1")

            var hire = call(DwpLabActors.OWNER, "POST", DwpApiV1.HIRES, JSONObject()
                .put("employee_id", employeeId).put("employee_version", 1)
                .put("employment_type", "ONE_TIME")
                .put("allowed_skills", JSONArray().put(JSONObject()
                    .put("skill_id", skillId).put("version", "1.0.0")))
                .put("allowed_actions", JSONArray().put("calculate_unit_cost"))
                .put("allowed_data", JSONArray().put("synthetic_cost_input"))
                .put("duration_seconds", 600).put("cost_limit", "0")
                .put("execution_limit", 1).put("idempotency_key", key())).data
            val hireId = hire.optString("hire_id")
            for ((action, actor) in listOf(
                "submit_review" to DwpLabActors.OWNER,
                "approve" to DwpLabActors.REVIEWER,
                "request_consent" to DwpLabActors.OWNER,
                "consent" to DwpLabActors.OWNER,
                "activate" to DwpLabActors.OWNER
            )) {
                hire = call(actor, "POST", DwpApiV1.hireTransition(hireId), JSONObject()
                    .put("action", action).put("expected_revision", hire.optInt("revision"))
                    .put("idempotency_key", key()).put("confirm", true)
                    .put("duration_seconds", JSONObject.NULL)).data
            }
            val permission = call(DwpLabActors.OWNER, "GET",
                DwpApiV1.hirePermission(hireId), null).data
            if (permission.optBoolean("revoked", true))
                throw IllegalStateException("مجوز همکاری فعال نیست؛ مأموریت ساخته نشد.")

            val correlationId = key()
            var mission = call(DwpLabActors.OWNER, "POST", DwpApiV1.MISSIONS, JSONObject()
                .put("hire_id", hireId).put("employee_id", employeeId)
                .put("skill_id", skillId).put("skill_version", "1.0.0")
                .put("correlation_id", correlationId).put("idempotency_key", key())
                .put("input_reference", "synthetic-nova-lab")
                .put("expected_output", "cost-output").put("priority", 1)
                .put("ttl_seconds", 180).put("budget_limit", "0")
                .put("permission_scope", JSONArray().put("synthetic_cost_input"))
                .put("input", dwpCostInputJson(form))).data
            val missionId = mission.optString("mission_id")
            for ((action, actor) in listOf(
                "request_approval" to DwpLabActors.OWNER,
                "approve" to DwpLabActors.REVIEWER,
                "assign" to DwpLabActors.WORKER
            )) {
                mission = call(actor, "POST", DwpApiV1.missionTransition(missionId), JSONObject()
                    .put("action", action).put("expected_revision", mission.optInt("revision"))
                    .put("idempotency_key", key()).put("confirm", true)).data
            }
            val executeBody = JSONObject()
                .put("expected_revision", mission.optInt("revision"))
                .put("idempotency_key", key())
            mission = call(DwpLabActors.WORKER, "POST",
                DwpApiV1.missionExecute(missionId), executeBody).data
            val missionReceipt = mission.optString("execution_receipt")
            val resultId = mission.optString("result_reference")
            // اجرای دوباره با همان بدنه باید همان پاسخ را برگرداند، نه اجرای دوم.
            val replay = call(DwpLabActors.WORKER, "POST",
                DwpApiV1.missionExecute(missionId), executeBody).data
            if (replay.optString("execution_receipt") != missionReceipt)
                throw IllegalStateException("اجرای تکراری رسید تازه ساخت؛ نتیجه پذیرفته نشد.")

            mission = call(DwpLabActors.REVIEWER, "POST",
                DwpApiV1.missionTransition(missionId), JSONObject()
                    .put("action", "review_accept")
                    .put("expected_revision", mission.optInt("revision"))
                    .put("idempotency_key", key()).put("confirm", true)).data
            val resultStep = call(DwpLabActors.OWNER, "GET", DwpApiV1.result(resultId), null)
            val result = resultStep.data
            if (!dwpReceiptMatches(missionReceipt, result.optString("execution_receipt"),
                    missionId, result.optString("mission_id"),
                    correlationId, result.optString("correlation_id")) ||
                result.optString("quality_status") != "PASSED"
            ) throw IllegalStateException("رسید نتیجه با مأموریت نمی‌خواند؛ نتیجه پذیرفته نشد.")
            val output = result.optJSONObject("output") ?: JSONObject()

            val hireAfter = call(DwpLabActors.OWNER, "GET", DwpApiV1.hire(hireId), null).data
            val permAfter = call(DwpLabActors.OWNER, "GET",
                DwpApiV1.hirePermission(hireId), null).data
            val terminated = hireAfter.optString("status") == "TERMINATED"
            val revoked = permAfter.optBoolean("revoked", false)
            val verdict = dwpCycleVerdict(
                resultValid = true, receiptMatched = true,
                hireTerminated = terminated, permissionRevoked = revoked)
            DwpLabOutcome(
                ok = verdict.complete,
                messageFa = verdict.messageFa,
                hireId = hireId, missionId = missionId, resultId = resultId,
                correlationId = correlationId, executionReceipt = missionReceipt,
                inputDigest = result.optString("input_digest"),
                outputDigest = result.optString("output_digest"),
                unitCost = output.optString("unit_cost"),
                totalCost = output.optString("total_cost"),
                profitPerUnit = output.optString("profit_per_unit"),
                marginPercent = output.optString("margin_percent")
                    .takeIf { output.has("margin_percent") && !output.isNull("margin_percent") },
                hireTerminated = terminated,
                permissionRevoked = revoked,
                completeCycle = verdict.complete,
                needsRecovery = verdict.needsRecovery,
                resultEnvelopeJson = resultStep.raw
            )
        } catch (e: IllegalStateException) {
            DwpLabOutcome(false,
                (e.message ?: "اتصال آزمایشگاهی ناموفق بود.") +
                    " به Mock برگشته نشد و نتیجه‌ای جعل نشد.")
        }
    }
}
