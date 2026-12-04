package xyz.fieldatlas.research

import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.fieldatlas.inference.FakeInferenceGateway
import xyz.fieldatlas.inference.InferenceGateway
import xyz.fieldatlas.inference.InferenceState

/** The instant list of places first, then the reader's short cited note on it (3 Dec 2026). */
class ListingNoteTest {
    private val max = Evidence("osm-place-n246008301", "osm-place-n246008301:0000", "Haparanda — Max", "https://www.openstreetmap.org/node/246008301",
        "Destination: Haparanda\nCategory: Eat\nPlace: Max\nType: fast food\nVegan: vegan options\nCuisine: burger\n" +
            "Address: Norra Esplanaden 8, 95331\nLatitude: 65.841009\nLongitude: 24.133401\nMap data snapshot: 2026-10-02 (© OpenStreetMap contributors)", -17.0)

    /** A model trained to read passages, answering every turn with [reply]. */
    private class Reader(private val reply: String) : InferenceGateway {
        override val state: StateFlow<InferenceState> = MutableStateFlow(InferenceState.Ready)
        override val readsPassages: Boolean get() = true
        val prompts = mutableListOf<String>()
        override suspend fun load(modelPath: String, systemPrompt: String) = Unit
        override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> {
            prompts += prompt
            return flowOf(reply)
        }
        override suspend fun unload() = Unit
    }

    private val sfizi = Evidence("osm-place-n1", "osm-place-n1:0000", "Rome — Pizza & Sfizi", "https://www.openstreetmap.org/node/1",
        "Destination: Rome\nCategory: Eat\nPlace: Pizza & Sfizi\nType: restaurant\nVegan: vegan options\nCuisine: pizza\n" +
            "Description: Pizzeria al taglio\nAddress: Via Filippo Parlatore, 00171 Roma", -10.0)
    private val vigne = Evidence("osm-place-n3", "osm-place-n3:0000", "Rome — Mille idee di pizza", "https://www.openstreetmap.org/node/3",
        "Destination: Rome\nCategory: Eat\nPlace: Mille idee di pizza\nType: fast food\nVegan: vegan options\nAddress: Via delle Vigne 86d", -10.0)
    private val briciole = Evidence("osm-place-n4", "osm-place-n4:0000", "Rome — Briciole di Pane", "https://www.openstreetmap.org/node/4",
        "Destination: Rome\nCategory: Eat\nPlace: Briciole di Pane\nType: restaurant\nVegan: vegan options\nHours in source: Mo-Su 08:00-19:30", -10.0)

    @Test fun aNoteIsKeptOnlyAsFarAsTheListingsBackIt() {
        assertEquals("Max serves burgers with vegan options [S1].", ListingNote.checked("Max serves burgers with vegan options [S1].", "q", listOf(max)))
        assertNull("no citation", ListingNote.checked("Max is a burger place.", "q", listOf(max)))
        assertNull("the reader found nothing", ListingNote.checked("The saved sources don't say.", "q", listOf(max)))
        assertNull("a citation to a place not in the list is no citation", ListingNote.checked("Try Burger King [S4].", "q", listOf(max)))
        assertEquals("the uncited sentence goes, the cited one stays", "Max has vegan options [S1].",
            ListingNote.checked("The saved sources don't say which is best. Max has vegan options [S1].", "q", listOf(max)))
        assertNull(ListingNote.checked("", "q", listOf(max)))
    }

    // Rome, 4 Dec 2026: one place was given its neighbour's address, another was called by its description.
    @Test fun aWrongAddressOrNameIsNeverShown() {
        val rome = listOf(sfizi, max, vigne, briciole)
        assertNull("an address its listing does not give", ListingNote.checked("Briciole di Pane is at Via delle Vigne 86d [S4].", "q", rome))
        assertNull("not the place's name", ListingNote.checked("Pizzeria al taglio is at Via Filippo Parlatore, 00171 Roma [S1].", "q", rome))
        assertEquals("Pizza & Sfizi is at Via Filippo Parlatore, 00171 Roma [S1]. Mille idee di pizza is at Via delle Vigne 86d [S3].",
            ListingNote.checked("Pizza & Sfizi is at Via Filippo Parlatore, 00171 Roma [S1]. Mille idee di pizza is at Via delle Vigne 86d [S3]. " +
                "Briciole di Pane is at Via delle Vigne 86d [S4].", "q", rome))
        assertNull("vegan options is not fully vegan", ListingNote.checked("Pizza & Sfizi is fully vegan [S1].", "q", rome))
        assertEquals("Briciole di Pane is open Mo-Su 08:00-19:30 [S4].", ListingNote.checked("Briciole di Pane is open Mo-Su 08:00-19:30 [S4].", "q", rome))
    }

    @Test fun anAddressIsGivenWholeAndFieldLabelsAreNotRecited() {
        val samsen = Evidence("osm-place-n7", "osm-place-n7:0000", "Bangkok — Samsen Street Hotel", "https://www.openstreetmap.org/node/7",
            "Destination: Bangkok\nCategory: Sleep\nPlace: Samsen Street Hotel\nType: hostel\nAddress: สานเสน 6 66, 10200\nLatitude: 13.763642\nLongitude: 100.501005", -10.0)
        assertNull("half an address", ListingNote.checked("The Samsen Street Hotel is a hostel at address 66, 10200 [S1].", "q", listOf(samsen)))
        assertEquals("The Samsen Street Hotel is a hostel at สานเสน 6 66 [S1].",
            ListingNote.checked("The Samsen Street Hotel is a hostel at สานเสน 6 66 [S1].", "q", listOf(samsen)))
        assertNull("map position", ListingNote.checked("Samsen Street Hotel is at latitude 13.763642 and longitude 100.501005 [S1].", "q", listOf(samsen)))
        assertNull("map position without its label", ListingNote.checked("Samsen Street Hotel is at 13.763642, 100.501005 [S1].", "q", listOf(samsen)))
        assertNull("a field label", ListingNote.checked("Samsen Street Hotel is a hostel and is a local name [S1].", "q", listOf(samsen)))
        assertEquals("Samsen Street Hotel is listed as a hostel [S1].", ListingNote.checked("Samsen Street Hotel is listed as a hostel [S1].", "q", listOf(samsen)))
    }

    @Test fun aNoteIsShortAndNeverCutOff() {
        val rome = listOf(sfizi, max, vigne, briciole)
        val four = "Pizza & Sfizi serves pizza [S1]. Max serves burgers [S2]. Mille idee di pizza is fast food [S3]. Briciole di Pane is a restaurant [S4]."
        assertEquals("Pizza & Sfizi serves pizza [S1]. Max serves burgers [S2]. Mille idee di pizza is fast food [S3].", ListingNote.checked(four, "q", rome))
        assertEquals("Pizza & Sfizi serves pizza [S1].",
            ListingNote.checked("Pizza & Sfizi serves pizza [S1]. Max serves burgers and is at Norra [S2", "q", rome, cutOff = true))
    }

    @Test fun theListComesFirstAndTheReaderRefinesIt() = runBlocking {
        val reader = Reader("Max is a burger fast food place with vegan options at Norra Esplanaden 8 [S1].")
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(max) }, reader).research("vegan restaurants in haparanda").toList()
        val complete = events.indexOfFirst { it is ResearchEvent.Complete }
        assertTrue(events.toString(), complete > 0)
        // The list is whole and finished before the model is asked anything.
        val list = events.take(complete).filterIsInstance<ResearchEvent.Token>().last().text
        assertTrue(list, "**Max**" in list)
        assertEquals(0, (events[complete] as ResearchEvent.Complete).metrics.generatedTokenCount)
        assertEquals(listOf(ResearchEvent.Refining, ResearchEvent.Refined("Max is a burger fast food place with vegan options at Norra Esplanaden 8 [S1].")),
            events.drop(complete + 1))
        // It read the listing shown, under the instructions it was trained with.
        assertTrue(reader.prompts.single(), "[S1] Haparanda — Max" in reader.prompts.single() && reader.prompts.single().endsWith("QUESTION: vegan restaurants in haparanda"))
    }

    @Test fun aReaderWithNothingToAddLeavesTheListAlone() = runBlocking {
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(max) }, Reader("The saved sources don't say."))
            .research("vegan restaurants in haparanda").toList()
        assertEquals(ResearchEvent.Refined(null), events.last())
    }

    @Test fun aHospitalListGetsNoNote() = runBlocking {
        val hospital = Evidence("osm-place-n9", "osm-place-n9:0000", "Berlin — St. Joseph Hospital", "https://www.openstreetmap.org/node/9",
            "Destination: Berlin\nCategory: Health\nPlace: St. Joseph Hospital\nType: hospital\nEmergency: yes\nLatitude: 52.47\nLongitude: 13.37\n" +
                "Map data snapshot: 2026-10-02 (© OpenStreetMap contributors)", -10.0)
        val reader = Reader("St. Joseph Hospital has an emergency department [S1].")
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(hospital) }, reader).research("find hospital in berlin").toList()
        assertTrue(events.toString(), events.none { it is ResearchEvent.Refining || it is ResearchEvent.Refined })
        assertTrue(reader.prompts.isEmpty())
    }

    @Test fun anyOtherModelIsNotAskedAboutPlaces() = runBlocking {
        val model = FakeInferenceGateway(listOf("Max is great [S1]."))
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(max) }, model).research("vegan restaurants in haparanda").toList()
        assertTrue(events.last() is ResearchEvent.Complete)
        assertEquals(0, model.generateCalls)
    }

    @Test fun theNoteIsSavedWithItsAnswer() = runBlocking {
        val root = kotlin.io.path.createTempDirectory().toFile()
        try {
            val file = File(root, "answers.json")
            val store = AnswerHistoryStore(file, synchronousWrites = true)
            store.ensureLoaded()
            store.record("vegan restaurants in haparanda", "the list", listOf("Haparanda — Max"))
            store.annotate("vegan restaurants in haparanda", "the list", "Max has vegan options [S1].")
            store.annotate("another question", "the list", "ignored")
            val reopened = AnswerHistoryStore(file, synchronousWrites = true)
            reopened.ensureLoaded()
            assertEquals("Max has vegan options [S1].", reopened.records.value.single().note)
            // An answer saved before notes existed reads back without one.
            file.writeText("""[{"question":"a","answer":"A","createdAtEpochMs":1}]""")
            val older = AnswerHistoryStore(file, synchronousWrites = true)
            older.ensureLoaded()
            assertNull(older.records.value.single().note)
        } finally { root.deleteRecursively() }
    }
}
