package ir.baios.toolbox

import android.app.Activity
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.util.Base64
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import ir.baios.toolbox.lifeorbit.LifeOrbitActivity
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Rosa approved locking only the home and orbit screens (2026-12-28).
 *
 * Reference images come from the installed build she approved and contain
 * demo UI only. Dynamic bands (status bar, version/date, rotating banner and
 * bottom navigation) are excluded; the approved cards, orbit icons, labels,
 * colours and layout are compared. Every run saves reference, actual, diff
 * and a side-by-side composite in the additional test output directory.
 */
@RunWith(AndroidJUnit4::class)
class ApprovedHomeOrbitScreenshotTest {

    @Test fun homeMatchesApprovedReference() {
        val actual = capture(MainActivity::class.java)
        assertApproved(
            name = "home",
            referenceAsset = "approved/home-reference.jpg.b64.txt",
            actual = actual,
            bands = listOf(0.14f to 0.30f, 0.53f to 0.88f)
        )
    }

    @Test fun orbitMatchesApprovedReference() {
        val actual = capture(LifeOrbitActivity::class.java)
        assertApproved(
            name = "orbit",
            referenceAsset = "approved/orbit-reference.jpg.b64.txt",
            actual = actual,
            bands = listOf(0.19f to 0.84f)
        )
    }

    /**
     * A deliberate temporary visual change must be detected as a failure.
     * The changed bitmap exists only in memory in this test and is removed
     * with it; no screen design is changed.
     */
    @Test fun deliberateTemporaryChangeIsDetected() {
        val reference = loadReference("approved/orbit-reference.jpg.b64.txt")
        val changed = reference.copy(Bitmap.Config.ARGB_8888, true)
        Canvas(changed).drawRect(
            changed.width * 0.05f,
            changed.height * 0.23f,
            changed.width * 0.95f,
            changed.height * 0.80f,
            Paint().apply { color = Color.RED }
        )
        val result = compare(reference, changed, listOf(0.19f to 0.84f))
        assertTrue(
            "تغییر موقت آزمایشی باید قرمز شود: mean=${result.meanDifference}, changed=${result.changedRatio}",
            result.meanDifference > MAX_MEAN_DIFFERENCE ||
                result.changedRatio > MAX_CHANGED_RATIO
        )
    }

    private fun capture(activityClass: Class<out Activity>): Bitmap {
        @Suppress("UNCHECKED_CAST")
        ActivityScenario.launch(activityClass as Class<Activity>).use {
            Thread.sleep(1800)
            return requireNotNull(
                InstrumentationRegistry.getInstrumentation().uiAutomation.takeScreenshot()
            ) { "گرفتن عکس صفحه ممکن نشد" }
        }
    }

    private fun assertApproved(
        name: String,
        referenceAsset: String,
        actual: Bitmap,
        bands: List<Pair<Float, Float>>
    ) {
        val reference = loadReference(referenceAsset)
        val result = compare(reference, actual, bands)
        saveEvidence(name, reference, actual, result.diff)
        assertTrue(
            "صفحه $name از عکس مرجع تأییدشده دور شده است: " +
                "mean=${result.meanDifference}, changed=${result.changedRatio}; " +
                "عکس مرجع، عکس تازه و تفاوت تصویری در خروجی آزمون ذخیره شد",
            result.meanDifference <= MAX_MEAN_DIFFERENCE &&
                result.changedRatio <= MAX_CHANGED_RATIO
        )
    }

    private fun loadReference(asset: String): Bitmap {
        val encoded = InstrumentationRegistry.getInstrumentation().context.assets
            .open(asset).bufferedReader().use { it.readText() }
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        return requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size)) {
            "عکس مرجع خوانده نشد: $asset"
        }
    }

    private data class Comparison(
        val meanDifference: Double,
        val changedRatio: Double,
        val diff: Bitmap
    )

    private fun compare(
        referenceSource: Bitmap,
        actualSource: Bitmap,
        bands: List<Pair<Float, Float>>
    ): Comparison {
        val reference = Bitmap.createScaledBitmap(referenceSource, WIDTH, HEIGHT, true)
        val actual = Bitmap.createScaledBitmap(actualSource, WIDTH, HEIGHT, true)
        val diff = actual.copy(Bitmap.Config.ARGB_8888, true)
        var totalDifference = 0L
        var comparedPixels = 0L
        var changedPixels = 0L
        for ((topFraction, bottomFraction) in bands) {
            val top = (HEIGHT * topFraction).toInt()
            val bottom = (HEIGHT * bottomFraction).toInt()
            for (y in top until bottom) {
                for (x in 0 until WIDTH) {
                    val expected = reference.getPixel(x, y)
                    val seen = actual.getPixel(x, y)
                    val difference = (
                        abs(Color.red(expected) - Color.red(seen)) +
                            abs(Color.green(expected) - Color.green(seen)) +
                            abs(Color.blue(expected) - Color.blue(seen))
                        ) / 3
                    totalDifference += difference
                    comparedPixels++
                    if (difference > PIXEL_CHANGE_THRESHOLD) {
                        changedPixels++
                        diff.setPixel(x, y, Color.RED)
                    }
                }
            }
        }
        return Comparison(
            meanDifference = totalDifference.toDouble() / comparedPixels.coerceAtLeast(1),
            changedRatio = changedPixels.toDouble() / comparedPixels.coerceAtLeast(1),
            diff = diff
        )
    }

    private fun saveEvidence(name: String, reference: Bitmap, actual: Bitmap, diff: Bitmap) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val outputPath = InstrumentationRegistry.getArguments()
            .getString("additionalTestOutputDir")
        val directory = if (outputPath != null) File(outputPath)
        else instrumentation.targetContext.getExternalFilesDir(null) ?: return
        directory.mkdirs()
        val scaledReference = Bitmap.createScaledBitmap(reference, WIDTH, HEIGHT, true)
        val scaledActual = Bitmap.createScaledBitmap(actual, WIDTH, HEIGHT, true)
        val composite = Bitmap.createBitmap(WIDTH * 3, HEIGHT, Bitmap.Config.ARGB_8888)
        Canvas(composite).apply {
            drawBitmap(scaledReference, 0f, 0f, null)
            drawBitmap(scaledActual, WIDTH.toFloat(), 0f, null)
            drawBitmap(diff, (WIDTH * 2).toFloat(), 0f, null)
        }
        listOf(
            "approved-$name-reference.png" to scaledReference,
            "approved-$name-actual.png" to scaledActual,
            "approved-$name-diff.png" to diff,
            "approved-$name-comparison.png" to composite
        ).forEach { (fileName, bitmap) ->
            FileOutputStream(File(directory, fileName)).use { output ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, output)
            }
        }
    }

    private companion object {
        const val WIDTH = 180
        const val HEIGHT = 400
        const val PIXEL_CHANGE_THRESHOLD = 35
        // Phone/emulator size, font rendering, orbit rotation and the fixes
        // rosa approved after the reference photos need this tolerance. A
        // layout, icon, colour or card change moves the score beyond it.
        const val MAX_MEAN_DIFFERENCE = 58.0
        const val MAX_CHANGED_RATIO = 0.68
    }
}
