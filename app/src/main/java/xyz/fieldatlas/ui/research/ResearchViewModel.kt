package xyz.fieldatlas.ui.research

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.runBlocking
import com.arm.aichat.PromptProgress
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.fieldatlas.research.Evidence
import xyz.fieldatlas.research.AnswerHistoryStore
import xyz.fieldatlas.research.AnswerText
import xyz.fieldatlas.research.ResearchEvent
import xyz.fieldatlas.research.ResearchMetrics
import xyz.fieldatlas.research.ResearchOrchestrator
import xyz.fieldatlas.speech.SpeechTranscriber
import xyz.fieldatlas.attachments.*
import java.io.File

enum class ResearchPhase { Idle, Planning, Searching, Generating, Complete, Insufficient, Error }

enum class VoicePhase { Idle, Starting, Recording, Processing }

data class VoiceUiState(
    val phase: VoicePhase = VoicePhase.Idle,
    val level: Float = 0f,
    val error: String? = null,
    /** Words recognised so far while recording, already shown in the box being dictated into. */
    val liveText: String = "",
    /** Dictating into the follow-up box under an answer rather than the question box. */
    val forFollowUp: Boolean = false,
)

/**
 * An answer kept off the screen: still researched (or waiting its turn) after New topic, or finished while another was
 * shown. The Research home lists each as one row, and opening it brings back its page with the follow-up box.
 */
data class BackgroundAnswer(
    val id: Long,
    val question: String,
    val startedAtNanos: Long?,
    val done: Boolean = false,
    val failed: Boolean = false,
    val waiting: Boolean = false,
    /** When the research ended, by System.nanoTime(); null while it runs. */
    val finishedAtNanos: Long? = null,
) {
    val running: Boolean get() = !done && !failed

    /** True for an answer that ended within the last [windowNanos]: a note about it then says something new. */
    fun finishedWithin(windowNanos: Long, nowNanos: Long = System.nanoTime()): Boolean =
        finishedAtNanos?.let { nowNanos - it <= windowNanos } == true
}

data class ResearchUiState(
    val attachments: List<AttachmentUiState> = emptyList(),
    /** Files used by this question, separate from files being composed for the next one. */
    val submittedAttachments: List<AttachmentUiState> = emptyList(),
    /** Session files already sent with a question: shown with it, never again in the composer as new. */
    val sentAttachmentIds: Set<String> = emptySet(),
    /** The standalone question research runs on; for a follow-up, the reading built from the topic. */
    val question: String = "",
    /** A follow-up as it was typed ("which one is closest?"); blank for a question asked on its own. */
    val asked: String = "",
    /** Answered questions of the same topic, oldest first. */
    val earlier: List<xyz.fieldatlas.research.FollowUp.Turn> = emptyList(),
    /** Groups a question and its follow-ups in History. */
    val topic: Long? = null,
    val startedAtNanos: Long? = null,
    val answer: String = "",
    val sources: List<Evidence> = emptyList(),
    /** The best passage found so far, shown while the answer is researched; not a source until [sources] lists it. */
    val preview: Evidence? = null,
    /** The preview was picked for the question (its article, or the closest in meaning): the sources do not replace it. */
    val previewChosen: Boolean = false,
    val keywords: List<String> = emptyList(),
    val phase: ResearchPhase = ResearchPhase.Idle,
    val retrievalProgress: Double = 0.0,
    val retrievalVectorMatches: Int = 0,
    /** (tokensRead, tokensTotal) while the engine decodes the answer prompt; null otherwise. */
    val promptRead: Pair<Int, Int>? = null,
    /** The model load this answer waits for, while it lasts; the search's own answer is already on screen. */
    val modelLoad: xyz.fieldatlas.inference.ModelLoad? = null,
    /** (tokens, budget) while a model that reasons first is thinking; null otherwise. */
    val thinking: Pair<Int, Int>? = null,
    /** The answer is a finished list of places and the model is reading it to add a short note. */
    val refining: Boolean = false,
    /** That note, citing the listed places; shown under the list. */
    val refinement: String? = null,
    /** The model read the list and no sentence of its note passed the checks: said under the list, so the line that it was reading does not just vanish. */
    val nothingToAdd: Boolean = false,
    /** Tokens of that note written so far, for its progress bar. */
    val noteWritten: Int = 0,
    val tokensWritten: Int = 0,
    /** The model's draft is being checked against the sources before it is shown. */
    val checking: Boolean = false,
    val metrics: ResearchMetrics? = null,
    /** How long a reopened answer took when it was researched; a live run has [metrics] instead. */
    val savedMillis: Long? = null,
    val completion: ResearchCompletion? = null,
    val error: String? = null,
    /** Asked while another answer was still being researched in the background: that question, until it is done. */
    val waitingFor: String? = null,
    /** When the work began, after any wait for the answer ahead; the clocks count from here. */
    val workingSinceNanos: Long? = null,
    /** The question was spoken into the microphone, so its answer may be read back aloud when it is done. */
    val askedByVoice: Boolean = false,
    /** Opened again from History, not researched now: it is already saved, so leaving it adds nothing "ready". */
    val reopened: Boolean = false,
) {
    /** What the clocks count from: the work, not the wait before it. */
    val clockStartNanos: Long? get() = workingSinceNanos ?: startedAtNanos
    /** What the person asked, as they typed it. */
    val shownQuestion: String get() = asked.ifBlank { question }
    val pendingAttachments: List<AttachmentUiState> get() = attachments.filterNot { it.id in sentAttachmentIds }
    val activeAttachments: List<AttachmentUiState> get() = (submittedAttachments + pendingAttachments).distinctBy { it.id }
    val canAddAttachment: Boolean get() = !isRunning && activeAttachments.size < AttachmentPolicy.MAX_COUNT
    val attachmentsReady: Boolean get() = activeAttachments.all { it.phase == AttachmentPhase.Ready }
    val canSubmit: Boolean get() = question.isNotBlank() && !isRunning && attachmentsReady
    val isRunning: Boolean get() = phase == ResearchPhase.Planning ||
        phase == ResearchPhase.Searching ||
        phase == ResearchPhase.Generating
}

class ResearchViewModel(
    private val savedStateHandle: SavedStateHandle,
    private val orchestrator: ResearchOrchestrator,
    launchScope: CoroutineScope? = null,
    private val createTranscriber: () -> SpeechTranscriber = { error("Speech capture is unavailable") },
    private val onError: (String) -> Unit = {},
    private val historyStore: AnswerHistoryStore? = null,
    attachmentReader: AttachmentReader = AttachmentReader { throw AttachmentException("Attachments are unavailable.") },
    private val cleanupAttachment: (File) -> Unit = {},
    stagedAttachment: (String) -> File? = { null },
    clearAbandonedAttachments: (Set<String>) -> Unit = {},
) : ViewModel() {
    private val scope = launchScope ?: viewModelScope
    // The research pipeline compiles hundreds of patterns the first time it runs and works through every passage; on
    // the main thread that froze a Redmi 13C for 6.7 s ("isn't responding" on any tap). It runs on a worker; only the
    // screen's state is updated on the main thread. A test's own scope keeps everything on its thread.
    private val researchContext: kotlin.coroutines.CoroutineContext =
        if (launchScope == null) kotlinx.coroutines.Dispatchers.Default else kotlin.coroutines.EmptyCoroutineContext
    private val mutableUiState = MutableStateFlow(
        ResearchUiState(question = savedStateHandle.get<String>(QUESTION_KEY).orEmpty()),
    )
    private val attachmentSession = AttachmentSession(scope, attachmentReader, cleanupAttachment)
    /**
     * Where the next file goes. From the question box it starts a new question; from the follow-up box under an
     * answer it joins the topic and the answer stays.
     */
    private var attachForFollowUp = false
    fun selectAttachmentTarget(followUp: Boolean) { attachForFollowUp = followUp }
    fun addAttachment(name: String, load: suspend () -> AttachmentInput) {
        if (mutableUiState.value.isRunning) return
        AttachmentPolicy.checkCount(mutableUiState.value.activeAttachments.size)
        pruneInactiveAttachments()
        if (mutableUiState.value.phase == ResearchPhase.Complete && !attachForFollowUp) {
            mutableUiState.value = ResearchUiState(question = mutableUiState.value.question, attachments = mutableUiState.value.activeAttachments)
        }
        attachmentSession.add(name, load)
    }
    fun removeAttachment(id: String) {
        if (mutableUiState.value.isRunning) return
        mutableUiState.update { it.copy(submittedAttachments = it.submittedAttachments.filterNot { file -> file.id == id }) }
        attachmentSession.remove(id)
    }
    fun retryAttachment(id: String) { if (!mutableUiState.value.isRunning) attachmentSession.retry(id) }
    /** Keep old files until Stop can no longer restore their question; release them before staging another file. */
    private fun pruneInactiveAttachments() {
        val keep = mutableUiState.value.activeAttachments.map { it.id }.toSet()
        attachmentSession.state.value.filterNot { it.id in keep }.forEach { attachmentSession.remove(it.id) }
    }
    val uiState: StateFlow<ResearchUiState> = mutableUiState.asStateFlow()
    private var researchJob: Job? = null

    /** Where a run's progress goes: the screen, or, once New topic has sent it to the background, its own copy. */
    private class RunSink {
        var detached = false
        var state = ResearchUiState()
        /** Ownership follows a background answer so leaving the screen does not delete its originals. */
        var files: List<OwnedAttachment> = emptyList()
    }
    private var currentSink: RunSink? = null

    /** An answer kept off the screen, with the run still writing to it, if any. */
    private class Aside(val id: Long, val sink: RunSink, val job: Job?) {
        var finishedAtNanos: Long? = null
    }
    private val asides = mutableListOf<Aside>()
    private var nextAsideId = 1L
    private val mutableBackground = MutableStateFlow<List<BackgroundAnswer>>(emptyList())
    /** Answers kept off the screen, oldest first, for the Research home's rows and to keep the app alive while one runs. */
    val background: StateFlow<List<BackgroundAnswer>> = mutableBackground.asStateFlow()
    private val mutableVoiceState = MutableStateFlow(VoiceUiState())
    val voiceState: StateFlow<VoiceUiState> = mutableVoiceState.asStateFlow()
    private var activeTranscriber: SpeechTranscriber? = null

    init {
        // Android may close the app while a picker or another app is in front (Xiaomi does this
        // within seconds). The question survives in saved state; bring its files back with it.
        val saved = savedStateHandle.get<ArrayList<String>>(ATTACHMENTS_KEY).orEmpty().mapNotNull { record ->
            val (id, kind, name) = record.split('\t', limit = 3).takeIf { it.size == 3 } ?: return@mapNotNull null
            val file = stagedAttachment(id) ?: return@mapNotNull null
            val type = AttachmentKind.entries.firstOrNull { it.name == kind } ?: return@mapNotNull null
            AttachmentInput(id, name, file, type)
        }
        clearAbandonedAttachments(saved.map { it.id }.toSet())
        if (saved.isNotEmpty()) attachmentSession.restore(saved)
        scope.launch {
            attachmentSession.state.collect { attachments ->
                mutableUiState.update { it.copy(attachments = attachments) }
            }
        }
        scope.launch {
            // A new topic must not restore the previous topic's files after Android closes the process.
            uiState.map { it.activeAttachments }.distinctUntilChanged().collect { active ->
                savedStateHandle[ATTACHMENTS_KEY] = ArrayList(attachmentSession.staged(active.map { it.id }.toSet())
                    .map { "${it.id}\t${it.kind.name}\t${it.displayName}" })
            }
        }
        scope.launch {
            orchestrator.promptProgress.collect { progress: PromptProgress? ->
                mutableUiState.update { state ->
                    state.copy(
                        promptRead = progress?.let { it.processed to it.total },
                    )
                }
            }
        }
        scope.launch {
            // Retrieval milestones reach the orchestrator as a StateFlow, not flow events: the
            // retriever publishes them from its IO worker coroutine (see ResearchOrchestrator).
            orchestrator.searchProgress.collect { fraction ->
                mutableUiState.update { state ->
                    state.copy(retrievalProgress = fraction.coerceIn(0.0, 1.0))
                }
            }
        }
        scope.launch {
            orchestrator.modelLoad.collect { load ->
                mutableUiState.update { state -> state.copy(modelLoad = load.takeIf { state.isRunning || state.refining }) }
            }
        }
        scope.launch {
            orchestrator.noteTokens.collect { written -> mutableUiState.update { it.copy(noteWritten = written) } }
        }
        scope.launch {
            orchestrator.vectorMatches.collect { count ->
                mutableUiState.update { state ->
                    state.copy(retrievalVectorMatches = count.coerceAtLeast(0))
                }
            }
        }
    }

    /**
     * Mic button entry point. Idle starts capture; Recording (or the brief
     * Starting phase while the model loads) stops it. Transcription is only
     * parked into the question box — the user still presses Start research.
     */
    /** Where dictation writes: the question box, or the follow-up box under an answer. Chosen before the mic starts. */
    private var voiceForFollowUp = false
    fun selectVoiceTarget(followUp: Boolean) {
        if (mutableVoiceState.value.phase == VoicePhase.Idle) voiceForFollowUp = followUp
    }

    private val mutableFollowUpDraft = MutableStateFlow("")
    /** The follow-up being typed or dictated under an answer. */
    val followUpDraft: StateFlow<String> = mutableFollowUpDraft.asStateFlow()
    fun updateFollowUpDraft(text: String) {
        mutableFollowUpDraft.value = text
        if (mutableVoiceState.value.error != null && mutableVoiceState.value.phase == VoicePhase.Idle)
            mutableVoiceState.value = mutableVoiceState.value.copy(error = null)
    }

    // Each recording's number; leaving the follow-up box moves it on, so a recording still loading or transcribing
    // when the box left finds itself stale and writes nothing, instead of filling the question box over the answer.
    private var voiceSession = 0

    /** The follow-up box left the screen: a recording into it is dropped rather than left running. */
    fun leaveFollowUp() {
        if (!voiceForFollowUp) return
        voiceSession++
        activeTranscriber?.let { transcriber ->
            activeTranscriber = null
            scope.launch { runCatching { transcriber.cancel() } }
            // The abandoned recording's words go; what was typed before it stays.
            mutableFollowUpDraft.value = voiceBaseQuestion
        }
        voiceForFollowUp = false
        mutableVoiceState.value = VoiceUiState()
    }

    private fun writeDictation(text: String, forFollowUp: Boolean) = if (forFollowUp) updateFollowUpDraft(text) else updateQuestion(text)

    fun onMicClick() {
        if (mutableUiState.value.isRunning) return
        when (mutableVoiceState.value.phase) {
            VoicePhase.Idle -> startVoiceCapture()
            VoicePhase.Recording -> stopVoiceCapture()
            VoicePhase.Starting, VoicePhase.Processing -> Unit
        }
    }

    fun onMicrophonePermissionDenied() {
        mutableVoiceState.value = VoiceUiState(
            error = "Allow microphone access in Android settings to use offline dictation.",
            forFollowUp = voiceForFollowUp,
        )
    }

    private fun startVoiceCapture() {
        scope.launch {
            val forFollowUp = voiceForFollowUp
            val session = voiceSession
            mutableVoiceState.value = VoiceUiState(VoicePhase.Starting, forFollowUp = forFollowUp)
            val transcriber = runCatching { createTranscriber() }.getOrNull()
            if (session != voiceSession) {
                transcriber?.let { runCatching { it.cancel() } }
                return@launch
            }
            if (transcriber == null) {
                mutableVoiceState.value = VoiceUiState(error = "Voice input isn't available on this phone right now.", forFollowUp = forFollowUp)
                return@launch
            }
            activeTranscriber = transcriber
            // Live words are appended to what was already typed; stop() swaps in the final text.
            voiceBaseQuestion = (if (forFollowUp) mutableFollowUpDraft.value else mutableUiState.value.question).trim()
            val startFailure = runCatching {
                transcriber.start(
                    onLevel = { level ->
                        mutableVoiceState.value = mutableVoiceState.value.copy(level = level.coerceIn(0f, 1f))
                    },
                    onText = { live ->
                        scope.launch {
                            if (activeTranscriber !== transcriber || session != voiceSession) return@launch
                            mutableVoiceState.value = mutableVoiceState.value.copy(liveText = live)
                            writeDictation(joinQuestion(voiceBaseQuestion, live), forFollowUp)
                        }
                    },
                )
            }.exceptionOrNull()
            if (session != voiceSession) return@launch
            if (startFailure != null || activeTranscriber !== transcriber) {
                activeTranscriber = null
                runCatching { transcriber.cancel() }
                val reason = startFailure?.let { "Could not start recording: ${it.message ?: it.javaClass.simpleName}" }
                mutableVoiceState.value = VoiceUiState(error = reason, forFollowUp = forFollowUp)
                return@launch
            }
            mutableVoiceState.value = VoiceUiState(VoicePhase.Recording, forFollowUp = forFollowUp)
        }
    }

    private var voiceBaseQuestion = ""

    /** The words the last recording put in a box; a question sent with them in it was asked by voice. */
    private var lastDictated = ""

    private fun askedByVoice(sent: String): Boolean =
        lastDictated.isNotBlank() && sent.contains(lastDictated, ignoreCase = true).also { lastDictated = "" }

    private fun joinQuestion(base: String, spoken: String) = listOf(base, spoken.trim()).filter(String::isNotBlank).joinToString(" ")

    private fun stopVoiceCapture() {
        scope.launch {
            val transcriber = activeTranscriber ?: return@launch
            val live = mutableVoiceState.value.liveText
            val forFollowUp = voiceForFollowUp
            val session = voiceSession
            mutableVoiceState.value = VoiceUiState(VoicePhase.Processing, forFollowUp = forFollowUp)
            val result = runCatching { transcriber.stop() }
            if (session != voiceSession) return@launch
            activeTranscriber = null
            // The final pass can correct the live guess; if it returns nothing, keep what was shown.
            val transcript = result.getOrDefault("").ifBlank { live }
            lastDictated = transcript.trim()
            writeDictation(joinQuestion(voiceBaseQuestion, transcript), forFollowUp)
            val failure = result.exceptionOrNull()
            mutableVoiceState.value = VoiceUiState(
                forFollowUp = forFollowUp,
                error = failure?.let {
                    "The recording stopped early: ${it.message ?: it.javaClass.simpleName}"
                } ?: if (transcript.isBlank()) "No speech was detected. Try speaking again." else null,
            )
        }
    }

    fun updateQuestion(question: String) {
        savedStateHandle[QUESTION_KEY] = question
        // A dictation error describes the last recording, not a question typed since.
        if (mutableVoiceState.value.error != null && mutableVoiceState.value.phase == VoicePhase.Idle)
            mutableVoiceState.value = mutableVoiceState.value.copy(error = null)
        if (mutableUiState.value.phase == ResearchPhase.Complete && question != mutableUiState.value.question) {
            // The finished page is being left for a new question: a note still coming for it is not needed.
            stopRefining()
            pruneInactiveAttachments()
        }
        mutableUiState.update { state ->
            if (state.phase == ResearchPhase.Complete && question != state.question) {
                ResearchUiState(question = question, attachments = state.activeAttachments)
            } else {
                state.copy(question = question)
            }
        }
    }

    /**
     * Runs cancelled and not yet finished, which the next run waits for. Every one is kept: an emergency answered while
     * a stopped answer still held the model finishes first, and remembering only the latest forgot the one holding it.
     */
    private val stoppingJobs = mutableListOf<kotlinx.coroutines.Job>()

    /** Cancels the running answer and remembers it, so the next run starts only after it has let go of the model. */
    /**
     * Runs whose answer is finished and which are only adding a note under a list of places. Kept by job, not by what
     * the page shows: typing the next question clears the page while the note is still being written.
     */
    private val refiningJobs = mutableSetOf<Job>()

    /** A note still being written never holds up the next question: it is given up, and the next run waits only for it to let go. */
    private fun stopRefining() {
        refiningJobs.filter { it.isActive }.forEach { job ->
            job.cancel()
            stoppingJobs += job
            if (job === researchJob) researchJob = null
        }
        refiningJobs.clear()
        mutableUiState.update { if (it.refining) it.copy(refining = false) else it }
        // A note being written for an answer finished in the background is given up too; its card must not keep saying
        // it is reading (5 Dec 2026 audit).
        asides.filter { it.sink.state.refining }.forEach { aside -> settleBackground(aside.sink, aside.sink.state.copy(refining = false)) }
    }

    private fun stopRunning() {
        researchJob?.let { job -> job.cancel(); stoppingJobs.removeAll { it.isCompleted }; stoppingJobs += job }
        researchJob = null
    }

    fun submit() {
        // Trimmed as History saves it, so an answer read there is known as the one on the home's row.
        val question = mutableUiState.value.question.trim()
        stopRefining()
        if (question.isBlank() || !mutableUiState.value.attachmentsReady || researchJob?.isActive == true) return
        beforeFollowUp = null
        run(question, asked = "", earlier = emptyList(), topic = System.currentTimeMillis(), byVoice = askedByVoice(question))
    }

    /**
     * Asks [text] about the answer on screen. The follow-up is read together with the question it
     * follows, and that reading is what research runs on and what the progress screen shows.
     */
    fun submitFollowUp(text: String) {
        stopRefining()
        val state = mutableUiState.value
        if (text.isBlank() || state.answer.isBlank() || state.isRunning || !state.attachmentsReady ||
            researchJob?.isActive == true) return
        val earlier = state.earlier + xyz.fieldatlas.research.FollowUp.Turn(state.shownQuestion, state.question, state.answer,
            state.sources, state.metrics?.totalMillis ?: state.savedMillis)
        val readAs = xyz.fieldatlas.research.FollowUp.readAs(state.question, text, root = earlier.first().readAs, answer = state.answer)
        savedStateHandle[QUESTION_KEY] = readAs
        mutableFollowUpDraft.value = ""
        attachForFollowUp = false
        beforeFollowUp = state
        // Every follow-up keeps the topic and its files: "what is the maximum daily dose?" or "explain the termination
        // clause" name no earlier subject, yet need it. A real change of subject is New topic, or Edit on the reading.
        run(readAs, asked = text.trim(), earlier = earlier, topic = state.topic ?: System.currentTimeMillis(), byVoice = askedByVoice(text),
            // An attached file's passages travel with the file itself, not as saved sources: after Continue the file
            // is no longer attached, and its words must not be quoted as the library's.
            // A question of its own after an emergency carries none of the guide's passages (see FollowUp.leavesEmergency).
            carried = xyz.fieldatlas.research.TopicEvidence.Carried(text.trim(),
                if (readAs == text.trim().replace(Regex("\\s+"), " ")) emptyList()
                else state.sources.filterNot { it.documentId.startsWith("attachment:") }, earlier))
    }

    /**
     * The reading of a follow-up was wrong: stop, and put it in the question box to correct and
     * ask on its own.
     */
    fun editReadAs() {
        val state = mutableUiState.value
        if (state.asked.isBlank()) return
        beforeFollowUp = null
        stopRunning()
        pruneInactiveAttachments()
        savedStateHandle[QUESTION_KEY] = state.question
        mutableUiState.value = ResearchUiState(question = state.question, attachments = state.activeAttachments)
    }

    private fun run(question: String, asked: String, earlier: List<xyz.fieldatlas.research.FollowUp.Turn>, topic: Long,
                    carried: xyz.fieldatlas.research.TopicEvidence.Carried? = null, byVoice: Boolean = false,
                    selectedAttachments: List<AttachmentUiState> = mutableUiState.value.activeAttachments) {
        stopRefining()
        // One answer is researched at a time on the phone: a question asked while another runs in the background
        // waits for it, and says so.
        val ahead = asides.filter { it.sink.state.isRunning }.mapNotNull { aside -> aside.job?.takeIf { it.isActive } }
        // A run cancelled a moment ago may still be letting go of the model and search; start after it,
        // or the new run fails with "Another local research run is active".
        val previous = stoppingJobs.filterNot { it.isCompleted }
        // Saved emergency guidance never waits behind another answer: it reads neither the model nor the search, so it
        // runs while that answer goes on. On 24 Oct a bee sting with swelling lips waited 20 minutes on a 6 GB phone.
        // A stopped answer is no longer active while it lets go, but it is not finished either.
        val busy = ahead.isNotEmpty() || previous.isNotEmpty()
        val withoutWaiting = if (busy) orchestrator.answerWithoutWaiting(question, selectedAttachments.isNotEmpty(), carried) else null
        // The time shown is from asking to the finished answer, any wait included.
        val submittedAt = System.nanoTime()
        mutableUiState.value = ResearchUiState(
            question = question,
            asked = asked,
            earlier = earlier,
            topic = topic,
            attachments = attachmentSession.state.value,
            submittedAttachments = selectedAttachments,
            sentAttachmentIds = mutableUiState.value.sentAttachmentIds + selectedAttachments.map { it.id },
            startedAtNanos = System.nanoTime(),
            phase = ResearchPhase.Searching,
            waitingFor = if (withoutWaiting != null) null
                else asides.lastOrNull { it.sink.state.isRunning && it.job?.isActive == true }?.sink?.state?.shownQuestion,
            askedByVoice = byVoice,
        )
        val sink = RunSink()
        currentSink = sink
        val rawAnswer = StringBuilder()
        // The files as attached now: a question that waits its turn off the screen keeps them, while the screen
        // starts afresh and may attach others to the next question.
        val attached = selectedAttachments.mapNotNull { it.extracted }
        researchJob = scope.launch {
            val self = coroutineContext[Job]
            if (withoutWaiting == null) {
                // Waited for even if this run is cancelled meanwhile, so a run after it also waits for the one before.
                kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) { previous.forEach { it.join() }; ahead.forEach { it.join() } }
            }
            // A run cancelled while it waited never touches the model.
            ensureActive()
            if (ahead.isNotEmpty() && withoutWaiting == null) {
                val now = System.nanoTime()
                if (sink.detached) settleBackground(sink, sink.state.copy(waitingFor = null, workingSinceNanos = now))
                else mutableUiState.update { it.copy(waitingFor = null, workingSinceNanos = now) }
            }
            (withoutWaiting ?: orchestrator.research(question, attachments = attached, topic = carried))
                .flowOn(researchContext).collect { event ->
                // A stopped run says nothing more: its last progress would otherwise be copied over what Stop put back.
                ensureActive()
                val current = if (sink.detached) sink.state else mutableUiState.value
                val next = when (event) {
                    is ResearchEvent.Planning -> current.copy(
                        phase = ResearchPhase.Planning,
                        error = null,
                    )
                    is ResearchEvent.Keywords -> current.copy(keywords = event.terms)
                    is ResearchEvent.Searching -> current.copy(
                        phase = ResearchPhase.Searching,
                        retrievalProgress = 0.0,
                        retrievalVectorMatches = 0,
                        error = null,
                    )
                    // The passages the answer is written from lead with the one the run settled on; the first search's top
                    // hit was a side section ("Hanaoka Seishū — Popular culture" for "who was Hanaoka Seishu", 1 Nov).
                    // Only where a preview was allowed: first aid never gets one. A preview picked for the question
                    // stays: "Hanoi — Drink" for the faucet in Hanoi, not the settled run's "Drink — Overview" (3 Nov).
                    is ResearchEvent.Sources -> current.copy(sources = event.evidence,
                        preview = previewAfterSources(current, event.evidence))
                    is ResearchEvent.Preview -> current.copy(preview = event.evidence, previewChosen = event.chosen)
                    is ResearchEvent.Lead -> {
                        // Shown while the model is still reading its prompt; tokensWritten
                        // stays at zero so the prefill progress label remains visible.
                        rawAnswer.clear()
                        rawAnswer.append(event.text)
                        current.copy(
                            answer = AnswerText.visible(rawAnswer.toString()),
                            phase = ResearchPhase.Generating,
                        )
                    }
                    is ResearchEvent.Token -> {
                        // The orchestrator emits one empty marker token right after Sources to
                        // flip the phase while the prompt is still being READ; it is not an
                        // answer token and must not light up the written counter, or the
                        // read-progress label would be hidden from the first millisecond.
                        val marker = event.text.isEmpty()
                        if (event.replace) rawAnswer.clear()
                        rawAnswer.append(event.text)
                        current.copy(
                            answer = AnswerText.visible(rawAnswer.toString()),
                            phase = ResearchPhase.Generating,
                            tokensWritten = current.tokensWritten + if (marker) 0 else 1,
                            checking = current.checking && marker,
                            thinking = current.thinking.takeIf { marker },
                        )
                    }
                    // After Complete, on the finished list: the page is not a run again, it only gains a note.
                    is ResearchEvent.Refining -> {
                        self?.let { refiningJobs += it }
                        // What the engine last read belongs to an earlier answer: the note's bar starts empty.
                        if (current.phase == ResearchPhase.Complete) current.copy(refining = true, promptRead = null, noteWritten = 0) else current
                    }
                    is ResearchEvent.Refined -> {
                        self?.let { refiningJobs -= it }
                        if (current.phase != ResearchPhase.Complete || !current.refining) current
                        else current.copy(refining = false, refinement = event.note, nothingToAdd = event.note == null).also { state ->
                            event.note?.let { historyStore?.annotate(state.shownQuestion, state.answer, it) }
                        }
                    }
                    is ResearchEvent.Thinking -> current.copy(
                        phase = ResearchPhase.Generating,
                        thinking = event.tokens to event.budget,
                    )
                    // Progress only: an unreviewed draft is never put on screen.
                    is ResearchEvent.Drafting -> current.copy(
                        phase = ResearchPhase.Generating,
                        tokensWritten = event.tokens,
                        checking = event.checking,
                    )
                    is ResearchEvent.Complete -> {
                        val metrics = event.metrics.copy(
                            totalMillis = maxOf(event.metrics.totalMillis, (System.nanoTime() - submittedAt) / 1_000_000L))
                        // Numbered as the answer cites them, here once, so the page, a source's own screen, History
                        // and a shared copy all give a passage the same number.
                        val (finalAnswer, finalSources) = xyz.fieldatlas.research.SourceOrder.citedFirst(
                            AnswerText.finalized(rawAnswer.toString(), current.sources.size), current.sources)
                        current.copy(
                            answer = finalAnswer,
                            sources = finalSources,
                            phase = ResearchPhase.Complete,
                            metrics = metrics,
                            completion = ResearchCompletion.Complete,
                        ).also {
                            val state = it
                            historyStore?.record(
                                question = state.shownQuestion,
                                answer = state.answer,
                                sources = state.sources.map { evidence -> evidence.title },
                                evidence = historyEvidence(state.sources),
                                topic = state.topic,
                                readAs = state.question.takeIf { state.asked.isNotBlank() },
                                durationMs = metrics.totalMillis,
                                metrics = metrics,
                            )
                        }
                    }
                    is ResearchEvent.InsufficientEvidence -> current.copy(
                        phase = ResearchPhase.Insufficient,
                        error = event.reason,
                    )
                    is ResearchEvent.Failed -> current.copy(
                        phase = ResearchPhase.Error,
                        error = event.message,
                    ).also { onError("Answer attempt failed: ${event.message}") }
                }
                if (sink.detached) settleBackground(sink, next) else mutableUiState.value = next
            }
        }
    }

    /** An answer's progress off the screen: kept with it, and its state (running, ready, no answer) shown on the home. */
    private fun settleBackground(sink: RunSink, state: ResearchUiState) {
        sink.state = state
        val aside = asides.firstOrNull { it.sink === sink } ?: return
        // The moment it ended, so the app can tell an answer that has just finished from one found finished later.
        if (!state.isRunning && aside.finishedAtNanos == null) aside.finishedAtNanos = System.nanoTime()
        publishAsides()
    }

    private fun publishAsides() {
        // Every running answer stays; of the finished ones only the latest few, the rest are in History.
        val finished = asides.filter { !it.sink.state.isRunning }
        if (finished.size > MAX_FINISHED_ASIDE) {
            val expired = finished.take(finished.size - MAX_FINISHED_ASIDE)
            expired.forEach { releaseFiles(it.sink) }
            asides.removeAll(expired.toSet())
        }
        mutableBackground.value = asides.map { aside ->
            val state = aside.sink.state
            val answered = state.phase == ResearchPhase.Complete && state.answer.isNotBlank()
            BackgroundAnswer(aside.id, state.shownQuestion, state.clockStartNanos, done = answered,
                failed = !state.isRunning && !answered, waiting = state.waitingFor != null,
                finishedAtNanos = aside.finishedAtNanos)
        }
    }

    private fun releaseFiles(sink: RunSink) {
        val files = sink.files
        sink.files = emptyList()
        files.forEach { cleanupAttachment(it.input.localFile) }
    }

    /** The answer on screen goes on off it, if it is still being researched. */
    private fun detachForeground(): Boolean {
        val state = mutableUiState.value
        val sink = currentSink
        if (!state.isRunning || sink == null || researchJob?.isActive != true) return false
        sink.state = state
        sink.files = attachmentSession.take(state.submittedAttachments.map { it.id }.toSet())
        sink.detached = true
        asides += Aside(nextAsideId++, sink, researchJob)
        researchJob = null
        currentSink = null
        publishAsides()
        return true
    }

    /** The screen starts afresh, with nothing attached and nothing drafted. */
    private fun clearForeground() {
        beforeFollowUp = null
        attachmentSession.clear()
        stopRunning()
        mutableFollowUpDraft.value = ""
        attachForFollowUp = false
        savedStateHandle[QUESTION_KEY] = ""
        mutableUiState.value = ResearchUiState()
    }

    /**
     * Leaving the answer page for the Research home, which starts afresh. One still being researched goes on in the
     * background, as with New topic, so the app can say when it is ready. A finished one was just read and is in
     * History: an "Answer ready" row for it only repeated what the person had seen.
     */
    fun leaveAnswer() {
        if (mutableUiState.value.isRunning) {
            if (detachForeground()) clearForeground()
            return
        }
        leaveFinished()
    }

    private fun leaveFinished() {
        val state = mutableUiState.value
        if (state.phase != ResearchPhase.Complete || state.answer.isBlank()) return
        currentSink = null
        clearForeground()
    }

    /**
     * Brings an answer kept off the screen back onto it: its page, with the follow-up box. What was on the screen is
     * not lost: one still being researched goes on off it, and a finished one gets its own row. Returns false for an
     * answer that ended without one, which is only dismissed.
     */
    fun openAside(id: Long): Boolean {
        val aside = asides.firstOrNull { it.id == id } ?: return false
        val state = aside.sink.state
        val answered = state.phase == ResearchPhase.Complete && state.answer.isNotBlank()
        if (!state.isRunning && !answered) return false
        if (!detachForeground() && mutableUiState.value.isRunning) return false
        asides.remove(aside)
        clearForeground()
        attachmentSession.restoreOwned(aside.sink.files)
        aside.sink.files = emptyList()
        aside.sink.detached = false
        currentSink = aside.sink
        researchJob = aside.job?.takeIf { it.isActive }
        beforeFollowUp = null
        mutableFollowUpDraft.value = ""
        savedStateHandle[QUESTION_KEY] = state.question
        mutableUiState.value = state.copy(attachments = attachmentSession.state.value)
        publishAsides()
        return true
    }

    /** A finished answer's row was dismissed; the answer itself is in History. */
    fun dismissAside(id: Long) {
        val removed = asides.firstOrNull { it.id == id && !it.sink.state.isRunning } ?: return
        releaseFiles(removed.sink)
        asides.remove(removed)
        publishAsides()
    }

    /**
     * Picks a topic up again from History: its latest answer is shown as finished, the questions before it fold above
     * it, and the next follow-up reads it like any other (with the passages saved alongside it). Returns false while an
     * answer is being written, which is never interrupted for this.
     */
    fun continueTopic(record: xyz.fieldatlas.research.AnswerRecord, history: List<xyz.fieldatlas.research.AnswerRecord>): Boolean {
        if (mutableUiState.value.isRunning) return false
        beforeFollowUp = null
        // An answer saved before topics existed starts its own: its follow-ups take its time as their topic.
        val key = record.topicKey
        val turns = history.filter { it.topicKey == key }
            // History is newest first, including entries with the same millisecond. Reverse that stable order
            // after sorting so a timestamp tie cannot reopen an older answer as the latest one.
            .sortedByDescending { it.createdAtEpochMs }.reversed().ifEmpty { listOf(record) }
        val last = turns.last()
        // Read again from History, an answer that finished off the screen has been seen: its "Answer ready" row goes.
        val seen = asides.filter { aside ->
            val state = aside.sink.state
            !state.isRunning && turns.any { it.question == state.shownQuestion && it.answer == state.answer }
        }
        if (seen.isNotEmpty()) { seen.forEach { releaseFiles(it.sink) }; asides.removeAll(seen.toSet()); publishAsides() }
        stopRunning()
        attachmentSession.clear()
        mutableFollowUpDraft.value = ""
        attachForFollowUp = false
        // Saved before sources were numbered as cited, an answer is numbered that way when it is opened again.
        val shown = xyz.fieldatlas.research.SourceOrder.citedFirst(last.answer, last.evidence)
        val readAs = last.readAs ?: last.question
        savedStateHandle[QUESTION_KEY] = readAs
        mutableUiState.value = ResearchUiState(
            question = readAs,
            asked = if (last.readAs != null) last.question else "",
            earlier = turns.dropLast(1).map { xyz.fieldatlas.research.FollowUp.Turn(it.question, it.readAs ?: it.question, it.answer,
                it.evidence, it.durationMs) },
            topic = last.topic ?: last.createdAtEpochMs,
            answer = shown.first,
            sources = shown.second,
            phase = ResearchPhase.Complete,
            completion = ResearchCompletion.Complete,
            savedMillis = last.durationMs,
            metrics = last.metrics,
            refinement = last.note,
            reopened = true,
        )
        return true
    }

    /** Clears the finished answer so the screen returns to a fresh-asking state. */
    fun startNewQuestion() {
        // Never stopped: an answer being researched, or waiting its turn, goes on off the screen and is saved to
        // History when it is done. The phone researches one at a time; the next question waits for it.
        if (!detachForeground() && mutableUiState.value.isRunning) cancelResearch()
        // An answer sent off the screen already read its files' text; the new topic starts with none.
        clearForeground()
    }

    fun cancelResearch() {
        val wasRunning = mutableUiState.value.isRunning
        stopRunning()
        if (wasRunning) {
            // Keep whatever the model managed to write: a half-answer the user walked away
            // from and cancelled is still worth finding in History later.
            val state = mutableUiState.value
            historyStore?.record(
                question = state.shownQuestion,
                answer = state.answer,
                sources = state.sources.map { evidence -> evidence.title },
                evidence = historyEvidence(state.sources),
                topic = state.topic,
                readAs = state.question.takeIf { state.asked.isNotBlank() },
            )
            val followed = beforeFollowUp?.takeIf { state.asked.isNotBlank() }
            beforeFollowUp = null
            if (followed != null) {
                // A stopped follow-up gives the page back to the answer it followed, with the follow-up back in the box
                // to send again or change: nothing of the topic is lost.
                savedStateHandle[QUESTION_KEY] = followed.question
                mutableUiState.value = followed.copy(attachments = attachmentSession.state.value)
                mutableFollowUpDraft.value = state.asked
            } else mutableUiState.value = state.copy(
                phase = ResearchPhase.Idle,
                completion = ResearchCompletion.Cancelled,
                submittedAttachments = emptyList(),
                sentAttachmentIds = state.sentAttachmentIds - state.submittedAttachments.map { it.id }.toSet(),
            )
        }
    }

    /** The finished answer a running follow-up builds on, given back if that follow-up is stopped. */
    private var beforeFollowUp: ResearchUiState? = null

    override fun onCleared() {
        attachmentSession.clear()
        asides.forEach { releaseFiles(it.sink) }
        researchJob?.cancel()
        activeTranscriber?.let { transcriber ->
            activeTranscriber = null
            // viewModelScope is already dead here, so release the microphone off-coroutine.
            Thread { runBlocking { runCatching { transcriber.cancel() } } }.apply { isDaemon = true; start() }
        }
        super.onCleared()
    }

    private companion object {
        /** Finished answers kept as rows on the Research home; older ones are in History. */
        const val MAX_FINISHED_ASIDE = 2
        const val QUESTION_KEY = "research.question"
        const val ATTACHMENTS_KEY = "research.attachments"
    }
}

/** Passages saved with a History answer so its sources stay readable after a collection is
 * removed; capped so a hundred answers stay a small file. */
internal fun historyEvidence(sources: List<xyz.fieldatlas.research.Evidence>): List<xyz.fieldatlas.research.Evidence> =
    sources.map { if (it.text.length <= HISTORY_PASSAGE_CHARS) it else it.copy(text = it.text.take(HISTORY_PASSAGE_CHARS).trimEnd() + "…") }

private const val HISTORY_PASSAGE_CHARS = 2_000
