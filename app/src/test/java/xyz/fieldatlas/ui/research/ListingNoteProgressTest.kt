package xyz.fieldatlas.ui.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bar on the note under a list of places: how far the model's read has come (3 Dec 2026). */
class ListingNoteProgressTest {
    @Test fun theBarFillsAsTheModelReadsThenWrites() {
        assertEquals(0f, listingNoteProgress(null, 0), 0.001f)
        assertEquals(0.375f, listingNoteProgress(256 to 512, 0), 0.001f)
        assertEquals(0.75f, listingNoteProgress(512 to 512, 0), 0.001f)
        // Once it writes, the reading is done, whatever the engine last reported.
        assertEquals(0.875f, listingNoteProgress(256 to 512, 40), 0.001f)
        assertTrue("never full while the note is still to come", listingNoteProgress(512 to 512, 400) < 1f)
        assertEquals(0f, listingNoteProgress(0 to 0, 0), 0.001f)
    }
}
