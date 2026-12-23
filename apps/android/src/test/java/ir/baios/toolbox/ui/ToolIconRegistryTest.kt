package ir.baios.toolbox.ui

import ir.baios.toolbox.converter.LengthTool
import ir.baios.toolbox.suite.EverydaySuite
import ir.baios.toolbox.media.MediaSuite
import ir.baios.toolbox.productivity.ProductivitySuite
import org.junit.Assert.*
import org.junit.Test

class ToolIconRegistryTest {
    @Test fun everyRegisteredToolHasAnIcon() {
        val ids = listOf(LengthTool.id) + (EverydaySuite.entries + MediaSuite.entries + ProductivitySuite.entries).map { it.id }
        assertEquals(131, ids.size)
        assertEquals(131, ids.toSet().size)
        assertEquals(ids.toSet(), toolIcons.keys)
        assertTrue(toolIcons.values.all { it != 0 })
    }
}
