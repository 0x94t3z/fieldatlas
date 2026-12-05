package xyz.fieldatlas.ui.research

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPauseTest {
    @Test
    fun aLongStopWhileAwayIsAPause() {
        assertTrue(BackgroundPause.paused(previousTickMillis = 1_000, nowMillis = 41_000, appVisible = false))
        assertTrue(BackgroundPause.paused(previousTickMillis = 1_000, nowMillis = 11_000, appVisible = false))
    }

    @Test
    fun aLateTickOrAStopOnScreenIsNot() {
        // A busy phone delays a one-second tick by a few seconds while the model writes.
        assertFalse(BackgroundPause.paused(previousTickMillis = 1_000, nowMillis = 6_500, appVisible = false))
        // On screen the app is not frozen by the phone; a stall there is not the background pause.
        assertFalse(BackgroundPause.paused(previousTickMillis = 1_000, nowMillis = 41_000, appVisible = true))
    }
}
