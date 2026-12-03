package xyz.fieldatlas.research

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UnaskedTextbookTest {
    private val exercise = Evidence("openstax-elementary-algebra-m82551", "openstax-elementary-algebra-m82551:0003",
        "Roots and Radicals — Solve Equations with Square Roots", "https://openstax.org/details/books/elementary-algebra-2e",
        "Renee dropped a light bulb from the top of a 64 foot tall tree. Use the formula t = sqrt(h)/4.", -2.0)
    private val article = Evidence("swp-847-0000", "swp-847-0000:0000", "Tree — Overview", "https://simple.wikipedia.org",
        "The roots carry nutrients and water from the ground through the trunk.", -1.0)

    @Test fun aTextbookIsNotEvidenceForAQuestionAboutSomethingElse() {
        assertEquals(listOf(article), EvidenceRelevance.withoutUnaskedTextbooks(listOf(exercise, article), "What do tree roots do?"))
        assertEquals(listOf(article), EvidenceRelevance.withoutUnaskedTextbooks(listOf(exercise, article), "Someone is choking, what do I do?"))
    }

    @Test fun aMathsQuestionKeepsIt() {
        for (question in listOf("How do I simplify a square root?", "What is the slope of a line?", "z-score formula",
                "how do i calculate the mean", "What is (-4) x (-6) / 2?", "When are two events A and B independent?")) {
            assertEquals(question, listOf(exercise, article), EvidenceRelevance.withoutUnaskedTextbooks(listOf(exercise, article), question))
        }
        assertEquals(listOf(exercise, article), EvidenceRelevance.withoutUnaskedTextbooks(listOf(exercise, article), null))
    }

    // Every test question written for the three textbook packs keeps the textbooks: a missed maths word would hide
    // the pack from the very questions it was built for.
    @Test fun everyTextbookPackTestQuestionKeepsIt() {
        val files = listOf("prealgebra/prealgebra-answers.jsonl", "introductory_statistics/statistics-answers.jsonl",
            "elementary_algebra/elementary-algebra-answers.jsonl")
        val questions = files.flatMap { name ->
            File("../tools/packs/$name").readLines().mapNotNull { line ->
                // Plain JVM tests have no org.json, so the question field is read with its escaped quotes undone.
                Regex("\"question\":\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").find(line)?.groupValues?.get(1)?.replace("\\\"", "\"")
            }
        }
        assertTrue(questions.size >= 70)
        val dropped = questions.filter { EvidenceRelevance.withoutUnaskedTextbooks(listOf(exercise), it).isEmpty() }
        assertEquals(emptyList<String>(), dropped)
    }
}
