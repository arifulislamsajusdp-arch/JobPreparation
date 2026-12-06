package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CloudSync
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.sync.AppReleaseInfo
import com.example.data.sync.UpdateNotificationHelper
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.SyncState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndProfileSheet(
    displayName: String,
    email: String,
    currentThemeMode: ThemeMode,
    currentGithubRepo: String,
    currentGithubUrl: String,
    syncedVersion: Int,
    syncState: SyncState,
    appUpdateInfo: AppReleaseInfo?,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onCheckUpdatesAndSync: (repo: String, rawJsonUrl: String) -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var repoInput by remember(currentGithubRepo) { mutableStateOf(currentGithubRepo) }
    var urlInput by remember(currentGithubUrl) { mutableStateOf(currentGithubUrl) }
    var notifGranted by remember { mutableStateOf(UpdateNotificationHelper.hasNotificationPermission(context)) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted || UpdateNotificationHelper.hasNotificationPermission(context)
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "প্রোফাইল ও GitHub অটো-আপডেট",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(text = displayName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(text = email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        text = "অ্যাপ ভার্সন: v${BuildConfig.VERSION_NAME} • প্রশ্নভাণ্ডার: v$syncedVersion (Offline Ready)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Available GitHub Release Card
            if (appUpdateInfo != null && appUpdateInfo.isNewerThanCurrent) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("sheet_app_update_card")
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SystemUpdate,
                                contentDescription = "নতুন অ্যাপ আপডেট",
                                tint = EmeraldSuccess
                            )
                            Text(
                                text = "নতুন APK আপডেট পাওয়া গেছে (${appUpdateInfo.versionTag})",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }
                        if (appUpdateInfo.releaseNotesBnOrEn.isNotBlank()) {
                            Text(
                                text = appUpdateInfo.releaseNotesBnOrEn.take(220),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Button(
                            onClick = {
                                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(appUpdateInfo.downloadUrl))
                                context.startActivity(intent)
                            },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.AutoMirrored.Rounded.OpenInNew, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("GitHub থেকে নতুন APK ডাউনলোড করুন")
                        }
                    }
                }
            }

            // Theme Mode Switcher
            Text("অ্যাপ থিম নির্বাচন", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentThemeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                    label = { Text("সিস্টেম") }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    label = { Text("লাইট") }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    label = { Text("ডার্ক") }
                )
            }

            HorizontalDivider()

            // System Notification Toggle for Future GitHub Updates
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = "আপডেট নটিফিকেশন",
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = "ফোনে আপডেট নটিফিকেশন",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (notifGranted) {
                                    "চালু আছে — GitHub-এ আপডেট দিলেই নোটিফিকেশন পাবেন।"
                                } else {
                                    "ভবিষ্যতে GitHub-এ নতুন ভার্সন দিলে নোটিফিকেশন পেতে অনুমতি দিন।"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!notifGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        OutlinedButton(
                            onClick = {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("enable_update_notifications_button")
                        ) {
                            Text("চালু করুন")
                        }
                    }
                }
            }

            // GitHub Repository + Raw JSON Config
            Text("GitHub রিপোজিটরি ও অটো-সিঙ্ক", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = "আপনার GitHub রিপোজিটরি (যেমন: username/NetViva-Pro) দিলে নতুন APK রিলিজ এবং নতুন প্রশ্ন — দুইটিরই আপডেট নটিফিকেশন স্বয়ংক্রিয়ভাবে পাবেন।",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = repoInput,
                onValueChange = { repoInput = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text("GitHub Repo (username/repo)") },
                placeholder = { Text("arifulislam/NetViva-Pro") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_repo_input")
            )

            OutlinedTextField(
                value = urlInput,
                onValueChange = { urlInput = it },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                label = { Text("ঐচ্ছিক Raw JSON URL (ফাঁকা রাখলে repo থেকে নেবে)") },
                placeholder = { Text("https://raw.githubusercontent.com/<user>/<repo>/main/docs/questions_sync_template.json") },
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_sync_url_input")
            )

            AnimatedVisibility(visible = syncState is SyncState.Success || syncState is SyncState.Error) {
                val isOk = syncState is SyncState.Success
                val msg = when (syncState) {
                    is SyncState.Success -> syncState.messageBn
                    is SyncState.Error -> syncState.messageBn
                    else -> ""
                }
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isOk) EmeraldSuccess.copy(alpha = 0.16f) else CrimsonError.copy(alpha = 0.16f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isOk) EmeraldSuccess else CrimsonError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            Button(
                onClick = { onCheckUpdatesAndSync(repoInput, urlInput) },
                enabled = syncState !is SyncState.Syncing,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sync_github_now_button")
            ) {
                Icon(Icons.Rounded.CloudSync, contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(if (syncState is SyncState.Syncing) "আপডেট যাচাই হচ্ছে..." else "GitHub আপডেট ও প্রশ্ন যাচাই করুন")
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(12.dp)
            ) {
                Text(
                    text = "GitHub-এ নতুন আপডেট পাঠানোর নিয়ম:\n১) প্রশ্ন আপডেট: docs/questions_sync_template.json ফাইলে version বাড়িয়ে GitHub-এ push করুন।\n২) অ্যাপ APK আপডেট: v1.0.1 ট্যাগ পুশ করুন — GitHub Actions স্বয়ংক্রিয়ভাবে APK বানিয়ে Releases-এ দেবে এবং ব্যবহারকারীর অ্যাপে নোটিফিকেশন যাবে।",
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCodeFamily)
                )
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = onSignOut,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Gmail অ্যাকাউন্ট থেকে লগআউট করুন")
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
