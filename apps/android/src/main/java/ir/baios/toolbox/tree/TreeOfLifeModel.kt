package ir.baios.toolbox.tree

import android.content.Context
import java.util.UUID

const val TREE_DEMO_LABEL = "نمایشی"
const val TREE_MAX_TITLE = 60
const val TREE_MAX_BRANCH = 32
const val TREE_MAX_NOTE = 160

enum class TreeNodeKind(val code: String, val titleFa: String) {
    BRANCH("branch", "شاخه زندگی"),
    GOAL("goal", "هدف"),
    HABIT("habit", "عادت");

    companion object {
        fun fromCode(code: String?): TreeNodeKind =
            entries.firstOrNull { it.code == code } ?: GOAL
    }
}

data class TreeNode(
    val id: String,
    val title: String,
    val kind: TreeNodeKind,
    val branchName: String,
    val progressPercent: Int,
    val note: String = "",
    val isDemo: Boolean = false
)

/**
 * Starter synthetic nodes so the tree has a clear visual structure on first open.
 * Every starter node is explicitly labeled «نمایشی» and contains zero real user data.
 */
object TreeOfLifeDemoSeed {
    val starterNodes: List<TreeNode> = listOf(
        TreeNode(
            id = "seed-branch-health",
            title = "سلامت و نشاط",
            kind = TreeNodeKind.BRANCH,
            branchName = "سلامت",
            progressPercent = 60,
            note = "شاخه پایه برای پیاده‌روی و آرامش روزانه (نمونه نمایشی)",
            isDemo = true
        ),
        TreeNode(
            id = "seed-habit-walk",
            title = "پیاده‌روی کوتاه روزانه",
            kind = TreeNodeKind.HABIT,
            branchName = "سلامت",
            progressPercent = 50,
            note = "قدم‌زدن سبک و منظم در روز (نمونه نمایشی)",
            isDemo = true
        ),
        TreeNode(
            id = "seed-goal-reading",
            title = "خواندن کتاب در این ماه",
            kind = TreeNodeKind.GOAL,
            branchName = "رشد فردی",
            progressPercent = 40,
            note = "زمان‌بندی منظم مطالعه بدون عجله (نمونه نمایشی)",
            isDemo = true
        ),
        TreeNode(
            id = "seed-branch-family",
            title = "خانواده و آرامش خانه",
            kind = TreeNodeKind.BRANCH,
            branchName = "خانواده",
            progressPercent = 70,
            note = "وقت‌گذرانی باکیفیت در خانه (نمونه نمایشی)",
            isDemo = true
        )
    )
}

/**
 * Pure Kotlin operations and lossless text codec for «درخت زندگی».
 * Keeps zero Android framework dependencies so every rule is unit-testable on the JVM.
 */
object TreeOfLifeOps {
    private const val RECORD_SEP = '\n'
    private const val FIELD_SEP = '\t'

    fun toPersianDigits(input: String): String = input.map { ch ->
        if (ch in '0'..'9') '۰' + (ch - '0') else ch
    }.joinToString("")

    fun countLabel(count: Int): String = toPersianDigits(count.toString())

    fun percentLabel(percent: Int): String = "${toPersianDigits(clampProgress(percent).toString())}٪"

    fun clampProgress(value: Int): Int = value.coerceIn(0, 100)

    fun sanitizeSingleLine(raw: String, maxLen: Int): String =
        raw.replace(Regex("[\\r\\n\\t]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
            .take(maxLen)

    fun averageProgress(nodes: List<TreeNode>): Int {
        if (nodes.isEmpty()) return 0
        val total = nodes.sumOf { clampProgress(it.progressPercent) }
        return (total.toDouble() / nodes.size).toInt().coerceIn(0, 100)
    }

    fun filterNodes(nodes: List<TreeNode>, selectedKind: TreeNodeKind? = null): List<TreeNode> =
        if (selectedKind == null) nodes else nodes.filter { it.kind == selectedKind }

    fun groupByBranch(nodes: List<TreeNode>): List<Pair<String, List<TreeNode>>> {
        val grouped = linkedMapOf<String, MutableList<TreeNode>>()
        for (node in nodes) {
            val key = node.branchName.trim().ifBlank { "عمومی" }
            grouped.getOrPut(key) { mutableListOf() }.add(node)
        }
        return grouped.entries.map { it.key to it.value.toList() }
    }

    fun addNode(
        nodes: List<TreeNode>,
        title: String,
        kind: TreeNodeKind,
        branchName: String,
        initialProgress: Int = 0,
        note: String = "",
        id: String = UUID.randomUUID().toString()
    ): Pair<List<TreeNode>, TreeNode?> {
        val cleanTitle = sanitizeSingleLine(title, TREE_MAX_TITLE)
        if (cleanTitle.isBlank()) return nodes to null
        if (nodes.any { it.id == id }) return nodes to null
        val fallbackBranch = if (kind == TreeNodeKind.BRANCH) cleanTitle else "عمومی"
        val cleanBranch = sanitizeSingleLine(branchName, TREE_MAX_BRANCH).ifBlank { fallbackBranch }
        val cleanNote = sanitizeSingleLine(note, TREE_MAX_NOTE)
        val created = TreeNode(
            id = id,
            title = cleanTitle,
            kind = kind,
            branchName = cleanBranch,
            progressPercent = clampProgress(initialProgress),
            note = cleanNote,
            isDemo = false
        )
        return (nodes + created) to created
    }

    fun updateProgress(
        nodes: List<TreeNode>,
        nodeId: String,
        newProgress: Int
    ): Pair<List<TreeNode>, Boolean> {
        val clamped = clampProgress(newProgress)
        var changed = false
        val updated = nodes.map { node ->
            if (node.id == nodeId) {
                changed = true
                node.copy(progressPercent = clamped, isDemo = false)
            } else {
                node
            }
        }
        return updated to changed
    }

    fun removeNode(nodes: List<TreeNode>, nodeId: String): Pair<List<TreeNode>, Boolean> {
        val updated = nodes.filterNot { it.id == nodeId }
        return updated to (updated.size != nodes.size)
    }

    private fun escape(value: String): String =
        value
            .replace("\\", "\\\\")
            .replace("\t", "\\t")
            .replace("\n", "\\n")
            .replace("\r", "")

    private fun unescape(value: String): String {
        val sb = StringBuilder(value.length)
        var i = 0
        while (i < value.length) {
            val ch = value[i]
            if (ch == '\\' && i + 1 < value.length) {
                when (value[i + 1]) {
                    '\\' -> sb.append('\\')
                    't' -> sb.append('\t')
                    'n' -> sb.append('\n')
                    else -> sb.append(value[i + 1])
                }
                i += 2
            } else {
                sb.append(ch)
                i += 1
            }
        }
        return sb.toString()
    }

    fun encodeNodes(nodes: List<TreeNode>): String =
        nodes.joinToString(RECORD_SEP.toString()) { node ->
            listOf(
                escape(node.id),
                escape(node.kind.code),
                escape(node.title),
                escape(node.branchName),
                clampProgress(node.progressPercent).toString(),
                escape(node.note),
                if (node.isDemo) "1" else "0"
            ).joinToString(FIELD_SEP.toString())
        }

    fun decodeNodes(raw: String?): List<TreeNode> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.split(RECORD_SEP).mapNotNull { line ->
            if (line.isBlank()) return@mapNotNull null
            val parts = line.split(FIELD_SEP)
            if (parts.size < 7) return@mapNotNull null
            val id = unescape(parts[0]).trim()
            val title = sanitizeSingleLine(unescape(parts[2]), TREE_MAX_TITLE)
            if (id.isBlank() || title.isBlank()) return@mapNotNull null
            val kind = TreeNodeKind.fromCode(unescape(parts[1]))
            val branch = sanitizeSingleLine(unescape(parts[3]), TREE_MAX_BRANCH)
                .ifBlank { if (kind == TreeNodeKind.BRANCH) title else "عمومی" }
            val progress = clampProgress(parts[4].toIntOrNull() ?: 0)
            val note = sanitizeSingleLine(unescape(parts[5]), TREE_MAX_NOTE)
            val isDemo = parts[6] == "1"
            TreeNode(
                id = id,
                title = title,
                kind = kind,
                branchName = branch,
                progressPercent = progress,
                note = note,
                isDemo = isDemo
            )
        }
    }
}

/** Local-only SharedPreferences store. Zero data ever leaves the device. */
object LocalTreeOfLifeStore {
    private const val PREFS = "baios-tree-of-life"
    private const val KEY_NODES = "nodes-v1"
    private const val KEY_INITIALIZED = "initialized-v1"

    private fun prefs(context: Context) =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun load(context: Context): List<TreeNode> {
        val p = prefs(context)
        if (!p.getBoolean(KEY_INITIALIZED, false)) {
            return TreeOfLifeDemoSeed.starterNodes
        }
        return TreeOfLifeOps.decodeNodes(p.getString(KEY_NODES, null))
    }

    fun save(context: Context, nodes: List<TreeNode>) {
        prefs(context).edit()
            .putBoolean(KEY_INITIALIZED, true)
            .putString(KEY_NODES, TreeOfLifeOps.encodeNodes(nodes))
            .apply()
    }

    fun addNode(
        context: Context,
        title: String,
        kind: TreeNodeKind,
        branchName: String,
        initialProgress: Int,
        note: String
    ): TreeNode? {
        val (updated, created) = TreeOfLifeOps.addNode(
            nodes = load(context),
            title = title,
            kind = kind,
            branchName = branchName,
            initialProgress = initialProgress,
            note = note
        )
        if (created != null) {
            save(context, updated)
        }
        return created
    }

    fun updateProgress(context: Context, nodeId: String, newProgress: Int): Boolean {
        val (updated, changed) = TreeOfLifeOps.updateProgress(load(context), nodeId, newProgress)
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun removeNode(context: Context, nodeId: String): Boolean {
        val (updated, changed) = TreeOfLifeOps.removeNode(load(context), nodeId)
        if (changed) {
            save(context, updated)
        }
        return changed
    }

    fun restoreDemoStarter(context: Context): List<TreeNode> {
        save(context, TreeOfLifeDemoSeed.starterNodes)
        return TreeOfLifeDemoSeed.starterNodes
    }
}
