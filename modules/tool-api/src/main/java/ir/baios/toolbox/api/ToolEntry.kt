package ir.baios.toolbox.api

import androidx.compose.runtime.Composable

/** Implementations must not depend on the host application or its private storage. */
interface ToolEntry {
    val id: String
    val title: String
    val description: String

    @Composable
    fun Content()
}
