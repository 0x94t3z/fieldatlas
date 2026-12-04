package xyz.fieldatlas.assets

import android.content.Context
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import xyz.fieldatlas.ui.AppContainer
import xyz.fieldatlas.ui.setup.AssetAction
import xyz.fieldatlas.ui.setup.assetSetupError

// VOICE is only a download source: the voice downloads through NaturalVoice, never through this class.
enum class AssetDownloadKind { MODEL, KNOWLEDGE, VOICE }

data class AssetDownloadStatus(
    val kind: AssetDownloadKind? = null,
    val pack: KnowledgeCatalogEntry? = null,
    /** The model being downloaded, when [kind] is MODEL. */
    val model: ModelOffer? = null,
    val downloadedBytes: Long = 0,
    val totalBytes: Long = 0,
    val errorKind: AssetDownloadKind? = null,
    /** Which model's download failed, when [errorKind] is MODEL. */
    val errorModel: ModelOffer? = null,
    /** Which collection's download failed, when [errorKind] is KNOWLEDGE. */
    val errorPack: KnowledgeCatalogEntry? = null,
    val error: String? = null,
    val offerKnowledge: Boolean = false,
) {
    val active: Boolean get() = kind != null
}

/** Application-owned transfer. Leaving Setup or Library does not cancel the user-started job. */
class BackgroundAssetDownloads(
    private val context: Context,
    private val container: AppContainer,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main),
) {
    private val mutableState = MutableStateFlow(AssetDownloadStatus())
    val state: StateFlow<AssetDownloadStatus> = mutableState.asStateFlow()
    private var job: Job? = null
    private var keepPendingAfterCancel = false
    private val preferences = context.getSharedPreferences("asset-downloads", Context.MODE_PRIVATE)

    /** Called only when the user opens the app; Android forbids starting this service in the background. */
    fun resumeInterrupted() {
        if (mutableState.value.active) return
        scope.launch(Dispatchers.IO) { runCatching { container.discardStaleKnowledgeDownloads() } }
        val kind = preferences.getString(PENDING_KIND, null) ?: return
        // The user agreed to this download once, on the connection they had then. Opening the app later on
        // mobile data or roaming must not start gigabytes again: there it waits for "Resume download".
        val connectivity = context.getSystemService(android.net.ConnectivityManager::class.java)
        if (connectivity == null || connectivity.activeNetwork == null || connectivity.isActiveNetworkMetered) return
        when (kind) {
            AssetDownloadKind.MODEL.name -> {
                // Versions before the optional larger model saved no id; theirs was Qwen3.5 2B, the default then.
                val id = preferences.getString(PENDING_MODEL, null)
                // A download of a model no longer offered (Gemma 4 26B since 1.4.3) is dropped, not resumed.
                val offer = if (id == null) ModelOffers.compact else ModelOffers.offered.firstOrNull { it.id == id }
                if (offer == null) clearPending() else startModel(offer, resume = true)
            }
            AssetDownloadKind.KNOWLEDGE.name -> {
                val pack = runCatching {
                    val saved = Json.decodeFromString<KnowledgeCatalogEntry>(
                        preferences.getString(PENDING_PACK, null) ?: error("Missing collection"))
                    KnowledgeCatalog.parse(Json.encodeToString(KnowledgeCatalog(1, listOf(saved))))
                        .packs.single()
                }.getOrNull()
                if (pack == null) clearPending() else startKnowledge(pack, resume = true)
            }
            else -> clearPending()
        }
    }

    fun startModel(offer: ModelOffer = ModelOffers.recommended, resume: Boolean = false): Boolean =
        start(AssetDownloadKind.MODEL, null, offer, DownloadArtifact.model(offer), resume) { url, onProgress ->
            container.downloadModel(offer, url, onProgress)
        }

    fun startKnowledge(pack: KnowledgeCatalogEntry, resume: Boolean = false): Boolean = start(
        AssetDownloadKind.KNOWLEDGE, pack, null, DownloadArtifact.knowledge(pack), resume,
    ) { url, onProgress -> container.downloadKnowledge(pack, url, onProgress) }

    private fun start(
        kind: AssetDownloadKind,
        pack: KnowledgeCatalogEntry?,
        model: ModelOffer?,
        artifact: DownloadArtifact,
        resume: Boolean,
        install: suspend (String, (Long) -> Unit) -> InstalledAsset,
    ): Boolean = synchronized(this) {
        if (mutableState.value.active) return@synchronized false
        mutableState.value = mutableState.value.copy(
            kind = kind, pack = pack, model = model, downloadedBytes = 0, totalBytes = artifact.bytes,
            errorKind = null, errorModel = null, errorPack = null, error = null,
        )
        val downloadUrl: String
        try {
            // Freeze the server together with the pinned identity BEFORE starting the service.
            // Editing settings affects only the next user-started transfer, even after process death.
            downloadUrl = if (resume) restoredDownloadUrl(artifact,
                preferences.getString(PENDING_ARTIFACT, null), preferences.getString(PENDING_URL, null))
            else container.downloadSources.urlFor(artifact)
            check(preferences.edit().putString(PENDING_KIND, kind.name)
                .putString(PENDING_PACK, pack?.let { Json.encodeToString(it) })
                .putString(PENDING_MODEL, model?.id)
                .putString(PENDING_ARTIFACT, artifact.key).putString(PENDING_URL, downloadUrl).commit()) {
                "Could not save download state"
            }
            // The service may already be running for the download before this one; it carries on with this one.
            if (!AssetDownloadService.running) AssetDownloadService.start(context)
        } catch (error: Exception) {
            clearPending()
            container.errorBus.report("Background download", error)
            mutableState.value = mutableState.value.copy(
                kind = null, pack = null, model = null, errorKind = kind, errorModel = model, errorPack = pack,
                error = "Could not start the background download. Reopen the app and try again.",
            )
            return@synchronized false
        }
        job = scope.launch {
            try {
                install(downloadUrl) { bytes ->
                    mutableState.update { current ->
                        if (current.kind == kind) current.copy(downloadedBytes = bytes) else current
                    }
                }
                // Collections are offered after the phone's first model, not after a second one
                // added from Library.
                if (kind == AssetDownloadKind.MODEL && container.packs.value.count { it.type == PackType.MODEL } == 1) {
                    mutableState.update { it.copy(offerKnowledge = true) }
                }
                clearPending()
            } catch (error: CancellationException) {
                if (!keepPendingAfterCancel) clearPending()
                throw error
            } catch (error: Exception) {
                clearPending()
                container.errorBus.report(
                    if (kind == AssetDownloadKind.MODEL) "Model download" else "Collection download", error,
                )
                mutableState.update { it.copy(
                    errorKind = kind,
                    errorModel = model,
                    errorPack = pack,
                    error = assetSetupError(error, if (kind == AssetDownloadKind.MODEL)
                        AssetAction.MODEL_DOWNLOAD else AssetAction.COLLECTION_DOWNLOAD),
                ) }
            } finally {
                mutableState.update { it.copy(kind = null, pack = null, model = null) }
                job = null
                keepPendingAfterCancel = false
            }
        }
        true
    }

    /** Pauses the transfer; verified partial bytes remain available for the next attempt. */
    fun cancel(keepPending: Boolean = false) {
        keepPendingAfterCancel = keepPending
        if (!keepPending) clearPending()
        job?.cancel()
    }

    /**
     * Forgets the request to resume a download the person paused while it waited for Wi-Fi or its turn. Held for Wi-Fi,
     * its transfer was stopped with the request kept and may still be ending; it must not keep it, and opening the app
     * must not start the download again. Another download's request stays.
     */
    fun forgetPaused(modelId: String?, packId: String?) {
        if (!pendingDownloadIs(preferences.getString(PENDING_MODEL, null), preferences.getString(PENDING_PACK, null), modelId, packId)) return
        keepPendingAfterCancel = false
        clearPending()
    }

    /** Forgets a paused download the user discarded, so opening the app does not start it again. */
    fun forget(modelId: String?, packId: String?) {
        if (mutableState.value.active) return
        if (pendingDownloadIs(preferences.getString(PENDING_MODEL, null), preferences.getString(PENDING_PACK, null), modelId, packId)) clearPending()
    }

    private fun clearPending() {
        preferences.edit().remove(PENDING_KIND).remove(PENDING_PACK).remove(PENDING_MODEL)
            .remove(PENDING_ARTIFACT).remove(PENDING_URL).commit()
    }

    fun dismissKnowledgeOffer() {
        mutableState.update { it.copy(offerKnowledge = false) }
    }

    private companion object {
        const val PENDING_KIND = "kind"
        const val PENDING_PACK = "pack"
        const val PENDING_MODEL = "model"
        const val PENDING_ARTIFACT = "artifact"
        const val PENDING_URL = "url"
    }
}

/** Whether the saved pending download is the discarded model or collection; an unreadable saved collection never matches. */
internal fun pendingDownloadIs(pendingModel: String?, pendingPack: String?, modelId: String?, packId: String?): Boolean {
    if (modelId != null && pendingModel == modelId) return true
    if (packId == null || pendingPack == null) return false
    return runCatching { Json.decodeFromString<KnowledgeCatalogEntry>(pendingPack).id }.getOrNull() == packId
}
