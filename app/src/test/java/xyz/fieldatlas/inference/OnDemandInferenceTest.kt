package xyz.fieldatlas.inference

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

class OnDemandInferenceTest {
    private class Engine : InferenceGateway {
        val mutableState = MutableStateFlow<InferenceState>(InferenceState.Idle)
        override val state: StateFlow<InferenceState> = mutableState
        override val readsPassages: Boolean get() = false
        override suspend fun load(modelPath: String, systemPrompt: String) { mutableState.value = InferenceState.Ready }
        override fun generate(prompt: String, maxTokens: Int, systemPrompt: String?, seed: Int, savedPrefixChars: Int): Flow<String> {
            check(state.value == InferenceState.Ready) { "Model is not loaded" }
            return flowOf("answer")
        }
        override suspend fun unload() { mutableState.value = InferenceState.Idle }
    }

    private val profile = ModelProfile(contextWindowTokens = 4096, readsPassages = true)

    @Test fun aTurnLoadsTheModelFirstAndReportsTheWait() = runBlocking {
        val engine = Engine()
        var loads = 0
        lateinit var model: OnDemandInference
        var seen: ModelLoad? = null
        model = OnDemandInference(engine, { seen = model.loading.value; loads++; engine.load("m", "s") }, { profile }, { 12_000L }, { 500L })
        assertEquals(listOf("answer"), model.generate("q", 8).toList())
        assertEquals(1, loads)
        assertEquals(ModelLoad(500L, 12_000L), seen)
        assertNull(model.loading.value)
        // Loaded: no second load.
        model.generate("q", 8).toList()
        assertEquals(1, loads)
    }

    @Test fun beforeTheLoadTheSelectedModelsProfileDecides() {
        val engine = Engine()
        val model = OnDemandInference(engine, { engine.load("m", "s") }, { profile })
        assertTrue(model.readsPassages)
        assertEquals(4096, model.contextWindowTokens)
        engine.mutableState.value = InferenceState.Ready
        assertFalse("the loaded engine answers for itself", model.readsPassages)
    }

    @Test fun aFailedLoadLeavesNoWaitBehind() = runBlocking {
        val engine = Engine()
        val model = OnDemandInference(engine, { error("Install a verified model pack first") }, { null })
        val failure = runCatching { model.generate("q", 8).toList() }.exceptionOrNull()
        assertEquals("Install a verified model pack first", failure?.message)
        assertNull(model.loading.value)
    }
}
