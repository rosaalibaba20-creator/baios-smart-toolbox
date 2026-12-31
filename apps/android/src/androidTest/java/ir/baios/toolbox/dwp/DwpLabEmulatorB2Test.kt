package ir.baios.toolbox.dwp

import android.util.Log
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

/**
 * آزمون دستگاهی اتصال واقعی نوا به Backend آزمایشگاهی B2 دات (DOT-002).
 *
 * فقط وقتی اجرا می‌شود که نشانی آزمایشگاهی با آرگومان instrumentation
 * داده شود؛ در CI عادی که سرویس B2 روی میزبان نیست، آزمون صریحاً skip
 * می‌شود و هیچ موفقیت جعلی یا بازگشت به Mock ساخته نمی‌شود.
 *
 * اجرا روی شبیه‌ساز هم‌میزبان با B2:
 *   adb reverse tcp:8769 tcp:8769
 *   gradle :apps:android:connectedDebugAndroidTest \
 *     -Pandroid.testInstrumentationRunnerArguments.dwpLabBaseUrl=http://127.0.0.1:8769 \
 *     -Pandroid.testInstrumentationRunnerArguments.dwpLabSeed=7
 *
 * envelope خام نتیجه در پوشه خارجی برنامه با نام client-result.json
 * ذخیره می‌شود تا روی همان میزبان و همان DB با ابزار تطبیق دات
 * (verify_dot002_receipt) بررسی شود. داده فقط مصنوعی است.
 */
@RunWith(AndroidJUnit4::class)
class DwpLabEmulatorB2Test {

    private fun form(seed: Int, variant: Int): DwpCostForm {
        val units = 4.0 + (seed % 5) + variant * 3.0
        return DwpCostForm(
            productNameFa = "شیرینی آزمایشگاهی $seed-$variant",
            outputQuantity = units,
            ingredients = listOf(
                DwpIngredientRow(
                    nameFa = "آرد نمونه",
                    quantity = 1.0 + variant,
                    unitFa = "کیلوگرم",
                    unitPriceToman = 50_000L + seed * 1_000L + variant * 7_000L
                ),
                DwpIngredientRow(
                    nameFa = "شکر نمونه",
                    quantity = 0.5 + variant * 0.25,
                    unitFa = "کیلوگرم",
                    unitPriceToman = 40_000L + variant * 3_000L
                )
            ),
            laborHours = 2.0 + variant,
            hourlyWageToman = 100_000L + seed * 500L,
            packagingToman = 20_000L + variant * 5_000L,
            energyToman = 10_000L,
            transportToman = 5_000L,
            wastePercent = 2.0 + variant,
            otherToman = 3_000L,
            salePricePerUnitToman = 400_000L
        )
    }

    @Test
    fun novaReceivesRealB2ResultAndReceiptMatches() {
        val args = InstrumentationRegistry.getArguments()
        val baseUrl = args.getString("dwpLabBaseUrl")
        assumeTrue(
            "سرویس B2 برای این اجرا داده نشده است؛ آزمون اتصال واقعی skip شد و Mock جایگزین نشد.",
            !baseUrl.isNullOrBlank()
        )
        val seed = args.getString("dwpLabSeed")?.toIntOrNull() ?: 7
        val flow = DwpLabFlow(DwpLabTransport(DwpLabConfig(baseUrl!!)))

        // دو ورودی متفاوت: نتیجه باید از موتور واقعی بیاید و با ورودی عوض شود.
        val first = flow.runFullFlow("بهای تمام‌شده شیرینی", form(seed, 0))
        val second = flow.runFullFlow("بهای تمام‌شده شیرینی", form(seed, 1))

        for (outcome in listOf(first, second)) {
            assertTrue(outcome.messageFa, outcome.ok)
            assertTrue(outcome.completeCycle)
            assertTrue(outcome.hireTerminated)
            assertTrue(outcome.permissionRevoked)
            assertTrue(!outcome.executionReceipt.isNullOrBlank())
            assertTrue(!outcome.inputDigest.isNullOrBlank())
            assertTrue(!outcome.outputDigest.isNullOrBlank())
            assertTrue(!outcome.unitCost.isNullOrBlank())
            assertTrue(!outcome.resultEnvelopeJson.isNullOrBlank())
        }
        assertNotEquals(first.executionReceipt, second.executionReceipt)
        assertNotEquals(first.inputDigest, second.inputDigest)
        assertNotEquals(first.unitCost, second.unitCost)
        assertEquals(first.hireId?.isNotBlank(), true)

        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val dir = context.getExternalFilesDir(null) ?: context.filesDir
        File(dir, "client-result.json").writeText(second.resultEnvelopeJson!!)
        File(dir, "client-result-first.json").writeText(first.resultEnvelopeJson!!)
        val summary = JSONObject()
            .put("source", "android_emulator_real_b2")
            .put("seed", seed)
            .put("first_unit_cost", first.unitCost)
            .put("second_unit_cost", second.unitCost)
            .put("second_mission_id", second.missionId)
            .put("second_result_id", second.resultId)
            .put("second_correlation_id", second.correlationId)
            .put("second_execution_receipt", second.executionReceipt)
            .put("second_input_digest", second.inputDigest)
            .put("second_output_digest", second.outputDigest)
            .put("hire_terminated", second.hireTerminated)
            .put("permission_revoked", second.permissionRevoked)
            .put("complete_cycle", second.completeCycle)
        File(dir, "dwp-emulator-summary.json").writeText(summary.toString(2))
        Log.i("DwpLabEmulatorB2", summary.toString())
    }
}
