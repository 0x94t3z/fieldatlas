package xyz.fieldatlas.research

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import kotlinx.coroutines.flow.toList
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

    @Test fun withNoPlaceCollectionItSaysSoInsteadOfBlamingTheSpelling() {
        val result = VenueLookup.nothingListed("vegan restaurants in haparanda", null, emptyList(), placesInstalled = false)
        assertEquals("No place collection is on this phone, so I can't name somewhere. Places come from the Vegan places, " +
            "Travel places and Essentials collections: add one in Library.", result.answer)
        assertTrue(result.sources.isEmpty())
        // With place collections installed, an unknown town is still asked about by name.
        assertTrue(VenueLookup.nothingListed("vegan restaurants in atlantis", null, emptyList(), placesInstalled = true).answer
            .contains("name the town, check its spelling"))
    }

    @Test fun noPlaceCollectionAnswersAtOnceWithoutTheModel() = kotlinx.coroutines.runBlocking {
        val model = xyz.fieldatlas.inference.FakeInferenceGateway(listOf("Must not be generated"))
        val none = object : Retriever {
            override fun hasPlaceListings() = false
            override suspend fun search(query: String, limit: Int, onProgress: suspend (SearchProgress) -> Unit) = emptyList<Evidence>()
        }
        val events = ResearchOrchestrator(none, model).research("chinese restaurants in haparanda").toList()
        val answer = events.filterIsInstance<ResearchEvent.Token>().last().text
        assertTrue(answer, answer.startsWith("No place collection is on this phone"))
        assertEquals(0, model.generateCalls)
    }

    @Test fun aGuidesOwnTextIsLeftForTheCitedAnswer() {
        val section = Evidence("wv-hanoi", "wv-hanoi:0", "Hanoi — Sleep", "https://en.wikivoyage.org/w/index.php?oldid=1",
            "Hostels in Hanoi: Hanoi Backpackers Hostel in the Old Quarter has dorm beds.", 0.0)
        assertTrue(VenueLookup.onlyListings(emptyList()))
        assertTrue(VenueLookup.onlyListings(listOf(minerva, max)))
        assertFalse(VenueLookup.onlyListings(listOf(max, section)))
    }

    // "Or other specific food item": the phrasings that still ended with no answer on 4 Dec 2026.
    @Test fun foodAskedForByNameIsAPlaceQuestion() {
        for (question in listOf("where can i get falafel in haparanda", "best place for ramen in singapore",
                "is there anywhere to get pancakes in haparanda", "where can i eat laksa in singapore",
                "best pizza in rome", "somewhere for breakfast near Shibuya", "a place that sells ice cream in Lisbon")) {
            assertTrue(question, VenueLookup.isPlaceLookup(question))
            assertTrue(question, VenueLookup.asksForBusinesses(question))
        }
    }

    @Test fun otherThingsToGetAreNotFoodByTheirName() {
        for (question in listOf("where can i get a visa in thailand", "where can I buy a sim card in Tokyo", "how do I make pancakes",
                "where did pizza originate in italy", "why do people eat late in Spain", "tea in china",
                // No dish named: the guide's own words on eating there answer better than a list of listings.
                "where to eat in Tromsø", "where can I eat in Lisbon")) {
            assertFalse(question, VenueLookup.isPlaceLookup(question))
        }
        // What is asked for is still read, so the listings can say whether it is food.
        assertEquals("sim card", VenueLookup.soughtThing("where can I buy a sim card in Tokyo"))
        assertEquals("injera", VenueLookup.soughtThing("where can i get some injera in haparanda"))
        assertEquals(null, VenueLookup.soughtThing("where can i get falafel in haparanda"))
        assertEquals(null, VenueLookup.soughtThing("how does a heat pump work"))
    }

    @Test fun theArticleSaysWhetherAThingIsFood() {
        val injera = Evidence("swp-9-0000", "swp-9-0000:0000", "Injera — Overview", "https://simple.wikipedia.org",
            "Injera is a sour flatbread eaten in Ethiopia and Eritrea.", -1.0)
        val sim = Evidence("swp-8-0000", "swp-8-0000:0000", "SIM card — Overview", "https://simple.wikipedia.org",
            "A SIM card is a small card that holds a phone subscriber's identity.", -1.0)
        assertTrue(VenueLookup.describesFood("injera", listOf(sim, injera)))
        assertFalse(VenueLookup.describesFood("sim card", listOf(sim, injera)))
        assertFalse("a place listing is no article", VenueLookup.describesFood("max", listOf(max)))
        assertEquals("restaurants in Haparanda that serve injera", VenueLookup.servingQuestion("injera", "Haparanda"))
    }
}
