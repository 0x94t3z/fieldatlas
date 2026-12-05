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

    // 5 Dec 2026 audit: questions that name a medicine, a doctor, a ferry, a food or a hotel without asking for a place
    // were answered "No saved place listing matches this" in 1.5.0.
    @Test fun aQuestionThatAsksForNoPlaceIsNoPlaceLookup() {
        for (question in listOf("Which medicine should I take for a headache?", "Which doctor treats a sprained ankle?",
                "Do I need a doctor's note to fly?", "Do I need travel insurance for medical care in Thailand?",
                "Which ferry goes from Helsinki to Tallinn?", "Is there a ferry from Java to Bali?",
                "Is tap water safe to drink in Mexico City? Any tips?", "Are there toilets on trains in India?",
                "Where did the Aztecs get chocolate in Mexico?", "Where did people first have tea in China?",
                "What places are famous for cheese in France?", "Where is the best region for wine in Italy?",
                "Best wine in France?", "best cheese in switzerland", "Where can I get a chicken pox vaccine in Jakarta?",
                "Where can I buy duck tape in Tromso?", "Where can I find tea tree oil in Bali?", "Where can I buy fish hooks in Norway?",
                "Should I exchange money before travelling to Japan?", "Which hotels in Tokyo were damaged in the 2011 earthquake?")) {
            assertFalse(question, VenueLookup.isPlaceLookup(question))
            assertFalse(question, VenueLookup.asksForBusinesses(question))
        }
        for (question in listOf("where is the nearest pharmacy in Berlin", "find a hospital in Bangkok", "ATMs in Tokyo",
                "where can I exchange money in Hanoi", "toilets in Amsterdam", "ferry terminal in Helsinki", "train station in Kiruna",
                "supermarkets in Haparanda", "is there a doctor in Kiruna", "Which pharmacies are in Berlin?",
                "Chest pain spreading to my arm, which hospital in Bangkok?", "best coffee in Vienna", "where can I buy coffee in Haparanda",
                "best pizza in rome", "where can i get falafel in haparanda", "Where can I get vegan pastries in Lisbon?",
                // The 5 Dec 2026 re-audit: requests that a first, too strict version of this fix stopped treating as requests.
                "my wallet was stolen, is there a police station in Rome", "my passport was stolen, is there an embassy in Rome",
                "I was robbed, need the police in Rome", "my kid was sick all night, is there a pharmacy open in Lisbon",
                "my son was hit by a car, which hospital in Bangkok", "I need a pharmacy in Lisbon", "chest pain, need a hospital in Bangkok",
                "is there an atm at the airport", "is there a hospital on the island", "give me a list of pharmacies in Lisbon",
                "What ATMs are there in Tokyo?", "best place to exchange money in Bangkok", "which pharmacy sells ibuprofen in Tokyo",
                "I got bitten by a dog in Bali, which hospital should I go to", "my car was broken into, which police station in Rome",
                "where can I get chicken rice in Singapore", "where can I get breakfast tomorrow in Haparanda", "where is good for pizza in Rome",
                "it's my first time in Tokyo, where can I get good ramen in Shibuya?", "first night in Rome, where can I get pizza near Termini?",
                "places for sushi lovers in Haparanda", "restaurants for fish lovers in Lisbon", "I was hoping to try sushi, any sushi restaurants in Haparanda",
                "my flight was cancelled, any hotels near the airport in Bangkok", "which restaurant did you recommend in Rome")) {
            assertTrue(question, VenueLookup.isPlaceLookup(question))
        }
        // Subjects, not places to go, whatever their words.
        for (question in listOf("tap water in Mexico", "healthcare in Thailand", "medicine in ancient Egypt", "hospitals in the 1800s",
                "pharmacies in the Middle Ages", "which ferries in Greece go to Santorini", "best medicine in Japan for colds")) {
            assertFalse(question, VenueLookup.isPlaceLookup(question))
        }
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
