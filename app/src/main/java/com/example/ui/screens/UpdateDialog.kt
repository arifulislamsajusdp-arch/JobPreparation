package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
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
    val isMandatoryUpdate = state is AppUpdateUiState.UpdateAvailable || state is AppUpdateUiState.ReadyToInstall || state is AppUpdateUiState.PermissionRequired

    AlertDialog(
        onDismissRequest = {
            if (!isDownloadingOrVerifying && !isMandatoryUpdate) {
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
                contentDescription = tr("আপডেট", "Update"),
                tint = if (state is AppUpdateUiState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                }
            )
        },
        text = when (state) {
            is AppUpdateUiState.Downloading -> {
                {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_dialog_download_progress"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (state.totalBytes > 0L) {
                            LinearProgressIndicator(
                                progress = { (state.percent / 100f).coerceIn(0f, 1f) },
                                modifier = Modifier.fillMaxWidth()
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                        }
                    }
                }
            }

            is AppUpdateUiState.Verifying -> {
                {
                    LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                }
            }

            is AppUpdateUiState.Error -> {
                {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("update_dialog_error")
                    ) {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            else -> null
        },
        confirmButton = {
            when (state) {
                is AppUpdateUiState.UpdateAvailable -> {
                    Button(
                        onClick = { onDownloadUpdate(activeRelease) },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_download_button")
                    ) {
                        Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(tr("আপডেট", "Update"))
                    }
                }

                is AppUpdateUiState.Downloading,
                is AppUpdateUiState.Verifying -> Unit

                is AppUpdateUiState.PermissionRequired -> {
                    Button(
                        onClick = onOpenUnknownSourcesSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("update_dialog_allow_install_button")
                    ) {
                        Text(tr("অনুমতি দিন", "Allow Install"))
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
                        Text(tr("ইনস্টল", "Install"))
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
