package xyz.fieldatlas.inference

import com.arm.aichat.InferenceEngine
import com.arm.aichat.PromptProgress
import java.util.concurrent.Executors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Stop while the model reads its prompt (5 Dec 2026 audit). The engine reads a prompt in one blocking native call on its
 * own thread that returns early only when told to stop, as InferenceEngineImpl does. Before this fix the stop reached
 * the engine only after that call had ended on its own, so a slow phone kept reading for minutes after Stop.
 */
class StopDuringPromptReadTest {
    private class BlockingEngine(private val readMillis: Long) : InferenceEngine {
        @Volatile var abortAt = -1L
        @Volatile var readEndedAt = -1L
        @Volatile private var abort = false
        private val llama = Executors.newSingleThreadExecutor().asCoroutineDispatcher()
        override val state = MutableStateFlow<InferenceEngine.State>(InferenceEngine.State.Initialized)
        override val promptProgress = MutableStateFlow<PromptProgress?>(null)
        override fun abortGeneration() { if (abortAt < 0) abortAt = System.currentTimeMillis(); abort = true }
        override suspend fun loadModel(pathToModel: String) { state.value = InferenceEngine.State.ModelReady }
        override suspend fun setSystemPrompt(systemPrompt: String) { state.value = InferenceEngine.State.ModelReady }
        // As the engine now does: a turn's stop flag is cleared when the turn starts, not when its prompt is sent.
        override fun resetConversation(systemPrompt: String) { abort = false; abortAt = -1 }
        override fun sendUserPrompt(message: String, predictLength: Int, savedPrefix: String): Flow<String> = flow {
            state.value = InferenceEngine.State.ProcessingUserPrompt
            val start = System.currentTimeMillis()
            while (!abort && System.currentTimeMillis() - start < readMillis) Thread.sleep(5)
            readEndedAt = System.currentTimeMillis()
            state.value = InferenceEngine.State.ModelReady
            if (!abort) emit("word")
        }.flowOn(llama)
        override fun setSamplerSeed(seed: Int) {}
        override fun setSampler(seed: Int, repeatPenalty: Float) {}
        override suspend fun bench(pp: Int, tg: Int, pl: Int, nr: Int) = ""
        override fun cleanUp() { state.value = InferenceEngine.State.Initialized }
        override fun destroy() {}
    }

    @Test fun stopReachesTheEngineWhileItIsReading() = runBlocking {
        val engine = BlockingEngine(readMillis = 5_000)
        val gateway = LlamaInferenceGateway(engine)
        gateway.load("/m.gguf", "sys")
        val job = launch(Dispatchers.Default) { gateway.generate("prompt", 8).toList() }
        delay(300)
        val cancelledAt = System.currentTimeMillis()
        job.cancel()
        job.join()
        val done = System.currentTimeMillis()
        assertTrue("the engine was told to stop at ${engine.abortAt - cancelledAt} ms", engine.abortAt in cancelledAt..cancelledAt + 200)
        assertTrue("the read ended ${engine.readEndedAt - cancelledAt} ms after Stop", engine.readEndedAt - cancelledAt < 500)
        assertTrue("the turn ended ${done - cancelledAt} ms after Stop", done - cancelledAt < 1_000)
        assertEquals(InferenceState.Ready, gateway.state.value)
    }

    @Test fun aTurnAfterAStopIsNotStoppedByIt() = runBlocking {
        // The same engine and gateway: the stop applied to the turn it was sent to.
        val engine = BlockingEngine(readMillis = 100)
        val gateway = LlamaInferenceGateway(engine)
        gateway.load("/m.gguf", "sys")
        val job = launch(Dispatchers.Default) { gateway.generate("prompt", 8).toList() }
        delay(20); job.cancel(); job.join()
        assertEquals(listOf("word"), gateway.generate("next", 8).toList())
    }
}
