package xyz.fieldatlas.assets

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File
import java.security.MessageDigest

/** Hands a verified update to Android's own installer; the app never installs anything itself. */
object AppUpdateInstall {
    sealed interface Step {
        /** Android's installer is open; it asks the person to confirm. */
        data object Opened : Step
        /** Android's "Install unknown apps" setting for Field Atlas is open; installing waits until it is allowed. */
        data object NeedsPermission : Step
        data class Refused(val message: String) : Step
    }

    /**
     * Why [file] must not be offered to the installer, or null when it may: it has to be this app, the listed
     * version, newer than the installed one, and signed by the key the installed app is signed with. Android checks
     * the signature again; checking first lets the app delete a wrong file and say why.
     */
    fun problem(context: Context, file: File, release: AppRelease): String? {
        val manager = context.packageManager
        val flags = PackageManager.PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong())
        val archive = runCatching { manager.getPackageArchiveInfo(file.absolutePath, flags) }.getOrNull()
            ?: return "The downloaded update can't be read. It was deleted; try again."
        val installed = manager.getPackageInfo(context.packageName, flags)
        if (archive.packageName != context.packageName) return "The download isn't Field Atlas. It was deleted."
        if (archive.longVersionCode != release.versionCode.toLong()) return "The download isn't the listed version. It was deleted."
        if (archive.longVersionCode <= installed.longVersionCode) return "This version is already installed."
        val installedSigners = installed.signingInfo?.apkContentsSigners.orEmpty().map { digest(it.toByteArray()) }.toSet()
        val archiveInfo = archive.signingInfo ?: return "The download isn't signed. It was deleted."
        // A rotated key still lists the old one in its history; either way the installed signer must be there.
        val archiveSigners = (if (archiveInfo.hasMultipleSigners()) archiveInfo.apkContentsSigners
            else archiveInfo.signingCertificateHistory).orEmpty().map { digest(it.toByteArray()) }.toSet()
        if (installedSigners.isEmpty() || !archiveSigners.containsAll(installedSigners)) {
            return "The download isn't signed by Field Atlas. It was deleted."
        }
        return null
    }

    /**
     * [context] should be the visible Activity: the installer then opens in the app's own task. Started as a new task
     * instead, Android can bring back an earlier installer's finished "App installed" screen in place of a new install.
     */
    fun install(context: Context, file: File): Step {
        val ownTask = if (context is android.app.Activity) 0 else Intent.FLAG_ACTIVITY_NEW_TASK
        val manager = context.packageManager
        if (!manager.canRequestPackageInstalls()) {
            return try {
                context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}"))
                    .addFlags(ownTask))
                Step.NeedsPermission
            } catch (_: ActivityNotFoundException) {
                Step.Refused("This phone doesn't let apps install updates. Install the APK from the website instead.")
            }
        }
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.research-files", file)
        return try {
            context.startActivity(Intent(Intent.ACTION_VIEW).setDataAndType(uri, APK_TYPE)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or ownTask))
            Step.Opened
        } catch (_: ActivityNotFoundException) {
            Step.Refused("This phone has no installer for the update. Install the APK from the website instead.")
        }
    }

    private fun digest(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private const val APK_TYPE = "application/vnd.android.package-archive"
}
