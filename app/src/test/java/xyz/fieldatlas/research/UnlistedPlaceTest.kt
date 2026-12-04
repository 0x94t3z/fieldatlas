package xyz.fieldatlas.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Place questions from the 3 Dec 2026 feedback: answered from listings, or plainly not, never by a model's guess. */
class UnlistedPlaceTest {
    private fun listing(id: String, place: String, description: String) = Evidence(
        "wv-place-14066-$id", "wv-place-14066-$id:0000", "Haparanda — $place", "https://en.wikivoyage.org/w/index.php?oldid=5298836",
        "Destination: Haparanda\nCategory: Eat\nPlace: $place\nDescription: $description\nSource page revision: 2026-06-26", -10.0,
    )
    private val minerva = listing("0020", "Minerva", "A cosy café and lunch restaurant.")
    private val max = listing("0022", "MAX", "A hamburger restaurant with all sorts of freshly made hamburgers and salads.")

    @Test fun aCuisineOrDishMakesItAPlaceQuestion() {
        for (question in listOf("chinese restaurants in haparanda", "Japanese restaurants in Kiruna", "vietnamese restaurants in Hanoi",
                "where can i get sushi in haparanda", "where can I eat pizza in Rome", "vegan restaurants in haparanda")) {
            assertTrue(question, VenueLookup.isPlaceLookup(question))
            assertTrue(question, VenueLookup.asksForBusinesses(question))
        }
    }

    @Test fun aQuestionAboutADishOrAboutRestaurantsIsNot() {
        for (question in listOf("which fish is used in sushi", "how do I make sushi rice", "can restaurants in Japan refuse tips",
                "why are restaurants in Paris closed in August")) {
            assertFalse(question, VenueLookup.isPlaceLookup(question))
        }
    }

    @Test fun nothingListedNamesTheTownAndItsPlacesToEat() {
        val result = VenueLookup.nothingListed("where can i get sushi in haparanda", "haparanda", listOf(minerva, max))
        assertTrue(result.answer, result.answer.startsWith("Nothing in your saved listings for Haparanda matches what you asked."))
        assertTrue(result.answer, "**MAX**" in result.answer && "**Minerva**" in result.answer)
        assertEquals(setOf(minerva, max), result.sources.toSet())
    }

    @Test fun nothingListedWithoutPlacesToEatSaysSo() {
        val result = VenueLookup.nothingListed("vegan food in pajala", "pajala", emptyList())
        assertEquals("Nothing in your saved listings for Pajala matches what you asked. They list no places to eat there either.", result.answer)
        assertTrue(result.sources.isEmpty())
    }

    @Test fun aTownNoListingHoldsIsNamedAsUncovered() {
        val result = VenueLookup.nothingListed("vegan restaurants in atlantis", null, emptyList())
        assertTrue(result.answer, result.answer.startsWith("No saved place listing matches this, so I can't name somewhere."))
        assertTrue(result.sources.isEmpty())
    }

    @Test fun aGuidesOwnTextIsLeftForTheCitedAnswer() {
        val section = Evidence("wv-hanoi", "wv-hanoi:0", "Hanoi — Sleep", "https://en.wikivoyage.org/w/index.php?oldid=1",
            "Hostels in Hanoi: Hanoi Backpackers Hostel in the Old Quarter has dorm beds.", 0.0)
        assertTrue(VenueLookup.onlyListings(emptyList()))
        assertTrue(VenueLookup.onlyListings(listOf(minerva, max)))
        assertFalse(VenueLookup.onlyListings(listOf(max, section)))
    }
}
