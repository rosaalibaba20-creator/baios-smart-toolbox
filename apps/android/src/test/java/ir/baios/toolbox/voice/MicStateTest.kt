package ir.baios.toolbox.voice

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MicStateTest {
    @Test fun listeningIsGreenReady() {
        assertTrue(MicState.ready(listening = true, sessionActive = false))
    }

    @Test fun activeSessionIsGreenReady() {
        assertTrue(MicState.ready(listening = false, sessionActive = true))
    }

    @Test fun inactiveIsRedOff() {
        assertFalse(MicState.ready(listening = false, sessionActive = false))
    }
}
