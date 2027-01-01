package ir.baios.toolbox.onboarding

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingTourModelTest {
    @Test fun definesFiveCoreTabsInOrder() {
        assertEquals(5, OnboardingOps.steps.size)
        assertEquals(
            listOf("home", "assistant", "schedule", "toolbox", "baios"),
            OnboardingOps.steps.map { it.id }
        )
        assertTrue(OnboardingOps.steps.all { it.titleFa.isNotBlank() && it.summaryFa.isNotBlank() && it.detailFa.isNotBlank() })
    }

    @Test fun nextPreviousGoToSkipCompleteAndRestartWork() {
        var s = OnboardingState()
        assertEquals(OnboardingStatus.NOT_STARTED, s.status)
        assertEquals(0, s.lastStepIndex)

        // Cannot go before step 0.
        s = OnboardingOps.previous(s)
        assertEquals(0, s.lastStepIndex)

        // Advance step by step until last completes.
        s = OnboardingOps.next(s)
        assertEquals(1, s.lastStepIndex)
        s = OnboardingOps.goTo(s, 4)
        assertEquals(4, s.lastStepIndex)
        s = OnboardingOps.next(s)
        assertEquals(OnboardingStatus.COMPLETED, s.status)
        assertEquals(4, s.lastStepIndex)

        // Go back clamped and skip.
        val skipped = OnboardingOps.skip(OnboardingOps.goTo(OnboardingState(), 2))
        assertEquals(OnboardingStatus.SKIPPED, skipped.status)
        assertEquals(2, skipped.lastStepIndex)

        // Restart always returns cleanly to start.
        val restarted = OnboardingOps.restart()
        assertEquals(OnboardingStatus.NOT_STARTED, restarted.status)
        assertEquals(0, restarted.lastStepIndex)

        // Out-of-bounds indices clamp safely.
        assertEquals(0, OnboardingOps.goTo(s, -5).lastStepIndex)
        assertEquals(4, OnboardingOps.goTo(s, 99).lastStepIndex)
    }

    @Test fun encodeDecodeRoundTripAndInvalidFallback() {
        val completed = OnboardingState(OnboardingStatus.COMPLETED, 4)
        assertEquals(completed, OnboardingOps.decode(OnboardingOps.encode(completed)))

        val skipped = OnboardingState(OnboardingStatus.SKIPPED, 2)
        assertEquals(skipped, OnboardingOps.decode(OnboardingOps.encode(skipped)))

        assertEquals(OnboardingState(), OnboardingOps.decode(null))
        assertEquals(OnboardingState(), OnboardingOps.decode("corrupt"))
        assertEquals(OnboardingState(), OnboardingOps.decode("v9|completed|3"))
        assertEquals(OnboardingState(OnboardingStatus.NOT_STARTED, 4), OnboardingOps.decode("v1|bad|99"))
    }
}
