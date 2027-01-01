package ir.baios.toolbox.tinyasr

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.util.zip.GZIPOutputStream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class TinyAsrFileInstallTest {
    @get:Rule val folder = TemporaryFolder()

    @Test fun oversizedGzipAndInvalidModelPreservePreviousFile() {
        val target = folder.newFile("model.tzf").apply { writeText("old") }
        val compressed = ByteArrayOutputStream().apply {
            GZIPOutputStream(this).use { it.write(ByteArray(64)) }
        }.toByteArray()
        assertTrue(runCatching {
            installTinyAsrFile(compressed.inputStream(), target, 8, { true })
        }.isFailure)
        assertTrue(runCatching {
            installTinyAsrFile("bad".byteInputStream(), target, 8, { false })
        }.isFailure)
        assertEquals("old", target.readText())
        assertEquals(listOf("model.tzf"), folder.root.list()!!.toList())
    }

    @Test fun failedReplacementPreservesPreviousFileAndCleansTemp() {
        val target = folder.newFile("model.tzf").apply { writeText("old") }
        assertTrue(runCatching {
            installTinyAsrFile("new".byteInputStream(), target, 8, { it == 3L },
                replace = { _, _ -> throw IOException("simulated move failure") })
        }.isFailure)
        assertEquals("old", target.readText())
        assertEquals(listOf("model.tzf"), folder.root.list()!!.toList())
    }

    @Test fun tamperedSameSizeModelIsRejectedAndPreviousPreserved() {
        val target = folder.newFile("model.tzf").apply { writeText("old") }
        // Hash of "new"; a same-sized tampered file must not replace "old".
        val newHash = java.security.MessageDigest.getInstance("SHA-256")
            .digest("new".toByteArray()).joinToString("") { "%02x".format(it) }
        assertTrue(runCatching {
            installTinyAsrFile("bad".byteInputStream(), target, 8, { it == 3L }, newHash)
        }.isFailure)
        assertEquals("old", target.readText())
        assertEquals(3L, installTinyAsrFile("new".byteInputStream(), target, 8, { it == 3L }, newHash))
        assertEquals("new", target.readText())
    }

    @Test fun validModelAtomicallyReplacesPreviousFile() {
        val target = folder.newFile("model.tzf").apply { writeText("old") }
        assertEquals(3L, installTinyAsrFile("new".byteInputStream(), target, 8, { it == 3L }))
        assertEquals("new", target.readText())
        assertEquals(listOf("model.tzf"), folder.root.list()!!.toList())
    }
}
