package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.InstallMobile
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.ValidatedReleaseUpdate
import com.example.ui.theme.tr
import java.io.File
import java.util.Locale

@Composable
fun InAppUpdateDialog(
    state: AppUpdateUiState,
    onDownloadUpdate: (ValidatedReleaseUpdate) -> Unit,
    onInstallVerifiedApk: (File) -> Unit,
    onOpenUnknownSourcesSettings: () -> Unit,
    onCancelDownload: () -> Unit,
    onDismissLater: () -> Unit
) {
    val activeRelease = when (state) {
        is AppUpdateUiState.UpdateAvailable -> state.release
        is AppUpdateUiState.Downloading -> state.release
        is AppUpdateUiState.Verifying -> state.release
        is AppUpdateUiState.PermissionRequired -> state.release
        is AppUpdateUiState.ReadyToInstall -> state.release
        is AppUpdateUiState.Error -> state.release
        else -> null
    } ?: return

    val isDownloadingOrVerifying = state is AppUpdateUiState.Downloading || state is AppUpdateUiState.Verifying

    AlertDialog(
        onDismissRequest = {
            if (!isDownloadingOrVerifying) {
                onDismissLater()
            }
        },
        modifier = Modifier.testTag("app_update_dialog"),
        icon = {
            Icon(
                imageVector = when (state) {
                    is AppUpdateUiState.Error -> Icons.Rounded.ErrorOutline
                    is AppUpdateUiState.ReadyToInstall -> Icons.Rounded.InstallMobile
                    is AppUpdateUiState.PermissionRequired -> Icons.Rounded.Security
                    is AppUpdateUiState.Verifying -> Icons.Rounded.Verified
                    else -> Icons.Rounded.SystemUpdate
                },
                contentDescription = tr("নতুন আপডেট", "New Update Available"),
                tint = if (state is AppUpdateUiState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        },
        title = {
            Text(
                text = tr("নতুন আপডেট পাওয়া গেছে", "New Update Available"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = tr("নতুন ভার্সন: v${activeRelease.versionName}", "Latest version: v${activeRelease.versionName}"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("update_dialog_version_name")
                            )
                            Text(
                                text = "Build ${activeRelease.versionCode} • ${activeRelease.apkAssetName}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        if (activeRelease.expectedSizeBytes > 0L) {
                            Text(
                                text = formatMegabytes(activeRelease.expectedSizeBytes),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (activeRelease.releaseNotes.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 56.dp, max = 180.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Text(
                                text = tr("পরিবর্তনসমূহ (Release Notes)", "Release Notes"),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = activeRelease.releaseNotes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier
                                    .padding(top = 4.dp)
                                    .testTag("update_dialog_release_notes")
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = state is AppUpdateUiState.Downloading) {
                    val dl = state as? AppUpdateUiState.Downloading
                    if (dl != null) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_dialog_download_progress"),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (dl.totalBytes > 0L) {
                                LinearProgressIndicator(
                                    progress = { (dl.percent / 100f).coerceIn(0f, 1f) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            } else {
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = tr("APK ডাউনলোড হচ্ছে...", "Downloading APK..."),
                                    style = MaterialTheme.typography.labelMedium
                                )
                                val metricsText = if (dl.totalBytes > 0L) {
                                    "${dl.percent}% (${formatMegabytes(dl.downloadedBytes)} / ${formatMegabytes(dl.totalBytes)})"
                                } else {
                                    formatMegabytes(dl.downloadedBytes)
                                }
                                Text(
                                    text = metricsText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = state is AppUpdateUiState.Verifying) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        Text(
                            text = tr("SHA-256 চেকসাম যাচাই করা হচ্ছে...", "Verifying SHA-256 integrity..."),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                AnimatedVisibility(visible = state is AppUpdateUiState.PermissionRequired) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "আপডেট APK ইনস্টল করতে Android সেটিংস থেকে NetViva Pro-এর জন্য 'Install unknown apps' অনুমতি চালু করুন এবং ফিরে আসুন। আপনার কোনো ডেটা মুছবে না।",
                                "To install this verified update, enable 'Install unknown apps' for NetViva Pro in Android Settings, then return here. Your app data will not be deleted."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("update_dialog_permission_notice")
                        )
                    }
                }

                AnimatedVisibility(visible = state is AppUpdateUiState.ReadyToInstall) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = tr(
                                "APK সফলভাবে যাচাই হয়েছে। ইনস্টলার খুলতে 'Install Update' ট্যাপ করুন।",
                                "APK verified via SHA-256. Tap Install Update to continue."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = state is AppUpdateUiState.Error) {
                    val err = state as? AppUpdateUiState.Error
                    if (err != null) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("update_dialog_error")
                        ) {
                            Text(
                                text = err.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            when (state) {
                is AppUpdateUiState.UpdateAvailable -> {
                    Button(
                        onClick = { onDownloadUpdate(state.release) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_download_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("ডাউনলোড আপডেট", "Download Update"))
                    }
                }

                is AppUpdateUiState.Downloading,
                is AppUpdateUiState.Verifying -> {
                    Button(
                        onClick = {},
                        enabled = false,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Text(tr("অপেক্ষা করুন...", "Downloading..."))
                    }
                }

                is AppUpdateUiState.PermissionRequired -> {
                    Button(
                        onClick = onOpenUnknownSourcesSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_allow_install_button")
                    ) {
                        Text(tr("অনুমতি দিন (Settings)", "Allow Install Permission"))
                    }
                }

                is AppUpdateUiState.ReadyToInstall -> {
                    Button(
                        onClick = { onInstallVerifiedApk(state.apkFile) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_install_button")
                    ) {
                        Icon(Icons.Rounded.InstallMobile, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("ইনস্টল করুন", "Install Update"))
                    }
                }

                is AppUpdateUiState.Error -> {
                    if (state.canRetryDownload && state.release != null) {
                        Button(
                            onClick = { onDownloadUpdate(state.release) },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("update_dialog_retry_button")
                        ) {
                            Text(tr("আবার চেষ্টা করুন", "Retry"))
                        }
                    } else {
                        Button(
                            onClick = onDismissLater,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Text(tr("ঠিক আছে", "OK"))
                        }
                    }
                }

                else -> Unit
            }
        },
        dismissButton = {
            when (state) {
                is AppUpdateUiState.Downloading,
                is AppUpdateUiState.Verifying -> {
                    TextButton(
                        onClick = onCancelDownload,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_cancel_button")
                    ) {
                        Text(tr("বাতিল", "Cancel"))
                    }
                }

                else -> {
                    TextButton(
                        onClick = onDismissLater,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_later_button")
                    ) {
                        Text(tr("পরে", "Later"))
                    }
                }
            }
        }
    )
}

private fun formatMegabytes(bytes: Long): String {
    if (bytes <= 0L) return "0.0 MB"
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}
