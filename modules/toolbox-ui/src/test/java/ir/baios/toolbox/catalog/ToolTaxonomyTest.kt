package ir.baios.toolbox.catalog

import ir.baios.toolbox.converter.LengthTool
import ir.baios.toolbox.media.MediaSuite
import ir.baios.toolbox.productivity.ProductivitySuite
import ir.baios.toolbox.suite.EverydaySuite
import ir.baios.toolbox.suite.SuiteCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ToolTaxonomyTest {
    private val allSuiteTools = EverydaySuite.entries + MediaSuite.entries + ProductivitySuite.entries
    private val allToolIds: List<String> = listOf(LengthTool.id) + allSuiteTools.map { it.id }
    private val allToolIdSet: Set<String> = allToolIds.toSet()

    private val allDescriptors: List<CatalogDescriptor> = listOf(
        CatalogDescriptor(
            LengthTool.id,
            LengthTool.title,
            LengthTool.description,
            listOf("اندازه", "واحد", "متر", "سانتی", finalGroupOf(SuiteCategory.CONVERT).label) +
                listOfNotNull(workbenchForTool(LengthTool.id)?.title)
        )
    ) + allSuiteTools.map { tool ->
        val group = finalGroupOf(tool.category)
        val wb = workbenchForTool(tool.id)
        CatalogDescriptor(
            tool.id,
            tool.title,
            tool.description,
            tool.keywords + tool.category.label + group.label + listOfNotNull(wb?.title)
        )
    }

    @Test
    fun exactlyNineFinalGroupsCoverAll14OriginalCategoriesAndAll200Tools() {
        assertEquals(9, FinalToolGroup.entries.size)
        val coveredCategories = FinalToolGroup.entries.flatMap { it.categories }
        assertEquals(SuiteCategory.entries.size, coveredCategories.size)
        assertEquals(SuiteCategory.entries.toSet(), coveredCategories.toSet())

        val groupedToolCounts = FinalToolGroup.entries.associateWith { group ->
            (if (finalGroupOf(SuiteCategory.CONVERT) == group) 1 else 0) +
                allSuiteTools.count { finalGroupOf(it.category) == group }
        }
        assertEquals(200, groupedToolCounts.values.sum())
        FinalToolGroup.entries.forEach { group ->
            assertTrue("Group ${group.name} must not be empty", groupedToolCounts.getValue(group) > 0)
            assertTrue("Group ${group.name} must have a Persian label", group.label.isNotBlank())
        }
    }

    @Test
    fun everyToolRetainsIdTitleAndDirectLink() {
        assertEquals(200, allToolIds.size)
        assertEquals(200, allToolIdSet.size)
        assertEquals(200, allDescriptors.size)
        assertTrue(allDescriptors.all { it.id.isNotBlank() && it.title.isNotBlank() })

        allToolIds.forEach { id ->
            assertEquals("Direct link failed for $id", id, resolveDirectLink(id, allToolIdSet))
        }
        assertNull(resolveDirectLink("baios.non-existent", allToolIdSet))
        assertNull(resolveDirectLink(null, allToolIdSet))
        assertNull(resolveDirectLink("   ", allToolIdSet))
    }

    @Test
    fun everyToolIsSearchableByIdAndByTitle() {
        allDescriptors.forEach { descriptor ->
            val byId = findTools(allDescriptors, CatalogPage.ALL, descriptor.id, emptySet(), emptyList())
            assertTrue("Search by ID failed for ${descriptor.id}", byId.any { it.id == descriptor.id })

            val byTitle = findTools(allDescriptors, CatalogPage.ALL, descriptor.title, emptySet(), emptyList())
            assertTrue("Search by title failed for ${descriptor.id} (${descriptor.title})", byTitle.any { it.id == descriptor.id })
        }
    }

    @Test
    fun everySharedWorkbenchHasValidUniqueToolsAndDirectLink() {
        assertEquals(12, sharedWorkbenches.size)
        assertEquals(sharedWorkbenches.size, sharedWorkbenches.map { it.id }.toSet().size)

        val assignedTools = mutableSetOf<String>()
        sharedWorkbenches.forEach { wb ->
            assertTrue("Workbench ${wb.id} must contain at least 2 tools", wb.toolIds.size >= 2)
            assertEquals("Duplicate tool ID inside workbench ${wb.id}", wb.toolIds.size, wb.toolIds.toSet().size)
            assertTrue("Representative missing in ${wb.id}", wb.representativeToolId in wb.toolIds)
            assertEquals(wb.representativeToolId, resolveDirectLink(wb.id, allToolIdSet))

            wb.toolIds.forEach { toolId ->
                assertTrue("Unknown tool $toolId in workbench ${wb.id}", toolId in allToolIdSet)
                assertTrue("Tool $toolId assigned to more than one workbench", assignedTools.add(toolId))
                assertEquals(wb, workbenchForTool(toolId))
                val toolGroup = if (toolId == LengthTool.id) {
                    finalGroupOf(SuiteCategory.CONVERT)
                } else {
                    finalGroupOf(allSuiteTools.first { it.id == toolId }.category)
                }
                assertEquals("Workbench ${wb.id} group mismatch for $toolId", wb.group, toolGroup)
            }
        }
    }

    @Test
    fun everyGroupBuildsConsistentGroupedCatalogItemsWithoutDroppingTools() {
        val allGrouped = buildGroupedCatalogItems(allToolIds, null)
        val flattenedAll = allGrouped.flatMap { item ->
            when (item) {
                is CatalogItem.WorkbenchItem -> item.workbench.toolIds
                is CatalogItem.SingleToolItem -> listOf(item.toolId)
            }
        }
        assertEquals(200, flattenedAll.size)
        assertEquals(allToolIdSet, flattenedAll.toSet())
        assertEquals(sharedWorkbenches.size, allGrouped.filterIsInstance<CatalogItem.WorkbenchItem>().size)

        FinalToolGroup.entries.forEach { group ->
            val groupToolIds = allToolIds.filter { id ->
                if (id == LengthTool.id) {
                    finalGroupOf(SuiteCategory.CONVERT) == group
                } else {
                    finalGroupOf(allSuiteTools.first { it.id == id }.category) == group
                }
            }
            val items = buildGroupedCatalogItems(groupToolIds, group)
            val flattened = items.flatMap { item ->
                when (item) {
                    is CatalogItem.WorkbenchItem -> item.workbench.toolIds
                    is CatalogItem.SingleToolItem -> listOf(item.toolId)
                }
            }
            assertEquals("Tool count mismatch in group ${group.name}", groupToolIds.size, flattened.size)
            assertEquals("Tool set mismatch in group ${group.name}", groupToolIds.toSet(), flattened.toSet())

            val expectedWorkbenches = workbenchesInGroup(group).map { it.id }.toSet()
            val actualWorkbenches = items.filterIsInstance<CatalogItem.WorkbenchItem>().map { it.workbench.id }.toSet()
            assertEquals("Workbench mismatch in group ${group.name}", expectedWorkbenches, actualWorkbenches)
        }
    }

    @Test
    fun searchByEachWorkbenchTitleReturnsAllMembers() {
        sharedWorkbenches.forEach { wb ->
            val found = findTools(allDescriptors, CatalogPage.ALL, wb.title, emptySet(), emptyList()).map { it.id }.toSet()
            assertTrue(
                "Searching workbench '${wb.title}' must include all member tools",
                wb.toolIds.all { it in found }
            )
        }
    }

    @Test
    fun overlappingDomainsShareDedicatedWorkbenches() {
        val unitWb = workbenchForTool("baios.length-converter")
        assertNotNull(unitWb)
        assertEquals("wb.unit-converters", unitWb?.id)
        assertEquals(12, unitWb?.toolIds?.size)

        val imageWb = workbenchForTool("baios.image-resize")
        assertNotNull(imageWb)
        assertEquals("wb.image-studio", imageWb?.id)
        assertEquals(20, imageWb?.toolIds?.size)

        val pdfWb = workbenchForTool("baios.pdf-reader")
        assertNotNull(pdfWb)
        assertEquals("wb.pdf-studio", pdfWb?.id)
        assertEquals(15, pdfWb?.toolIds?.size)
    }
}
