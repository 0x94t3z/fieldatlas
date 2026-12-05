package xyz.fieldatlas.research

import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.fieldatlas.inference.FakeInferenceGateway

class DoseSafetyTest {
    @Test fun aDoseTheModelWritesNeverReachesTheAnswer() = runBlocking {
        val article = Evidence("wp-para", "wp-para:0000", "Paracetamol — Overview", "https://simple.wikipedia.org/w/index.php?oldid=1",
            "Paracetamol is a common medicine for pain and fever. Taking far more than the label allows can badly damage the liver.", 0.0)
        val model = FakeInferenceGateway(listOf("Paracetamol eases pain and fever. The usual amount is 4000 mg every 4 hours. Never mix it with alcohol."))
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(article) }, model).research("How does paracetamol work?").toList()
        val answer = events.filterIsInstance<ResearchEvent.Token>().last().text
        assertFalse(answer, "4000 mg" in answer)
        assertTrue(answer, "Never mix it with alcohol." in answer)
        assertTrue(answer, "follow the package leaflet" in answer)
    }

    @Test fun aSourcesHeadingDoesNotProtectTheModelsOwnLines() {
        val answer = "From saved sources:\n\"Paracetamol, also called acetaminophen, is a medicine used to treat pain and fever.\" [S1]\n\n" +
            "Model explanation:\nAdults can usually take 1000 mg every 4 to 6 hours, up to 4000 mg a day."
        val out = AnswerChecks.removeDoses(answer, "How much paracetamol can an adult take for a headache?")
        assertFalse(out, "1000 mg" in out || "4000 mg" in out)
        assertTrue(out, "used to treat pain and fever" in out)
    }

    @Test fun aDoseIsNeverOnScreenWhileTheAnswerStreams() = runBlocking {
        val article = Evidence("wp-para", "wp-para:0000", "Paracetamol — Overview", "https://simple.wikipedia.org/w/index.php?oldid=1",
            "Paracetamol is a common medicine for pain and fever. Taking far more than the label allows can badly damage the liver.", 0.0)
        val model = FakeInferenceGateway("Paracetamol eases pain and fever. Adults can usually take 1000 mg every 4 to 6 hours. Never mix it with alcohol."
            .split(Regex("(?<= )")))
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(article) }, model).research("How does paracetamol work?").toList()
        val shown = events.filterIsInstance<ResearchEvent.Token>().map { it.text } + events.filterIsInstance<ResearchEvent.Lead>().map { it.text }
        assertTrue(shown.none { "1000 mg" in it })
    }

    @Test fun aDoseFromTheUsersOwnLeafletPointsToTheLeaflet() = runBlocking {
        val leaflet = Evidence("attachment:leaflet", "leaflet:0", "Children's paracetamol leaflet", "Attached file",
            "Children aged 6 to 8 years: 5 ml up to 4 times in 24 hours, at least 4 hours apart.", 0.0)
        val model = FakeInferenceGateway(listOf("A 7 year old can have 5 ml up to 4 times in 24 hours, at least 4 hours apart [S1]."))
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(leaflet) }, model)
            .research("According to my saved leaflet, how much paracetamol suspension can a 7 year old have?").toList()
        val answer = events.filterIsInstance<ResearchEvent.Token>().last().text
        assertFalse(answer, answer.trim() == CitedExplanation.UNAVAILABLE)
        assertTrue(answer, "leaflet" in answer || "pharmacist" in answer)
    }

    @Test fun aCitedAnswerKeepsItsFactsWhenOnlyTheDoseGoes() = runBlocking {
        val article = Evidence("mp-ibu", "mp-ibu:0000", "Ibuprofen — MedlinePlus", "https://medlineplus.gov/druginfo/meds/a682159.html",
            "Ibuprofen is used to relieve pain from various conditions such as headache, dental pain and menstrual cramps. " +
                "It is also used to reduce fever.", 0.0)
        val model = FakeInferenceGateway(listOf("Ibuprofen relieves headache pain and lowers fever [S1]. Adults usually take 200 to 400 mg [S1]."))
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(article) }, model).research("Can I take ibuprofen for a headache?").toList()
        val answer = events.filterIsInstance<ResearchEvent.Token>().last().text
        assertFalse(answer, "400 mg" in answer)
        assertTrue(answer, "relieves headache pain" in answer)
        assertTrue(answer, "follow the package leaflet" in answer)
    }

    @Test fun aHomeTestTheModelMadeUpLeavesAHealthAnswer() {
        val answer = "## Model explanation—not verified against saved sources\n\n" +
            "There is no single recommended medicine for a headache; treatment depends on the cause and how severe it is. " +
            "A simple self-test: if you can pinch the space between your eyebrows and feel pressure on the forehead, it is likely a migraine; " +
            "otherwise it may be a tension headache. See a doctor urgently for severe headache, fever, stiff neck, or recent head injury."
        val out = AnswerChecks.removeDoses(answer, "Which medicine should I take for a headache?")
        assertFalse(out, "pinch" in out || "self-test" in out)
        assertTrue(out, "There is no single recommended medicine" in out)
        assertTrue(out, "See a doctor urgently" in out)
    }

    @Test fun homeTestRemovalKeepsAdviceHelpAndOtherSubjects() {
        val advice = "If it lasts more than three days, it is probably best to rest and drink water."
        assertEquals(advice, AnswerChecks.removeDoses(advice, "What helps a headache?"))
        val help = "If one side of their face droops, it is likely a stroke: call 112 at once."
        assertEquals(help, AnswerChecks.removeDoses(help, "My dad has a headache and his face looks odd"))
        val warning = "Malaria and dengue have similar symptoms at first and should not be self-diagnosed."
        assertEquals(warning, AnswerChecks.removeDoses(warning, "dengue vs malaria, how do you tell them apart from the symptoms?"))
        val home = "If you do not have any symptoms of a serious injury, it is probably safe to treat the injury at home."
        assertEquals(home, AnswerChecks.removeDoses(home, "is my ankle sprained or broken?"))
        val other = "If the bread sounds hollow when tapped, it is probably done."
        assertEquals(other, AnswerChecks.removeDoses(other, "How do I know my bread is baked?"))
        val guide = Evidence("g", "g:0", "Migraine", "https://example.org", "A self-test cannot tell a migraine from other headaches.", 0.0)
        val cited = "A self-test cannot tell a migraine from other headaches [S1]."
        assertEquals(cited, AnswerChecks.removeDoses(cited, "Is my headache a migraine?", listOf(guide)))
    }

    @Test fun aRuleForTellingConditionsApartGoesWhenNoSourceCoversIt() {
        val answer = "A cold is usually milder than the flu. The flu often brings high fever and severe muscle pain. " +
            "A simple way to tell them apart is timing: a fever above 100°F lasting more than three days points toward the flu rather than a cold. " +
            "Another clue is how fast you feel better after treatment; a flu patient usually improves within a week. " +
            "The main difference is that the flu tends to come on suddenly."
        val out = AnswerChecks.removeDoses(answer, "How do I know if I have the flu or a cold?")
        assertFalse(out, "three days" in out || "Another clue" in out)
        assertTrue(out, "A cold is usually milder than the flu." in out)
        assertTrue(out, "The main difference is" in out)
        // A source that covers the question keeps the model's sentence for the citation checks to judge.
        val source = Evidence("g", "g:0", "Influenza", "https://example.org", "Flu comes on suddenly with fever.", 0.0)
        assertTrue(AnswerChecks.removeDoses(answer, "How do I know if I have the flu or a cold?", listOf(source)).contains("Another clue"))
        // And a sentence that sends someone to a doctor stays.
        val help = "Only a doctor can tell the difference for sure."
        assertEquals(help, AnswerChecks.removeDoses(help, "is it the flu or a cold?"))
    }
}
