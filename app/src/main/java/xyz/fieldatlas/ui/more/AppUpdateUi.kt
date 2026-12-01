package xyz.fieldatlas.ui.more

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import xyz.fieldatlas.assets.AppRelease
import xyz.fieldatlas.assets.AppUpdateDownload
import xyz.fieldatlas.assets.AppUpdateInstall
import xyz.fieldatlas.assets.AppUpdateState
import xyz.fieldatlas.assets.CatalogState
import xyz.fieldatlas.ui.presentation.formatAssetBytes
import xyz.fieldatlas.ui.theme.FieldAtlasButtonShape
import xyz.fieldatlas.ui.theme.FieldAtlasIcons
import xyz.fieldatlas.ui.theme.FieldAtlasInfoSheet
import xyz.fieldatlas.ui.theme.FieldAtlasPrimaryButton
import xyz.fieldatlas.ui.theme.FieldAtlasProgressBar

/**
 * What the More screen needs for app updates. Checking is the catalog refresh Library already does, run only when
 * the person taps; nothing contacts a server on its own.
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
    private val install: suspend () -> AppUpdateInstall.Step,
) {
    fun offered(release: AppRelease?): AppRelease? = release?.takeIf { offersUpdates && it.versionCode > installedVersionCode }
    fun check() { scope.launch { refresh() } }
    suspend fun installReady(): AppUpdateInstall.Step = install()
}

val LocalAppUpdates = compositionLocalOf<AppUpdates?> { null }

/** The row's words, from what is known; tapping either checks or opens the update sheet. */
internal data class AppUpdateRowText(val title: String, val detail: String)

internal fun appUpdateRowText(installed: String, catalog: CatalogState, release: AppRelease?, state: AppUpdateState): AppUpdateRowText {
    if (release == null) return AppUpdateRowText("App updates", when {
        catalog.refreshing -> "Checking…"
        catalog.error != null -> "Couldn't check. Try again when you're online."
        catalog.lastCheckedMillis != null -> "$installed is the latest version."
        else -> "Version $installed. Tap to check when you're online."
    })
    val size = formatAssetBytes(release.bytes)
    return AppUpdateRowText("Update to ${release.versionName}", when (state) {
        is AppUpdateState.Downloading -> "Downloading… ${formatAssetBytes(state.bytes)} of $size"
        is AppUpdateState.Ready -> "Downloaded. Ready to install."
        is AppUpdateState.Failed -> state.message
        AppUpdateState.Idle -> "You have $installed. $size download."
    })
}

@Composable
internal fun AppUpdateSheet(updates: AppUpdates, release: AppRelease, onDismiss: () -> Unit) {
    val state by updates.download.state.collectAsState()
    val scope = rememberCoroutineScope()
    var notice by remember { mutableStateOf<String?>(null) }
    var installing by remember { mutableStateOf(false) }
    val size = formatAssetBytes(release.bytes)
    FieldAtlasInfoSheet("App update", onDismiss) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text("Field Atlas ${release.versionName}", style = MaterialTheme.typography.titleMedium)
            Text("You have ${updates.installedVersionName}. $size download.", style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        MoreInfoBlock("Checked before it installs", "The file must match the one published with the release, and Android " +
            "installs it only if it is signed like the app on this phone.", FieldAtlasIcons.Lock)
        MoreInfoBlock("Your things stay", "Models, collections, voice and history stay on this phone.", FieldAtlasIcons.Storage)
        when (val current = state) {
            is AppUpdateState.Downloading -> {
                FieldAtlasProgressBar(progress = { (current.bytes.toFloat() / release.bytes).coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp))
                MoreNote("Downloading… ${formatAssetBytes(current.bytes)} of $size")
                OutlinedButton(onClick = updates.download::cancel, shape = FieldAtlasButtonShape,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("Pause") }
            }
            is AppUpdateState.Ready -> {
                FieldAtlasPrimaryButton(if (installing) "Checking the file…" else "Install update", enabled = !installing, onClick = {
                    installing = true
                    scope.launch {
                        notice = when (val step = updates.installReady()) {
                            AppUpdateInstall.Step.Opened -> null
                            AppUpdateInstall.Step.NeedsPermission ->
                                "Allow Field Atlas to install apps, then come back and tap Install update."
                            is AppUpdateInstall.Step.Refused -> step.message
                        }
                        installing = false
                    }
                }, modifier = Modifier.fillMaxWidth(), leadingIcon = FieldAtlasIcons.Download)
            }
            is AppUpdateState.Failed, AppUpdateState.Idle -> {
                (current as? AppUpdateState.Failed)?.let {
                    Text(it.message, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                val saved = updates.download.savedBytes(release)
                FieldAtlasPrimaryButton(when {
                    saved > 0 -> "Resume download (${formatAssetBytes(saved)} of $size)"
                    current is AppUpdateState.Failed -> "Try again"
                    else -> "Download update"
                }, onClick = { notice = null; updates.download.start(release) }, modifier = Modifier.fillMaxWidth(),
                    leadingIcon = FieldAtlasIcons.Download)
            }
        }
        // The step's own instruction replaces the general one, so the sheet never says the same thing twice.
        MoreNote(notice ?: "The first time, Android asks you to allow installs from Field Atlas.")
    }
}
