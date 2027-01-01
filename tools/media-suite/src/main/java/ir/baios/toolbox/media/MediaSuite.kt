package ir.baios.toolbox.media

import ir.baios.toolbox.api.RichToolEntry

object MediaSuite {
    val entries: List<RichToolEntry> = ImageMode.entries.map { ImageTool(it) } +
        listOf(MultiImageTool(true), MultiImageTool(false)) +
        PdfMode.entries.map { PdfTool(it) } + ImagesPdfTool + PdfExtras.entries + WaveSuite.entries + AvSuite.entries
}
