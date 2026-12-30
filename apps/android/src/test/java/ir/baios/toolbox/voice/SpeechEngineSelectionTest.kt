package ir.baios.toolbox.voice

import org.junit.Assert.assertEquals
import org.junit.Test

class SpeechEngineSelectionTest {
    private val available = listOf("default", "tinyasr", "com.example/.SpeechService")

    @Test fun savedInstalledModelWins() {
        assertEquals(
            "com.example/.SpeechService",
            SpeechEngineSelection.resolve("com.example/.SpeechService", available, tinyReady = true),
        )
        assertEquals(
            "default",
            SpeechEngineSelection.resolve("default", available, tinyReady = true),
        )
    }

    @Test fun uninstalledSavedModelFallsBackToDefault() {
        assertEquals(
            "default",
            SpeechEngineSelection.resolve("gone/.Service", available, tinyReady = true),
        )
    }

    @Test fun firstRunKeepsReadyTinyAsrBehaviour() {
        assertEquals("tinyasr", SpeechEngineSelection.resolve(null, available, tinyReady = true))
        assertEquals("default", SpeechEngineSelection.resolve(null, available, tinyReady = false))
    }
}
