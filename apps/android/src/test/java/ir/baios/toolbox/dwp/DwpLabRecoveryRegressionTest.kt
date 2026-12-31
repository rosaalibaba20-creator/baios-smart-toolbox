package ir.baios.toolbox.dwp

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** Local fake HTTP boundary: no external service, real flow and journal logic. */
class DwpLabRecoveryRegressionTest {
    private class FakeConnection(url: URL, private val respond: (FakeConnection) -> JSONObject) :
        HttpURLConnection(url) {
        private val request = ByteArrayOutputStream()
        private var response = ""
        override fun connect() {}
        override fun disconnect() {}
        override fun usingProxy() = false
        override fun getOutputStream(): OutputStream = request
        override fun getInputStream(): InputStream = response.byteInputStream()
        override fun getResponseCode(): Int {
            response = JSONObject().put("contract_version", "1.0.0")
                .put("mode", "local_sandbox").put("effect_authorized", false)
                .put("data", respond(this)).toString()
            return 200
        }
        fun body() = JSONObject(request.toString("UTF-8"))
    }

    @Test fun lostExecuteResponseBlocksNewFlowAndRecoveryUsesOnlyGet() {
        val journal = MemoryDwpLabJournal()
        val config = DwpLabConfig("http://127.0.0.1:8769")
        val calls = mutableListOf<Pair<String, String>>()
        var recovering = false
        var terminated = false
        var sentKey: String? = null
        val transport = DwpLabTransport(config) { url ->
            FakeConnection(url) { conn ->
                val path = url.path
                calls.add(conn.requestMethod to path)
                if (recovering) {
                    assertEquals("GET", conn.requestMethod)
                    when (path) {
                        DwpApiV1.mission("m1") -> JSONObject().put("execution_receipt", "receipt1")
                            .put("result_reference", "r1")
                        DwpApiV1.result("r1") -> JSONObject()
                            .put("execution_receipt", "receipt1").put("mission_id", "m1")
                            .put("correlation_id", journal.load()!!.correlationId)
                            .put("quality_status", "PASSED").put("input_digest", "input1")
                            .put("output_digest", "output1").put("output", JSONObject()
                                .put("unit_cost", "10").put("total_cost", "100")
                                .put("profit_per_unit", "5"))
                        DwpApiV1.hire("h1") -> JSONObject()
                            .put("status", if (terminated) "TERMINATED" else "ACTIVE")
                        DwpApiV1.hirePermission("h1") -> JSONObject().put("revoked", terminated)
                        else -> throw AssertionError("Unexpected recovery path: " + path)
                    }
                } else when (path) {
                    DwpApiV1.HEALTH -> JSONObject().put("mode", "local_sandbox").put("production_ready", false)
                    DwpApiV1.DISCOVERY -> JSONObject().put("matches", JSONArray().put(
                        JSONObject().put("employee_id", "e1").put("skill_id", "calculate_unit_cost_v1")))
                    DwpApiV1.HIRES, DwpApiV1.hireTransition("h1") ->
                        JSONObject().put("hire_id", "h1").put("revision", 1)
                    DwpApiV1.hirePermission("h1") -> JSONObject().put("revoked", false)
                    DwpApiV1.MISSIONS, DwpApiV1.missionTransition("m1") ->
                        JSONObject().put("mission_id", "m1").put("revision", 1)
                    DwpApiV1.missionExecute("m1") -> {
                        sentKey = conn.body().getString("idempotency_key")
                        assertEquals(sentKey, journal.load()?.executeKey)
                        assertEquals("m1", journal.load()?.missionId)
                        throw IOException("response lost after server receives execute")
                    }
                    else -> throw AssertionError("Unexpected path: " + path)
                }
            }
        }
        val failed = DwpLabFlow(transport, journal).runFullFlow()
        assertFalse(failed.ok)
        assertTrue(failed.needsRecovery)
        assertNotNull(sentKey)
        val saved = journal.load()!!
        assertEquals(sentKey, saved.lastKey)
        assertEquals("m1", saved.missionId)
        val count = calls.size
        assertTrue(DwpLabFlow(transport, journal).runFullFlow().needsRecovery)
        assertEquals(count, calls.size)
        recovering = true
        val incomplete = DwpLabFlow(transport, journal).recoverPending()
        assertFalse(incomplete.ok)
        assertTrue(incomplete.needsRecovery)
        assertEquals(saved, journal.load())
        terminated = true
        val recovered = DwpLabFlow(transport, journal).recoverPending()
        assertTrue(recovered.ok)
        assertEquals("m1", recovered.missionId)
        assertEquals("receipt1", recovered.executionReceipt)
        assertEquals("10", recovered.unitCost)
        assertTrue(recovered.completeCycle)
        assertNull(journal.load())
        assertEquals(1, calls.count { it == ("POST" to DwpApiV1.missionExecute("m1")) })
        assertTrue(calls.drop(count).all { it.first == "GET" })
    }

    @Test fun oversizedHttpResponseIsNotSuccessAndConnectionCloses() {
        var closed = false
        val transport = DwpLabTransport(DwpLabConfig("http://127.0.0.1:8769")) { url ->
            object : HttpURLConnection(url) {
                override fun connect() {}
                override fun usingProxy() = false
                override fun disconnect() { closed = true }
                override fun getResponseCode() = 200
                override fun getInputStream(): InputStream =
                    ByteArray(DWP_MAX_RESPONSE_BYTES + 1).inputStream()
            }
        }
        val result = transport.requestJson("GET", DwpApiV1.HEALTH, null, null)
        assertFalse(result.ok)
        assertEquals("lab_response_too_large", result.mode)
        assertEquals(200, result.statusCode)
        assertNull(result.body)
        assertTrue(closed)
    }
}
