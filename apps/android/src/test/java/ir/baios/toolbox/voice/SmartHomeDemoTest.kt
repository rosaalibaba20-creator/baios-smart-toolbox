package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartHomeDemoTest {
    @Test fun defaultsAreAllOffAndTaggedDemo() {
        val devices = SmartHomeDemoOps.decodeDevices("")
        assertEquals(4, devices.size)
        assertTrue(devices.all { it.isDemo && !it.isOn })
    }

    @Test fun toggleUpdatesOnlyTargetDeviceAndRoundTrips() {
        val initial = SmartHomeDemoOps.defaultDevices
        val (afterOn, changed) = SmartHomeDemoOps.toggle(initial, "living-lamp", true)
        assertTrue(changed)
        assertTrue(afterOn.first { it.id == "living-lamp" }.isOn)
        assertFalse(afterOn.first { it.id == "room-lamp" }.isOn)

        val encoded = SmartHomeDemoOps.encodeOnIds(afterOn)
        val reloaded = SmartHomeDemoOps.decodeDevices(encoded)
        assertTrue(reloaded.first { it.id == "living-lamp" }.isOn)
        assertFalse(reloaded.first { it.id == "demo-fan" }.isOn)

        val (afterUnknown, unknownChanged) = SmartHomeDemoOps.toggle(afterOn, "real-door-lock", true)
        assertFalse(unknownChanged)
        assertEquals(afterOn, afterUnknown)
    }
}
