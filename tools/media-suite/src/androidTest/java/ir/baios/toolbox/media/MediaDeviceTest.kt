package ir.baios.toolbox.media

import android.graphics.BitmapFactory
import android.graphics.Color
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.util.Base64

/** Android-native pipeline integration with generated, non-personal media only. */
@RunWith(AndroidJUnit4::class)
class MediaDeviceTest {
    private val instrumentation = InstrumentationRegistry.getInstrumentation()
    private val context = instrumentation.targetContext
    private fun fixture(suffix: String, bytes: ByteArray): File =
        File.createTempFile("baios-qa-", suffix, context.cacheDir).apply { writeBytes(bytes) }

    @Test fun pngLoadRotateCropAndEncode() {
        val src = newBitmap(80, 40).apply { eraseColor(Color.RED) }
        val raw = encode(src, "PNG").bytes
        val file = fixture(".png", raw)
        try {
            val image = readImage(context.contentResolver, Uri.fromFile(file))
            assertEquals(80, image.originalWidth)
            assertEquals(40, image.originalHeight)
            val rotated = rotate(image.bitmap, 90)
            assertEquals(40, rotated.width); assertEquals(80, rotated.height)
            val cropped = crop(rotated, 5, 10, 5, 10)
            assertEquals(30, cropped.width); assertEquals(60, cropped.height)
            val jpg = encode(cropped, "JPEG")
            assertEquals("image/jpeg", jpg.mime)
            val decoded = BitmapFactory.decodeByteArray(jpg.bytes, 0, jpg.bytes.size)
            assertNotNull(decoded); assertEquals(30, decoded.width); assertEquals(60, decoded.height)
            val gray = grayscale(src)
            val color = gray.getPixel(10, 10)
            assertEquals(Color.red(color), Color.green(color)); assertEquals(Color.green(color), Color.blue(color))
            assertEquals(Color.RED, src.getPixel(10, 10))
            assertArrayEquals(raw, file.readBytes())
        } finally { file.delete() }
    }

    @Test fun generatedTwoPagePdfCanBeOpenedAndRendered() {
        val first = newBitmap(64, 64).apply { eraseColor(Color.RED) }
        val second = newBitmap(64, 64).apply { eraseColor(Color.BLUE) }
        val result = createPdf(listOf(first, second), "qa.pdf")
        assertEquals("application/pdf", result.mime)
        val file = fixture(".pdf", result.bytes)
        try {
            withPdf(context.contentResolver, Uri.fromFile(file)) { pdf ->
                assertEquals(2, pdf.pageCount)
                val page1 = renderPage(pdf, 0, 256)
                val page2 = renderPage(pdf, 1, 256)
                assertEquals(256, page1.height)
                val a = page1.getPixel(page1.width/2, page1.height/2)
                val b = page2.getPixel(page2.width/2, page2.height/2)
                assertTrue(Color.red(a) > 200 && Color.blue(a) < 50)
                assertTrue(Color.blue(b) > 200 && Color.red(b) < 50)
                val selected = createPdf(listOf(page2), "selected.pdf")
                val out = fixture(".pdf", selected.bytes)
                try { withPdf(context.contentResolver, Uri.fromFile(out)) { assertEquals(1, it.pageCount) } }
                finally { out.delete() }
            }
            assertArrayEquals(result.bytes, file.readBytes())
        } finally { file.delete() }
    }

    @Test fun pcmFileTrimGainMonoAndResample() {
        val wave = PcmWave(8000, 2, ShortArray(16000) { if (it % 2 == 0) 1200 else 800 })
        val file = fixture(".wav", encodeWave(wave))
        try {
            val input = decodeWave(file.readBytes())
            assertEquals(8000, input.frames)
            val trim = trimWave(input, 0.25, 0.75)
            val mono = monoWave(trim)
            val gain = gainWave(mono, 2.0)
            val out = decodeWave(encodeWave(resampleWave(gain, 16000)))
            assertEquals(1, out.channels); assertEquals(16000, out.rate)
            assertEquals(8000, out.frames)
            assertEquals(2000, out.samples[100].toInt())
            assertArrayEquals(wave.samples, decodeWave(file.readBytes()).samples)
        } finally { file.delete() }
    }

    private fun video(): File {
        val bytes = instrumentation.context.assets.open("synthetic-av.mp4.b64").bufferedReader().use { it.readText() }
        return fixture(".mp4", Base64.getMimeDecoder().decode(bytes))
    }
    private fun mimes(bytes: ByteArray): Set<String> {
        val file = fixture(".mp4", bytes)
        val ex = MediaExtractor()
        try {
            ex.setDataSource(file.absolutePath)
            return (0 until ex.trackCount).mapNotNull { ex.getTrackFormat(it).getString(MediaFormat.KEY_MIME) }.toSet()
        } finally { ex.release(); file.delete() }
    }

    @Test fun realH264AacMuteAndExtractAudio() {
        val file = video()
        try {
            val original = file.readBytes()
            val uri = Uri.fromFile(file)
            assertEquals(setOf("video/avc", "audio/mp4a-latm"), mimes(original))
            assertTrue(mediaDetails(context, uri, false).contains("64 × 48"))
            val muted = muxAv(context, AvMode.MUTE, uri, null, 0.0, 1.0, 90, 1.0)
            assertEquals(setOf("video/avc"), mimes(muted.output.bytes))
            val audio = muxAv(context, AvMode.EXTRACT, uri, null, 0.0, 1.0, 90, 1.0)
            assertEquals("audio/mp4", audio.output.mime)
            assertEquals(setOf("audio/mp4a-latm"), mimes(audio.output.bytes))
            assertArrayEquals(original, file.readBytes())
        } finally { file.delete() }
    }

    @Test fun realH264TrimRotateSpeedAndReplaceAudio() {
        val file = video()
        try {
            val uri = Uri.fromFile(file)
            val both = setOf("video/avc", "audio/mp4a-latm")
            val trim = muxAv(context, AvMode.TRIM, uri, null, 0.0, 1.0, 90, 1.0)
            assertEquals(both, mimes(trim.output.bytes))
            val rotate = muxAv(context, AvMode.ROTATE, uri, null, 0.0, 1.0, 90, 1.0)
            assertEquals(both, mimes(rotate.output.bytes))
            assertTrue(rotate.note.contains("90"))
            val speed = muxAv(context, AvMode.SPEED, uri, null, 0.0, 1.0, 90, 2.0)
            assertEquals(setOf("video/avc"), mimes(speed.output.bytes))
            val replace = muxAv(context, AvMode.REPLACE_AUDIO, uri, uri, 0.0, 1.0, 90, 1.0)
            assertEquals(both, mimes(replace.output.bytes))
        } finally { file.delete() }
    }

    @Test fun corruptWavIsRejected() {
        val invalid = ByteArray(44)
        assertTrue(runCatching { decodeWave(invalid) }.isFailure)
    }
}
