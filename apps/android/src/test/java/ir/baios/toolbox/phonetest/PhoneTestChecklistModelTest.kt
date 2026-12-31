package ir.baios.toolbox.phonetest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneTestChecklistModelTest {
    @Test fun tenItemsDefaultUntested() {
        val states = PhoneTestChecklistModel.decode(null)
        assertEquals(10, PhoneTestChecklistModel.items.size)
        assertTrue(states.values.all { it == PhoneTestState.UNTESTED })
    }

    @Test fun stateRoundTripAndUnknownIgnored() {
        var states = PhoneTestChecklistModel.decode("home=OK\nunknown=BROKEN\nbroken")
        states = PhoneTestChecklistModel.setState(states, "microphone", PhoneTestState.BROKEN)
        val restored = PhoneTestChecklistModel.decode(PhoneTestChecklistModel.encode(states))
        assertEquals(PhoneTestState.OK, restored["home"])
        assertEquals(PhoneTestState.BROKEN, restored["microphone"])
        assertEquals(10, restored.size)
    }

    @Test fun reportHasVersionStatesAndNoAutoSendClaim() {
        val states = PhoneTestChecklistModel.setState(
            PhoneTestChecklistModel.decode(null), "home", PhoneTestState.OK
        )
        val report = PhoneTestChecklistModel.report("0.10.999", states)
        assertTrue(report.contains("نسخه برنامه: 0.10.999"))
        assertTrue(report.contains("خانه و دکمه خانه: درست"))
        assertTrue(report.contains("خودکار ارسال نشده"))
    }
}
