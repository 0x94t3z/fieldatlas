package xyz.fieldatlas.assets

import java.io.ByteArrayInputStream
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AppUpdateTest {
    @get:Rule val temp = TemporaryFolder()

    private val apk = ByteArray(4096) { (it * 31).toByte() }
    private val sha = MessageDigest.getInstance("SHA-256").digest(apk).joinToString("") { "%02x".format(it) }
    private fun release(code: Int = 33, bytes: Long = apk.size.toLong(), checksum: String = sha,
        url: String = "https://github.com/0x94t3z/fieldatlas/releases/download/v1.4.12/fieldatlas.apk") =
        AppRelease(code, "1.4.${code - 21}", bytes, checksum, url)

    private val pack = KnowledgeCatalogEntry("demo", "1", "Demo", "A demo.", "CC0-1.0", 10, "a".repeat(64),
        "https://example.org/demo.fapack")

    @Test fun catalogReadsTheAppListingAndOlderCatalogsStillParse() {
        val json = Json.encodeToString(KnowledgeCatalog(1, listOf(pack), release()))
        assertEquals(release(), KnowledgeCatalog.parse(json).app)
        assertNull(KnowledgeCatalog.parse(Json.encodeToString(KnowledgeCatalog(1, listOf(pack)))).app)
        // A listing this build cannot use is left out, and the collections still load (5 Dec 2026 audit).
        val unusable = KnowledgeCatalog.parse(Json.encodeToString(KnowledgeCatalog(1, listOf(pack), release().copy(versionName = "1.6.0-rc1"))))
        assertNull(unusable.app)
        assertEquals(listOf(pack), unusable.packs)
    }

    @Test fun theListedAppIsAPublishedReleaseOfThisApp() {
        // Written after publishing: the version this build or an earlier one has, at its own tag. CI's link check
        // then proves the asset exists, so main never lists an update before its release is out.
        val listed = KnowledgeCatalog.parse(File("src/main/assets/knowledge/catalog-2.json").readText()).app ?: return
        assertTrue(listed.versionCode <= xyz.fieldatlas.BuildConfig.VERSION_CODE)
        assertEquals("https://github.com/0x94t3z/fieldatlas/releases/download/v${listed.versionName}/fieldatlas.apk", listed.url)
    }

    @Test fun appListingsOnlyComeFromTheProjectsGithubReleases() {
        release().validate()
        listOf(
            release(url = "https://example.org/0x94t3z/fieldatlas/releases/download/v1.4.12/fieldatlas.apk"),
            release(url = "https://github.com/someone/fieldatlas/releases/download/v1.4.12/fieldatlas.apk"),
            release(url = "http://github.com/0x94t3z/fieldatlas/releases/download/v1.4.12/fieldatlas.apk"),
            release(url = "https://github.com/0x94t3z/fieldatlas/releases/download/v1.4.12/fieldatlas.zip"),
            release(url = "https://github.com:8443/0x94t3z/fieldatlas/releases/download/v1.4.12/fieldatlas.apk"),
            release(checksum = "A".repeat(64)),
            release(bytes = 0),
            release(code = 0),
            release().copy(versionName = "1.4.12-beta"),
        ).forEach { bad ->
            assertThrows(bad.toString(), IllegalArgumentException::class.java) { bad.validate() }
            // A catalog with such a listing keeps its collections and drops the listing (since 1.5.0's audit, 5 Dec 2026).
            assertNull(bad.toString(), KnowledgeCatalog.parse(Json.encodeToString(KnowledgeCatalog(1, listOf(pack), bad))).app)
        }
    }

    @Test fun aStaleCatalogNeverTakesBackAListedUpdate() = runBlocking {
        val cache = File(temp.root, "catalog.json")
        val newer = release(34)
        var served = KnowledgeCatalog(1, listOf(pack), newer)
        val repo = KnowledgeCatalogRepository(KnowledgeCatalog(1, listOf(pack), release(33)), cache,
            { Json.encodeToString(served).encodeToByteArray() })
        assertEquals(release(33), repo.state.value.app)
        repo.refresh()
        assertEquals(newer, repo.state.value.app)
        served = KnowledgeCatalog(1, listOf(pack), release(33))
        repo.refresh()
        assertEquals(newer, repo.state.value.app)
        // Saved with the collections, so a restart still knows it without a connection.
        assertEquals(newer, KnowledgeCatalogRepository(KnowledgeCatalog(1, listOf(pack)), cache,
            { error("must not fetch") }).state.value.app)
    }

    @Test fun downloadsVerifiesAndKeepsOnlyTheWantedUpdate() = runBlocking {
        val folder = File(temp.root, "app-update").apply { mkdirs() }
        File(folder, "fieldatlas-30.apk").writeBytes(apk)
        var requests = 0
        val download = AppUpdateDownload(folder, 32, CoroutineScope(SupervisorJob() + Dispatchers.IO), { Long.MAX_VALUE },
            VerifiedResumableDownload { _, _ -> requests++; Ok(apk) })
        download.start(release())
        val ready = withTimeout(5_000) { download.state.first { it is AppUpdateState.Ready || it is AppUpdateState.Failed } }
        assertTrue(ready.toString(), ready is AppUpdateState.Ready)
        assertArrayEquals(apk, (ready as AppUpdateState.Ready).file.readBytes())
        assertEquals(listOf("fieldatlas-33.apk"), folder.list()!!.sorted())
        // Starting again for a finished file does not download it twice.
        download.start(release())
        assertEquals(1, requests)
        // Once that version is installed, the next tidy removes its file.
        val after = AppUpdateDownload(folder, 33, CoroutineScope(SupervisorJob() + Dispatchers.IO))
        after.tidy(release())
        assertEquals(emptyList<String>(), folder.list()!!.toList())
        assertEquals(AppUpdateState.Idle, after.state.value)
    }

    @Test fun aRestartOffersAFinishedDownloadForInstall() {
        val folder = File(temp.root, "app-update").apply { mkdirs() }
        File(folder, "fieldatlas-33.apk").writeBytes(apk)
        val download = AppUpdateDownload(folder, 32, CoroutineScope(SupervisorJob() + Dispatchers.IO))
        download.tidy(release())
        assertEquals(AppUpdateState.Ready(release(), File(folder, "fieldatlas-33.apk")), download.state.value)
    }

    @Test fun aWrongFileIsDeletedAndSaysSo() = runBlocking {
        val folder = File(temp.root, "app-update")
        val tampered = apk.copyOf().also { it[10] = (it[10] + 1).toByte() }
        val download = AppUpdateDownload(folder, 32, CoroutineScope(SupervisorJob() + Dispatchers.IO), { Long.MAX_VALUE },
            VerifiedResumableDownload { _, _ -> Ok(tampered) })
        download.start(release())
        val failed = withTimeout(5_000) { download.state.first { it is AppUpdateState.Failed || it is AppUpdateState.Ready } }
        assertEquals("The download didn't match the published update and was deleted. Try again.",
            (failed as AppUpdateState.Failed).message)
        assertEquals(0L, download.savedBytes(release()))
    }

    @Test fun noRoomStopsBeforeDownloading() = runBlocking {
        val download = AppUpdateDownload(File(temp.root, "app-update"), 32, CoroutineScope(SupervisorJob() + Dispatchers.IO),
            { 100_000_000L }, VerifiedResumableDownload { _, _ -> error("must not download") })
        download.start(release())
        val failed = withTimeout(5_000) { download.state.first { it is AppUpdateState.Failed } }
        assertEquals(AppUpdateDownload.NO_SPACE, (failed as AppUpdateState.Failed).message)
    }

    @Test fun pausingKeepsTheSavedBytesAndResumingFinishes() = runBlocking {
        val folder = File(temp.root, "app-update")
        val gate = kotlinx.coroutines.CompletableDeferred<Unit>()
        var calls = 0
        val download = AppUpdateDownload(folder, 32, CoroutineScope(SupervisorJob() + Dispatchers.IO), { Long.MAX_VALUE },
            VerifiedResumableDownload { _, offset ->
                calls++
                if (calls == 1) object : HttpURLConnection(URL("https://example.test/fieldatlas.apk")) {
                    override fun connect() = Unit
                    override fun disconnect() = Unit
                    override fun usingProxy() = false
                    override fun getResponseCode() = 200
                    override fun getContentLengthLong() = apk.size.toLong()
                    override fun getHeaderField(name: String?): String? = null
                    // Half the file, then a stall until paused.
                    override fun getInputStream() = object : java.io.InputStream() {
                        var at = 0
                        override fun read(): Int = error("unused")
                        override fun read(b: ByteArray, off: Int, len: Int): Int {
                            if (at >= apk.size / 2) { runBlocking { gate.await() }; return -1 }
                            val n = minOf(len, apk.size / 2 - at); System.arraycopy(apk, at, b, off, n); at += n; return n
                        }
                    }
                } else Ranged(apk, offset)
            })
        download.start(release())
        withTimeout(5_000) { while (download.savedBytes(release()) < apk.size / 2) kotlinx.coroutines.delay(10) }
        download.cancel()
        gate.complete(Unit)
        assertEquals(AppUpdateState.Idle, download.state.value)
        download.start(release())
        val ready = withTimeout(5_000) { download.state.first { it is AppUpdateState.Ready || it is AppUpdateState.Failed } }
        assertTrue(ready.toString(), ready is AppUpdateState.Ready)
        assertArrayEquals(apk, (ready as AppUpdateState.Ready).file.readBytes())
    }

    @Test fun anInstalledVersionIsNeverDownloaded() {
        val download = AppUpdateDownload(File(temp.root, "app-update"), 33, CoroutineScope(SupervisorJob() + Dispatchers.IO))
        assertThrows(IllegalArgumentException::class.java) { download.start(release(33)) }
    }

    @Test fun theCardAndTheCheckSayWhatIsKnown() {
        val big = release(bytes = 104_000_000)
        fun card(state: AppUpdateState, saved: Long = 0) =
            xyz.fieldatlas.ui.more.appUpdateCardText(big, state, saved).let { it.detail + " | " + it.action }
        assertEquals("104 MB · your things stay | Update", card(AppUpdateState.Idle))
        assertEquals("42 MB of 104 MB saved | Resume", card(AppUpdateState.Idle, 42_000_000))
        assertEquals("52 MB of 104 MB | Pause", card(AppUpdateState.Downloading(big, 52_000_000)))
        assertEquals("Downloaded and checked | Install", card(AppUpdateState.Ready(big, File("x"))))
        assertEquals("Stopped | Try again", card(AppUpdateState.Failed(big, "Stopped")))
        val catalog = CatalogState(listOf(pack))
        fun check(c: CatalogState, r: AppRelease?) = xyz.fieldatlas.ui.more.appUpdateCheckText("1.4.11", c, r)
        assertEquals("Checks only when you tap, over the internet.", check(catalog, null))
        assertEquals("Checking…", check(catalog.copy(refreshing = true), null))
        assertEquals("Couldn't check. Try again when you're online.", check(catalog.copy(error = "x"), null))
        assertEquals("1.4.11 is the latest version.", check(catalog.copy(lastCheckedMillis = 1), null))
        assertEquals("1.4.12 is out. Update it from More.", check(catalog.copy(lastCheckedMillis = 1), big))
    }

    @Test fun thePopUpShowsOncePerVersionAndOnlyAfterACheck() {
        var saved = 0
        val updates = xyz.fieldatlas.ui.more.AppUpdates(kotlinx.coroutines.flow.MutableStateFlow(CatalogState(listOf(pack))),
            AppUpdateDownload(File(temp.root, "u"), 32, CoroutineScope(SupervisorJob())), "1.4.11", 32, true,
            CoroutineScope(SupervisorJob()), {}, { _ -> AppUpdateInstall.Step.Opened }, 0, { saved = it })
        val known = CatalogState(listOf(pack), app = release(33))
        // Known from the saved catalog at start, but no check yet this session: no pop-up.
        assertNull(updates.shouldPrompt(known, updates.promptedVersion.value))
        val checked = known.copy(lastCheckedMillis = 1)
        assertEquals(release(33), updates.shouldPrompt(checked, updates.promptedVersion.value))
        updates.markPrompted(release(33))
        assertEquals(33, saved)
        assertNull(updates.shouldPrompt(checked, updates.promptedVersion.value))
        // A newer version asks again; an installed one never does.
        assertEquals(release(34), updates.shouldPrompt(checked.copy(app = release(34)), updates.promptedVersion.value))
        assertNull(updates.shouldPrompt(checked.copy(app = release(32)), 0))
        val debug = xyz.fieldatlas.ui.more.AppUpdates(kotlinx.coroutines.flow.MutableStateFlow(checked),
            AppUpdateDownload(File(temp.root, "d"), 32, CoroutineScope(SupervisorJob())), "1.4.11", 32, false,
            CoroutineScope(SupervisorJob()), {}, { _ -> AppUpdateInstall.Step.Opened })
        assertNull(debug.shouldPrompt(checked, 0))
    }

    private class Ranged(private val bytes: ByteArray, private val from: Long) :
        HttpURLConnection(URL("https://example.test/fieldatlas.apk")) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode() = if (from > 0) 206 else 200
        override fun getContentLengthLong() = bytes.size - from
        override fun getInputStream() = ByteArrayInputStream(bytes, from.toInt(), (bytes.size - from).toInt())
        override fun getHeaderField(name: String?): String? =
            if (name == "Content-Range" && from > 0) "bytes $from-${bytes.size - 1}/${bytes.size}" else null
    }

    private class Ok(private val bytes: ByteArray) : HttpURLConnection(URL("https://example.test/fieldatlas.apk")) {
        override fun connect() = Unit
        override fun disconnect() = Unit
        override fun usingProxy() = false
        override fun getResponseCode() = 200
        override fun getContentLengthLong() = bytes.size.toLong()
        override fun getInputStream() = ByteArrayInputStream(bytes)
        override fun getHeaderField(name: String?): String? = null
    }
}
