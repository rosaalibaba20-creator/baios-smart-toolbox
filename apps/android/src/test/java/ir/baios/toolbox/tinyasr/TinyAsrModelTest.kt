package ir.baios.toolbox.tinyasr

import ir.baios.toolbox.baiospage.BaiosStatus
import ir.baios.toolbox.baiospage.baiosCatalog
import ir.baios.toolbox.voice.VoiceCommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class TinyAsrModelTest {
    @Test
    fun officialFilesAndSizesAreSeparateFromApk() {
        assertTrue(TinyAsrModel.MODEL_DOWNLOAD_URL.contains("TelegramMessenger/TinyASR"))
        assertTrue(TinyAsrModel.MODEL_DOWNLOAD_URL.endsWith("models/fa.tzf.gz?download=true"))
        assertTrue(TinyAsrModel.VAD_DOWNLOAD_URL.endsWith("models/silero_vad.onnx.gz?download=true"))
        assertTrue(TinyAsrModel.validModelSize(TinyAsrModel.MODEL_BYTES))
        assertTrue(TinyAsrModel.validVadSize(TinyAsrModel.VAD_BYTES))
        assertFalse(TinyAsrModel.validModelSize(1_000))
        assertFalse(TinyAsrModel.validVadSize(TinyAsrModel.MODEL_BYTES))
        assertTrue(TinyAsrModel.validModelHash(TinyAsrModel.MODEL_SHA256))
        assertTrue(TinyAsrModel.validVadHash(TinyAsrModel.VAD_SHA256))
        assertFalse(TinyAsrModel.validModelHash(TinyAsrModel.VAD_SHA256))
    }

    @Test
    fun statusIsHonestAboutFallback() {
        assertTrue(TinyAsrModel.statusFa(0, 0, false).contains("تشخیص صدای فعلی گوشی"))
        assertTrue(
            TinyAsrModel.statusFa(TinyAsrModel.MODEL_BYTES, TinyAsrModel.VAD_BYTES, true)
                .contains("فقط روی همین گوشی")
        )
        assertTrue(
            TinyAsrModel.statusFa(TinyAsrModel.MODEL_BYTES, TinyAsrModel.VAD_BYTES, false)
                .contains("خاموش")
        )
    }

    @Test
    fun catalogAndVoiceCommandOpenTinyAsr() {
        val item = baiosCatalog().flatMap { it.items }.first { it.id == "tinyasr" }
        assertEquals(BaiosStatus.PARTIAL, item.status)
        assertEquals("tinyasr", item.action)
        assertEquals(
            "tinyasr_open",
            VoiceCommandParser.parse("بایوس تشخیص صدای فارسی").action
        )
        assertEquals(
            "tinyasr_open",
            VoiceCommandParser.parse("بایوس tinyasr").action
        )
    }
}
