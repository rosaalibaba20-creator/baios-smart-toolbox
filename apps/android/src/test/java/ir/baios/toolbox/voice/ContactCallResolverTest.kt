package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactCallResolverTest {
    private val contacts = listOf(
        ContactCandidate("روحام احمدی", "09120000001"),
        ContactCandidate("مریم رضایی", "09120000002"),
        ContactCandidate("علی محمدی", "09120000003"),
    )

    @Test fun callNameBeforeVerbIsExtracted() {
        // Rosa's bug: «با روحام تماس بگیر» opened an empty dialer.
        val cmd = VoiceCommandParser.parse("با روحام تماس بگیر")
        assertEquals("call_prepare", cmd.action)
        assertEquals(VoiceRisk.YELLOW, cmd.risk)
        assertEquals("روحام", cmd.target)
        assertEquals("روحام", VoiceCommandParser.parse("بایوس با روحام تماس بگیر").target)
        assertEquals("روحام", VoiceCommandParser.parse("به روحام زنگ بزن").target)
        assertEquals("روحام", VoiceCommandParser.parse("تماس بگیر با روحام").target)
        assertEquals("روحام", VoiceCommandParser.parse("زنگ بزن به روحام").target)
        assertEquals("روحام احمدی", VoiceCommandParser.parse("با روحام احمدی تماس بگیر").target)
    }

    @Test fun firstNameFindsContact() {
        val result = ContactCallResolver.match("روحام", contacts)
        assertTrue(result is ContactLookupResult.Found)
        assertEquals("روحام احمدی", (result as ContactLookupResult.Found).candidate.name)
        assertEquals("09120000001", result.candidate.number)
    }

    @Test fun arabicLettersAndLatinSpellingMatch() {
        assertTrue(ContactCallResolver.match("روحام", listOf(
            ContactCandidate("Roham Ahmadi", "09120000001"),
        )) is ContactLookupResult.Found)
        assertTrue(ContactCallResolver.match("مريم", contacts) is ContactLookupResult.Found)
    }

    @Test fun severalMatchesAskForTouchChoice() {
        val result = ContactCallResolver.match("علی", listOf(
            ContactCandidate("علی محمدی", "09120000003"),
            ContactCandidate("علی رضایی", "09120000004"),
        ))
        assertTrue(result is ContactLookupResult.Multiple)
        assertEquals(2, (result as ContactLookupResult.Multiple).candidates.size)
    }

    @Test fun unknownNameIsHonestNotFound() {
        assertEquals(
            ContactLookupResult.NotFound,
            ContactCallResolver.match("سهراب", contacts),
        )
    }
}
