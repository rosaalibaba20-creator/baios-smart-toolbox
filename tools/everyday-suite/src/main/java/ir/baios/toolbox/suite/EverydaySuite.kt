package ir.baios.toolbox.suite

/** Read only the implemented tools: no backlog item is exposed as a working tool. */
object EverydaySuite {
    val entries: List<CategorizedTool> = formTools + extraFormTools + unitTools + listOf(QrTool, StopwatchTool)
}
