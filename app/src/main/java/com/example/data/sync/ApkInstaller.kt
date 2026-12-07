package com.example.data.sync

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.content.FileProvider
import java.io.File

/**
 * Coordinates Android package installer launch via FileProvider and unknown-app permission checks.
 * Never attempts silent installation or deletes user application data.
 */
object ApkInstaller {
    const val APK_MIME_TYPE = "application/vnd.android.package-archive"

    fun fileProviderAuthority(context: Context): String =
        fileProviderAuthority(context.packageName)

    fun fileProviderAuthority(packageName: String): String =
        "$packageName.fileprovider"

    fun canRequestPackageInstalls(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.packageManager.canRequestPackageInstalls()
        } else {
            true
        }
    }

    fun requiresUnknownAppSourcesPermission(sdkInt: Int = Build.VERSION.SDK_INT): Boolean =
        sdkInt >= Build.VERSION_CODES.O

    fun buildUnknownAppSourcesUriString(packageName: String): String =
        "package:$packageName"

    fun buildUnknownAppSourcesIntent(context: Context): Intent {
        return if (requiresUnknownAppSourcesPermission()) {
            Intent(
                Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                Uri.parse(buildUnknownAppSourcesUriString(context.packageName))
            )
        } else {
            Intent(Settings.ACTION_SECURITY_SETTINGS)
        }
    }

    fun createApkContentUri(context: Context, apkFile: File): Uri {
        return FileProvider.getUriForFile(
            context,
            fileProviderAuthority(context),
            apkFile
        )
    }

    fun buildInstallIntent(context: Context, apkFile: File): Intent {
        val contentUri = createApkContentUri(context, apkFile)
        return Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(contentUri, APK_MIME_TYPE)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    }
}
