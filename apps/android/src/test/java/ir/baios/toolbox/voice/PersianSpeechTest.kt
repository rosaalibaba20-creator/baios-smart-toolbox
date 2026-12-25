package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class PersianSpeechTest {
    @Test fun numbersAreSpelledInPersianWords() {
        assertEquals("صفر", PersianSpeech.number(0))
        assertEquals("هشتاد و پنج", PersianSpeech.number(85))
        assertEquals("صد", PersianSpeech.number(100))
        assertEquals("بیست و یک", PersianSpeech.number(21))
    }

    @Test fun batteryPercentIsSpokenInPersian() {
        assertEquals(
            "شارژ باتری هشتاد و پنج درصد است.",
            PersianSpeech.battery(85, charging = false),
        )
        assertEquals(
            "شارژ باتری پنجاه درصد است و در حال شارژ است.",
            PersianSpeech.battery(50, charging = true),
        )
    }

    @Test fun timeIsSpokenInPersianWords() {
        assertEquals("ساعت هجده و هجده دقیقه است.", PersianSpeech.time(18, 18))
        assertEquals("دقیقاً ساعت هشت است.", PersianSpeech.time(8, 0))
        assertEquals("ساعت بیست و سه و پنج دقیقه است.", PersianSpeech.time(23, 5))
    }

    @Test fun phoneticFallbackAnnouncesTimeAndBatteryWithoutPersianVoice() {
        // Real-phone report 2026-12-23: no Persian voice exists on the
        // phone and the install list does not offer it, so the fallback
        // must be speakable by any other voice.
        assertEquals(
            "saat hejdah va hejdah daghighe ast.",
            PersianSpeech.phonetic(PersianSpeech.time(18, 18)),
        )
        assertEquals(
            "shaarzh baateri hashtaad va panj darsad ast.",
            PersianSpeech.phonetic(PersianSpeech.battery(85, charging = false)),
        )
        assertEquals(
            "cheraagh-ghovve roshan shod.",
            PersianSpeech.phonetic("چراغ‌قوه روشن شد."),
        )
    }
}
