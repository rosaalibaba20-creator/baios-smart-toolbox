package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceCommandTest {
    @Test fun flashlightOnIsGreen() {
        val cmd = VoiceCommandParser.parse("چراغ‌قوه‌ام را روشن کن")
        assertEquals("flashlight_on", cmd.action)
        assertEquals(VoiceRisk.GREEN, cmd.risk)
    }

    @Test fun flashlightOffWithWakeWord() {
        assertEquals("flashlight_off", VoiceCommandParser.parse("امید چراغ قوه خاموش").action)
    }

    @Test fun reminderParsesPersianNumberWord() {
        val cmd = VoiceCommandParser.parse("ده دقیقه بعد خبرم کن")
        assertEquals("reminder_minutes", cmd.action)
        assertEquals(10, cmd.minutes)
    }

    @Test fun noteBodyIsExtracted() {
        val cmd = VoiceCommandParser.parse("یادت باشه نان بخرم")
        assertEquals("note_add", cmd.action)
        assertTrue(cmd.body.contains("نان"))
    }

    @Test fun messageAndCallAreYellowNeverAutomatic() {
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("به فلانی پیام بفرست").risk)
        assertEquals(VoiceRisk.YELLOW, VoiceCommandParser.parse("با مریم تماس بگیر").risk)
    }

    @Test fun paymentAndDeleteAreRefused() {
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("پرداخت کن").risk)
        assertEquals(VoiceRisk.RED, VoiceCommandParser.parse("حذف کن").risk)
    }

    @Test fun unknownIsNotGuessed() {
        assertEquals("unknown", VoiceCommandParser.parse("یک چیز نامربوط").action)
    }
}
