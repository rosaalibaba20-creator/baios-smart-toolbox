package ir.baios.toolbox.tree

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import ir.baios.toolbox.nava.GlassScreen
import ir.baios.toolbox.ui.AuroraPalette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val TreeBg = AuroraPalette.Ink
private val TreeCard = AuroraPalette.ReadingPanel
private val TreeDeep = AuroraPalette.Inset
private val TreeGold = AuroraPalette.Lime
private val TreeSoftText = AuroraPalette.Text
private val TreeSaved = AuroraPalette.PaleLime

private data class PendingAdd(
    val title: String,
    val kind: TreeNodeKind,
    val branchName: String,
    val initialProgress: Int,
    val note: String
)

/**
 * Local-only screen for «درخت زندگی».
 * Lets the user add life branches, goals, and habits, update progress, and delete nodes on-device
 * with explicit touch confirmation.
 * Zero real user data, zero messages, zero calls, zero payments, zero orders, zero shop connections,
 * and zero data sent to any server.
 */
class TreeOfLifeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        setContent {
            GlassScreen {
                TreeOfLifeScreen(
                    context = this,
                    onBack = { finish() }
                )
            }
        }
    }
}

@Composable
private fun TreeOfLifeScreen(
    context: android.content.Context,
    onBack: () -> Unit
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        TreeOfLifeContent(context = context, onBack = onBack)
    }
}

@Composable
private fun TreeOfLifeContent(
    context: android.content.Context,
    onBack: () -> Unit
) {
    var nodes by remember { mutableStateOf(LocalTreeOfLifeStore.load(context)) }
    var selectedKind by remember { mutableStateOf<TreeNodeKind?>(null) }
    var showAddForm by remember { mutableStateOf(false) }
    var pendingAdd by remember { mutableStateOf<PendingAdd?>(null) }
    var pendingProgressNode by remember { mutableStateOf<TreeNode?>(null) }
    var pendingDeleteNode by remember { mutableStateOf<TreeNode?>(null) }
    var showRestoreConfirm by remember { mutableStateOf(false) }
    var feedback by remember { mutableStateOf<String?>(null) }

    val visibleNodes = remember(nodes, selectedKind) {
        TreeOfLifeOps.filterNodes(nodes, selectedKind)
    }
    val groupedBranches = remember(visibleNodes) {
        TreeOfLifeOps.groupByBranch(visibleNodes)
    }
    val overallProgress = remember(nodes) {
        TreeOfLifeOps.averageProgress(nodes)
    }
    val branchCount = remember(nodes) { nodes.count { it.kind == TreeNodeKind.BRANCH } }
    val goalCount = remember(nodes) { nodes.count { it.kind == TreeNodeKind.GOAL } }
    val habitCount = remember(nodes) { nodes.count { it.kind == TreeNodeKind.HABIT } }

    Surface(modifier = Modifier.fillMaxSize(), color = Color.Transparent) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        "درخت زندگی",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = TreeGold
                    )
                    Text(
                        "ثبت و پیگیری شاخه‌های زندگی، هدف‌ها و عادت‌ها فقط روی همین گوشی.",
                        fontSize = 12.sp,
                        color = TreeSoftText
                    )
                }
                TextButton(onClick = onBack) {
                    Text("بازگشت", color = TreeGold, fontSize = 15.sp)
                }
            }

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TreeGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, TreeGold.copy(alpha = 0.55f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "محلی روی گوشی — هیچ پیام، تماس، پرداخت، سفارش، اتصال به مغازه یا ارسال به سروری انجام نمی‌شود. موارد اولیه با برچسب «نمایشی» هستند و همه تغییرها با تأیید لمسی ذخیره می‌شوند.",
                    color = TreeGold,
                    fontSize = 12.sp,
                    modifier = Modifier.padding(12.dp)
                )
            }

            TreeVisualCard(
                nodes = nodes,
                overallProgress = overallProgress,
                branchCount = branchCount,
                goalCount = goalCount,
                habitCount = habitCount
            )

            feedback?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = TreeDeep,
                    border = BorderStroke(1.dp, TreeGold.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                }
            }

            Button(
                onClick = { showAddForm = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TreeGold)
            ) {
                Text(
                    "ثبت شاخه، هدف یا عادت تازه",
                    color = TreeBg,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item(key = "all") {
                    FilterChip(
                        selected = selectedKind == null,
                        onClick = { selectedKind = null },
                        label = { Text("همه (${TreeOfLifeOps.countLabel(nodes.size)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TreeGold,
                            selectedLabelColor = TreeBg,
                            labelColor = Color.White
                        )
                    )
                }
                items(TreeNodeKind.entries, key = { it.code }) { kind ->
                    val count = nodes.count { it.kind == kind }
                    FilterChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        label = { Text("${kind.titleFa} (${TreeOfLifeOps.countLabel(count)})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = TreeGold,
                            selectedLabelColor = TreeBg,
                            labelColor = Color.White
                        )
                    )
                }
            }

            if (groupedBranches.isEmpty()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = TreeCard,
                    border = BorderStroke(1.dp, TreeGold.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            if (selectedKind == null) {
                                "درخت زندگی هنوز موردی ندارد. می‌توانید شاخه، هدف یا عادت تازه ثبت کنید."
                            } else {
                                "در دسته «${selectedKind?.titleFa.orEmpty()}» موردی ثبت نشده است."
                            },
                            color = TreeSoftText,
                            fontSize = 13.sp
                        )
                        if (selectedKind == null) {
                            OutlinedButton(
                                onClick = { showRestoreConfirm = true },
                                border = BorderStroke(1.dp, TreeGold.copy(alpha = 0.7f)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("افزودن نمونه‌های نمایشی", color = TreeGold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                groupedBranches.forEach { (branchName, branchNodes) ->
                    BranchGroupCard(
                        branchName = branchName,
                        nodes = branchNodes,
                        onUpdateProgress = { pendingProgressNode = it },
                        onDelete = { pendingDeleteNode = it }
                    )
                }
            }
        }
    }

    if (showAddForm) {
        AddNodeFormDialog(
            onDismiss = { showAddForm = false },
            onProceedToConfirm = { request ->
                showAddForm = false
                pendingAdd = request
            }
        )
    }

    pendingAdd?.let { req ->
        AlertDialog(
            onDismissRequest = { pendingAdd = null },
            title = { Text("تأیید لمسی ثبت در درخت زندگی") },
            text = {
                Text(
                    "آیا «${req.title}» (${req.kind.titleFa}) در شاخه «${req.branchName}» " +
                        "با پیشرفت اولیه ${TreeOfLifeOps.percentLabel(req.initialProgress)} فقط روی همین گوشی ثبت شود؟\n\n" +
                        "هیچ داده‌ای به سرور ارسال نمی‌شود."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val created = LocalTreeOfLifeStore.addNode(
                            context = context,
                            title = req.title,
                            kind = req.kind,
                            branchName = req.branchName,
                            initialProgress = req.initialProgress,
                            note = req.note
                        )
                        nodes = LocalTreeOfLifeStore.load(context)
                        feedback = if (created != null) {
                            "«${created.title}» با تأیید لمسی روی همین گوشی به درخت زندگی اضافه شد."
                        } else {
                            "عنوان معتبر نبود؛ موردی ثبت نشد."
                        }
                        pendingAdd = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TreeGold)
                ) {
                    Text("تأیید و ثبت روی گوشی", color = TreeBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingAdd = null }) { Text("انصراف") }
            }
        )
    }

    pendingProgressNode?.let { node ->
        UpdateProgressConfirmDialog(
            node = node,
            onDismiss = { pendingProgressNode = null },
            onConfirm = { newProgress ->
                LocalTreeOfLifeStore.updateProgress(context, node.id, newProgress)
                nodes = LocalTreeOfLifeStore.load(context)
                feedback = "پیشرفت «${node.title}» با تأیید لمسی به ${TreeOfLifeOps.percentLabel(newProgress)} رسید."
                pendingProgressNode = null
            }
        )
    }

    pendingDeleteNode?.let { node ->
        AlertDialog(
            onDismissRequest = { pendingDeleteNode = null },
            title = { Text("تأیید لمسی حذف از درخت زندگی") },
            text = {
                Text("آیا «${node.title}» (${node.kind.titleFa}) از درخت زندگی روی همین گوشی حذف شود؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        LocalTreeOfLifeStore.removeNode(context, node.id)
                        nodes = LocalTreeOfLifeStore.load(context)
                        feedback = "«${node.title}» از درخت زندگی روی گوشی حذف شد."
                        pendingDeleteNode = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFB33A3A))
                ) {
                    Text("تأیید و حذف", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteNode = null }) { Text("انصراف") }
            }
        )
    }

    if (showRestoreConfirm) {
        AlertDialog(
            onDismissRequest = { showRestoreConfirm = false },
            title = { Text("تأیید لمسی افزودن نمونه‌های نمایشی") },
            text = {
                Text("آیا نمونه‌های نمایشی اولیه فقط روی همین گوشی در درخت زندگی قرار گیرند؟")
            },
            confirmButton = {
                Button(
                    onClick = {
                        nodes = LocalTreeOfLifeStore.restoreDemoStarter(context)
                        feedback = "نمونه‌های نمایشی با تأیید لمسی روی همین گوشی اضافه شدند."
                        showRestoreConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TreeGold)
                ) {
                    Text("تأیید و افزودن", color = TreeBg)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRestoreConfirm = false }) { Text("انصراف") }
            }
        )
    }
}

@Composable
private fun TreeVisualCard(
    nodes: List<TreeNode>,
    overallProgress: Int,
    branchCount: Int,
    goalCount: Int,
    habitCount: Int
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = TreeCard),
        border = BorderStroke(1.5.dp, TreeGold.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
            ) {
                val w = size.width
                val h = size.height
                val centerX = w / 2f
                val groundY = h * 0.88f
                val trunkTopY = h * 0.42f

                // Ground glow line
                drawLine(
                    color = TreeGold.copy(alpha = 0.35f),
                    start = Offset(w * 0.18f, groundY),
                    end = Offset(w * 0.82f, groundY),
                    strokeWidth = 4f,
                    cap = StrokeCap.Round
                )

                // Canopy aura scaled slightly by average progress
                val auraRadius = h * (0.28f + 0.10f * (overallProgress / 100f))
                drawCircle(
                    color = TreeGold.copy(alpha = 0.10f + 0.08f * (overallProgress / 100f)),
                    radius = auraRadius,
                    center = Offset(centerX, h * 0.36f)
                )

                // Trunk
                val trunkPath = Path().apply {
                    moveTo(centerX - 10f, groundY)
                    quadraticTo(centerX - 4f, h * 0.65f, centerX - 3f, trunkTopY)
                    lineTo(centerX + 3f, trunkTopY)
                    quadraticTo(centerX + 4f, h * 0.65f, centerX + 10f, groundY)
                    close()
                }
                drawPath(trunkPath, color = TreeGold.copy(alpha = 0.82f))

                // Main curved branches
                val branches = listOf(
                    Triple(centerX, h * 0.56f, Offset(centerX - w * 0.24f, h * 0.32f)),
                    Triple(centerX, h * 0.56f, Offset(centerX + w * 0.24f, h * 0.32f)),
                    Triple(centerX, h * 0.47f, Offset(centerX - w * 0.16f, h * 0.19f)),
                    Triple(centerX, h * 0.47f, Offset(centerX + w * 0.16f, h * 0.19f)),
                    Triple(centerX, h * 0.42f, Offset(centerX, h * 0.14f))
                )
                branches.forEach { (sx, sy, end) ->
                    val mid = Offset((sx + end.x) / 2f, (sy + end.y) / 2f - 10f)
                    val path = Path().apply {
                        moveTo(sx, sy)
                        quadraticTo(mid.x, mid.y, end.x, end.y)
                    }
                    drawPath(
                        path = path,
                        color = TreeSaved.copy(alpha = 0.65f),
                        style = Stroke(width = 4.5f, cap = StrokeCap.Round)
                    )
                }

                // Leaf/node dots reflecting actual saved tree items (up to 12 for clarity)
                val plotted = nodes.take(12)
                if (plotted.isEmpty()) {
                    drawCircle(
                        color = TreeGold.copy(alpha = 0.35f),
                        radius = 8f,
                        center = Offset(centerX, h * 0.16f)
                    )
                } else {
                    plotted.forEachIndexed { idx, node ->
                        val angle = -PI * 0.88 + (PI * 0.76) * (
                            if (plotted.size == 1) 0.5 else idx.toDouble() / (plotted.size - 1)
                        )
                        val ring = if (idx % 2 == 0) 1f else 0.74f
                        val rx = w * 0.28f * ring
                        val ry = h * 0.30f * ring
                        val pt = Offset(
                            centerX + (cos(angle) * rx).toFloat(),
                            h * 0.45f + (sin(angle) * ry).toFloat()
                        )
                        val p = TreeOfLifeOps.clampProgress(node.progressPercent) / 100f
                        drawCircle(
                            color = TreeGold.copy(alpha = 0.22f + 0.78f * p),
                            radius = 9f + 7f * p,
                            center = pt
                        )
                        drawCircle(
                            color = Color.White.copy(alpha = 0.35f + 0.55f * p),
                            radius = 4f,
                            center = pt
                        )
                    }
                }
            }

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "رشد کلی درخت",
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    TreeOfLifeOps.percentLabel(overallProgress),
                    color = TreeGold,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            LinearProgressIndicator(
                progress = { overallProgress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(8.dp)),
                color = TreeGold,
                trackColor = TreeDeep
            )

            Text(
                "شاخه‌ها: ${TreeOfLifeOps.countLabel(branchCount)} • " +
                    "هدف‌ها: ${TreeOfLifeOps.countLabel(goalCount)} • " +
                    "عادت‌ها: ${TreeOfLifeOps.countLabel(habitCount)}",
                color = TreeSoftText,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun BranchGroupCard(
    branchName: String,
    nodes: List<TreeNode>,
    onUpdateProgress: (TreeNode) -> Unit,
    onDelete: (TreeNode) -> Unit
) {
    val branchProgress = remember(nodes) { TreeOfLifeOps.averageProgress(nodes) }
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = TreeCard),
        border = BorderStroke(1.2.dp, TreeGold.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "شاخه: $branchName",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    color = TreeGold
                )
                Text(
                    TreeOfLifeOps.percentLabel(branchProgress),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TreeSaved
                )
            }

            nodes.forEach { node ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    // Simple RTL tree connector bar
                    Box(
                        modifier = Modifier
                            .width(3.dp)
                            .height(84.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(TreeGold.copy(alpha = 0.5f))
                    )
                    Spacer(Modifier.width(10.dp))
                    TreeNodeCard(
                        node = node,
                        onUpdateProgress = { onUpdateProgress(node) },
                        onDelete = { onDelete(node) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TreeNodeCard(
    node: TreeNode,
    onUpdateProgress: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = TreeDeep,
        border = BorderStroke(1.dp, TreeGold.copy(alpha = 0.28f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        node.kind.titleFa,
                        fontSize = 11.sp,
                        color = TreeGold,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        node.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (node.isDemo) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = TreeGold.copy(alpha = 0.22f)
                        ) {
                            Text(
                                TREE_DEMO_LABEL,
                                color = TreeGold,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Text(
                        TreeOfLifeOps.percentLabel(node.progressPercent),
                        color = TreeSaved,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            if (node.note.isNotBlank()) {
                Text(node.note, color = TreeSoftText, fontSize = 12.sp)
            }

            LinearProgressIndicator(
                progress = { TreeOfLifeOps.clampProgress(node.progressPercent) / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(6.dp)),
                color = TreeGold,
                trackColor = TreeBg.copy(alpha = 0.7f)
            )

            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onUpdateProgress,
                    colors = ButtonDefaults.buttonColors(containerColor = TreeGold),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("به‌روزرسانی پیشرفت", color = TreeBg, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, Color(0xFFE57373))
                ) {
                    Text("حذف", color = Color(0xFFFFB4B4), fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
private fun AddNodeFormDialog(
    onDismiss: () -> Unit,
    onProceedToConfirm: (PendingAdd) -> Unit
) {
    var kind by remember { mutableStateOf(TreeNodeKind.GOAL) }
    var title by remember { mutableStateOf("") }
    var branchName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var progress by remember { mutableIntStateOf(0) }
    var errorText by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("ثبت مورد جدید در درخت زندگی") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(TreeNodeKind.entries, key = { it.code }) { option ->
                        FilterChip(
                            selected = kind == option,
                            onClick = { kind = option },
                            label = { Text(option.titleFa, fontSize = 12.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TreeGold,
                                selectedLabelColor = TreeBg
                            )
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = {
                        title = it.take(TREE_MAX_TITLE)
                        errorText = null
                    },
                    label = { Text("عنوان (مثلاً ورزش صبحگاهی)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = branchName,
                    onValueChange = { branchName = it.take(TREE_MAX_BRANCH) },
                    label = { Text("نام شاخه (مثلاً سلامت، خانواده)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it.take(TREE_MAX_NOTE) },
                    label = { Text("یادداشت کوتاه (اختیاری)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    "پیشرفت اولیه: ${TreeOfLifeOps.percentLabel(progress)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0, 25, 50, 75, 100), key = { it }) { preset ->
                        FilterChip(
                            selected = progress == preset,
                            onClick = { progress = preset },
                            label = { Text(TreeOfLifeOps.percentLabel(preset), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TreeGold,
                                selectedLabelColor = TreeBg
                            )
                        )
                    }
                }
                errorText?.let {
                    Text(it, color = Color(0xFFFF8A80), fontSize = 12.sp)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = TreeOfLifeOps.sanitizeSingleLine(title, TREE_MAX_TITLE)
                    if (cleanTitle.isBlank()) {
                        errorText = "لطفاً عنوان را بنویس."
                    } else {
                        val fallbackBranch = if (kind == TreeNodeKind.BRANCH) cleanTitle else "عمومی"
                        val cleanBranch = TreeOfLifeOps.sanitizeSingleLine(branchName, TREE_MAX_BRANCH)
                            .ifBlank { fallbackBranch }
                        onProceedToConfirm(
                            PendingAdd(
                                title = cleanTitle,
                                kind = kind,
                                branchName = cleanBranch,
                                initialProgress = progress,
                                note = TreeOfLifeOps.sanitizeSingleLine(note, TREE_MAX_NOTE)
                            )
                        )
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = TreeGold)
            ) {
                Text("ادامه و تأیید", color = TreeBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}

@Composable
private fun UpdateProgressConfirmDialog(
    node: TreeNode,
    onDismiss: () -> Unit,
    onConfirm: (Int) -> Unit
) {
    var selected by remember(node.id) { mutableIntStateOf(TreeOfLifeOps.clampProgress(node.progressPercent)) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("تأیید لمسی به‌روزرسانی پیشرفت") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "«${node.title}» (${node.kind.titleFa})\n" +
                        "پیشرفت فعلی: ${TreeOfLifeOps.percentLabel(node.progressPercent)} ← " +
                        "جدید: ${TreeOfLifeOps.percentLabel(selected)}"
                )
                LinearProgressIndicator(
                    progress = { selected / 100f },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(8.dp)),
                    color = TreeGold,
                    trackColor = TreeDeep
                )
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    OutlinedButton(
                        onClick = { selected = TreeOfLifeOps.clampProgress(selected - 10) },
                        modifier = Modifier.weight(1f)
                    ) { Text("۱۰٪-", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { selected = TreeOfLifeOps.clampProgress(selected + 10) },
                        modifier = Modifier.weight(1f)
                    ) { Text("۱۰٪+", fontSize = 11.sp) }
                    OutlinedButton(
                        onClick = { selected = TreeOfLifeOps.clampProgress(selected + 25) },
                        modifier = Modifier.weight(1f)
                    ) { Text("۲۵٪+", fontSize = 11.sp) }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0, 25, 50, 75, 100), key = { it }) { preset ->
                        FilterChip(
                            selected = selected == preset,
                            onClick = { selected = preset },
                            label = { Text(TreeOfLifeOps.percentLabel(preset), fontSize = 11.sp) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = TreeGold,
                                selectedLabelColor = TreeBg
                            )
                        )
                    }
                }
                Text(
                    "ذخیره فقط روی همین گوشی انجام می‌شود؛ هیچ داده‌ای ارسال نمی‌شود.",
                    fontSize = 11.sp,
                    color = TreeSoftText
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selected) },
                colors = ButtonDefaults.buttonColors(containerColor = TreeGold)
            ) {
                Text("تأیید و ذخیره", color = TreeBg)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("انصراف") }
        }
    )
}
