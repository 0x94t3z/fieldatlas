package xyz.fieldatlas.assets

import java.io.File
import java.net.URI
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

/**
 * The newest published app, as the catalog lists it. The catalog is written after the release is published, so the
 * file at [url] already exists; its [sha256] decides whether the downloaded bytes are trusted, and Android itself then
 * refuses an APK not signed with the installed app's key.
 */
@Serializable
data class AppRelease(
    val versionCode: Int,
    val versionName: String,
    val bytes: Long,
    val sha256: String,
    val url: String,
) {
    fun validate() {
        require(versionCode > 0) { "Invalid app version code" }
        require(versionName.matches(Regex("[0-9]+(?:\\.[0-9]+){1,3}"))) { "Invalid app version name" }
        require(bytes in 1..MAX_BYTES) { "Invalid app download size" }
        require(sha256.matches(Regex("[0-9a-f]{64}"))) { "Invalid app checksum" }
        require(url == validatedDownloadUrl(url, ".apk")) { "Invalid app download URL" }
        // Only the project's own release assets: a catalog edit cannot point the app at another host.
        val uri = URI(url)
        require(uri.host == RELEASE_HOST && uri.port == -1 && uri.rawQuery == null && uri.path.startsWith(RELEASE_PATH)) {
            "App downloads come only from the project's GitHub releases"
        }
    }

    companion object {
        const val RELEASE_HOST = "github.com"
        const val RELEASE_PATH = "/0x94t3z/fieldatlas/releases/download/"
        // The app is about 100 MB; anything past this is not a Field Atlas APK.
        const val MAX_BYTES = 400_000_000L

        /** The later of two listings, so a stale catalog never takes back an update already seen. */
        fun newest(left: AppRelease?, right: AppRelease?): AppRelease? = when {
            left == null -> right
            right == null -> left
            right.versionCode > left.versionCode -> right
            else -> left
        }
    }
}

sealed interface AppUpdateState {
    data object Idle : AppUpdateState
    data class Downloading(val release: AppRelease, val bytes: Long) : AppUpdateState
    data class Ready(val release: AppRelease, val file: File) : AppUpdateState
    data class Failed(val release: AppRelease, val message: String) : AppUpdateState
}

/**
 * Downloads one [AppRelease] into [folder], resumable across process death, and keeps it only once its full checksum
 * matches. Started only from the user's tap; nothing here checks for updates by itself.
 */
class AppUpdateDownload internal constructor(
    private val folder: File,
    private val installedVersionCode: Int,
    private val scope: CoroutineScope,
    private val freeBytes: () -> Long = { folder.apply { mkdirs() }.usableSpace },
    private val downloader: VerifiedResumableDownload = VerifiedResumableDownload(),
) {
    constructor(folder: File, installedVersionCode: Int, scope: CoroutineScope) :
        this(folder, installedVersionCode, scope, { folder.apply { mkdirs() }.usableSpace }, VerifiedResumableDownload())

    private val mutable = MutableStateFlow<AppUpdateState>(AppUpdateState.Idle)
    val state: StateFlow<AppUpdateState> = mutable.asStateFlow()
    private var job: Job? = null

    private fun partial(release: AppRelease) = File(folder, "fieldatlas-${release.versionCode}.apk.part")
    private fun complete(release: AppRelease) = File(folder, "fieldatlas-${release.versionCode}.apk")

    /** Bytes already saved for [release], so the button can say the download resumes. */
    fun savedBytes(release: AppRelease): Long = partial(release).length().coerceIn(0, release.bytes)

    /**
     * Deletes every file but [keep]'s: an update already installed (or replaced by a newer listing) is no use, and an
     * APK is about 100 MB. A finished, still-wanted download is offered for install again.
     */
    @Synchronized
    fun tidy(keep: AppRelease?) {
        val wanted = keep?.takeIf { it.versionCode > installedVersionCode }
        val names = wanted?.let { setOf(partial(it).name, complete(it).name) }.orEmpty()
        folder.listFiles()?.filter { it.name !in names }?.forEach { it.deleteRecursively() }
        if (wanted != null && mutable.value == AppUpdateState.Idle && complete(wanted).length() == wanted.bytes) {
            mutable.value = AppUpdateState.Ready(wanted, complete(wanted))
        }
        if (wanted == null && job?.isActive != true) mutable.value = AppUpdateState.Idle
    }

    @Synchronized
    fun start(release: AppRelease) {
        require(release.versionCode > installedVersionCode) { "This version is already installed" }
        if (job?.isActive == true) return
        val current = mutable.value
        if (current is AppUpdateState.Ready && current.release == release && current.file.length() == release.bytes) return
        mutable.value = AppUpdateState.Downloading(release, savedBytes(release))
        val previous = job
        job = scope.launch {
            try {
                // A paused transfer may still be writing its last chunk; two must never append to one file.
                previous?.cancelAndJoin()
                tidy(release)
                val needed = release.bytes - savedBytes(release)
                // Room to finish and to leave the phone working afterwards, as the model downloads keep.
                check(freeBytes() - 512_000_000L >= needed) { NO_SPACE }
                val verified = downloader.download(release.url, release.bytes, release.sha256, partial(release)) { bytes ->
                    mutable.value = AppUpdateState.Downloading(release, bytes)
                }
                val target = complete(release)
                target.delete()
                check(verified.renameTo(target)) { "Couldn't save the update. Try again." }
                mutable.value = AppUpdateState.Ready(release, target)
            } catch (cancel: CancellationException) {
                // cancel() has already said Idle, and a resumed transfer may now own the state: leave it alone.
                throw cancel
            } catch (error: Exception) {
                // A paused transfer often ends in a socket error rather than a cancellation; it no longer speaks.
                if (isActive) mutable.value = AppUpdateState.Failed(release, failureText(error))
            }
        }
    }

    /** Stops the transfer and keeps what it saved, so the next tap resumes. */
    @Synchronized
    fun cancel() {
        job?.cancel()
        mutable.value = AppUpdateState.Idle
    }

    /** The file Android refused, or that failed the signer check: gone, so the next tap downloads it again. */
    @Synchronized
    fun discard(release: AppRelease, message: String) {
        complete(release).delete()
        partial(release).delete()
        mutable.value = AppUpdateState.Failed(release, message)
    }

    private fun failureText(error: Exception): String = when {
        error.message == NO_SPACE -> NO_SPACE
        error.message?.startsWith("Download checksum") == true ->
            "The download didn't match the published update and was deleted. Try again."
        else -> "The download stopped. Check the connection and try again; it picks up where it left off."
    }

    companion object {
        const val NO_SPACE = "Not enough free space for the update. Free some space and try again."
    }
}
