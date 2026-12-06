package xyz.fieldatlas.research

import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.fieldatlas.inference.InferenceGateway
import xyz.fieldatlas.inference.InferenceState

/** A model too slow for its phone is stopped, and the page shows what the search found (5 Dec 2026). */
class SlowModelAnswerTest {
    private val boat = Evidence("boat", "boat:0", "Boat — Principles", "Local",
        "A boat floats because the upward buoyant force balances its weight. Its hull pushes aside water that weighs as much as the boat.", -1.0)
    private val unrelated = Evidence("study", "study:0", "Drug delivery", "Saved study",
        "The floating duration of tablets in water increased with the treatment.", -1.0)
    private val max = Evidence("osm-place-n246008301", "osm-place-n246008301:0000", "Haparanda — Max", "https://www.openstreetmap.org/node/246008301",
        "Destination: Haparanda\nCategory: Eat\nPlace: Max\nType: fast food\nVegan: vegan options\nCuisine: burger\n" +
            "Address: Norra Esplanaden 8, 95331\nLatitude: 65.841009\nLongitude: 24.133401\nMap data snapshot: 2026-10-02 (© OpenStreetMap contributors)", -17.0)

    private class Model(private val reply: Flow<String>, override val readsPassages: Boolean = false) : InferenceGateway {
        override val state: StateFlow<InferenceState> = MutableStateFlow(InferenceState.Ready)
        var stopped = false
        override suspend fun load(modelPath: String, systemPrompt: String) = Unit
        override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> = flow {
            try { reply.collect { emit(it) } } finally { stopped = true }
        }
        override suspend fun unload() = Unit
    }

    private fun answer(events: List<ResearchEvent>): String = events.filterIsInstance<ResearchEvent.Token>().last { it.replace }.text

    @Test fun aModelThatNeverStartsIsStoppedAndTheSearchAnswers() = runBlocking {
        val model = Model(flow { awaitCancellation() })
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(boat) }, model, answerWaitMillis = 150, answerLimitMillis = 60_000)
            .research("Do boats float?").toList()
        val complete = events.last() as ResearchEvent.Complete
        val text = answer(events)
        assertTrue(text, text.startsWith("The model was stopped after 1 minute without starting its answer. This is the closest passage " +
            "the search found in your saved sources, not a written answer:"))
        assertTrue(text, "> A boat floats because the upward buoyant force balances its weight." in text && "[S1]" in text)
        assertTrue(text, text.endsWith(SlowModelAnswer.ADVICE))
        assertEquals(listOf(boat), events.filterIsInstance<ResearchEvent.Sources>().last().evidence)
        assertEquals(0, complete.metrics.generatedTokenCount)
        assertEquals(setOf("S1"), complete.metrics.citedSourceIds)
        assertTrue("the model was told to stop", model.stopped)
    }

    @Test fun aModelStillWritingAtTheLimitKeepsWhatItWrote() = runBlocking {
        val model = Model(flow { emit("Ice is less dense than liquid water. "); emit("That is "); awaitCancellation() })
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(unrelated) }, model, answerWaitMillis = 150, answerLimitMillis = 400)
            .research("Explain why ice floats on water.").toList()
        val text = answer(events)
        assertTrue(text, "Ice is less dense than liquid water." in text)
        assertTrue(text, text.endsWith("_Stopped after 1 minute while the model was still writing, so the answer above is unfinished._ " + SlowModelAnswer.ADVICE))
        assertTrue(events.last() is ResearchEvent.Complete)
        assertTrue(model.stopped)
    }

    @Test fun aModelThatAnswersInTimeIsLeftAlone() = runBlocking {
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(unrelated) }, Model(flowOf("Ice is less dense than liquid water.")),
            answerWaitMillis = 5_000, answerLimitMillis = 10_000).research("Explain why ice floats on water.").toList()
        assertTrue(events.last() is ResearchEvent.Complete)
        assertFalse(events.filterIsInstance<ResearchEvent.Token>().any { "stopped" in it.text.lowercase() })
    }

    // 5 Dec 2026 audit: a model that writes a draft shown only once checked sends no words until then; it has started.
    @Test fun aDraftBeingWrittenIsNotCalledUnstarted() = runBlocking {
        val writing = Model(flow { repeat(100) { delay(40); emit("Boats float because of buoyancy [S1]. ") } })
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(boat) }, writing, answerWaitMillis = 600, answerLimitMillis = 60_000)
            .research("Do boats float?").toList()
        assertTrue(events.any { it is ResearchEvent.Drafting })
        assertFalse(answer(events), "without starting" in answer(events))
        assertTrue(events.last() is ResearchEvent.Complete)
    }

    @Test fun aDraftStillUnshownAtTheLimitIsCalledStillWorking() = runBlocking {
        val writing = Model(flow { while (true) { delay(40); emit("Boats float because of buoyancy [S1]. ") } })
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(boat) }, writing, answerWaitMillis = 200, answerLimitMillis = 700)
            .research("Do boats float?").toList()
        val text = answer(events)
        assertTrue(text, text.startsWith("The model was still working on its answer after 1 minute, so it was stopped. This is the closest passage"))
        assertTrue(writing.stopped)
    }

    @Test fun timeSpentLoadingTheModelIsNotCounted() = runBlocking {
        val inner = Model(flowOf("A boat floats because of buoyancy [S1]."))
        val slowLoad = xyz.fieldatlas.inference.OnDemandInference(object : InferenceGateway by inner {
            override val state: StateFlow<InferenceState> = MutableStateFlow(InferenceState.Idle)
        }, load = { delay(900) }, profile = { null })
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(boat) }, slowLoad, answerWaitMillis = 300, answerLimitMillis = 60_000)
            .research("Do boats float?").toList()
        assertFalse("a 0.9 s load against a 0.3 s limit is not a slow answer", "stopped" in answer(events))
    }

    // 5 Dec 2026 re-audit: with load time not counted, a load that never ends left the turn waiting for ever.
    @Test fun aLoadThatNeverEndsStillEndsTheTurn() = runBlocking {
        val inner = Model(flowOf("A boat floats because of buoyancy [S1]."))
        val hung = xyz.fieldatlas.inference.OnDemandInference(object : InferenceGateway by inner {
            override val state: StateFlow<InferenceState> = MutableStateFlow(InferenceState.Idle)
        }, load = { awaitCancellation() }, profile = { null })
        val events = kotlinx.coroutines.withTimeout(10_000) {
            // The overall limit is far from the wait: their short ticks stretch unevenly on a slow machine, and on CI
            // a 1 s limit ended first (6 Dec 2026).
            ResearchOrchestrator(Retriever { _, _, _ -> listOf(boat) }, hung, answerWaitMillis = 300, answerLimitMillis = 5_000,
                loadAllowanceMillis = 500).research("Do boats float?").toList()
        }
        assertTrue(answer(events), answer(events).startsWith("The model was stopped after 1 minute without starting its answer."))
    }

    @Test fun aNoteThatTakesTooLongIsGivenUpAndTheListStays() = runBlocking {
        val reader = Model(flow { awaitCancellation() }, readsPassages = true)
        val events = ResearchOrchestrator(Retriever { _, _, _ -> listOf(max) }, reader, answerWaitMillis = 150)
            .research("vegan restaurants in haparanda").toList()
        val complete = events.indexOfFirst { it is ResearchEvent.Complete }
        assertTrue(events.take(complete).filterIsInstance<ResearchEvent.Token>().last().text, "**Max**" in events.take(complete).filterIsInstance<ResearchEvent.Token>().last().text)
        assertEquals(listOf(ResearchEvent.Refining, ResearchEvent.Refined(null)), events.drop(complete + 1))
        assertTrue(reader.stopped)
    }

    @Test fun whatTheSearchFoundIsQuotedOnce() {
        val five = SlowModelAnswer.WAIT_MILLIS
        // Words of a source the app had already placed stay; nothing is quoted twice.
        val led = SlowModelAnswer.unstarted("what is a boat", "## From the saved reference\n\n> A boat is a small vessel. [S1]", listOf(boat), null, false, five)
        assertEquals("## From the saved reference\n\n> A boat is a small vessel. [S1]\n\n_The model had not added its answer after 5 minutes, so it was stopped._ " +
            SlowModelAnswer.ADVICE, led.text)
        assertEquals(setOf("S1"), led.cited)
        // A row of map fields is no passage to quote.
        val fields = SlowModelAnswer.unstarted("museums in haparanda", "", listOf(max), null, false, five)
        assertEquals("The model was stopped after 5 minutes without starting its answer, and the search found no passage for this question " +
            "in your saved sources.\n\n" + SlowModelAnswer.ADVICE, fields.text)
        assertEquals(listOf(max), fields.sources)
        // The passage picked for the question leads, and is listed when the run had not settled its sources yet.
        val early = SlowModelAnswer.unstarted("Do boats float?", "", emptyList(), boat, true, five)
        assertTrue(early.text, "> A boat floats because the upward buoyant force balances its weight." in early.text && "[S1]" in early.text)
        assertEquals(listOf(boat), early.sources)
        val settled = SlowModelAnswer.unstarted("Do boats float?", "", listOf(unrelated, boat), boat, true, five)
        assertTrue(settled.text, "> A boat floats" in settled.text && "[S2]" in settled.text)
        assertEquals(setOf("S2"), settled.cited)
    }
}
