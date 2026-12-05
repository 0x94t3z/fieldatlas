package xyz.fieldatlas.inference

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow

/** What a loaded model will be like, known from its pack before it is loaded. */
data class ModelProfile(
    val contextWindowTokens: Int,
    val thinkingBudget: Int = 0,
    val knowledgeFirst: Boolean = false,
    val writesFirstAid: Boolean = false,
    val readsPassages: Boolean = false,
)

/** A model load a question is waiting for: when it began and, from this phone's last load, how long it should take. */
data class ModelLoad(val startedAtMillis: Long, val expectedMillis: Long?)

/**
 * The answer model as research sees it: a question no longer waits for the model before it starts. The search and the
 * answers the app gives itself (places, guides, sums) run at once, and the model is loaded the first time a turn needs
 * it. On 3 Dec 2026 "vegan restaurants in haparanda" waited over 8 minutes on a phone for a model to load, although
 * the place listing it needed is found in a fraction of a second without one.
 *
 * Until the model is loaded, the routing properties come from [profile], the selected model's pack, so the run makes
 * the choices it will make once the model is there.
 */
class OnDemandInference(
    private val inner: InferenceGateway,
    private val load: suspend () -> Unit,
    private val profile: () -> ModelProfile?,
    private val expectedLoadMillis: () -> Long? = { null },
    private val nowMillis: () -> Long = { System.nanoTime() / 1_000_000L },
) : InferenceGateway by inner {
    private val mutableLoading = MutableStateFlow<ModelLoad?>(null)
    /** Set while a turn waits for the model to load; null otherwise. */
    val loading: StateFlow<ModelLoad?> = mutableLoading.asStateFlow()

    private val loaded: Boolean
        get() = inner.state.value == InferenceState.Ready || inner.state.value == InferenceState.Generating

    private fun known(): ModelProfile? = if (loaded) null else profile()

    override val contextWindowTokens: Int get() = known()?.contextWindowTokens ?: inner.contextWindowTokens
    override val thinkingBudget: Int get() = known()?.thinkingBudget ?: inner.thinkingBudget
    override val knowledgeFirst: Boolean get() = known()?.knowledgeFirst ?: inner.knowledgeFirst
    override val writesFirstAid: Boolean get() = known()?.writesFirstAid ?: inner.writesFirstAid
    override val readsPassages: Boolean get() = known()?.readsPassages ?: inner.readsPassages

    /** Time spent loading the model so far, so a turn that waited for a load does not count it as reading time. */
    @Volatile var loadingMillis: Long = 0L
        private set

    private suspend fun ready() {
        if (loaded) return
        val started = nowMillis()
        mutableLoading.value = ModelLoad(started, expectedLoadMillis())
        try {
            load()
        } finally {
            mutableLoading.value = null
            loadingMillis += (nowMillis() - started).coerceAtLeast(0L)
        }
    }

    private fun afterLoad(turn: () -> Flow<String>): Flow<String> = flow {
        ready()
        emitAll(turn())
    }

    override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> =
        afterLoad { inner.generate(prompt, maxTokens, systemPrompt, seed, savedPrefixChars) }

    override fun explainEvidence(prompt: String, maxTokens: Int, savedPrefixChars: Int): Flow<String> =
        afterLoad { inner.explainEvidence(prompt, maxTokens, savedPrefixChars) }

    override fun reviewEvidence(prompt: String, savedPrefixChars: Int): Flow<String> =
        afterLoad { inner.reviewEvidence(prompt, savedPrefixChars) }

    override fun readPassages(prompt: String, maxTokens: Int, systemPrompt: String, savedPrefixChars: Int): Flow<String> =
        afterLoad { inner.readPassages(prompt, maxTokens, systemPrompt, savedPrefixChars) }

    override fun think(prompt: String, maxTokens: Int, savedPrefixChars: Int): Flow<String> =
        afterLoad { inner.think(prompt, maxTokens, savedPrefixChars) }
}
