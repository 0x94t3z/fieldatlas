package xyz.fieldatlas.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import androidx.lifecycle.createSavedStateHandle
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.async
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import xyz.fieldatlas.assets.AssetImporter
import xyz.fieldatlas.assets.AssetRegistry
import xyz.fieldatlas.assets.InstalledAsset
import xyz.fieldatlas.assets.PackType
import xyz.fieldatlas.assets.ModelDownload
import xyz.fieldatlas.assets.ModelOffer
import xyz.fieldatlas.assets.ModelOffers
import xyz.fieldatlas.assets.KnowledgeCatalog
import xyz.fieldatlas.assets.KnowledgeCatalogEntry
import xyz.fieldatlas.assets.KnowledgePackDownload
import xyz.fieldatlas.assets.BackgroundAssetDownloads
import xyz.fieldatlas.benchmark.BenchmarkQuestionSet
import xyz.fieldatlas.inference.InferenceGateway
import xyz.fieldatlas.inference.InferenceState
import xyz.fieldatlas.inference.LlamaInferenceGateway
import xyz.fieldatlas.speech.VoskSpeechTranscriber
import xyz.fieldatlas.diagnostics.AndroidDiagnosticsCollector
import xyz.fieldatlas.diagnostics.DiagnosticsSnapshot
import xyz.fieldatlas.diagnostics.DiagnosticsProvider
import xyz.fieldatlas.diagnostics.InstalledAssetSummary
import xyz.fieldatlas.proof.ProofMapper
import xyz.fieldatlas.proof.ProofModel
import xyz.fieldatlas.research.MultiKnowledgeRetriever
import xyz.fieldatlas.research.ResearchOrchestrator
import xyz.fieldatlas.research.Retriever
import xyz.fieldatlas.research.ResearchMetrics
import xyz.fieldatlas.research.ResearchCompletion
import xyz.fieldatlas.ui.research.ResearchViewModel
import xyz.fieldatlas.ui.proof.BenchmarkViewModel
import xyz.fieldatlas.ui.setup.SetupViewModel
import kotlinx.serialization.json.Json
import kotlinx.serialization.decodeFromString

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val registry = AssetRegistry(appContext.filesDir)
    private val importer = AssetImporter(appContext, registry)
    val attachmentStore = xyz.fieldatlas.attachments.AttachmentStore(File(appContext.cacheDir, "research-attachments"))
    init {
        // Camera captures are deleted once staged; anything left is from a run that ended early.
        File(appContext.cacheDir, "research-camera").listFiles()?.forEach { it.delete() }
        File(appContext.cacheDir, "pdf-scratch").listFiles()?.forEach { it.delete() }
    }
    private val attachmentReader = xyz.fieldatlas.attachments.AndroidAttachmentReader(appContext)
    suspend fun stageAttachment(uri: Uri, name: String): xyz.fieldatlas.attachments.AttachmentInput {
        var staged: xyz.fieldatlas.attachments.AttachmentInput? = null
        try {
            return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                val job = kotlinx.coroutines.currentCoroutineContext()[kotlinx.coroutines.Job]
                appContext.contentResolver.openInputStream(uri)?.use { stream ->
                    attachmentStore.stage(name, stream) { if (job?.isActive == false) throw kotlinx.coroutines.CancellationException() }
                        .also { staged = it }
                } ?: throw xyz.fieldatlas.attachments.AttachmentException("This file is not available offline. Save it on your device and try again.")
            }
        } catch (error: Throwable) { staged?.let { attachmentStore.remove(it.localFile) }; throw error }
    }
    private val storageFootprint = xyz.fieldatlas.assets.StorageFootprint.forApp(appContext)
    private val provisioningMutex = Mutex()
    private val modelDownload = ModelDownload(appContext.filesDir, registry, storageFootprint)
    private val sourcePreferences = appContext.getSharedPreferences("download-sources", Context.MODE_PRIVATE)
    val downloadSources = xyz.fieldatlas.assets.DownloadSources(
        sourcePreferences.all.mapNotNull { (key, value) -> (value as? String)?.let { key to it } }.toMap(),
        { sources -> sourcePreferences.edit().clear().apply {
            sources.forEach { (key, value) -> putString(key, value) }
        }.commit() },
    )
    /** Total memory as Android reports it: a little under the size on the box. */
    val deviceMemoryBytes: Long by lazy {
        android.app.ActivityManager.MemoryInfo().also {
            appContext.getSystemService(android.app.ActivityManager::class.java).getMemoryInfo(it)
        }.totalMem
    }
    /** Models this phone has the memory for, whether installed or not. */
    /** The models this phone is offered, best first ([ModelOffers.forDevice]). */
    val modelOffers: List<ModelOffer> by lazy { ModelOffers.forDevice(deviceMemoryBytes) }
    /** False for a pinned model this phone has too little memory to run. */
    fun modelFits(asset: InstalledAsset): Boolean = ModelOffers.byId(asset.id)?.fits(deviceMemoryBytes) ?: true
    /** A model this phone can load but answers slowly with ([ModelOffer.slowOn]). */
    fun modelSlow(id: String): Boolean = ModelOffers.byId(id)?.slowOn(deviceMemoryBytes) == true
    private val modelPreferences = appContext.getSharedPreferences("models", Context.MODE_PRIVATE)
    private val modelScope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO)
    private var settleJob: kotlinx.coroutines.Job? = null
    // Kept across launches: the fallback becomes the selected model, so without this the next launch would run it
    // silently and the person would only find "In use" moved in Library.
    private val mutableModelNotice = MutableStateFlow<String?>(modelPreferences.getString(MODEL_NOTICE, null))
    /** Why the model in use is not the one that was selected, until another model is chosen. */
    val modelNotice: StateFlow<String?> = mutableModelNotice.asStateFlow()
    private val catalogRepository = xyz.fieldatlas.assets.KnowledgeCatalogRepository(
        appContext.assets.open("knowledge/catalog-2.json").bufferedReader().use { KnowledgeCatalog.parse(it.readText()) },
        File(appContext.filesDir, "knowledge-catalog.json"),
        xyz.fieldatlas.assets.KnowledgeCatalogFetch()::fetch,
    )
    val catalogState = catalogRepository.state
    suspend fun refreshKnowledgeCatalog() = catalogRepository.refresh()
    private val appUpdateDownload = xyz.fieldatlas.assets.AppUpdateDownload(
        File(appContext.filesDir, "app-update"), xyz.fieldatlas.BuildConfig.VERSION_CODE, modelScope)
    init {
        // Drops an installed or superseded update's file and offers a finished one again after a restart.
        modelScope.launch {
            catalogRepository.state.map { it.app }.distinctUntilChanged().collect { appUpdateDownload.tidy(it) }
        }
    }
    val appUpdates = xyz.fieldatlas.ui.more.AppUpdates(
        catalogRepository.state, appUpdateDownload, xyz.fieldatlas.BuildConfig.VERSION_NAME, xyz.fieldatlas.BuildConfig.VERSION_CODE,
        offersUpdates = appContext.packageName == RELEASE_PACKAGE,
        scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.Main),
        refresh = ::refreshKnowledgeCatalog,
        install = ::installAppUpdate,
        promptedVersion = appContext.getSharedPreferences("app-update", Context.MODE_PRIVATE).getInt(PROMPTED_VERSION, 0),
        savePrompted = { appContext.getSharedPreferences("app-update", Context.MODE_PRIVATE).edit().putInt(PROMPTED_VERSION, it).apply() },
    )

    private suspend fun installAppUpdate(screen: Context): xyz.fieldatlas.assets.AppUpdateInstall.Step {
        val ready = appUpdateDownload.state.value as? xyz.fieldatlas.assets.AppUpdateState.Ready
            ?: return xyz.fieldatlas.assets.AppUpdateInstall.Step.Refused("Download the update first.")
        // Reading the APK's signature hashes the whole file: off the main thread.
        val problem = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            xyz.fieldatlas.assets.AppUpdateInstall.problem(appContext, ready.file, ready.release)
        }
        if (problem != null) {
            appUpdateDownload.discard(ready.release, problem)
            return xyz.fieldatlas.assets.AppUpdateInstall.Step.Refused(problem)
        }
        return xyz.fieldatlas.assets.AppUpdateInstall.install(screen, ready.file)
    }
    private val knowledgePackDownload = KnowledgePackDownload(appContext.filesDir, registry, importer, storageFootprint)
    val backgroundDownloads: BackgroundAssetDownloads by lazy { BackgroundAssetDownloads(appContext, this) }
    private val mutablePacks = MutableStateFlow<List<InstalledAsset>>(emptyList())
    private val refreshMutex = Mutex()
    private val encoderMutex = Mutex()
    private var loadedEncoderPath: String? = null
    private var encoderSynchronized = false
    /** Every user-visible failure in the app is collected here and shown in one field. */
    val errorBus = AppErrorBus()

    /** Every completed (and cancelled-with-text) answer, shown by the History tab. */
    val answerHistory = xyz.fieldatlas.research.AnswerHistoryStore(
        File(appContext.filesDir, "answers.json"),
    )
    private val benchmarkQuestions = appContext.assets.open("benchmark/questions.json")
        .bufferedReader(Charsets.UTF_8).use { reader ->
            Json.decodeFromString<BenchmarkQuestionSet>(reader.readText()).also {
                require(it.schemaVersion == 1) { "Unsupported bundled benchmark schema" }
                require(it.questions.map { question -> question.id }.distinct().size == it.questions.size) {
                    "Bundled benchmark contains duplicate question ids"
                }
            }.questions
        }
    val packs: StateFlow<List<InstalledAsset>> = mutablePacks.asStateFlow()
    val inference: InferenceGateway = LlamaInferenceGateway(appContext)

    // Model context lengths read from GGUF headers, by file, so a question asked before the load plans its prompt for
    // the model it will get.
    private val contextLengths = java.util.concurrent.ConcurrentHashMap<String, Int>()

    /** The model the next load will bring in: the one [loadModel] chooses, before it is loaded. */
    private fun nextModelPack(): InstalledAsset? = runCatching {
        xyz.fieldatlas.assets.chooseModel(packs.value.filter { it.type == PackType.MODEL }, deviceMemoryBytes,
            modelPreferences.getString(UNFINISHED_LOAD, null), keepRetired = modelPreferences.getBoolean(KEEP_RETIRED, false)).pack
    }.getOrNull()

    /** The model the next load will use and how it answers, read from its pack without loading it; null when none is installed. */
    private fun nextModelProfile(): xyz.fieldatlas.inference.ModelProfile? {
        val pack = nextModelPack() ?: return null
        val file = java.io.File(pack.rootPath, "model.gguf")
        val context = contextLengths.getOrPut(file.absolutePath) {
            // Read once per file, from the research worker that asks: a header read of a few kilobytes.
            runCatching {
                kotlinx.coroutines.runBlocking(kotlinx.coroutines.Dispatchers.IO) {
                    file.inputStream().use { com.arm.aichat.gguf.GgufMetadataReader.create().readStructuredMetadata(it).dimensions?.contextLength }
                }?.coerceIn(1, 8192)
            }.getOrNull() ?: 2048
        }
        val offer = ModelOffers.byId(pack.id)
        return xyz.fieldatlas.inference.ModelProfile(context, offer?.thinkingBudget ?: 0, offer?.knowledgeFirst ?: false,
            offer?.writesFirstAid ?: false, offer?.readsPassages ?: false)
    }

    /** How long the selected model last took to load on this phone, for the progress shown while a question waits for it. */
    private fun expectedLoadMillis(): Long? {
        // The model about to load, which on a phone moved off a retired model is not the one marked active yet.
        val pack = nextModelPack() ?: return null
        return modelPreferences.getLong(LOAD_MILLIS_PREFIX + pack.id, -1L).takeIf { it > 0 }
    }

    /** The model as research uses it: loaded when a turn first needs it, so search answers never wait for it. */
    // The load itself cannot be stopped once begun, so it runs on its own; Stop ends the waiting answer at once and the
    // next question finds the model loaded or still loading.
    private val researchInference = xyz.fieldatlas.inference.OnDemandInference(inference,
        { modelScope.async { loadModel() }.await() }, ::nextModelProfile, ::expectedLoadMillis)

    suspend fun refreshPacks() = refreshMutex.withLock {
        val installed = registry.list()
        val nextEncoder = encoderPath(installed)
        // The encoder is lazy: the first relevant vector lookup loads it after the chat model
        // has prepared. Release an old encoder when its pack is switched off or replaced.
        if (encoderSynchronized && loadedEncoderPath != null && loadedEncoderPath != nextEncoder) {
            encoderMutex.withLock {
                runCatching { inference.setEncoder(null) }
                    .onSuccess {
                        loadedEncoderPath = null
                        encoderSynchronized = true
                    }
            }
        }
        mutablePacks.value = installed
        // The next model's header is read here, off the main thread, before a screen asks how the model answers.
        modelScope.launch { nextModelProfile() }
    }

    private fun encoderPath(installed: List<InstalledAsset>): String? {
        val carrier = installed.firstOrNull { asset ->
            asset.type == PackType.KNOWLEDGE && asset.enabled && asset.embedding != null &&
                xyz.fieldatlas.research.supportsVectorLayout(asset.embedding) &&
                File(File(asset.rootPath), asset.embedding.encoderPath).isFile
        }
        return carrier?.embedding?.let { File(File(carrier.rootPath), it.encoderPath).absolutePath }
    }

    /** Load the enabled pack's encoder only when a routed vector search actually requests it. */
    private suspend fun embedForSearch(expected: xyz.fieldatlas.assets.PackEmbedding, text: String): FloatArray? = encoderMutex.withLock {
        val installed = packs.value
        val encoder = encoderPath(installed) ?: return@withLock null
        val active = installed.firstOrNull { asset ->
            asset.embedding?.let { File(asset.rootPath, it.encoderPath).absolutePath == encoder } == true
        }?.embedding
        xyz.fieldatlas.research.encodeWithCompatibleEncoder(expected, active) {
            if (!encoderSynchronized || encoder != loadedEncoderPath) {
                val loaded = runCatching { inference.setEncoder(encoder) }.isSuccess
                if (!loaded) return@encodeWithCompatibleEncoder null
                loadedEncoderPath = encoder
                encoderSynchronized = true
            }
            inference.embed(text)
        }
    }

    suspend fun retireBundledReferenceIfPresent() {
        // Remove only the exact app-bundled artifact. Never delete a user's imported pack
        // merely because it happens to reuse the same ID or version.
        registry.list().firstOrNull { asset ->
            asset.id == BUNDLED_REFERENCE_ID &&
                asset.version == BUNDLED_REFERENCE_VERSION &&
                asset.manifestSha256 == BUNDLED_REFERENCE_MANIFEST_SHA256
        }?.let { registry.remove(it.id, it.version) }
        refreshPacks()
    }

    suspend fun importFileName(uri: Uri): String? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching {
            appContext.contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        }.getOrNull()
    }

    suspend fun importPack(uri: Uri): InstalledAsset = provisioningMutex.withLock {
        // Extracting a large pack takes minutes; in the background the process could be killed half-way.
        xyz.fieldatlas.ui.research.KeepAliveService.hold(appContext, "import", "Installing a collection…")
        try {
            importer.import(uri).also { refreshPacks() }
        } finally {
            xyz.fieldatlas.ui.research.KeepAliveService.release(appContext, "import")
        }
    }
    suspend fun inspectImportPack(uri: Uri) = importer.inspect(uri)

    /**
     * What a chosen file is when it is a model file (.gguf): a tested model, an incomplete download of one, the user's own
     * model, or one too big for this phone. Null when the file is something else, a pack, left to [importPack].
     */
    suspend fun inspectModelFile(uri: Uri): xyz.fieldatlas.assets.ModelFilePlan? = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        val resolver = appContext.contentResolver
        val head = resolver.openInputStream(uri)?.use { input ->
            val bytes = ByteArray(4); var read = 0
            while (read < bytes.size) { val n = input.read(bytes, read, bytes.size - read); if (n < 0) break; read += n }
            bytes.copyOf(read)
        } ?: return@withContext null
        if (!xyz.fieldatlas.assets.ModelFileImport.isGguf(head)) return@withContext null
        val size = runCatching { resolver.openFileDescriptor(uri, "r")?.use { it.statSize } }.getOrNull() ?: -1L
        if (size <= 0) throw xyz.fieldatlas.assets.ModelFileRefusal("Size can't be read",
            "Copy the file to the phone's storage, then import it from there.")
        val name = importFileName(uri)
        // The header names the model and its licence; a file whose header can't be read still installs under its file name.
        val header = runCatching { resolver.openInputStream(uri)?.use { com.arm.aichat.gguf.GgufMetadataReader.create().readStructuredMetadata(it) } }.getOrNull()
        val kind = xyz.fieldatlas.assets.ModelFileImport.classify(name, size, deviceMemoryBytes)
        // A tested model is proven by its hash; any other must be a model that can chat before gigabytes are copied.
        if (kind is xyz.fieldatlas.assets.ModelFileKind.Own) xyz.fieldatlas.assets.ModelFileImport
            .ownModelProblem(header != null, header?.tensorCount, header?.tokenizer?.chatTemplate)
            ?.let { throw it }
        xyz.fieldatlas.assets.ModelFilePlan(kind, name, size, xyz.fieldatlas.assets.ModelFileImport.ownTitle(header?.basic?.name, name), header?.author?.license)
    }

    /** Copies, checks and installs a model file [inspectModelFile] accepted; it becomes the model in use, as the user chose it. */
    suspend fun importModelFile(uri: Uri, plan: xyz.fieldatlas.assets.ModelFilePlan, onProgress: (Long) -> Unit): InstalledAsset =
        provisioningMutex.withLock {
            // Copying gigabytes takes minutes; in the background the process could be killed half-way.
            xyz.fieldatlas.ui.research.KeepAliveService.hold(appContext, "import", "Installing a model…")
            try {
                val input = appContext.contentResolver.openInputStream(uri) ?: error("Unable to open the model file")
                input.use { modelDownload.installFromFile(plan.kind, it, plan.bytes, plan.fileName, plan.title, plan.license, onProgress) }
                    .also { refreshPacks() }
            } finally {
                xyz.fieldatlas.ui.research.KeepAliveService.release(appContext, "import")
            }
        }.also { installed ->
            val warning = xyz.fieldatlas.assets.ModelFileImport.sizeWarning(plan.kind, deviceMemoryBytes)
            if (!installed.active) switchWhenIdle(installed, warning) else warning?.let { rememberModelNotice(it) }
        }

    suspend fun downloadModel(offer: ModelOffer, downloadUrl: String = offer.url, onProgress: (Long) -> Unit): InstalledAsset =
        provisioningMutex.withLock { modelDownload.install(offer, downloadUrl, onProgress).also { refreshPacks() } }
            .also { installed ->
                val active = packs.value.firstOrNull { it.type == PackType.MODEL && it.active }?.id
                if (xyz.fieldatlas.assets.takesOver(offer, active, deviceMemoryBytes)) switchWhenIdle(installed)
            }

    // Never pulled from under an answer being written or a model being loaded: the swap waits for them to finish.
    // A [notice] is set once the switch is done, since choosing a model clears the last one.
    private fun switchWhenIdle(installed: InstalledAsset, notice: String? = null) {
        modelScope.launch {
            inference.state.first { it != InferenceState.Generating && it != InferenceState.Loading }
            setActiveModel(installed)
            notice?.let { rememberModelNotice(it) }
        }
    }

    // Screens read saved sizes while drawing; reading this state makes them redraw after a discard.
    private val discardedParts = androidx.compose.runtime.mutableIntStateOf(0)
    fun resumableModelBytes(offer: ModelOffer = ModelOffers.recommended): Long =
        discardedParts.intValue.let { modelDownload.resumableBytes(offer) }
    fun resumableKnowledgeBytes(pack: KnowledgeCatalogEntry): Long =
        discardedParts.intValue.let { knowledgePackDownload.resumableBytes(pack) }

    /** Discards a paused download (a model or a collection): its saved part is deleted and it is not resumed later. */
    suspend fun discardPausedDownload(item: Any) = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (backgroundDownloads.state.value.active || !provisioningMutex.tryLock()) return@withContext false
        try {
            when (item) {
                is ModelOffer -> { backgroundDownloads.forget(item.id, null); modelDownload.discardResumable(item) }
                is KnowledgeCatalogEntry -> { backgroundDownloads.forget(null, item.id); knowledgePackDownload.discardResumable(item) }
                else -> false
            }.also { if (it) discardedParts.intValue++ }
        } finally {
            provisioningMutex.unlock()
        }
    }

    /** Paused downloads of collection versions the catalog has replaced; called before any download starts. */
    fun discardStaleKnowledgeDownloads(): Int = knowledgePackDownload.discardStale(catalogRepository.state.value.packs)

    suspend fun downloadKnowledge(pack: KnowledgeCatalogEntry, downloadUrl: String = pack.url, onProgress: (Long) -> Unit): InstalledAsset = provisioningMutex.withLock {
        val selected = runCatching { catalogRepository.selectForDownload(pack) }.getOrElse { error ->
            // A paused download of a version the catalog replaced (vegan places 2026.10.02 after
            // 2026.10.05 arrived) can never finish; its partial file would hold the space forever.
            // If the entry only changed its wording or category, the same bytes resume on the next tap.
            knowledgePackDownload.discardPartial(pack, catalogRepository.state.value.packs)
            throw error
        }
        val installed = knowledgePackDownload.install(selected, downloadUrl, onProgress)
        // Keep older versions available for rollback, but don't search duplicate editions.
        registry.list().filter { it.type == PackType.KNOWLEDGE && it.id == pack.id &&
            it.version != pack.version && it.enabled
        }.forEach { registry.setEnabled(it.id, it.version, false) }
        refreshPacks()
        installed
    }

    /** One model change at a time, so a second request never reads a half-written load record. */
    private val modelMutex = Mutex()

    /**
     * Loads the selected model. It runs to the end even when the screen that asked is recreated
     * (a rotation cancels its scope): the native load cannot be stopped, and bookkeeping cut short
     * would leave the load record, the loaded model and its prompt speed wrong.
     */
    suspend fun loadModel() = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        modelMutex.withLock { loadModelLocked() }
    }

    private suspend fun loadModelLocked() {
        if (inference.state.value is InferenceState.Failed) inference.unload()
        // A request that waited for another load finds the model ready.
        if (inference.state.value == InferenceState.Ready && loadedModel != null) return
        check(inference.state.value == InferenceState.Idle) { "Model is already loaded or loading" }
        val models = packs.value.filter { it.type == PackType.MODEL }
        val choice = xyz.fieldatlas.assets.chooseModel(models, deviceMemoryBytes,
            modelPreferences.getString(UNFINISHED_LOAD, null), keepRetired = modelPreferences.getBoolean(KEEP_RETIRED, false))
        val modelPack = choice.pack
        val modelFile = java.io.File(modelPack.rootPath, "model.gguf")
        check(modelFile.isFile) { "Verified model file is missing" }
        choice.notice?.let { notice ->
            rememberModelNotice(notice)
            errorBus.report("Model", notice)
        }
        if (!modelPack.active) {
            registry.setActiveModel(modelPack.id, modelPack.version)
            refreshPacks()
        }
        // A model other than the recommended one can run the phone out of memory. Android killed
        // the app 0.2 s after the 4B finished loading on a 6 GB phone, so the record stays from
        // the start of the load until the phone has settled; if the app is killed in between,
        // the next load falls back instead of trying again.
        settleJob?.cancel()
        val guarded = ModelOffers.small.none { it.id == modelPack.id }
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            modelPreferences.edit().apply {
                if (guarded) putString(UNFINISHED_LOAD, xyz.fieldatlas.assets.modelLoadKey(modelPack))
                else remove(UNFINISHED_LOAD)
            }.commit()
        }
        var loaded = false
        // A model the app has not measured gets the 4B's rule: its weights are copied into faster layouts only on a phone
        // with the memory to spare, since Android cannot reclaim that copy.
        (inference as? xyz.fieldatlas.inference.LlamaInferenceGateway)?.repackWeights =
            ModelOffers.byId(modelPack.id)?.repacksOn(deviceMemoryBytes) ?: (deviceMemoryBytes >= ModelOffers.larger.repackMinimumMemoryBytes)
        try {
            val loadStarted = System.nanoTime()
            inference.load(modelFile.absolutePath, SYSTEM_PROMPT)
            val loadMillis = (System.nanoTime() - loadStarted) / 1_000_000L
            modelPreferences.edit().putLong(LOAD_MILLIS_PREFIX + modelPack.id, loadMillis).apply()
            (inference as? xyz.fieldatlas.inference.LlamaInferenceGateway)?.let { gateway ->
                val offer = ModelOffers.byId(modelPack.id)
                gateway.thinkingBudget = offer?.thinkingBudget ?: 0
                gateway.knowledgeFirst = offer?.knowledgeFirst ?: false
                gateway.writesFirstAid = offer?.writesFirstAid ?: false
                gateway.readsPassages = offer?.readsPassages ?: false
            }
            loaded = true
        } finally {
            if (guarded && loaded) {
                settleJob = modelScope.launch {
                    kotlinx.coroutines.delay(MODEL_SETTLE_MILLIS)
                    modelPreferences.edit().remove(UNFINISHED_LOAD).commit()
                }
            } else if (guarded) {
                kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    modelPreferences.edit().remove(UNFINISHED_LOAD).commit()
                }
            }
        }
        loadedModel = modelPack.id to modelPack.version
    }

    /** Directory of the active dictation model (audio pack), or null to use the built-in one. */
    private fun activeSpeechModelDir(): String? {
        val speech = packs.value.filter { it.type == PackType.AUDIO }
        val directory = (speech.firstOrNull { it.active } ?: speech.firstOrNull())
            ?.let { java.io.File(it.rootPath, "audio-model") }
        return directory?.takeIf { it.isDirectory }?.absolutePath
    }

    suspend fun unloadModel() = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        modelMutex.withLock { unloadModelLocked() }
    }

    private suspend fun unloadModelLocked() {
        inference.unload()
        loadedModel = null
        // A released model can no longer run the phone out of memory.
        if (settleJob?.isActive == true) {
            settleJob?.cancel()
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                modelPreferences.edit().remove(UNFINISHED_LOAD).commit()
            }
        }
    }

    /** The note about a model fallback, shown in Library and kept across launches until a model is chosen or removed. */
    private fun rememberModelNotice(notice: String?) {
        mutableModelNotice.value = notice
        modelScope.launch {
            modelPreferences.edit().apply { if (notice == null) remove(MODEL_NOTICE) else putString(MODEL_NOTICE, notice) }.commit()
        }
    }

    /** Which model pack the running native engine was loaded from, if any. */
    @Volatile private var loadedModel: Pair<String, String>? = null

    /**
     * Selects the model pack used by future loads. If a model is currently loaded, the swap is
     * applied immediately: the running model is released and the selected pack is loaded, so the
     * research screen never runs a different model than the one the library marks as selected.
     */
    suspend fun setActiveModel(asset: InstalledAsset) = kotlinx.coroutines.withContext(kotlinx.coroutines.NonCancellable) {
        modelMutex.withLock { setActiveModelLocked(asset) }
    }

    private suspend fun setActiveModelLocked(asset: InstalledAsset) {
        require(asset.type != PackType.KNOWLEDGE) { "Only answer- or speech-model packs can be selected" }
        require(packs.value.any { it.id == asset.id && it.version == asset.version }) {
            "Model pack is not installed"
        }
        if (asset.type == PackType.MODEL) {
            rememberModelNotice(null)
            // Choosing a model no longer offered, after the app moved off it, is the person's call; it is kept.
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                modelPreferences.edit().putBoolean(KEEP_RETIRED, xyz.fieldatlas.assets.isRetiredModel(asset.id)).commit()
            }
        }
        if (asset.type != PackType.MODEL) {
            // Speech model swap: no inference reload involved.
            registry.setActiveModel(asset.id, asset.version)
            refreshPacks()
            return
        }
        if (loadedModel == asset.id to asset.version && inference.state.value == InferenceState.Ready) {
            registry.setActiveModel(asset.id, asset.version)
            refreshPacks()
            return
        }
        val reload = loadedModel != null
        if (reload) unloadModelLocked()
        registry.setActiveModel(asset.id, asset.version)
        refreshPacks()
        if (reload) loadModelLocked()
    }

    fun proof(metrics: ResearchMetrics?, completion: ResearchCompletion?): ProofModel =
        ProofMapper.map(diagnosticsSnapshot(metrics, completion, null, false)).also { lastProof = it }

    /** The last proof read off the main thread: a recreated screen (a rotation with the model mapped) starts from it. */
    @Volatile var lastProof: ProofModel? = null
        private set

    fun diagnosticsSnapshot(
        metrics: ResearchMetrics?,
        completion: ResearchCompletion?,
        question: String?,
        includeQuestion: Boolean,
    ): DiagnosticsSnapshot = AndroidDiagnosticsCollector.collect(
        context = appContext,
        assets = packs.value,
        latestResearchMetrics = metrics,
        latestResearchCompletion = completion,
        latestQuestion = question,
        includeQuestion = includeQuestion,
    )

    private val retriever: MultiKnowledgeRetriever = MultiKnowledgeRetriever(
        databaseFiles = { knowledgeSources().map { source -> source.file } },
        packEmbeddings = { knowledgeSources().map { source -> source.embedding } },
        packDiscoveries = { knowledgeSources().map { source -> source.discovery } },
        embedForPack = { expected, text -> embedForSearch(expected, text) },
        packMeanings = { knowledgeSources().map { source -> source.meaning } },
    )

    /** One searchable pack: its database, vectors, coverage, and the meaning pack built for this exact version. */
    private data class KnowledgeSource(
        val file: java.io.File,
        val embedding: xyz.fieldatlas.assets.PackEmbedding?,
        val discovery: xyz.fieldatlas.assets.PackDiscovery?,
        val meaning: Pair<java.io.File, xyz.fieldatlas.assets.PackEmbedding>?,
    )

    /** Enabled knowledge packs and their local retrieval metadata in registry order. */
    private fun knowledgeSources(): List<KnowledgeSource> =
        packs.value.let { installed ->
        val activeEncoder = encoderPath(installed)
        val activeEmbedding = installed.firstOrNull { asset ->
            asset.embedding?.let { File(asset.rootPath, it.encoderPath).absolutePath == activeEncoder } == true
        }?.embedding
        fun usable(embedding: xyz.fieldatlas.assets.PackEmbedding) =
            activeEmbedding != null && xyz.fieldatlas.research.canShareQueryEncoder(embedding, activeEmbedding)
        // A meaning pack holds no passages: it is searched through the pack it was built for, and only that version.
        val meanings = installed.filter { asset ->
            asset.type == PackType.KNOWLEDGE && asset.enabled && asset.embedding?.passagesFrom != null &&
                xyz.fieldatlas.research.isMeaningLayout(asset.embedding) && usable(asset.embedding)
        }
        installed
            .filter { it.type == PackType.KNOWLEDGE && it.enabled && it.embedding?.passagesFrom == null }
            .map { knowledge ->
                KnowledgeSource(
                    java.io.File(knowledge.rootPath, "content.sqlite"),
                    knowledge.embedding?.takeIf(::usable),
                    knowledge.discovery,
                    meanings.firstOrNull { meaning ->
                        meaning.embedding!!.passagesFrom == xyz.fieldatlas.assets.PackRef(knowledge.id, knowledge.version)
                    }?.let { meaning -> java.io.File(meaning.rootPath, "content.sqlite") to meaning.embedding!! },
                )
            }
        }

    suspend fun setPackEnabled(asset: InstalledAsset, enabled: Boolean) {
        registry.setEnabled(asset.id, asset.version, enabled)
        refreshPacks()
    }

    /** Permanently removes an installed pack (and its files) from the phone. */
    suspend fun deletePack(asset: InstalledAsset) {
        if (asset.type == PackType.MODEL && loadedModel == asset.id to asset.version) {
            runCatching { unloadModel() }
        }
        // The note explains why a model is not in use; it is stale once a model is removed.
        if (asset.type == PackType.MODEL) rememberModelNotice(null)
        // An open database keeps its deleted file's space until it is closed; a 24 GB pack would stay
        // counted against the phone. The delete itself can take seconds, so it runs off the main thread.
        kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            retriever.release(File(asset.rootPath))
            registry.remove(asset.id, asset.version)
        }
        refreshPacks()
    }

    /**
     * A process killed while installing leaves its staging folder, or an extracted pack the registry
     * never recorded. Nothing else removes them, and they count against the storage budget, which can
     * block the Encyclopedia for good. Runs only when no install holds the lock. A model left behind is
     * kept: its download checks it and uses it instead of fetching gigabytes again.
     */
    suspend fun recoverInterruptedInstalls() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        if (!provisioningMutex.tryLock()) return@withContext
        try {
            File(appContext.filesDir, "pack-staging").listFiles()?.forEach { it.deleteRecursively() }
            val registered = registry.list().map { File(it.rootPath).canonicalPath }.toSet()
            xyz.fieldatlas.assets.interruptedInstalls(File(appContext.filesDir, "packs"), registered).forEach { version ->
                version.deleteRecursively()
                version.parentFile?.takeIf { it.listFiles()?.isEmpty() == true }?.delete()
            }
        } finally {
            provisioningMutex.unlock()
        }
    }
    val deviceLocation = xyz.fieldatlas.location.DeviceLocation(context.applicationContext)
    /** First-aid and safety guides bundled in the APK; read on first use. */
    private val emergencyGuides: List<xyz.fieldatlas.emergency.EmergencyGuide> by lazy {
        appContext.assets.open("emergency/guides.json").bufferedReader().use {
            xyz.fieldatlas.emergency.EmergencyData.guides(it.readText()).guides
        }
    }
    /** The bundled guide classifier (1.7 MB); read on first use, and absent rather than fatal if the asset is unreadable. */
    private val emergencyClassifier: xyz.fieldatlas.emergency.EmergencyClassifier? by lazy {
        runCatching { appContext.assets.open("emergency/classifier.bin").use { xyz.fieldatlas.emergency.EmergencyClassifier.read(it.readBytes()) } }.getOrNull()
    }
    /** The bundled reading of whether a message is about someone in trouble now (66 KB); absent rather than fatal if unreadable. */
    private val urgency: xyz.fieldatlas.emergency.EmergencyClassifier? by lazy {
        runCatching { appContext.assets.open("emergency/urgent.bin").use { xyz.fieldatlas.emergency.EmergencyClassifier.read(it.readBytes()) } }.getOrNull()
    }
    /** Reads guides and answers aloud: the guides' recordings, or the phone's voice. */
    val readAloud: xyz.fieldatlas.speech.ReadAloud by lazy { xyz.fieldatlas.speech.ReadAloud(appContext, provisioningMutex) { emergencyGuides } }

    /** An activity of the app is on screen; a finished download then needs no notification. */
    @Volatile var appVisible: Boolean = false

    private val pausePreferences = appContext.getSharedPreferences("research", Context.MODE_PRIVATE)
    private val pausesInBackgroundState = kotlinx.coroutines.flow.MutableStateFlow(pausePreferences.getBoolean(PAUSES_IN_BACKGROUND, false))
    /** This phone once froze the app while it was away and an answer stopped (see BackgroundPause). */
    val pausesInBackground: kotlinx.coroutines.flow.StateFlow<Boolean> = pausesInBackgroundState
    fun notePausedInBackground() {
        if (pausesInBackgroundState.value) return
        pausePreferences.edit().putBoolean(PAUSES_IN_BACKGROUND, true).apply()
        pausesInBackgroundState.value = true
    }

    /** Every download Library offers (models, collections, the voice), one at a time and the rest in line. */
    val downloads: xyz.fieldatlas.assets.AppDownloads by lazy {
        xyz.fieldatlas.assets.AppDownloads(appContext, backgroundDownloads, readAloud.natural,
            isInstalled = { item ->
                when (item) {
                    is xyz.fieldatlas.assets.DownloadItem.Model -> packs.value.any { it.id == item.offer.id && it.version == item.offer.version }
                    is xyz.fieldatlas.assets.DownloadItem.Knowledge -> packs.value.any { it.id == item.pack.id && it.version == item.pack.version }
                    xyz.fieldatlas.assets.DownloadItem.Voice -> readAloud.natural.ready
                }
            },
            onFinished = { item -> if (!appVisible) xyz.fieldatlas.assets.AssetDownloadService.notifyReady(appContext, item) },
            voiceSource = { downloadSources.urlFor(xyz.fieldatlas.assets.DownloadArtifact.voice()) })
    }
    /** The licence of a bundled emergency source ("emergency:<guide>" or "emergency:numbers-<country>"). */
    fun emergencyLicense(documentId: String): String? {
        val id = documentId.removePrefix("emergency:")
        return if (id.startsWith("numbers-")) emergencyNumbers?.source?.license
            else emergencyGuides.firstOrNull { it.id == id }?.source?.license
    }
    /** Emergency telephone numbers by country, bundled in the APK; read on first use. */
    /** Reads the bundled guides and numbers off the main thread, before the first question needs them. */
    suspend fun preloadBundledData() = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        emergencyGuides.size
        emergencyNumbers
        Unit
    }

    private val emergencyNumbers: xyz.fieldatlas.emergency.NumberBook? by lazy {
        runCatching {
            appContext.assets.open("emergency/numbers.json").bufferedReader().use { xyz.fieldatlas.emergency.EmergencyNumbers.book(it.readText()) }
        }.getOrNull()
    }
    /**
     * Remembered across launches: the first file answer after an update should not start blind.
     * Kept per model, since a larger model reads a prompt several times slower.
     */
    private val prefillSpeed = object : xyz.fieldatlas.research.PrefillSpeed {
        private val prefs = appContext.getSharedPreferences("research", Context.MODE_PRIVATE)
        // Before the model loads (it loads when a turn first needs it) the speed asked for is the coming model's, not
        // the 2B's, whose key a missing model id used to fall back to (5 Dec 2026 audit).
        private fun key() = xyz.fieldatlas.research.PrefillSpeed.storageKey(loadedModel?.first ?: nextModelPack()?.id)
        override var tokensPerSecond: Double?
            get() = prefs.getFloat(key(), -1f).takeIf { it > 0f }?.toDouble()
            set(value) {
                val key = key()
                prefs.edit().apply { if (value == null) remove(key) else putFloat(key, value.toFloat()) }.apply()
            }
    }
    // Article depth read more of a subject's article: graded blind it raised the fork's lookup
    // questions from 45% to 55% of the reference and our own from 57% to 59%, for about 20 s more
    // reading on a slow phone when the English collection is installed.
    // Whether answers come from the model's own knowledge is decided per model when it loads (ModelOffer.knowledgeFirst).
    private val researchOrchestrator = ResearchOrchestrator(retriever, researchInference, location = deviceLocation::current, locationProblem = { deviceLocation.lastProblem },
        readImportedCollections = true,
        emergencyGuides = { emergencyGuides }, emergencyClassifier = { emergencyClassifier }, urgency = { question -> urgency?.probability(question, "urgent") }, emergencyNumbers = { emergencyNumbers }, prefillSpeed = prefillSpeed,
        articleDepth = true)

    /** Questions the app answers itself, so they can run before (or without) the model; decided where they are answered. */
    fun answersWithoutModel(question: String, hasAttachments: Boolean): Boolean =
        researchOrchestrator.answersWithoutModel(question, hasAttachments)

    val researchViewModelFactory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
            require(modelClass.isAssignableFrom(ResearchViewModel::class.java))
            @Suppress("UNCHECKED_CAST")
            return ResearchViewModel(
                savedStateHandle = extras.createSavedStateHandle(),
                orchestrator = researchOrchestrator,
                createTranscriber = {
                    VoskSpeechTranscriber(appContext, activeSpeechModelDir())
                },
                onError = { message -> errorBus.report("Research", message) },
                historyStore = answerHistory,
                attachmentReader = attachmentReader,
                cleanupAttachment = attachmentStore::remove,
                stagedAttachment = attachmentStore::file,
                clearAbandonedAttachments = attachmentStore::clearAbandoned,
            ) as T
        }
    }

    val benchmarkViewModelFactory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(BenchmarkViewModel::class.java))
            val snapshot = diagnosticsSnapshot(null, null, null, false)
            @Suppress("UNCHECKED_CAST")
            return BenchmarkViewModel(
                questions = benchmarkQuestions,
                orchestrator = researchOrchestrator,
                artifacts = packs.value.map {
                    InstalledAssetSummary(
                        it.id,
                        it.version,
                        it.type,
                        it.installedBytes,
                        it.manifestSha256,
                        enabled = it.enabled,
                        active = it.active,
                    )
                },
                diagnosticsSha256 = sha256(DiagnosticsProvider.toJson(snapshot)),
                onError = { message -> errorBus.report("Benchmark", message) },
            ) as T
        }
    }

    val setupViewModelFactory = object : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            require(modelClass.isAssignableFrom(SetupViewModel::class.java))
            @Suppress("UNCHECKED_CAST")
            return SetupViewModel(this@AppContainer) as T
        }
    }

    private companion object {
        /** The published app's id; a debug build has another and no listed APK can update it. */
        const val RELEASE_PACKAGE = "xyz.fieldatlas"
        const val PROMPTED_VERSION = "prompted-version"
        const val PAUSES_IN_BACKGROUND = "pauses-in-background"
        fun sha256(value: String): String = MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }

        const val SYSTEM_PROMPT =
            "You are an offline assistant on this phone. Follow the current research prompt: " +
                "use supplied sources when present, otherwise answer from model knowledge. " +
                "Never invent citations, claim internet access, or present changing facts as verified current facts."
        const val UNFINISHED_LOAD = "unfinished_load"
        const val LOAD_MILLIS_PREFIX = "load_millis_"
        const val KEEP_RETIRED = "keep_retired"
        const val MODEL_NOTICE = "model_notice"
        const val MODEL_SETTLE_MILLIS = 15_000L
        const val BUNDLED_REFERENCE_ID = "fieldatlas-reference"
        const val BUNDLED_REFERENCE_VERSION = "1.0.0"
        const val BUNDLED_REFERENCE_MANIFEST_SHA256 =
            "ce49309d7d1ad2d89c05fb313b132df6315ce6a3c3d6f34cd5df21e42dd230fa"
    }
}
