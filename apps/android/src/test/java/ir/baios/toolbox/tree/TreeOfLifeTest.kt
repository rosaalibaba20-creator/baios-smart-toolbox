package ir.baios.toolbox.tree

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TreeOfLifeTest {
    @Test
    fun demoStarterNodesAreClearlyMarkedDemoAndValid() {
        val starters = TreeOfLifeDemoSeed.starterNodes
        assertTrue(starters.size >= 3)
        starters.forEach { node ->
            assertTrue("Starter ${node.id} must be demo", node.isDemo)
            assertTrue("Starter ${node.id} note must mention نمایشی", node.note.contains(TREE_DEMO_LABEL))
            assertTrue("Starter ${node.id} progress in range", node.progressPercent in 0..100)
            assertTrue("Starter ${node.id} title not blank", node.title.isNotBlank())
        }
        assertEquals(starters.size, starters.map { it.id }.toSet().size)
        assertTrue(starters.any { it.kind == TreeNodeKind.BRANCH })
        assertTrue(starters.any { it.kind == TreeNodeKind.GOAL })
        assertTrue(starters.any { it.kind == TreeNodeKind.HABIT })
    }

    @Test
    fun addUpdateProgressAndDeleteWorkAndClampValues() {
        val (rejected, createdNull) = TreeOfLifeOps.addNode(
            nodes = emptyList(),
            title = "   ",
            kind = TreeNodeKind.GOAL,
            branchName = "سلامت",
            initialProgress = 50
        )
        assertTrue(rejected.isEmpty())
        assertNull(createdNull)

        val (afterBranch, branch) = TreeOfLifeOps.addNode(
            nodes = emptyList(),
            title = "سلامت جسم",
            kind = TreeNodeKind.BRANCH,
            branchName = "",
            initialProgress = 120,
            note = "توضیح کوتاه",
            id = "b1"
        )
        assertNotNull(branch)
        assertEquals("سلامت جسم", branch!!.branchName)
        assertEquals(100, branch.progressPercent)
        assertFalse(branch.isDemo)

        val (afterHabit, habit) = TreeOfLifeOps.addNode(
            nodes = afterBranch,
            title = "نوشیدن آب کافی",
            kind = TreeNodeKind.HABIT,
            branchName = "سلامت جسم",
            initialProgress = -20,
            id = "h1"
        )
        assertNotNull(habit)
        assertEquals(0, habit!!.progressPercent)
        assertEquals(50, TreeOfLifeOps.averageProgress(afterHabit))

        val (afterUpdate, updated) = TreeOfLifeOps.updateProgress(afterHabit, "h1", 80)
        assertTrue(updated)
        assertEquals(80, afterUpdate.first { it.id == "h1" }.progressPercent)
        assertEquals(90, TreeOfLifeOps.averageProgress(afterUpdate))

        assertFalse(TreeOfLifeOps.updateProgress(afterUpdate, "missing", 50).second)

        val (afterDelete, deleted) = TreeOfLifeOps.removeNode(afterUpdate, "b1")
        assertTrue(deleted)
        assertEquals(1, afterDelete.size)
        assertEquals("h1", afterDelete.single().id)
        assertFalse(TreeOfLifeOps.removeNode(afterDelete, "b1").second)
    }

    @Test
    fun codecAndFilteringRoundTripSafelyWithPersianAndEscapedChars() {
        val sample = listOf(
            TreeNode(
                id = "n1",
                title = "مطالعه\tروزانه",
                kind = TreeNodeKind.HABIT,
                branchName = "رشد\\فردی",
                progressPercent = 75,
                note = "خط اول\nخط دوم",
                isDemo = false
            ),
            TreeNode(
                id = "n2",
                title = "آرامش خانواده",
                kind = TreeNodeKind.BRANCH,
                branchName = "خانواده",
                progressPercent = 40,
                note = "نمونه نمایشی",
                isDemo = true
            )
        )
        val encoded = TreeOfLifeOps.encodeNodes(sample)
        val decoded = TreeOfLifeOps.decodeNodes(encoded)
        assertEquals(2, decoded.size)
        assertEquals("مطالعه روزانه", decoded[0].title)
        assertEquals("رشد\\فردی", decoded[0].branchName)
        assertEquals("خط اول خط دوم", decoded[0].note)
        assertEquals(75, decoded[0].progressPercent)
        assertFalse(decoded[0].isDemo)
        assertTrue(decoded[1].isDemo)

        assertEquals(1, TreeOfLifeOps.filterNodes(decoded, TreeNodeKind.HABIT).size)
        assertEquals(1, TreeOfLifeOps.filterNodes(decoded, TreeNodeKind.BRANCH).size)
        assertEquals(0, TreeOfLifeOps.filterNodes(decoded, TreeNodeKind.GOAL).size)
        assertEquals(2, TreeOfLifeOps.groupByBranch(decoded).size)
        assertEquals("۷۵٪", TreeOfLifeOps.percentLabel(75))
    }
}
