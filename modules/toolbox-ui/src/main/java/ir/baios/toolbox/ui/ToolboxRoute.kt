package ir.baios.toolbox.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

/** Standalone/embedded entry point. A host owns navigation, not the toolbox. */
@Composable
fun ToolboxRoute(initialToolId: String? = null, onClose: (() -> Unit)? = null) {
    ToolboxTheme {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            ToolboxApp(initialToolId = initialToolId, onClose = onClose)
        }
    }
}
