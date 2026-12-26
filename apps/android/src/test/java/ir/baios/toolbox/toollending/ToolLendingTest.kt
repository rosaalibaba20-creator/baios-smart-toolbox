package ir.baios.toolbox.toollending

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolLendingTest {
    @Test
    fun seedItemsHaveDemoLabelsBothStatusesAndNoPhoneNumbers() {
        val seeds = ToolLendingDemoCatalog.seedItems
        assertTrue(seeds.size >= 4)
        val phonePattern = Regex("(09|\\+98|۰۹)[0-9۰-۹\\s-]{7,}")

        seeds.forEach { item ->
            assertTrue("Tool ${item.id} must be demo", item.isDemo)
            assertTrue("Tool ${item.id} name non-blank", item.name.isNotBlank())
            assertTrue("Tool ${item.id} neighborhood must mention نمایشی", item.neighborhood.contains(TOOL_LENDING_DEMO_LABEL))
            assertTrue("Tool ${item.id} loanDuration must mention نمایشی", item.loanDuration.contains(TOOL_LENDING_DEMO_LABEL))
            val combined = "${item.name} ${item.neighborhood} ${item.loanDuration}"
            assertFalse("Tool ${item.id} must not contain phone numbers", phonePattern.containsMatchIn(combined))
        }
        val ids = seeds.map { it.id }
        assertEquals("Tool IDs must be unique", ids.size, ids.toSet().size)
        assertTrue(seeds.any { it.status == ToolLoanStatus.AVAILABLE })
        assertTrue(seeds.any { it.status == ToolLoanStatus.RESERVED })
    }

    @Test
    fun searchAndStatusFilterWorkTogether() {
        val seeds = ToolLendingDemoCatalog.seedItems
        assertEquals(seeds.size, ToolLendingOps.filterItems(seeds).size)

        val byName = ToolLendingOps.filterItems(seeds, query = "دریل")
        assertEquals(listOf("tl-drill-cordless"), byName.map { it.id })

        val onlyAvailable = ToolLendingOps.filterItems(seeds, statusFilter = ToolLoanStatus.AVAILABLE.labelFa)
        assertTrue(onlyAvailable.isNotEmpty())
        assertTrue(onlyAvailable.all { it.status == ToolLoanStatus.AVAILABLE })

        val requested = setOf("tl-drill-cordless")
        val reservedWithMine = ToolLendingOps.filterItems(
            items = seeds,
            statusFilter = ToolLoanStatus.RESERVED.labelFa,
            requestedIds = requested
        )
        assertTrue(reservedWithMine.any { it.id == "tl-drill-cordless" })

        val mine = ToolLendingOps.filterItems(
            items = seeds,
            statusFilter = TOOL_LENDING_FILTER_MINE,
            requestedIds = requested
        )
        assertEquals(listOf("tl-drill-cordless"), mine.map { it.id })
    }

    @Test
    fun createLocalItemValidatesFieldsAndAddsDemoLabels() {
        assertNull(ToolLendingOps.createLocalItem(emptyList(), "  ", "محله", "۲ روز", ToolLoanStatus.AVAILABLE, 400).second)
        assertNull(ToolLendingOps.createLocalItem(emptyList(), "انبردست", "", "۲ روز", ToolLoanStatus.AVAILABLE, 400).second)
        assertNull(ToolLendingOps.createLocalItem(emptyList(), "انبردست", "محله", " ", ToolLoanStatus.AVAILABLE, 400).second)

        val (updated, created) = ToolLendingOps.createLocalItem(
            emptyList(),
            "انبردست چندکاره",
            "محله نمونه پارک",
            "2 روز",
            ToolLoanStatus.AVAILABLE,
            400
        )
        assertNotNull(created)
        assertEquals(1, updated.size)
        assertTrue(created!!.isDemo)
        assertTrue(created.isUserCreated)
        assertTrue(created.neighborhood.contains(TOOL_LENDING_DEMO_LABEL))
        assertEquals("۲ روز (نمایشی)", created.loanDuration)
    }

    @Test
    fun requestAndCancelLoanRespectReservedStatusAndDuplicates() {
        val seeds = ToolLendingDemoCatalog.seedItems
        assertFalse(ToolLendingOps.requestLoan(seeds, emptySet(), "unknown-tool").second)
        // Already reserved seed cannot be requested
        assertFalse(ToolLendingOps.requestLoan(seeds, emptySet(), "tl-wrench-set").second)

        val (reqs, added) = ToolLendingOps.requestLoan(seeds, emptySet(), "tl-ladder-step")
        assertTrue(added)
        assertFalse(ToolLendingOps.requestLoan(seeds, reqs, "tl-ladder-step").second)

        val encodedIds = ToolLendingOps.encodeIds(reqs)
        assertEquals(reqs, ToolLendingOps.decodeIds(encodedIds))

        val (afterCancel, removed) = ToolLendingOps.cancelLoan(reqs, "tl-ladder-step")
        assertTrue(removed)
        assertTrue(afterCancel.isEmpty())
        assertFalse(ToolLendingOps.cancelLoan(afterCancel, "tl-ladder-step").second)
    }

    @Test
    fun encodeAndDecodeItemsPreserveSpecialCharacters() {
        val (_, created) = ToolLendingOps.createLocalItem(
            emptyList(),
            "آچار | مخصوص",
            "محله \\ شرقی",
            "۳ روز",
            ToolLoanStatus.RESERVED,
            405
        )
        assertNotNull(created)
        val decoded = ToolLendingOps.decodeItems(ToolLendingOps.encodeItems(listOf(created!!)))
        assertEquals(1, decoded.size)
        assertEquals(created.name, decoded[0].name)
        assertEquals(created.neighborhood, decoded[0].neighborhood)
        assertEquals(created.loanDuration, decoded[0].loanDuration)
        assertEquals(ToolLoanStatus.RESERVED, decoded[0].status)
    }
}
