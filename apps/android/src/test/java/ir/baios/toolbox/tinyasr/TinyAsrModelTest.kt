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
        assertTrue(TinyAsrModel.validModelSize(35_815_700))
        assertTrue(TinyAsrModel.validVadSize(2_327_524))
        assertFalse(TinyAsrModel.validModelSize(1_000))
        assertFalse(TinyAsrModel.validVadSize(35_815_700))
    }

    @Test
    fun statusIsHonestAboutFallback() {
        assertTrue(TinyAsrModel.statusFa(0, 0, false).contains("تشخیص صدای فعلی گوشی"))
        assertTrue(
            TinyAsrModel.statusFa(35_815_700, 2_327_524, true)
                .contains("فقط روی همین گوشی")
        )
        assertTrue(
            TinyAsrModel.statusFa(35_815_700, 2_327_524, false)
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
