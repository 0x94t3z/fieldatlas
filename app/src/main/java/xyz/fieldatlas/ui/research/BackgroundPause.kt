package xyz.fieldatlas.ui.research

import androidx.compose.runtime.compositionLocalOf

/**
 * Some phones freeze an app a few seconds after it leaves the screen, foreground service and wake lock or not
 * (Transsion's power manager on an Infinix did on 6 Dec 2026), and an answer then stops until the app is opened
 * again. The app cannot prevent that, so it notices it: a tick that should come every second arrives far behind
 * the clock while the app is away. A phone that did this once is remembered, and people are told to keep the app
 * open rather than promised that it keeps going.
 */
internal object BackgroundPause {
    const val TICK_MILLIS = 1_000L

    // Far above the lateness a busy phone gives a one-second tick while the model writes, so only a real stop counts.
    const val GAP_MILLIS = 10_000L

    fun paused(previousTickMillis: Long, nowMillis: Long, appVisible: Boolean): Boolean =
        !appVisible && nowMillis - previousTickMillis >= GAP_MILLIS
}

/** Whether this phone pauses answers while the app is away; the in-progress line then says to keep the app open. */
val LocalPausesInBackground = compositionLocalOf { false }
