package ir.baios.toolbox.dwp

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** آزمون مسیر واقعی آزمایشگاهی DWP؛ بدون شبکه و بدون Backend واقعی. */
class DwpLabTransportTest {
    @Test fun onlyLabAddressesAllowed() {
        assertTrue(DwpLabConfig("http://10.0.2.2:8080").isLabAddress)
        assertTrue(DwpLabConfig("http://127.0.0.1:8080/").isLabAddress)
        assertTrue(DwpLabConfig("http://192.168.1.20:8080").isLabAddress)
        assertFalse(DwpLabConfig("https://example.com").isLabAddress)
        assertFalse(DwpLabConfig("http://8.8.8.8:8080").isLabAddress)
        assertFalse(DwpLabConfig("not-a-url").isLabAddress)
    }

    @Test fun urlJoinsContractBaseOnce() {
        val config = DwpLabConfig("http://10.0.2.2:8080/")
        assertEquals("http://10.0.2.2:8080/dwp/v1/discovery", config.urlFor(DwpApiV1.DISCOVERY))
    }

    @Test fun methodAndPathGuardMatchesContract() {
        assertTrue(DwpLabTransport.isAllowed("POST", DwpApiV1.DISCOVERY))
        assertTrue(DwpLabTransport.isAllowed("POST", DwpApiV1.missionExecute("m1")))
        assertTrue(DwpLabTransport.isAllowed("GET", DwpApiV1.result("r1")))
        assertFalse(DwpLabTransport.isAllowed("DELETE", DwpApiV1.DISCOVERY))
        assertFalse(DwpLabTransport.isAllowed("POST", "/dwp/v1/unknown"))
        assertFalse(DwpLabTransport.isAllowed("GET", DwpApiV1.missionExecute("m1")))
    }

    @Test fun publicAddressBlockedWithoutNetwork() {
        val transport = DwpLabTransport(DwpLabConfig("https://example.com"))
        val result = transport.requestJson("POST", DwpApiV1.DISCOVERY, "{}", "k1")
        assertFalse(result.ok)
        assertEquals("lab_blocked", result.mode)
        assertFalse(transport.isMock)
    }

    @Test fun disconnectIsHonestAndRecoverable() {
        val transport = DwpLabTransport(
            DwpLabConfig("http://127.0.0.1:1", connectTimeoutMs = 300, readTimeoutMs = 300)
        )
        val result = transport.requestJson("GET", DwpApiV1.HEALTH, null, null)
        assertFalse(result.ok)
        assertEquals("lab_disconnected", result.mode)
        assertNull(result.statusCode)
    }

    @Test fun redirectDestinationMustStayOnConfiguredLabHostAndContractPath() {
        val config = DwpLabConfig("http://127.0.0.1:8769")
        assertTrue(DwpLabTransport.isRedirectDestinationAllowed(
            config, "http://127.0.0.1:8769/dwp/v1/health"))
        assertTrue(DwpLabTransport.isRedirectDestinationAllowed(config, "/dwp/v1/health"))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(
            config, "https://example.com/dwp/v1/health"))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(
            config, "http://127.0.0.1:9999/dwp/v1/health"))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(
            config, "http://192.168.1.20:8769/dwp/v1/health"))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(
            config, "http://127.0.0.1:8769/other"))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(config, null))
        assertFalse(DwpLabTransport.isRedirectDestinationAllowed(config, ""))
    }

    @Test fun executeSentOnlyOnceAndCancelRules() {
        val guard = DwpLabMissionGuard("m1", "key-1")
        val sent = guard.markExecuteSent()
        assertTrue(sent!!.executeSent)
        assertNull(sent.markExecuteSent())
        assertNull(sent.cancel())
        assertEquals("/dwp/v1/missions/m1", sent.recoveryPath())
        val cancelled = guard.cancel()
        assertTrue(cancelled!!.cancelled)
        assertNull(cancelled.markExecuteSent())
    }

    @Test fun responseLimitIsAppliedToActualBytes() {
        assertEquals("abcd", readDwpResponse("abcd".byteInputStream(), 4))
        assertTrue(runCatching {
            readDwpResponse("abcde".byteInputStream(), 4)
        }.exceptionOrNull() is DwpResponseTooLarge)
        assertTrue(runCatching {
            readDwpResponse("آب".byteInputStream(), 3)
        }.exceptionOrNull() is DwpResponseTooLarge)
    }

    @Test fun rejectsAmbiguousBaseUrlsAndTraversalIds() {
        assertFalse(DwpLabConfig("http://127.0.0.1:8769?x=1").isLabAddress)
        assertFalse(DwpLabConfig("http://user@127.0.0.1:8769").isLabAddress)
        assertFalse(DwpLabConfig("http://127.0.0.1:8769/other").isLabAddress)
        assertFalse(DwpLabTransport.isAllowed("GET", DwpApiV1.mission("..")))
        assertFalse(DwpLabTransport.isAllowed("GET", DwpApiV1.mission("%2e%2e")))
    }
}
