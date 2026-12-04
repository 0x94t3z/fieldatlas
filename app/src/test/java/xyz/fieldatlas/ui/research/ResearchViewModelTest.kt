package xyz.fieldatlas.ui.research

import androidx.lifecycle.SavedStateHandle
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import xyz.fieldatlas.inference.FakeInferenceGateway
import xyz.fieldatlas.inference.InferenceGateway
import xyz.fieldatlas.inference.InferenceState
import xyz.fieldatlas.research.Evidence
import xyz.fieldatlas.research.ResearchOrchestrator
import xyz.fieldatlas.research.Retriever

class ResearchViewModelTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
    private val evidence = Evidence("doc", "doc:0000", "Title", "Source", "Fact", 1.0)

    @After fun tearDown() = scope.cancel()

    @Test fun emptySubmitIsIgnored() {
        val inference = FakeInferenceGateway(listOf("unused"))
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(evidence) }, inference)
        viewModel.updateQuestion("  ")
        viewModel.submit()
        assertEquals(ResearchPhase.Idle, viewModel.uiState.value.phase)
        assertEquals(0, inference.generateCalls)
    }

    @Test fun concurrentSubmitIsRejected() {
        var retrievalCalls = 0
        val retriever = Retriever { _, _, _ -> retrievalCalls++; awaitCancellation() }
        val viewModel = viewModel(retriever, FakeInferenceGateway())
        viewModel.updateQuestion("Question")
        viewModel.submit()
        viewModel.submit()
        assertEquals(1, retrievalCalls)
        assertEquals(ResearchPhase.Searching, viewModel.uiState.value.phase)
    }

    @Test fun sourceIdsAndTokensArePreserved() {
        val viewModel = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("Grounded ", "answer [S1]")),
        )
        viewModel.updateQuestion("Explain")
        viewModel.submit()
        val state = viewModel.uiState.value
        assertEquals("Grounded answer [S1]", state.answer)
        assertEquals("doc:0000", state.sources.single().chunkId)
        assertEquals(ResearchPhase.Complete, state.phase)
    }

    @Test fun theBestMatchIsShownWhileTheModelWorksAndFollowsTheSourcesItReads() {
        val waiting = object : InferenceGateway {
            override val state = MutableStateFlow<InferenceState>(InferenceState.Ready)
            override suspend fun load(modelPath: String, systemPrompt: String) = Unit
            override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> =
                flow { awaitCancellation() }
            override suspend fun unload() = Unit
        }
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(evidence) }, waiting)
        viewModel.updateQuestion("Explain")
        viewModel.submit()
        val running = viewModel.uiState.value
        assertTrue(running.phase != ResearchPhase.Complete)
        assertEquals(running.sources.first(), running.preview)
        assertEquals(running.preview, bestMatchSoFar(running))
        viewModel.cancelResearch()
    }

    @Test fun noEvidenceStillCompletesWithOfflineModelAnswer() {
        val viewModel = viewModel(
            Retriever { _, _, _ -> emptyList() },
            FakeInferenceGateway(listOf("Offline model answer")),
        )
        viewModel.updateQuestion("Explain F1")
        viewModel.submit()
        val state = viewModel.uiState.value
        assertEquals("## Model explanation—not verified against saved sources\n\nOffline model answer", state.answer)
        assertTrue(state.sources.isEmpty())
        assertEquals(ResearchPhase.Complete, state.phase)
    }

    @Test fun editingACompletedQuestionHidesItsOldAnswer() {
        val viewModel = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("Answer [S1]")),
        )
        viewModel.updateQuestion("First question")
        viewModel.submit()
        assertEquals(ResearchPhase.Complete, viewModel.uiState.value.phase)

        viewModel.updateQuestion("Second question")
        val state = viewModel.uiState.value
        assertEquals("Second question", state.question)
        assertEquals(ResearchPhase.Idle, state.phase)
        assertTrue(state.answer.isEmpty())
        assertTrue(state.sources.isEmpty())
    }

    @Test fun askAnotherQuestionStartsWithAnEmptyInput() {
        val handle = SavedStateHandle()
        val viewModel = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("Answer [S1]")),
            handle,
        )
        viewModel.updateQuestion("Old question")
        viewModel.submit()
        viewModel.startNewQuestion()
        assertEquals("", viewModel.uiState.value.question)
        assertEquals("", handle.get<String>("research.question"))
    }

    @Test fun modelThinkingIsNeverPresentedAsTheResearchAnswer() {
        val viewModel = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("<thi", "nk>private reasoning", "</th", "ink>\n\nAnswer [S1]")),
        )
        viewModel.updateQuestion("Explain")
        viewModel.submit()
        val state = viewModel.uiState.value
        assertEquals("Answer [S1]", state.answer)
        assertEquals(ResearchPhase.Complete, state.phase)
    }

    @Test fun cancelStopsGenerationJob() {
        var cancelled = false
        val gateway = object : InferenceGateway {
            override val state = MutableStateFlow<InferenceState>(InferenceState.Ready)
            override suspend fun load(modelPath: String, systemPrompt: String) = Unit
            override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> = flow {
                try {
                    emit("first")
                    awaitCancellation()
                } finally {
                    cancelled = true
                }
            }
            override suspend fun unload() = Unit
        }
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(evidence) }, gateway)
        viewModel.updateQuestion("Explain")
        viewModel.submit()
        viewModel.cancelResearch()
        assertTrue(cancelled)
        assertEquals(ResearchPhase.Idle, viewModel.uiState.value.phase)
        assertEquals(ResearchCompletion.Cancelled, viewModel.uiState.value.completion)
        assertEquals("", viewModel.uiState.value.answer)
        assertEquals("doc:0000", viewModel.uiState.value.sources.single().chunkId)
    }

    @Test fun aNewRunWaitsForEveryCancelledRunToLetGo() {
        // The model takes a moment to stop after a cancel. A run started meanwhile must wait for it, even after
        // "Ask another question" and even when a second run is cancelled while it is still waiting. (New topic alone
        // no longer stops a run, see BackgroundAnswerTest; here the first run is stopped first.)
        val letGo = kotlinx.coroutines.CompletableDeferred<Unit>()
        var started = 0
        val prompts = mutableListOf<String>()
        val gateway = object : InferenceGateway {
            override val state = MutableStateFlow<InferenceState>(InferenceState.Ready)
            override suspend fun load(modelPath: String, systemPrompt: String) = Unit
            override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> = flow {
                val first = ++started == 1
                prompts += prompt
                try {
                    emit("part")
                    if (first) awaitCancellation()
                } finally {
                    if (first) kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { letGo.await() }
                }
            }
            override suspend fun unload() = Unit
        }
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(evidence) }, gateway)
        viewModel.updateQuestion("Explain one")
        viewModel.submit()
        viewModel.cancelResearch()
        viewModel.startNewQuestion()
        viewModel.updateQuestion("Explain two")
        viewModel.submit()
        viewModel.cancelResearch()
        viewModel.updateQuestion("Explain three")
        viewModel.submit()
        assertEquals(1, started)
        assertEquals(null, viewModel.uiState.value.error)
        letGo.complete(Unit)
        // The run cancelled while waiting never reached the model; the last one did, without an error.
        assertFalse(prompts.any { "Explain two" in it })
        assertTrue(prompts.drop(1).isNotEmpty() && prompts.drop(1).all { "Explain three" in it })
        assertEquals(null, viewModel.uiState.value.error)
    }

    @Test fun errorsKeepQuestionForRetry() {
        val viewModel = viewModel(
            Retriever { _, _, _ -> throw IOException("broken index") },
            FakeInferenceGateway(),
        )
        viewModel.updateQuestion("Retry me")
        viewModel.submit()
        assertEquals("Retry me", viewModel.uiState.value.question)
        assertEquals(ResearchPhase.Error, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.error.orEmpty().contains("broken index"))
    }

    @Test fun recreationRestoresOnlyLightweightQuestion() {
        val handle = SavedStateHandle()
        val first = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("answer [S1]")),
            handle,
        )
        first.updateQuestion("Persist me")
        first.submit()
        assertFalse(first.uiState.value.answer.isBlank())

        val recreated = viewModel(Retriever { _, _, _ -> emptyList() }, FakeInferenceGateway(), handle)
        assertEquals("Persist me", recreated.uiState.value.question)
        assertTrue(recreated.uiState.value.answer.isBlank())
        assertTrue(recreated.uiState.value.sources.isEmpty())
        assertEquals(ResearchPhase.Idle, recreated.uiState.value.phase)
    }

    private fun viewModel(
        retriever: Retriever,
        inference: InferenceGateway,
        handle: SavedStateHandle = SavedStateHandle(),
        historyStore: xyz.fieldatlas.research.AnswerHistoryStore? = null,
    ) = ResearchViewModel(
        savedStateHandle = handle,
        orchestrator = ResearchOrchestrator(retriever, inference),
        launchScope = scope,
        historyStore = historyStore,
    )

    @Test fun completedAnswerIsSavedToHistory() {
        val store = xyz.fieldatlas.research.AnswerHistoryStore(
            java.io.File(temporaryDir, "answers.json"),
            synchronousWrites = true,
        )
        val viewModel = viewModel(
            Retriever { _, _, _ -> listOf(evidence) },
            FakeInferenceGateway(listOf("Grounded ", "answer [S1]")),
            historyStore = store,
        )
        viewModel.updateQuestion("Explain")
        viewModel.submit()
        val saved = store.records.value.single()
        assertEquals("Explain", saved.question)
        assertEquals("Grounded answer [S1]", saved.answer)
        assertEquals(listOf("Title"), saved.sources)
        // Survives a fresh store reading the same file.
        val reopened = xyz.fieldatlas.research.AnswerHistoryStore(java.io.File(temporaryDir, "answers.json"))
        kotlinx.coroutines.runBlocking { reopened.ensureLoaded() }
        assertEquals(saved.question, reopened.records.value.single().question)
    }

    @Test fun cancelledPartialAnswerIsSavedToHistory() {
        val store = xyz.fieldatlas.research.AnswerHistoryStore(
            java.io.File(temporaryDir, "cancelled.json"),
            synchronousWrites = true,
        )
        // A retriever that never answers keeps the run in the Searching phase; cancelling then
        // records nothing (no text was produced) — blank answers must not litter History.
        val viewModel = viewModel(
            Retriever { _, _, _ -> kotlinx.coroutines.awaitCancellation() },
            FakeInferenceGateway(listOf("unused")),
            historyStore = store,
        )
        viewModel.updateQuestion("Long one")
        viewModel.submit()
        viewModel.cancelResearch()
        assertTrue(store.records.value.isEmpty())
    }

    private val temporaryDir: java.io.File by lazy { 
        java.nio.file.Files.createTempDirectory("history").toFile().apply { deleteOnExit() }
    }

    @Test fun aFollowUpIsSearchedAsOneQuestionAndKeptWithItsTopic() {
        val store = xyz.fieldatlas.research.AnswerHistoryStore(java.io.File(temporaryDir, "followups.json"), synchronousWrites = true)
        val searched = mutableListOf<String>()
        val viewModel = viewModel(
            Retriever { query, _, _ -> searched += query; listOf(evidence) },
            FakeInferenceGateway(listOf("Answer [S1]")),
            historyStore = store,
        )
        viewModel.updateQuestion("What are the tipping customs in Japan?")
        viewModel.submit()
        val first = viewModel.uiState.value
        viewModel.submitFollowUp("what about South Korea?")
        val state = viewModel.uiState.value
        assertEquals("What are the tipping customs in South Korea?", state.question)
        assertEquals("what about South Korea?", state.shownQuestion)
        assertEquals(listOf("What are the tipping customs in Japan?"), state.earlier.map { it.asked })
        assertEquals(first.topic, state.topic)
        assertTrue(searched.last(), searched.last().contains("korea", ignoreCase = true))
        val (followUp, original) = store.records.value
        assertEquals("what about South Korea?", followUp.question)
        assertEquals("What are the tipping customs in South Korea?", followUp.readAs)
        assertEquals(original.topic, followUp.topic)
        assertEquals(null, original.readAs)
    }

    @Test fun aFollowUpAlsoReadsThePassagesOfTheAnswerItFollows() {
        val overview = Evidence("hagia", "hagia:0000", "Hagia Sophia — Overview", "Source",
            "Hagia Sophia is a former church in Istanbul, a mosque after 1453.", 1.0)
        val details = Evidence("hagia-history", "hagia-history:0000", "Hagia Sophia — History", "Source",
            "Hagia Sophia became a museum in 1935; in July 2020 Hagia Sophia was turned back into a mosque.", 1.0)
        var call = 0
        val viewModel = viewModel(
            // The follow-up's own search finds only the overview, as on the phone; the history passage was the first answer's.
            Retriever { _, _, _ -> call++; if (call == 1) listOf(details) else listOf(overview) },
            FakeInferenceGateway(listOf("First [S1]", "Second [S1]", "Third [S1]")),
        )
        viewModel.updateQuestion("tell me about the hagia sophia")
        viewModel.submit()
        assertEquals(listOf("hagia-history:0000"), viewModel.uiState.value.sources.map { it.chunkId })
        viewModel.submitFollowUp("when was it turned back into a mosque?")
        val sources = viewModel.uiState.value.sources.map { it.chunkId }
        assertEquals(listOf("hagia-history:0000", "hagia:0000"), sources)
    }

    @Test fun reopeningATopicWhoseAnswersShareAMillisecondShowsTheLatestOne() {
        val store = xyz.fieldatlas.research.AnswerHistoryStore(java.io.File(temporaryDir, "same-millisecond.json"), synchronousWrites = true)
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(evidence) }, FakeInferenceGateway(listOf("Explanation [S1]")), historyStore = store)
        viewModel.updateQuestion("explain ocean tides")
        viewModel.submit()
        viewModel.submitFollowUp("why does it happen?")
        assertEquals(ResearchPhase.Complete, viewModel.uiState.value.phase)

        // Instant answers can share a millisecond. History's newest-first order must break the tie, so the follow-up
        // reopens as the latest answer and the first question folds above it.
        val saved = store.records.value.map { it.copy(createdAtEpochMs = 10_000L) }
        val reopened = viewModel(Retriever { _, _, _ -> listOf(evidence) }, FakeInferenceGateway(listOf("Explanation [S1]")), historyStore = store)
        assertTrue(reopened.continueTopic(saved.first(), saved))
        assertEquals("why does it happen?", reopened.uiState.value.shownQuestion)
        assertEquals(listOf("explain ocean tides"), reopened.uiState.value.earlier.map { it.asked })
    }

    @Test fun aFollowUpNeedsAFinishedAnswerAndEditStartsOver() {
        val viewModel = viewModel(Retriever { _, _, _ -> kotlinx.coroutines.awaitCancellation() }, FakeInferenceGateway())
        viewModel.submitFollowUp("and in winter?")
        assertEquals(ResearchPhase.Idle, viewModel.uiState.value.phase)

        val answering = viewModel(Retriever { _, _, _ -> listOf(evidence) }, FakeInferenceGateway(listOf("Answer [S1]")))
        answering.updateQuestion("Best vegan food in Lisbon")
        answering.submit()
        answering.submitFollowUp("which one is closest to the castle?")
        answering.editReadAs()
        val edited = answering.uiState.value
        assertEquals("Best vegan food in Lisbon: which one is closest to the castle?", edited.question)
        assertEquals("", edited.asked)
        assertTrue(edited.earlier.isEmpty())
        assertEquals(ResearchPhase.Idle, edited.phase)
    }

    // The instant list is the finished answer; the reader's note arrives on that finished page and never blocks a question.
    private class ListingReader(private val reply: Flow<String>) : InferenceGateway {
        override val state = MutableStateFlow<InferenceState>(InferenceState.Ready)
        override val readsPassages: Boolean get() = true
        override suspend fun load(modelPath: String, systemPrompt: String) = Unit
        override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> = reply
        override suspend fun unload() = Unit
    }
    private val maxListing = Evidence("osm-place-n246008301", "osm-place-n246008301:0000", "Haparanda — Max", "https://www.openstreetmap.org/node/246008301",
        "Destination: Haparanda\nCategory: Eat\nPlace: Max\nType: fast food\nVegan: vegan options\nCuisine: burger\n" +
            "Latitude: 65.841009\nLongitude: 24.133401\nMap data snapshot: 2026-10-02 (© OpenStreetMap contributors)", -17.0)

    @Test fun aPlaceListIsFinishedAtOnceAndGainsTheReadersNote() {
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(maxListing) }, ListingReader(kotlinx.coroutines.flow.flowOf("Max has vegan options [S1].")))
        viewModel.updateQuestion("vegan restaurants in haparanda")
        viewModel.submit()
        val state = viewModel.uiState.value
        assertEquals(ResearchPhase.Complete, state.phase)
        assertTrue(state.answer, "**Max**" in state.answer)
        assertFalse(state.refining)
        assertEquals("Max has vegan options [S1].", state.refinement)
        assertFalse(state.nothingToAdd)
    }

    @Test fun aNoteWithNothingCheckedToSaySaysSo() {
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(maxListing) }, ListingReader(kotlinx.coroutines.flow.flowOf("The saved sources don't say.")))
        viewModel.updateQuestion("vegan restaurants in haparanda")
        viewModel.submit()
        val state = viewModel.uiState.value
        assertEquals(ResearchPhase.Complete, state.phase)
        assertFalse(state.refining)
        assertEquals(null, state.refinement)
        assertTrue("the page says the model had nothing to add", state.nothingToAdd)
    }

    @Test fun aNoteStillBeingWrittenNeverHoldsUpTheNextQuestion() {
        val viewModel = viewModel(Retriever { _, _, _ -> listOf(maxListing) }, ListingReader(flow { awaitCancellation() }))
        viewModel.updateQuestion("vegan restaurants in haparanda")
        viewModel.submit()
        assertEquals(ResearchPhase.Complete, viewModel.uiState.value.phase)
        assertTrue(viewModel.uiState.value.refining)
        assertFalse("the page is finished, not running", viewModel.uiState.value.isRunning)
        viewModel.updateQuestion("vegan restaurants in haparanda today")
        viewModel.submit()
        assertTrue("the next question ran", "**Max**" in viewModel.uiState.value.answer)
        assertEquals("vegan restaurants in haparanda today", viewModel.uiState.value.question)
    }
}
