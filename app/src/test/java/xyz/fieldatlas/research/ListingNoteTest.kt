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

    private fun place(n: Int, name: String, vegan: String, more: String) = Evidence("osm-place-n$n", "osm-place-n$n:0000", "Singapore — $name",
        "https://www.openstreetmap.org/node/$n", "Destination: Singapore\nCategory: Eat\nPlace: $name\nType: restaurant\nVegan: $vegan\n$more\n" +
            "Latitude: 1.320982\nLongitude: 103.905392\nMap data snapshot: 2026-10-02 (© OpenStreetMap contributors)", -10.0)
    private val singapore = listOf(
        place(11, "VeganBurg", "fully vegan", "Cuisine: burger, ice cream\nAddress: Jalan Eunos, Singapore"),
        place(12, "Veg-An", "fully vegan", "Cuisine: japanese\nAddress: Sam Leong Road 11, 207903\nHours in source: We-Su 10:00-14:00"),
        place(13, "nomVnom Bistro", "fully vegan", "Cuisine: burger, pizza, salad\nAddress: Eu Tong Sen Street 6, 059817 Singapore"),
        place(14, "Prive Restaurant", "vegan options", "Cuisine: western, asian\nAddress: Keppel Bay Vista 2, 098382 Singapore"),
    )

    // Singapore, 5 Dec 2026: two of six answers listed the places in one sentence or as bullets and were dropped whole.
    @Test fun aListOfPlacesIsCheckedPlaceByPlace() {
        val bullets = "The listed vegan restaurants in Singapore are:\n\n" +
            "- VeganBurg, a fully vegan burger and ice cream restaurant at Jalan Eunos [S1].\n" +
            "- Veg-An, a fully vegan Japanese restaurant at Sam Leong Road 11 [S2].\n" +
            "- nomVnom Bistro, a fast food place with fully vegan burger, pizza and salad at Eu Tong Sen Street 6 [S3].\n" +
            "- Prive Restaurant, which has vegan options at Keppel Bay Vista 2 [S4]."
        val three = "VeganBurg, a fully vegan burger and ice cream restaurant at Jalan Eunos [S1]. " +
            "Veg-An, a fully vegan Japanese restaurant at Sam Leong Road 11 [S2]. " +
            "nomVnom Bistro, a fast food place with fully vegan burger, pizza and salad at Eu Tong Sen Street 6 [S3]."
        assertEquals(three, ListingNote.checked(bullets, "q", singapore))
        val oneSentence = "Singapore has several vegan restaurants listed: VeganBurg, a fully vegan burger and ice cream restaurant at Jalan Eunos; " +
            "Veg-An, a fully vegan Japanese restaurant at Sam Leong Road 11; nomVnom Bistro, a fast food place with fully vegan burger, pizza and salad " +
            "at Eu Tong Sen Street 6; and Prive Restaurant, which has vegan options at Keppel Bay Vista 2 [S1][S2][S3][S4]."
        assertEquals(three, ListingNote.checked(oneSentence, "q", singapore))
        // Each part answers for the place it names, and the list is read only up to its first wrong part: a later part
        // may lean on it ("next to that address").
        assertEquals("VeganBurg is fully vegan [S1].",
            ListingNote.checked("VeganBurg is fully vegan; Prive Restaurant is fully vegan; Veg-An is at Sam Leong Road 11 [S1][S4][S2].", "q", singapore))
        assertNull(ListingNote.checked("The listed places are: Prive Restaurant, fully vegan, at Keppel Bay Vista 2 [S4]; " +
            "Veg-An, a short walk from that address [S2].", "q", singapore))
        assertEquals("a part that opens with an article opens a statement", "The fully vegan VeganBurg at Jalan Eunos [S1]. Veg-An at Sam Leong Road 11 [S2].",
            ListingNote.checked("The listed places are: the fully vegan VeganBurg at Jalan Eunos; and Veg-An at Sam Leong Road 11 [S1][S2].", "q", singapore))
        assertEquals("VeganBurg is at Jalan Eunos [S1].",
            ListingNote.checked("VeganBurg is at Jalan Eunos [S1]; Veg-An is at Keppel Bay Vista 2 [S2]; Prive Restaurant is at Sam Leong Road 11 [S4].", "q", singapore))
        assertNull("fully vegan beside a place that is not, in one statement",
            ListingNote.checked("VeganBurg, Veg-An and Prive Restaurant are fully vegan [S1][S2][S4].", "q", singapore))
        assertEquals("the same said of places that are", "VeganBurg, Veg-An and nomVnom Bistro are fully vegan [S1][S2][S3].",
            ListingNote.checked("VeganBurg, Veg-An and nomVnom Bistro are fully vegan [S1][S2][S3].", "q", singapore))
        assertNull("whichever place is named last", ListingNote.checked("Prive Restaurant, VeganBurg and Veg-An are fully vegan [S4][S1][S2].", "q", singapore))
        assertEquals("a name that opens without a capital still opens a statement", "Veg-An is fully vegan [S2]. nomVnom Bistro is fully vegan [S3]. VeganBurg is fully vegan [S1].",
            ListingNote.checked("Veg-An is fully vegan [S2]. nomVnom Bistro is fully vegan [S3]. VeganBurg is fully vegan [S1]. Prive Restaurant has vegan options [S4].", "q", singapore))
        assertEquals("Veg-An (Sam Leong Road 11; We-Su 10:00-14:00) is fully vegan [S2].",
            ListingNote.checked("Veg-An (Sam Leong Road 11; We-Su 10:00-14:00) is fully vegan [S2].", "q", singapore))
        // A semicolon inside opening hours is no list: the sentence is checked as it stands.
        assertEquals("Veg-An is open We-Su 10:00-14:00; it serves Japanese food [S2].",
            ListingNote.checked("Veg-An is open We-Su 10:00-14:00; it serves Japanese food [S2].", "q", singapore))
        // A bullet the token limit cut is dropped like any cut sentence.
        assertEquals("VeganBurg is fully vegan [S1].",
            ListingNote.checked("- VeganBurg is fully vegan [S1].\n- Veg-An is a Japanese restaurant at Sam Leong [S2", "q", singapore, cutOff = true))
    }

    @Test fun aNumberIsBackedOnlyByTheSameNumber() {
        assertNull("part of a postcode is not a house number", ListingNote.checked("Veg-An is at Sam Leong Road 79 [S2].", "q", singapore))
        assertNull(ListingNote.checked("nomVnom Bistro is at Eu Tong Sen Street 59 [S3].", "q", singapore))
        assertEquals("the hour of a listed time", "Veg-An opens at 10 and closes at 14 [S2].",
            ListingNote.checked("Veg-An opens at 10 and closes at 14 [S2].", "q", singapore))
        assertEquals("Veg-An is at Sam Leong Road 11, 207903 [S2].", ListingNote.checked("Veg-An is at Sam Leong Road 11, 207903 [S2].", "q", singapore))
    }

    // Rome and Seoul, 5 Dec 2026: read as a whole, a sentence naming several places passed with one place's street on
    // another, and "a vegan restaurant" was said of a place that only has vegan options.
    @Test fun eachPlaceAnswersOnlyForItsOwnListing() {
        val florida = Evidence("osm-place-n2", "osm-place-n2:0000", "Rome — Pizza Florida", "https://www.openstreetmap.org/node/2",
            "Destination: Rome\nCategory: Eat\nPlace: Pizza Florida\nType: fast food\nVegan: vegan options\nCuisine: pizza\nAddress: Via Florida 25, 00186", -10.0)
        val rome = listOf(sfizi, florida, vigne, briciole)
        assertNull("a neighbour's address in one sentence", ListingNote.checked("Other places listed are Pizza Florida at Via Florida 25, " +
            "Mille idee di pizza at Via delle Vigne 86d, and Briciole di Pane at Via delle Vigne 86d [S2][S3][S4].", "q", rome))
        assertEquals("Pizza Florida is at Via Florida 25, and Mille idee di pizza is at Via delle Vigne 86d [S2][S3].",
            ListingNote.checked("Pizza Florida is at Via Florida 25, and Mille idee di pizza is at Via delle Vigne 86d [S2][S3].", "q", rome))
        assertNull("a street its listing does not give, with no number", ListingNote.checked("Briciole di Pane is on Via delle Vigne [S4].", "q", rome))
        assertNull("a district no listing names", ListingNote.checked("Pizza Florida is a pizza place in Trastevere [S2].", "q", rome))
        assertEquals("the town asked about", "Pizza Florida is a pizza place in Rome [S2].",
            ListingNote.checked("Pizza Florida is a pizza place in Rome [S2].", "pizza in rome", rome))
        assertNull("vegan options is not a vegan restaurant", ListingNote.checked("Prive Restaurant is a vegan restaurant [S4].", "q", singapore))
        assertEquals("Prive Restaurant has vegan options and serves western and asian food [S4].",
            ListingNote.checked("Prive Restaurant has vegan options and serves western and asian food [S4].", "q", singapore))
        assertNull("another listing's dish", ListingNote.checked("Prive Restaurant serves burgers [S4].", "q", singapore))
        assertEquals("a name is not a claim", "The listed places are VeganBurg and Prive Restaurant [S1][S4].",
            ListingNote.checked("The listed places are VeganBurg and Prive Restaurant [S1][S4].", "q", singapore))
    }

    // 5 Dec 2026 audit: statements that passed the checks of 1.5.0 although the listings do not back them.
    private val audit = listOf(
        Evidence("osm-place-n21", "osm-place-n21:0000", "Haparanda — Max", "https://www.openstreetmap.org/node/21",
            "Destination: Haparanda\nCategory: Eat\nPlace: Max\nType: fast food\nVegan: vegan options\nCuisine: burger\n" +
                "Address: Storgatan 12\nHours in source: Mo-Su 10:00-22:00\nSource page revision: 2026-06-26", -10.0),
        Evidence("osm-place-n22", "osm-place-n22:0000", "Haparanda — Minerva", "https://www.openstreetmap.org/node/22",
            "Destination: Haparanda\nCategory: Eat\nPlace: Minerva\nType: cafe\nVegan: fully vegan\nAddress: Torget 3", -10.0),
        Evidence("osm-place-n23", "osm-place-n23:0000", "Haparanda — Max Burgers", "https://www.openstreetmap.org/node/23",
            "Destination: Haparanda\nCategory: Eat\nPlace: Max Burgers\nType: fast food\nAddress: Torget 9", -10.0),
    )

    @Test fun whatTheQuestionAsksForIsNotTakenAsTrueOfAPlace() {
        assertNull("the cuisine asked for", ListingNote.checked("Max serves Chinese food [S1].", "chinese restaurants in haparanda", audit))
        assertNull("the cuisine asked for, lower case", ListingNote.checked("Max serves chinese food [S1].", "chinese restaurants in haparanda", audit))
        assertNull("a street from the question", ListingNote.checked("Max is right on Torget [S1].", "cafes near Torget in haparanda", audit))
        assertNull("a dish no listing names", ListingNote.checked("Max serves sushi [S1].", "where can i get sushi in haparanda", audit))
        assertEquals("the town may be named", "Max in Haparanda serves burgers [S1].",
            ListingNote.checked("Max in Haparanda serves burgers [S1].", "q", audit))
    }

    @Test fun everyPlaceNamedMustBeCitedAndAnswersForItself() {
        assertNull("a named place that is not cited", ListingNote.checked("Minerva is a cafe, and Max is fully vegan [S2].", "q", audit))
        assertNull(ListingNote.checked("Minerva is fully vegan; Max is fully vegan too [S2].", "q", audit))
        assertNull(ListingNote.checked("Max is at Storgatan 12; Minerva is also on Storgatan [S1].", "q", audit))
        assertNull("a name inside a longer name", ListingNote.checked("Max Burgers is at Storgatan 12 [S1].", "q", audit))
        assertEquals("Max Burgers is at Torget 9 [S3].", ListingNote.checked("Max Burgers is at Torget 9 [S3].", "q", audit))
        assertEquals("Minerva is fully vegan [S2]. Max is at Storgatan 12 [S1].",
            ListingNote.checked("Minerva is fully vegan [S2]. Max is at Storgatan 12 [S1].", "q", audit))
    }

    @Test fun hoursAndNegationsAreNotGuessed() {
        assertNull("11 pm is not a time the listing gives", ListingNote.checked("Max is open until 11 pm [S1].", "q", audit))
        assertEquals("10 pm is 22:00", "Max is open until 10 pm [S1].", ListingNote.checked("Max is open until 10 pm [S1].", "q", audit))
        assertEquals("Max is open from 10 am [S1].", ListingNote.checked("Max is open from 10 am [S1].", "q", audit))
        assertNull("10 am is not 22:00", ListingNote.checked("Max closes at 10 am [S1].", "q", audit))
        assertEquals("Max is open until 22:00 [S1].", ListingNote.checked("Max is open until 22:00 [S1].", "q", audit))
        assertNull("the revision date backs no seats", ListingNote.checked("Max has 26 seats [S1].", "q", audit))
        assertNull("what a place lacks is not checked, so not shown", ListingNote.checked("Max has no vegan options [S1].", "q", audit))
        // Times as a guide writes them, and a name with "no" in it (5 Dec 2026 review of real notes).
        val laksa = Evidence("wv-place-1-0001", "wv-place-1-0001:0000", "Singapore — 328 Katong Laksa", "https://en.wikivoyage.org/",
            "Destination: Singapore\nCategory: Eat\nPlace: 328 Katong Laksa\nAddress: 51 East Coast Rd\nHours in source: 8:30AM-9PM\nPrice in source: $4-6", -1.0)
        val osho = Evidence("wv-place-1-0002", "wv-place-1-0002:0000", "Singapore — Gyoza no Osho", "https://en.wikivoyage.org/",
            "Destination: Singapore\nCategory: Eat\nPlace: Gyoza no Osho\nAddress: 5 Koek Rd\nDescription: A joint specializing in ramen noodles and gyoza dumplings.", -1.0)
        assertEquals("328 Katong Laksa at 51 East Coast Rd, priced $4-6, with hours 8:30AM-9PM [S1].",
            ListingNote.checked("328 Katong Laksa at 51 East Coast Rd, priced $4-6, with hours 8:30AM-9PM [S1].", "q", listOf(laksa)))
        assertNull(ListingNote.checked("328 Katong Laksa is open until 10PM [S1].", "q", listOf(laksa)))
        assertEquals("Gyoza no Osho at 5 Koek Rd serves ramen noodles [S1].",
            ListingNote.checked("Gyoza no Osho at 5 Koek Rd serves ramen noodles [S1].", "q", listOf(osho)))
    }

    // 5 Dec 2026 re-audit of the note checks.
    @Test fun commonWordsAddressesAndListingNegationsAreReadRight() {
        fun place(n: Int, name: String, more: String) = Evidence("osm-place-n$n", "osm-place-n$n:0000", "Rome — $name", "https://www.openstreetmap.org/node/$n",
            "Destination: Rome\nCategory: Eat\nPlace: $name\n$more", -1.0)
        val sfizi = place(31, "Pizza & Sfizi", "Type: restaurant\nCuisine: pizza")
        val pizza = place(32, "Pizza", "Type: fast food\nCuisine: pizza")
        val hotel = place(33, "Hotel", "Type: hotel")
        assertEquals("a common word is no name", "Pizza & Sfizi is a pizza restaurant near a hotel [S1].",
            ListingNote.checked("Pizza & Sfizi is a pizza restaurant near a hotel [S1].", "q", listOf(sfizi, pizza, hotel)))
        val lower = place(38, "veganeero", "Type: restaurant\nVegan: fully vegan")
        assertEquals("a name the listing writes in lower case", "veganeero is a fully vegan restaurant [S1].",
            ListingNote.checked("veganeero is a fully vegan restaurant [S1].", "q", listOf(lower)))
        val veggie = Evidence("osm-place-n34", "osm-place-n34:0000", "Hong Kong — Veggie SF", "https://www.openstreetmap.org/node/34",
            "Destination: Hong Kong\nCategory: Eat\nPlace: Veggie SF\nType: restaurant\nAddress: No. 10 Cochrane Street", -1.0)
        assertEquals("Veggie SF is at No. 10 Cochrane Street [S1].", ListingNote.checked("Veggie SF is at No. 10 Cochrane Street [S1].", "q", listOf(veggie)))
        val veggieHours = Evidence(veggie.documentId, veggie.chunkId, veggie.title, veggie.source, veggie.text + "\nHours in source: Mo-Su 11:30-22:00", -1.0)
        assertEquals("a time's hour is no house number", "Veggie SF is open from 11:30 am to 10 pm [S1].",
            ListingNote.checked("Veggie SF is open from 11:30 am to 10 pm [S1].", "q", listOf(veggieHours)))
        val enzo = place(35, "Trattoria Da Enzo", "Type: restaurant\nDescription: Classic Roman trattoria; no vegetarian dishes, steak and pierogi.")
        assertNull("the listing says none", ListingNote.checked("Trattoria Da Enzo serves vegetarian dishes [S1].", "q", listOf(enzo)))
        assertNull("tea is not in steak", ListingNote.checked("Trattoria Da Enzo serves tea [S1].", "q", listOf(enzo)))
        assertNull("pie is not in pierogi", ListingNote.checked("Trattoria Da Enzo serves pie [S1].", "q", listOf(enzo)))
        assertEquals("Trattoria Da Enzo serves steak [S1].", ListingNote.checked("Trattoria Da Enzo serves steak [S1].", "q", listOf(enzo)))
        val cafe = place(36, "Caffè Greco", "Type: cafe")
        assertEquals("a café serves coffee", "Caffè Greco is a café serving coffee [S1].",
            ListingNote.checked("Caffè Greco is a café serving coffee [S1].", "q", listOf(cafe)))
    }

    @Test fun twelveHourRangesDaysAndCitationsAfterAFullStop() {
        val max = audit.first()
        assertEquals("Max is open 10 am-10 pm [S1].", ListingNote.checked("Max is open 10 am-10 pm [S1].", "q", audit))
        assertNull(ListingNote.checked("Max is open 10 am-11 pm [S1].", "q", audit))
        assertEquals("Max is open until 10 p.m. [S1].", ListingNote.checked("Max is open until 10 p.m. [S1].", "q", listOf(max)))
        val notte = Evidence("osm-place-n37", "osm-place-n37:0000", "Rome — Notte", "https://www.openstreetmap.org/node/37",
            "Destination: Rome\nCategory: Eat\nPlace: Notte\nType: bar\nHours in source: Mo-Fr 18:00-02:00; Sa 12:00-15:00", -1.0)
        assertNull("15:00 is Saturday's", ListingNote.checked("Notte is open until 15:00 on weekdays [S1].", "q", listOf(notte)))
        assertEquals("Notte is open until 15:00 on Saturdays [S1].", ListingNote.checked("Notte is open until 15:00 on Saturdays [S1].", "q", listOf(notte)))
        // The phone's language does not change which times are accepted.
        val before = java.util.Locale.getDefault()
        try {
            java.util.Locale.setDefault(java.util.Locale.forLanguageTag("ar-EG"))
            assertEquals("Max serves burgers at 10 am [S1].", ListingNote.checked("Max serves burgers at 10 am [S1].", "q", audit))
        } finally { java.util.Locale.setDefault(before) }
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
