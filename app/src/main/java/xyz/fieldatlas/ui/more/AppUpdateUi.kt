package xyz.fieldatlas.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import xyz.fieldatlas.assets.AppRelease
import xyz.fieldatlas.assets.AppUpdateDownload
import xyz.fieldatlas.assets.AppUpdateInstall
import xyz.fieldatlas.assets.AppUpdateState
import xyz.fieldatlas.assets.CatalogState
import xyz.fieldatlas.ui.presentation.formatAssetBytes
import xyz.fieldatlas.ui.theme.FieldAtlasButtonShape
import xyz.fieldatlas.ui.theme.FieldAtlasIcons
import xyz.fieldatlas.ui.theme.FieldAtlasProgressBar

/**
 * What the app needs for updates. Checking is the catalog refresh Library already does, run only when the person
 * taps; nothing contacts a server on its own.
 */
class AppUpdates(
    val catalog: StateFlow<CatalogState>,
    val download: AppUpdateDownload,
    val installedVersionName: String,
    private val installedVersionCode: Int,
    /** False for builds that are not the published app (debug), which no listed APK can update. */
    private val offersUpdates: Boolean,
    private val scope: CoroutineScope,
    private val refresh: suspend () -> Unit,
    private val install: suspend (android.content.Context) -> AppUpdateInstall.Step,
    promptedVersion: Int = 0,
    private val savePrompted: (Int) -> Unit = {},
) {
    private val prompted = MutableStateFlow(promptedVersion)
    /** The newest version the pop-up has already been shown for. */
    val promptedVersion: StateFlow<Int> = prompted.asStateFlow()

    fun offered(release: AppRelease?): AppRelease? = release?.takeIf { offersUpdates && it.versionCode > installedVersionCode }
    fun check() { scope.launch { refresh() } }
    /** [screen] is the visible Activity, so Android's installer opens on top of the app. */
    suspend fun installReady(screen: android.content.Context): AppUpdateInstall.Step = install(screen)

    /** Once per version, and only after a check this session found it: never on a plain app start. */
    fun shouldPrompt(catalog: CatalogState, prompted: Int): AppRelease? =
        offered(catalog.app)?.takeIf { catalog.lastCheckedMillis != null && it.versionCode > prompted }

    fun markPrompted(release: AppRelease) {
        if (release.versionCode <= prompted.value) return
        prompted.value = release.versionCode
        savePrompted(release.versionCode)
    }
}

val LocalAppUpdates = compositionLocalOf<AppUpdates?> { null }

internal data class AppUpdateCardText(val detail: String, val action: String)

internal fun appUpdateCardText(release: AppRelease, state: AppUpdateState, savedBytes: Long): AppUpdateCardText {
    val size = formatAssetBytes(release.bytes)
    return when (state) {
        is AppUpdateState.Downloading -> AppUpdateCardText("${formatAssetBytes(state.bytes)} of $size", "Pause")
        is AppUpdateState.Ready -> AppUpdateCardText("Downloaded and checked", "Install")
        is AppUpdateState.Failed -> AppUpdateCardText(state.message, "Try again")
        AppUpdateState.Idle -> if (savedBytes > 0) AppUpdateCardText("${formatAssetBytes(savedBytes)} of $size saved", "Resume")
            else AppUpdateCardText("$size · your things stay", "Update")
    }
}

/** What the App & device sheet says next to its check button. */
internal fun appUpdateCheckText(installed: String, catalog: CatalogState, release: AppRelease?): String = when {
    catalog.refreshing -> "Checking…"
    release != null -> "${release.versionName} is out. Update it from More."
    catalog.error != null -> "Couldn't check. Try again when you're online."
    catalog.lastCheckedMillis != null -> "$installed is the latest version."
    else -> "Checks only when you tap, over the internet."
}

/** Shown once when a check finds a new version. Update starts the download and opens More, where it shows. */
@Composable
fun AppUpdatePrompt(onOpenMore: () -> Unit) {
    val updates = LocalAppUpdates.current ?: return
    val catalog by updates.catalog.collectAsState()
    val prompted by updates.promptedVersion.collectAsState()
    val release = updates.shouldPrompt(catalog, prompted) ?: return
    androidx.compose.ui.window.Dialog(onDismissRequest = { updates.markPrompted(release) }) {
        Surface(shape = MaterialTheme.shapes.large, color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp) {
            Column(Modifier.padding(start = 22.dp, end = 22.dp, top = 26.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Surface(Modifier.size(52.dp), shape = FieldAtlasButtonShape, color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer) {
                    Icon(FieldAtlasIcons.Download, null, Modifier.padding(13.dp))
                }
                Text("Field Atlas ${release.versionName} is out", style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
                Text("${formatAssetBytes(release.bytes)}. Your models, collections and history stay.",
                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center)
                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(onClick = { updates.markPrompted(release) }, shape = FieldAtlasButtonShape,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Later") }
                    Button(onClick = {
                        updates.markPrompted(release)
                        runCatching { updates.download.start(release) }
                        onOpenMore()
                    }, shape = FieldAtlasButtonShape, modifier = Modifier.weight(1f).heightIn(min = 48.dp)) { Text("Update") }
                }
            }
        }
    }
}

/** The top of More while an update waits: one card, one button, progress in place. */
@Composable
internal fun AppUpdateCard(updates: AppUpdates, release: AppRelease) {
    val state by updates.download.state.collectAsState()
    val scope = rememberCoroutineScope()
    val screen = androidx.compose.ui.platform.LocalContext.current
    var notice by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf(false) }
    val text = appUpdateCardText(release, state, updates.download.savedBytes(release))
    val colors = MaterialTheme.colorScheme
    Surface(color = colors.primaryContainer, contentColor = colors.onPrimaryContainer, shape = MaterialTheme.shapes.large) {
        Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(FieldAtlasIcons.Download, null, Modifier.size(24.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Field Atlas ${release.versionName}", style = MaterialTheme.typography.titleSmall)
                    Text(text.detail, style = MaterialTheme.typography.bodySmall,
                        color = if (state is AppUpdateState.Failed) colors.error else colors.onPrimaryContainer.copy(alpha = 0.78f))
                }
                val onClick: () -> Unit = {
                    notice = null
                    when (state) {
                        is AppUpdateState.Downloading -> updates.download.cancel()
                        is AppUpdateState.Ready -> if (!installing) {
                            installing = true
                            scope.launch {
                                notice = when (val step = updates.installReady(screen)) {
                                    AppUpdateInstall.Step.Opened -> null
                                    AppUpdateInstall.Step.NeedsPermission -> "Allow Field Atlas to install apps, then tap Install again."
                                    is AppUpdateInstall.Step.Refused -> step.message
                                }
                                installing = false
                            }
                        }
                        else -> runCatching { updates.download.start(release) }
                    }
                }
                if (state is AppUpdateState.Downloading) OutlinedButton(onClick, shape = FieldAtlasButtonShape,
                    modifier = Modifier.heightIn(min = 40.dp)) { Text(text.action) }
                else Button(onClick, enabled = !installing, shape = FieldAtlasButtonShape,
                    modifier = Modifier.heightIn(min = 40.dp)) { Text(if (installing) "Checking…" else text.action) }
            }
            (state as? AppUpdateState.Downloading)?.let { current ->
                FieldAtlasProgressBar(progress = { (current.bytes.toFloat() / release.bytes).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().padding(end = 4.dp).height(6.dp))
            }
            notice?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
        }
    }
}

/** App & device's one update control: a status line and a check button. */
@Composable
internal fun AppUpdateCheck() {
    val updates = LocalAppUpdates.current ?: return
    val catalog by updates.catalog.collectAsState()
    val release = updates.offered(catalog.app)
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(appUpdateCheckText(updates.installedVersionName, catalog, release), Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextButton(onClick = updates::check, enabled = !catalog.refreshing, shape = FieldAtlasButtonShape,
            modifier = Modifier.heightIn(min = 48.dp)) { Text("Check for updates") }
    }
}
