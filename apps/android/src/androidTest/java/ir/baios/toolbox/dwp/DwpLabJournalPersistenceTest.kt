package ir.baios.toolbox.dwp

import android.content.Context
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.util.UUID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DwpLabJournalPersistenceTest {
    @Test fun checkpointSurvivesJournalRecreationAndBlocksNewMission() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val name = "dwp_journal_test_" + UUID.randomUUID()
        try {
            val pending = DwpLabCheckpoint("http://127.0.0.1:8769", hireId = "h1",
                missionId = "m1", correlationId = "c1", lastKey = "k1", executeKey = "k1")
            val first = PrefsDwpLabJournal(context, name)
            assertTrue(first.begin(pending))
            val reopened = PrefsDwpLabJournal(context, name)
            assertEquals(pending, reopened.load())
            assertFalse(reopened.begin(pending.copy(missionId = "m2")))
            assertEquals(pending, reopened.load())
            reopened.clear()
            assertNull(PrefsDwpLabJournal(context, name).load())
            // Corrupt data must fail closed, not be interpreted as no pending mission.
            context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
                .putString("pending_v1", "bad json").commit()
            assertTrue(runCatching { PrefsDwpLabJournal(context, name).load() }.isFailure)
            assertTrue(runCatching { PrefsDwpLabJournal(context, name).begin(pending) }.isFailure)
        } finally {
            context.deleteSharedPreferences(name)
        }
    }
}
