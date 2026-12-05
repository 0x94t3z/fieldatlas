package xyz.fieldatlas

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import java.io.File
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import xyz.fieldatlas.benchmark.BenchmarkCodec
import xyz.fieldatlas.diagnostics.AndroidDiagnosticsCollector
import xyz.fieldatlas.diagnostics.DiagnosticsProvider
import xyz.fieldatlas.export.ExportStagingStore
import xyz.fieldatlas.inference.InferenceState
import xyz.fieldatlas.ui.FieldAtlasApp
import xyz.fieldatlas.ui.rememberFieldAtlasNavigationState
import xyz.fieldatlas.ui.proof.BenchmarkScreen
import xyz.fieldatlas.ui.proof.BenchmarkViewModel
import xyz.fieldatlas.ui.research.ResearchPhase
import xyz.fieldatlas.ui.research.KeepAliveService
import xyz.fieldatlas.ui.research.ResearchViewModel
import xyz.fieldatlas.ui.setup.SetupViewModel
import xyz.fieldatlas.ui.theme.FieldAtlasTheme

class MainActivity : ComponentActivity() {
    private val container get() = (application as FieldAtlasApplication).container
    private val setupViewModel: SetupViewModel by viewModels { container.setupViewModelFactory }
    private val researchViewModel: ResearchViewModel by viewModels { container.researchViewModelFactory }
    private val benchmarkViewModel: BenchmarkViewModel by viewModels { container.benchmarkViewModelFactory }
    private val benchmarkVisible = mutableStateOf(false)

    override fun onResume() {
        super.onResume()
        // The queue is made first, so it sees a download resumed here from its start.
        container.downloads
        container.backgroundDownloads.resumeInterrupted()
    }

    override fun onStart() {
        super.onStart()
        container.appVisible = true
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // A run in flight outranks background process trimming: the service pins priority. Watched for
        // the activity's whole life, not only while it is on screen, so a run that ends in the background
        // still lets the service go.
        lifecycleScope.launch {
            // An answer New topic left running in the background counts as much as the one on screen.
            kotlinx.coroutines.flow.combine(researchViewModel.uiState, researchViewModel.background) { state, background ->
                state.phase in setOf(ResearchPhase.Planning, ResearchPhase.Searching, ResearchPhase.Generating) ||
                    background.any { it.running }
            }
                .distinctUntilChanged()
                .collect { running ->
                    pauseWatch?.cancel()
                    if (running) {
                        askForNotificationsOnce()
                        KeepAliveService.hold(this@MainActivity, "research")
                        pauseWatch = lifecycleScope.launch(kotlinx.coroutines.Dispatchers.Default) { watchForPause() }
                    } else KeepAliveService.release(this@MainActivity, "research")
                }
        }
        // A download also runs under a notification, and says so with one when it is done.
        lifecycleScope.launch {
            container.downloads.state.map { it.active != null }.distinctUntilChanged()
                .collect { downloading -> if (downloading) askForNotificationsOnce() }
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (benchmarkVisible.value) {
                    benchmarkVisible.value = false
                    benchmarkViewModel.stop()
                } else {
                    isEnabled = false
                    onBackPressedDispatcher.onBackPressed()
                }
            }
        })
        setContent {
            androidx.compose.runtime.CompositionLocalProvider(xyz.fieldatlas.ui.research.LocalReadAloud provides container.readAloud,
                xyz.fieldatlas.ui.more.LocalAppUpdates provides container.appUpdates,
                xyz.fieldatlas.ui.library.LocalDownloads provides container.downloads,
                xyz.fieldatlas.ui.research.LocalPausesInBackground provides container.pausesInBackground.collectAsStateWithLifecycle().value) {
            val setupState by setupViewModel.state.collectAsStateWithLifecycle()
            val researchState by researchViewModel.uiState.collectAsStateWithLifecycle()
            val researchBackground by researchViewModel.background.collectAsStateWithLifecycle()
            val historyRecords by container.answerHistory.records.collectAsStateWithLifecycle()
            val historyStorage by container.answerHistory.storage.collectAsStateWithLifecycle()
            LaunchedEffect(Unit) { container.answerHistory.ensureLoaded() }
            // A run in flight outranks background process trimming: the service pins priority.
            // A system picker also puts the app in the background with the model loaded, and some
            // phones (Xiaomi's memory service) kill it within seconds, losing the chosen file.
            var pickerOpen by remember { mutableStateOf(false) }
            LaunchedEffect(pickerOpen) {
                if (!pickerOpen) KeepAliveService.release(this@MainActivity, "picker")
            }
            // Start the service before the picker takes over, not on the next composition frame.
            fun openPicker(launch: () -> Unit) {
                pickerOpen = true
                KeepAliveService.hold(this@MainActivity, "picker", "Waiting for your file…")
                launch()
            }
            val voiceState by researchViewModel.voiceState.collectAsStateWithLifecycle()
            val followUpDraft by researchViewModel.followUpDraft.collectAsStateWithLifecycle()
            val diagnosticsNotices by container.errorBus.notices.collectAsStateWithLifecycle()
            val microphonePermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestPermission(),
            ) { granted ->
                if (granted) researchViewModel.onMicClick()
                else researchViewModel.onMicrophonePermissionDenied()
            }
            // Asked only when a "near me" question is submitted. The question runs either way;
            // without permission it answers with how to enable location or name a city.
            val locationPermissionLauncher = rememberLauncherForActivityResult(
                ActivityResultContracts.RequestMultiplePermissions(),
            ) { researchViewModel.submit() }
            var explainLocation by rememberSaveable { mutableStateOf(false) }
            val inferenceState by container.inference.state.collectAsStateWithLifecycle()
            val showBenchmark by benchmarkVisible
            LaunchedEffect(inferenceState) {
                (inferenceState as? InferenceState.Failed)?.let { failure ->
                    container.errorBus.report("Model", failure.message)
                }
            }
            val appNavigation = rememberFieldAtlasNavigationState()
            val scope = rememberCoroutineScope()
            var attachmentNotice by rememberSaveable { mutableStateOf<String?>(null) }
            var pendingCameraPath by rememberSaveable { mutableStateOf<String?>(null) }
            val attachmentContainer = container
            fun attach(uri: Uri, name: String) {
                try {
                    researchViewModel.addAttachment(name) { attachmentContainer.stageAttachment(uri, name) }
                    attachmentNotice = null
                } catch (error: Exception) { attachmentNotice = xyz.fieldatlas.attachments.attachmentError(error) }
            }
            val exportStore = remember { ExportStagingStore(File(filesDir, "pending-exports")) }
            // Reading memory use (smaps) is slow with a large model mapped: it is refreshed off the main
            // thread when something it reports changes, not during drawing.
            // Only a cold start reads it here, before any model is mapped and while the read is quick.
            var proof by remember { mutableStateOf(container.lastProof ?: container.proof(null, null)) }
            LaunchedEffect(setupState.packs, inferenceState, researchState.metrics, researchState.completion) {
                proof = withContext(Dispatchers.IO) { container.proof(researchState.metrics, researchState.completion) }
            }
            val packPicker = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri -> pickerOpen = false; if (uri != null) setupViewModel.importPack(uri) }
            val researchFilePicker = rememberLauncherForActivityResult(
                ActivityResultContracts.OpenDocument(),
            ) { uri ->
                pickerOpen = false
                if (uri != null) {
                    attach(uri, attachmentName(uri))
                }
            }
            val researchPhotoPicker = rememberLauncherForActivityResult(
                ActivityResultContracts.GetContent(),
            ) { uri ->
                pickerOpen = false
                if (uri != null) attach(uri, attachmentName(uri))
            }
            val researchCamera = rememberLauncherForActivityResult(
                ActivityResultContracts.TakePicture(),
            ) { saved ->
                pickerOpen = false
                val file = pendingCameraPath?.let(::File)
                pendingCameraPath = null
                if (file != null && file.parentFile?.canonicalFile == File(cacheDir, "research-camera").canonicalFile) {
                    if (saved) {
                        val name = "Photo " + java.text.SimpleDateFormat("yyyy-MM-dd HH.mm.ss", java.util.Locale.ROOT).format(java.util.Date()) + ".jpg"
                        try {
                            // Keep the capture until it is staged, so Retry after a failure (for
                            // example low storage) can read it again; startup sweeps leftovers.
                            researchViewModel.addAttachment(name) {
                                attachmentContainer.stageAttachment(Uri.fromFile(file), name).also { file.delete() }
                            }
                            attachmentNotice = null
                        } catch (error: Exception) { file.delete(); attachmentNotice = xyz.fieldatlas.attachments.attachmentError(error) }
                    } else file.delete()
                }
            }
            val diagnosticsExporter = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) transferExport(
                    scope, exportStore, DIAGNOSTICS_EXPORT, uri, "Diagnostics exported",
                ) else exportStore.discard(DIAGNOSTICS_EXPORT)
            }
            val benchmarkExporter = androidx.activity.compose.rememberLauncherForActivityResult(
                ActivityResultContracts.CreateDocument("application/json"),
            ) { uri ->
                if (uri != null) transferExport(
                    scope, exportStore, BENCHMARK_EXPORT, uri, "Benchmark evidence exported",
                ) else exportStore.discard(BENCHMARK_EXPORT)
            }

            if (showBenchmark) {
                benchmarkWasOpened = true
                val benchmarkState by benchmarkViewModel.state.collectAsStateWithLifecycle()
                FieldAtlasTheme {
                    BenchmarkScreen(
                        state = benchmarkState,
                        inferenceState = inferenceState,
                        onRunNext = benchmarkViewModel::runNext,
                        onStop = benchmarkViewModel::stop,
                        onPrepareModel = {
                            lifecycleScope.launch {
                                runCatching { container.loadModel() }
                                    .onFailure { reportUnlessCancelled("Model", it) }
                            }
                        },
                        onExport = { run ->
                            scope.launch {
                                withContext(Dispatchers.IO) {
                                    exportStore.stage(BENCHMARK_EXPORT, BenchmarkCodec.encode(run).toByteArray())
                                }
                                benchmarkExporter.launch("fieldatlas-benchmark-${safeTimestamp(run.startedAt)}.json")
                            }
                        },
                        // Leaving the check stops it; otherwise the model keeps answering a question nobody sees.
                        onBack = { benchmarkViewModel.stop(); benchmarkVisible.value = false },
                    )
                }
                return@CompositionLocalProvider
            }

            val catalogState by container.catalogState.collectAsStateWithLifecycle()
            val modelNotice by container.modelNotice.collectAsStateWithLifecycle()
            val downloadSources by container.downloadSources.state.collectAsStateWithLifecycle()
            FieldAtlasApp(
                answersWithoutModel = container::answersWithoutModel,
                sourceLicense = container::emergencyLicense,
                packs = setupState.packs,
                packsLoaded = setupState.packsLoaded,
                importing = setupState.importing,
                importingName = setupState.importingName,
                importingPack = setupState.importingPack,
                downloading = setupState.downloading,
                downloadingModelId = setupState.downloadingModelId,
                downloadedBytes = setupState.downloadedBytes,
                modelError = setupState.modelError,
                modelErrorId = setupState.modelErrorId,
                offerKnowledge = setupState.offerKnowledge,
                availableKnowledge = xyz.fieldatlas.assets.catalogWithActiveDownload(
                    catalogState.packs, setupState.activeKnowledgeDownload),
                catalogRefreshing = catalogState.refreshing,
                catalogError = catalogState.error,
                onRefreshCatalog = { scope.launch { container.refreshKnowledgeCatalog() } },
                knowledgeDownloadKey = setupState.knowledgeDownloadKey,
                knowledgeDownloadedBytes = setupState.knowledgeDownloadedBytes,
                knowledgeDownloadError = setupState.knowledgeError,
                setupError = setupState.error,
                researchState = researchState,
                historyRecords = historyRecords,
                historyStorage = historyStorage,
                onDeleteHistory = container.answerHistory::delete,
                inferenceState = inferenceState,
                proof = proof,
                navigation = appNavigation,
                // Any file: providers label a .gguf or .fapack inconsistently, and the import tells the kind from the bytes.
                onImportPack = { openPicker { packPicker.launch(arrayOf("*/*")) } },
                onDownloadModel = setupViewModel::downloadRecommendedModel,
                resumableModelBytes = container.resumableModelBytes(),
                modelOffers = container.modelOffers,
                downloadSources = downloadSources,
                onSaveDownloadSource = { artifact, url ->
                    runCatching { container.downloadSources.save(artifact, url) }.exceptionOrNull()
                        ?.let { it.message ?: "Couldn't save the source. Try again." }
                },
                onResetDownloadSource = { artifact ->
                    runCatching { container.downloadSources.reset(artifact) }.exceptionOrNull()
                        ?.let { it.message ?: "Couldn't reset the source. Try again." }
                },
                onDownloadModelOffer = setupViewModel::downloadModel,
                resumableOfferBytes = container::resumableModelBytes,
                modelFits = container::modelFits,
                modelSlow = container::modelSlow,
                modelNotice = modelNotice,
                resumableKnowledgeBytes = container::resumableKnowledgeBytes,
                onCancelDownload = setupViewModel::cancelDownload,
                onDismissKnowledgeOffer = setupViewModel::dismissKnowledgeOffer,
                onDownloadKnowledge = setupViewModel::downloadKnowledge,
                onCancelKnowledgeDownload = setupViewModel::cancelKnowledgeDownload,
                onDiscardPausedDownload = { item -> lifecycleScope.launch { container.discardPausedDownload(item) } },
                onQuestionChange = researchViewModel::updateQuestion,
                onSubmit = {
                    if ((xyz.fieldatlas.research.VenueLookup.isNearMe(researchState.question) ||
                            xyz.fieldatlas.research.VenueLookup.isWhereAmI(researchState.question)) &&
                        !container.deviceLocation.hasPermission()
                    ) {
                        explainLocation = true
                    } else {
                        researchViewModel.submit()
                    }
                },
                voiceState = voiceState,
                onMicClick = {
                    if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)
                        == android.content.pm.PackageManager.PERMISSION_GRANTED
                    ) {
                        researchViewModel.onMicClick()
                    } else {
                        microphonePermissionLauncher.launch(android.Manifest.permission.RECORD_AUDIO)
                    }
                },
                onCameraClick = {
                    try {
                        xyz.fieldatlas.attachments.AttachmentPolicy.checkCount(researchState.attachments.size)
                        val folder = File(cacheDir, "research-camera").apply { mkdirs() }
                        val file = File.createTempFile("capture-", ".jpg", folder)
                        pendingCameraPath = file.absolutePath
                        openPicker { researchCamera.launch(androidx.core.content.FileProvider.getUriForFile(this@MainActivity, "$packageName.research-files", file)) }
                    } catch (_: Exception) {
                        pendingCameraPath?.let { File(it).delete() }
                        pendingCameraPath = null
                        attachmentNotice = "Could not open the camera. Check the attachment limit, or choose a photo instead."
                    }
                },
                onPhotosClick = { openPicker { researchPhotoPicker.launch("image/*") } },
                onFilesClick = {
                    // Providers often label code files as application/octet-stream. Validate bytes after selection.
                    openPicker { researchFilePicker.launch(arrayOf("*/*")) }
                },
                attachmentNotice = attachmentNotice,
                onRemoveAttachment = researchViewModel::removeAttachment,
                onRetryAttachment = researchViewModel::retryAttachment,
                diagnosticsText = diagnosticsNotices.joinToString("\n") { "[${it.area}] ${it.message}" },
                onClearDiagnostics = container.errorBus::clear,
                onAskAnotherQuestion = { researchViewModel.startNewQuestion() },
                onFollowUp = researchViewModel::submitFollowUp,
                onEditReadAs = researchViewModel::editReadAs,
                followUpDraft = followUpDraft,
                onFollowUpDraftChange = researchViewModel::updateFollowUpDraft,
                onSelectVoiceTarget = researchViewModel::selectVoiceTarget,
                onSelectAttachmentTarget = researchViewModel::selectAttachmentTarget,
                onLeaveFollowUp = researchViewModel::leaveFollowUp,
                onContinueTopic = { record -> researchViewModel.continueTopic(record, historyRecords) },
                researchBackground = researchBackground,
                onOpenBackground = researchViewModel::openAside,
                onDismissBackground = researchViewModel::dismissAside,
                onLeaveAnswer = researchViewModel::leaveAnswer,
                onStop = researchViewModel::cancelResearch,
                onLoadModel = {
                    lifecycleScope.launch {
                        runCatching { container.loadModel() }
                            .onFailure { reportUnlessCancelled("Model", it) }
                    }
                },
                onUnloadModel = {
                    lifecycleScope.launch {
                        runCatching { container.unloadModel() }
                            .onFailure { reportUnlessCancelled("Model", it) }
                    }
                },
                onExportDiagnostics = { includeQuestion ->
                    val snapshot = container.diagnosticsSnapshot(
                        researchState.metrics,
                        researchState.completion,
                        researchState.question,
                        includeQuestion = includeQuestion,
                    )
                    scope.launch {
                        withContext(Dispatchers.IO) {
                            val exportSnapshot = snapshot.copy(
                                historyEntryCount = container.answerHistory.diagnosticsEntryCount(),
                            )
                            exportStore.stage(
                                DIAGNOSTICS_EXPORT,
                                DiagnosticsProvider.toJson(
                                    AndroidDiagnosticsCollector.withStorageMeasurement(this@MainActivity, exportSnapshot),
                                ).toByteArray(),
                            )
                        }
                        diagnosticsExporter.launch("fieldatlas-diagnostics.json")
                    }
                },
                onOpenBenchmark = {
                    benchmarkWasOpened = true
                    benchmarkVisible.value = true
                },
                onToggleResearch = { asset, enabled ->
                    lifecycleScope.launch {
                        runCatching { container.setPackEnabled(asset, enabled) }
                            .onFailure { reportUnlessCancelled("Library", it) }
                    }
                },
                onActivateModel = { asset ->
                    lifecycleScope.launch {
                        runCatching { container.setActiveModel(asset) }
                            .onFailure { reportUnlessCancelled("Model", it) }
                    }
                },
                onDeletePack = { asset ->
                    lifecycleScope.launch {
                        runCatching { container.deletePack(asset) }
                            .onFailure { reportUnlessCancelled("Library", it) }
                    }
                },
            )
            // FieldAtlasApp applies the theme inside itself; the sheet sits outside it.
            if (explainLocation) FieldAtlasTheme {
                xyz.fieldatlas.ui.research.LocationRationaleSheet(
                    onAllow = {
                        explainLocation = false
                        locationPermissionLauncher.launch(arrayOf(
                            android.Manifest.permission.ACCESS_FINE_LOCATION,
                            android.Manifest.permission.ACCESS_COARSE_LOCATION,
                        ))
                    },
                    // The question stays in the box so a city can be added to it.
                    onNameCity = { explainLocation = false },
                )
            }
                    }
        }
    }

    override fun onStop() {
        // Research deliberately KEEPS RUNNING when the app goes to the background: a foreground
        // service (started while a run is active) keeps the process alive, the model stays
        // loaded, and the answer completes while the user does something else.
        if (benchmarkWasOpened) benchmarkViewModel.stop()
        container.appVisible = false
        super.onStop()
    }

    private var benchmarkWasOpened = false

    private var pauseWatch: kotlinx.coroutines.Job? = null

    private val notificationPermission = registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    /**
     * Android 13 and later hide an app's notifications until it is allowed to post them, and the app never asked:
     * the line that says an answer or a download is still running, and the one that says a download is done, were
     * never seen (6 Dec 2026). Asked when the first answer or download starts, so the reason is plain, and only once,
     * so a refusal is not met with the same question every time.
     */
    private fun askForNotificationsOnce() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        val preferences = getSharedPreferences("research", MODE_PRIVATE)
        if (preferences.getBoolean(ASKED_FOR_NOTIFICATIONS, false)) return
        preferences.edit().putBoolean(ASKED_FOR_NOTIFICATIONS, true).apply()
        runCatching { notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }
    }

    /** Notices the phone freezing the app while an answer runs off screen (see BackgroundPause). */
    private suspend fun watchForPause() {
        var last = android.os.SystemClock.elapsedRealtime()
        while (true) {
            kotlinx.coroutines.delay(xyz.fieldatlas.ui.research.BackgroundPause.TICK_MILLIS)
            val now = android.os.SystemClock.elapsedRealtime()
            if (xyz.fieldatlas.ui.research.BackgroundPause.paused(last, now, container.appVisible)) container.notePausedInBackground()
            last = now
        }
    }

    private fun reportUnlessCancelled(area: String, failure: Throwable) {
        if (failure !is kotlinx.coroutines.CancellationException) {
            container.errorBus.report(area, failure)
        }
    }

    private fun transferExport(
        scope: kotlinx.coroutines.CoroutineScope,
        store: ExportStagingStore,
        name: String,
        uri: android.net.Uri,
        successMessage: String,
    ) {
        scope.launch {
            val result = runCatching {
                withContext(Dispatchers.IO) {
                    val output = checkNotNull(contentResolver.openOutputStream(uri, "w")) {
                        "The selected document cannot be opened"
                    }
                    output.use { check(store.transfer(name, it)) { "The staged export is unavailable" } }
                }
            }
            Toast.makeText(
                this@MainActivity,
                if (result.isSuccess) successMessage else "Export failed; try again",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun safeTimestamp(value: String): String = value.replace(Regex("[^0-9A-Za-z]+"), "-").trim('-')

    private fun attachmentName(uri: Uri): String = runCatching {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
    }.getOrNull()?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment?.substringAfterLast('/') ?: "File"

    private companion object {
        const val BENCHMARK_EXPORT = "benchmark"
        const val DIAGNOSTICS_EXPORT = "diagnostics"
        const val ASKED_FOR_NOTIFICATIONS = "asked-notifications"
    }
}
