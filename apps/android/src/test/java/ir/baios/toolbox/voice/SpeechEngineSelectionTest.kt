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

    private fun option(id: String, ready: Boolean = true) =
        SpeechEngineOption(id = id, labelFa = id, detailFa = "", ready = ready)

    @Test fun unavailableSettingsChoiceAutomaticallyUsesNextReadyModel() {
        val options = listOf(
            option("default", ready = false),
            option("tinyasr"),
            option("com.example/.SpeechService"),
        )
        assertEquals(
            listOf("tinyasr", "com.example/.SpeechService"),
            SpeechEngineSelection.fallbackOrder("default", options).map { it.id },
        )
        assertEquals(
            listOf("default", "com.example/.SpeechService"),
            SpeechEngineSelection.fallbackOrder(
                "tinyasr",
                listOf(option("default"), option("tinyasr", ready = false), option("com.example/.SpeechService")),
            ).map { it.id },
        )
    }

    @Test fun failedModelIsSkippedForNextReadyModel() {
        val options = listOf(option("default"), option("tinyasr"), option("com.example/.SpeechService"))
        assertEquals(
            listOf("tinyasr", "com.example/.SpeechService"),
            SpeechEngineSelection.fallbackOrder("default", options, failedIds = setOf("default"))
                .map { it.id },
        )
    }
}
