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
    if (root.opt("effect_authorized") != false) return null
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

/** Only independently generated synthetic inputs may enter the network flow. */
data class DwpLabScenario(val seed: Int = 7, val variant: Int = 0) {
    init { require(seed in 0..999 && variant in 0..1) }
    fun form(): DwpCostForm = DwpCostForm(
        productNameFa = "شیرینی آزمایشگاهی " + seed + "-" + variant,
        outputQuantity = 4.0 + seed % 5 + variant * 3.0,
        ingredients = listOf(
            DwpIngredientRow("آرد نمونه", 1.0 + variant, "کیلوگرم",
                50_000L + seed * 1_000L + variant * 7_000L),
            DwpIngredientRow("شکر نمونه", 0.5 + variant * 0.25, "کیلوگرم",
                40_000L + variant * 3_000L)
        ),
        laborHours = 2.0 + variant, hourlyWageToman = 100_000L + seed * 500L,
        packagingToman = 20_000L + variant * 5_000L, energyToman = 10_000L,
        transportToman = 5_000L, wastePercent = 2.0 + variant,
        otherToman = 3_000L, salePricePerUnitToman = 400_000L
    )
    val query: String get() = "بهای تمام‌شده شیرینی"
}

/** Required numeric outputs and nonempty digests; never accept an empty output. */
internal fun dwpValidCostOutput(result: JSONObject): JSONObject? {
    val output = result.optJSONObject("output") ?: return null
    fun decimal(name: String): java.math.BigDecimal? {
        val value = output.opt(name)
        if (value !is String && value !is Number) return null
        val raw = value.toString()
        if (raw.length > 80) return null
        return raw.toBigDecimalOrNull()?.takeIf { it.scale() in -20..20 }
    }
    if (decimal("unit_cost")?.signum() !in listOf(0, 1)) return null
    if (decimal("total_cost")?.signum() !in listOf(0, 1)) return null
    if (decimal("profit_per_unit") == null) return null
    if (output.has("margin_percent") && !output.isNull("margin_percent") &&
        decimal("margin_percent") == null) return null
    if (result.opt("input_digest").let { it !is String || it.isBlank() } ||
        result.opt("output_digest").let { it !is String || it.isBlank() }) return null
    return output
}

class DwpLabFlow(
    private val transport: DwpLabTransport,
    private val journal: DwpLabJournal = MemoryDwpLabJournal()
) {
    private var active: DwpLabCheckpoint? = null

    private fun checkpoint(next: DwpLabCheckpoint) {
        journal.save(next)
        active = next
    }
    private var seq = 0
    private val prefix = "nova-lab-" + UUID.randomUUID().toString()
    private fun key(): String = "$prefix-${++seq}"

    private class Step(val data: JSONObject, val raw: String?)

    private fun call(
        actor: String?, method: String, path: String, body: JSONObject?
    ): Step {
        val headers = if (actor == null) emptyMap()
            else mapOf("Authorization" to "Bearer $actor")
        val idem = body?.optString("idempotency_key")?.takeIf { it.isNotBlank() }
        if (method == "POST" && idem != null) {
            val previous = checkNotNull(active) { "ثبت پایدار مأموریت موجود نیست." }
            checkpoint(previous.copy(lastPath = path, lastKey = idem,
                executeKey = if (path.endsWith("/execute")) idem else previous.executeKey))
        }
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
    @Synchronized
    fun runFullFlow(scenario: DwpLabScenario = DwpLabScenario()): DwpLabOutcome {
        active = null
        return try {
            val loaded = runCatching { journal.load() }
            if (loaded.isFailure) return DwpLabOutcome(false,
                "ثبت بازیابی خوانده نشد؛ اجرای تازه مسدود است.", needsRecovery = true)
            loaded.getOrNull()?.let { return pendingOutcome(it) }
            val form = scenario.form()
            val health = call(null, "GET", DwpApiV1.HEALTH, null).data
            if (health.optString("mode") != "local_sandbox" ||
                health.opt("production_ready") != false
            ) throw IllegalStateException("سرویس آزمایشگاهی B2 نیست؛ اتصال متوقف شد.")

            val discovery = call(DwpLabActors.OWNER, "POST", DwpApiV1.DISCOVERY, JSONObject()
                .put("query", scenario.query).put("channel", "SMART_LIFE")
                .put("requested_skill", JSONObject.NULL).put("language", "fa")
                .put("business_scope", "business").put("max_results", 3)).data
            val match = discovery.optJSONArray("matches")?.optJSONObject(0)
                ?: throw IllegalStateException("الهام در بانک آزمایشگاهی پیدا نشد.")
            val employeeId = (match.opt("employee_id") as? String)?.takeIf { it.isNotBlank() }
                ?: error("شناسه متخصص معتبر نیست.")
            val skillId = match.optString("skill_id", "calculate_unit_cost_v1")

            val initial = DwpLabCheckpoint(baseUrl = transport.baseUrl)
            if (!journal.begin(initial)) return pendingOutcome(checkNotNull(journal.load()))
            active = initial
            var hire = call(DwpLabActors.OWNER, "POST", DwpApiV1.HIRES, JSONObject()
                .put("employee_id", employeeId).put("employee_version", 1)
                .put("employment_type", "ONE_TIME")
                .put("allowed_skills", JSONArray().put(JSONObject()
                    .put("skill_id", skillId).put("version", "1.0.0")))
                .put("allowed_actions", JSONArray().put("calculate_unit_cost"))
                .put("allowed_data", JSONArray().put("synthetic_cost_input"))
                .put("duration_seconds", 600).put("cost_limit", "0")
                .put("execution_limit", 1).put("idempotency_key", key())).data
            val hireId = (hire.opt("hire_id") as? String)?.takeIf { it.isNotBlank() }
                ?: error("شناسه همکاری در پاسخ موجود نیست.")
            checkpoint(checkNotNull(active).copy(hireId = hireId))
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
            if (permission.opt("revoked") != false)
                throw IllegalStateException("مجوز همکاری فعال نیست؛ مأموریت ساخته نشد.")

            val correlationId = key()
            checkpoint(checkNotNull(active).copy(correlationId = correlationId))
            var mission = call(DwpLabActors.OWNER, "POST", DwpApiV1.MISSIONS, JSONObject()
                .put("hire_id", hireId).put("employee_id", employeeId)
                .put("skill_id", skillId).put("skill_version", "1.0.0")
                .put("correlation_id", correlationId).put("idempotency_key", key())
                .put("input_reference", "synthetic-nova-lab")
                .put("expected_output", "cost-output").put("priority", 1)
                .put("ttl_seconds", 180).put("budget_limit", "0")
                .put("permission_scope", JSONArray().put("synthetic_cost_input"))
                .put("input", dwpCostInputJson(form))).data
            val missionId = (mission.opt("mission_id") as? String)?.takeIf { it.isNotBlank() }
                ?: error("شناسه مأموریت در پاسخ موجود نیست.")
            checkpoint(checkNotNull(active).copy(missionId = missionId))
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
            val missionReceipt = (mission.opt("execution_receipt") as? String)?.takeIf { it.isNotBlank() }
                ?: error("رسید اجرا موجود نیست.")
            val resultId = (mission.opt("result_reference") as? String)?.takeIf { it.isNotBlank() }
                ?: error("شناسه نتیجه موجود نیست.")
            checkpoint(checkNotNull(active).copy(resultId = resultId, receipt = missionReceipt))
            // Normal execution sends execute once. No automatic mutation replay.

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
            val output = dwpValidCostOutput(result) ?: error("خروجی مالی Backend ناقص یا نامعتبر است.")

            val hireAfter = call(DwpLabActors.OWNER, "GET", DwpApiV1.hire(hireId), null).data
            val permAfter = call(DwpLabActors.OWNER, "GET",
                DwpApiV1.hirePermission(hireId), null).data
            val terminated = hireAfter.optString("status") == "TERMINATED"
            val revoked = permAfter.opt("revoked") == true
            val verdict = dwpCycleVerdict(
                resultValid = true, receiptMatched = true,
                hireTerminated = terminated, permissionRevoked = revoked)
            if (verdict.complete) { journal.clear(); active = null }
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
        } catch (e: Exception) {
            val saved = active ?: runCatching { journal.load() }.getOrNull()
            if (saved != null) pendingOutcome(saved, e.message)
            else DwpLabOutcome(false,
                "اتصال آزمایشگاهی ناموفق بود: " + (e.message ?: "خطای نامشخص") +
                    " به Mock برگشته نشد و نتیجه‌ای جعل نشد.")
        }
    }

    private fun pendingOutcome(saved: DwpLabCheckpoint, reason: String? = null) =
        DwpLabOutcome(false,
            (reason?.let { it + " " } ?: "") +
                "مأموریت قبلی بلاتکلیف است؛ اجرای تازه مسدود است. به Mock برگشته نشد.",
            hireId = saved.hireId, missionId = saved.missionId,
            correlationId = saved.correlationId, resultId = saved.resultId,
            executionReceipt = saved.receipt, needsRecovery = true)

    /** Read-only reconciliation. Never replays execute, approves or creates a hire. */
    @Synchronized
    fun recoverPending(): DwpLabOutcome {
        active = null
        val saved = try { journal.load() } catch (_: Exception) {
            return DwpLabOutcome(false, "ثبت بازیابی خوانده نشد؛ اجرای تازه مسدود است.", needsRecovery = true)
        } ?: return DwpLabOutcome(false, "مأموریت بلاتکلیفی ثبت نشده است.")
        if (saved.baseUrl != transport.baseUrl) return pendingOutcome(saved, "نشانی Backend تغییر کرده است.")
        val hireId = saved.hireId ?: return pendingOutcome(saved, "شناسه همکاری نامشخص است؛ بررسی سمت دات لازم است.")
        val missionId = saved.missionId ?: return pendingOutcome(saved, "شناسه مأموریت نامشخص است؛ بررسی سمت دات لازم است.")
        return try {
            val mission = call(DwpLabActors.OWNER, "GET", DwpApiV1.mission(missionId), null).data
            val receipt = (mission.opt("execution_receipt") as? String).orEmpty()
            val resultId = (mission.opt("result_reference") as? String).orEmpty()
            if (receipt.isBlank() || resultId.isBlank() ||
                (saved.receipt != null && saved.receipt != receipt) ||
                (saved.resultId != null && saved.resultId != resultId))
                return pendingOutcome(saved, "رسید یا نتیجه مأموریت هنوز قابل تطبیق نیست.")
            val resultStep = call(DwpLabActors.OWNER, "GET", DwpApiV1.result(resultId), null)
            val result = resultStep.data
            if (!dwpReceiptMatches(receipt, result.optString("execution_receipt"),
                    missionId, result.optString("mission_id"),
                    saved.correlationId, result.optString("correlation_id")) ||
                result.optString("quality_status") != "PASSED")
                return pendingOutcome(saved, "رسید یا کیفیت نتیجه تأیید نشد.")
            val output = dwpValidCostOutput(result) ?: return pendingOutcome(saved, "خروجی مالی نامعتبر است.")
            val hire = call(DwpLabActors.OWNER, "GET", DwpApiV1.hire(hireId), null).data
            val permission = call(DwpLabActors.OWNER, "GET", DwpApiV1.hirePermission(hireId), null).data
            if (hire.optString("status") != "TERMINATED" || permission.opt("revoked") != true)
                return pendingOutcome(saved, "پایان همکاری و لغو مجوز هنوز تأیید نشده است.")
            journal.clear()
            DwpLabOutcome(true, "نتیجه همان مأموریت بازیابی شد؛ اجرای تازه انجام نشد.",
                hireId = hireId, missionId = missionId, resultId = resultId,
                correlationId = saved.correlationId, executionReceipt = receipt,
                inputDigest = result.optString("input_digest"), outputDigest = result.optString("output_digest"),
                unitCost = output.optString("unit_cost"), totalCost = output.optString("total_cost"),
                profitPerUnit = output.optString("profit_per_unit"),
                marginPercent = output.optString("margin_percent")
                    .takeIf { output.has("margin_percent") && !output.isNull("margin_percent") },
                hireTerminated = true, permissionRevoked = true, completeCycle = true,
                resultEnvelopeJson = resultStep.raw)
        } catch (e: Exception) {
            pendingOutcome(saved, e.message)
        }
    }
}
