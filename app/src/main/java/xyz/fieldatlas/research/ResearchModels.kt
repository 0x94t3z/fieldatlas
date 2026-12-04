package xyz.fieldatlas.research

import kotlinx.serialization.Serializable

@Serializable
enum class ResearchCompletion { Complete, Cancelled }

sealed interface ResearchEvent {
    data class Planning(val query: String) : ResearchEvent
    data class Keywords(val terms: List<String>) : ResearchEvent
    data class Searching(val query: String) : ResearchEvent
    data class Sources(val evidence: List<Evidence>) : ResearchEvent
    /**
     * The best passage the search has found so far, shown while the rest of the run reads and writes. A preview only:
     * it is not a source of the answer until [Sources] lists it. A [chosen] preview was picked for the question (its
     * named article, or the closest passage in meaning) and stays; otherwise [Sources] replaces it with the passage the
     * run settled on.
     */
    data class Preview(val evidence: Evidence, val chosen: Boolean = false) : ResearchEvent
    /**
     * Verbatim source text shown before model generation starts. It replaces any answer
     * text so far; later replace tokens repeat it. Consumers must not count it as a
     * generated token, or prefill progress would be hidden while the model is still reading.
     */
    data class Lead(val text: String) : ResearchEvent
    data class Token(val text: String, val replace: Boolean = false) : ResearchEvent
    /**
     * The model is writing ([tokens] so far) or [checking] a draft that is shown only once it
     * passes review: progress for the screen, never text. Zero tokens means the draft was set
     * aside and the next answer starts from reading again.
     */
    data class Drafting(val tokens: Int, val checking: Boolean = false) : ResearchEvent
    /**
     * A model that reasons before it answers has spent [tokens] of its [budget] thinking: progress for the screen, whose
     * answer stays empty until the reasoning ends. Without it the screen stood still for as long as the model thought.
     */
    data class Thinking(val tokens: Int, val budget: Int) : ResearchEvent
    data class Complete(val metrics: ResearchMetrics) : ResearchEvent
    /**
     * After [Complete], for a list of places the app wrote itself: a model trained to read passages is now reading
     * those listings to add a short cited note. The list is already the answer and stays as it is.
     */
    data object Refining : ResearchEvent
    /** The note [Refining] promised, citing the listed places as [S1]..; null when the listings gave nothing to add. */
    data class Refined(val note: String?) : ResearchEvent
    data class InsufficientEvidence(val reason: String) : ResearchEvent
    data class Failed(val message: String) : ResearchEvent
}

@Serializable
data class ResearchMetrics(
    val retrievalMillis: Long,
    val timeToFirstTokenMillis: Long?,
    val totalMillis: Long,
    val generatedTokenCount: Int,
    val citedSourceIds: Set<String>,
    val hasUnmappedCitation: Boolean,
    /** Prompt tokens the model read before writing, as the engine counted them; null when unknown. */
    val promptTokens: Int? = null,
    /** Time the model spent reading the prompt, from the request to its first token. */
    val promptMillis: Long? = null,
    /** A word problem worked out from the question's own numbers, each step re-checked on the phone; no collection applies. */
    val workedFromQuestion: Boolean = false,
)

data class PromptSource(
    val citationId: String,
    val evidence: Evidence,
    /** Exact excerpt supplied to inference; evidence retains the original for source viewing. */
    val excerpt: String = evidence.text,
)

data class PackedPrompt(
    val prompt: String,
    val sources: List<PromptSource>,
    val mixedAnswer: Boolean = false,
    /** Length of the opening of [prompt] the engine reads once and keeps: the evidence block, shared by the
     * draft, its review and its repair, or the fixed instructions of a prompt without evidence. */
    val savedPrefixChars: Int = 0,
    /** For a follow-up: the question as typed and the conversation it continues. */
    val framing: PromptBuilder.Framing? = null,
)
