package ir.baios.toolbox.suite

import org.junit.Assert.*
import org.junit.Test

class SuiteTest {
    @Test fun allToolIdsUniqueAndAllFormsHaveExamples() {
        val all=EverydaySuite.entries
        assertEquals(120,all.size)
        assertEquals(all.size,all.map{it.id}.distinct().size)
        (formTools+extraFormTools.filter{!it.id.startsWith("baios.data-xml") }+unitTools).forEach { tool ->
            val values=tool.fields.map{it.example}
            val result=tool.calculate(values)
            assertTrue(tool.id,result.isNotBlank())
            tool.sampleExpected?.let{assertEquals(tool.id,it,result)}
        }
    }
    @Test fun simpleGlobAndXmlDoctypeBlocked() {
        assertTrue(globMatches("بایوس*", "بایوس ابزار"))
        assertFalse(globMatches("بایوس?", "بایوس ابزار"))
        assertTrue(runCatching { readSafeXml("<!DOCTYPE x><x/>") }.isFailure)
    }
    @Test fun csvQuotedCellsRoundTrip() {
        val rows=listOf(listOf("a","b,b"),listOf("one\nline","a\"b"))
        assertEquals(rows,parseCsv(encodeCsv(rows)))
    }
    @Test fun invalidInputsAndZeroDivisorRejected() {
        val tool=formTools.first{it.id=="baios.life-bill-split"}
        assertTrue(runCatching{tool.calculate(listOf("100","0"))}.isFailure)
        val p=generatePassword(20)
        assertEquals(20,p.length)
        assertTrue(p.any{it.isUpperCase()} && p.any{it.isLowerCase()} && p.any{it.isDigit()} && p.any{!it.isLetterOrDigit()})
    }
    @Test fun qrAndStopwatch() {
        val qr=QrTool.encode("https://example.com")
        assertTrue(qr.width>20)
        assertEquals("01:01:01.1",StopwatchTool.display(3661100))
    }
}
