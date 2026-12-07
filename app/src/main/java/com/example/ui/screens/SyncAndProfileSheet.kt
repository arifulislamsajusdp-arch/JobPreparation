package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material3.AlertDialog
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
import androidx.compose.material3.TextButton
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
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.GitHubSyncService
import com.example.data.sync.UpdateNotificationHelper
import com.example.data.sync.ValidatedReleaseUpdate
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.CrimsonError
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.MonoCodeFamily
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.tr
import com.example.ui.viewmodel.SyncState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SyncAndProfileSheet(
    displayName: String,
    email: String,
    currentThemeMode: ThemeMode,
    currentLanguage: AppLanguage,
    currentGithubRepo: String,
    currentGithubUrl: String,
    syncedVersion: Int,
    syncState: SyncState,
    appUpdateUiState: AppUpdateUiState = AppUpdateUiState.Hidden,
    latestAvailableRelease: ValidatedReleaseUpdate? = null,
    onDismiss: () -> Unit,
    onSelectTheme: (ThemeMode) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onCheckUpdatesAndSync: (repo: String, rawJsonUrl: String) -> Unit,
    onCheckAppUpdates: (repo: String) -> Unit = {},
    onOpenApkUpdateDialog: (ValidatedReleaseUpdate) -> Unit = {},
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    val lang = LocalAppLanguage.current
    val syncHelper = remember { GitHubSyncService() }
    var repoInput by remember(currentGithubRepo) { mutableStateOf(currentGithubRepo) }
    var urlInput by remember(currentGithubUrl) { mutableStateOf(currentGithubUrl) }
    var inviteEmailsInput by remember { mutableStateOf("") }
    var shareFeedbackBn by remember { mutableStateOf<String?>(null) }
    var notifGranted by remember { mutableStateOf(UpdateNotificationHelper.hasNotificationPermission(context)) }
    var showLogoutConfirmDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifGranted = granted || UpdateNotificationHelper.hasNotificationPermission(context)
    }

    if (showLogoutConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirmDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Logout,
                    contentDescription = null,
                    tint = CrimsonError
                )
            },
            title = {
                Text(tr("লগআউট নিশ্চিত করুন", "Confirm Sign Out"))
            },
            text = {
                Text(
                    tr(
                        "আপনি কি নিশ্চিতভাবে আপনার Gmail অ্যাকাউন্ট থেকে লগআউট করতে চান? কনফার্ম না করা পর্যন্ত আপনি অ্যাপে লগইন থাকবেন।",
                        "Are you sure you want to sign out of your Gmail account? You will stay signed in until you confirm."
                    )
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showLogoutConfirmDialog = false
                        onSignOut()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = CrimsonError),
                    modifier = Modifier.testTag("confirm_logout_button")
                ) {
                    Text(tr("হ্যাঁ, লগআউট করুন", "Yes, Sign Out"), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { showLogoutConfirmDialog = false },
                    modifier = Modifier.testTag("cancel_logout_button")
                ) {
                    Text(tr("বাতিল করুন", "Cancel"))
                }
            },
            modifier = Modifier.testTag("logout_confirm_dialog")
        )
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
                text = tr("প্রোফাইল ও GitHub অটো-আপডেট", "Profile & GitHub Auto-Update"),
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
                        text = tr(
                            "অ্যাপ ভার্সন: v${BuildConfig.VERSION_NAME} • প্রশ্নভাণ্ডার: v$syncedVersion (Offline Ready)",
                            "App Version: v${BuildConfig.VERSION_NAME} • Question Bank: v$syncedVersion (Offline Ready)"
                        ),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }

            // Available Verified GitHub APK Release Card
            if (latestAvailableRelease != null) {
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
                                contentDescription = tr("নতুন অ্যাপ আপডেট", "New App Update"),
                                tint = EmeraldSuccess
                            )
                            Text(
                                text = tr(
                                    "নতুন APK আপডেট পাওয়া গেছে (v${latestAvailableRelease.versionName})",
                                    "New APK Update Available (v${latestAvailableRelease.versionName})"
                                ),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldSuccess
                            )
                        }
                        if (latestAvailableRelease.releaseNotes.isNotBlank()) {
                            Text(
                                text = latestAvailableRelease.releaseNotes.take(220),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Button(
                            onClick = { onOpenApkUpdateDialog(latestAvailableRelease) },
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sheet_open_apk_update_button")
                        ) {
                            Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(tr("ইন-অ্যাপ APK ডাউনলোড ও আপডেট করুন", "Download & Install Update"))
                        }
                    }
                }
            }

            // Dedicated Manual App Update Check Button + Manual-only Status Feedback
            val isCheckingApk = appUpdateUiState is AppUpdateUiState.Checking
            OutlinedButton(
                onClick = { onCheckAppUpdates(repoInput) },
                enabled = !isCheckingApk,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("check_apk_updates_button")
            ) {
                Icon(Icons.Rounded.SystemUpdate, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    if (isCheckingApk) {
                        tr("APK আপডেট যাচাই হচ্ছে...", "Checking for Updates...")
                    } else {
                        tr("অ্যাপ আপডেট যাচাই করুন (Check for Updates)", "Check for Updates")
                    }
                )
            }

            if (appUpdateUiState is AppUpdateUiState.UpToDate) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_update_up_to_date_banner")
                ) {
                    Text(
                        text = tr(
                            "আপনি সর্বশেষ ভার্সনেই আছেন (v${appUpdateUiState.installedVersionName}, Build ${appUpdateUiState.installedVersionCode})।",
                            "You are already on the latest version (v${appUpdateUiState.installedVersionName}, Build ${appUpdateUiState.installedVersionCode})."
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = EmeraldSuccess,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else if (appUpdateUiState is AppUpdateUiState.Error && appUpdateUiState.isManual && appUpdateUiState.release == null) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = CrimsonError.copy(alpha = 0.14f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("manual_update_error_banner")
                ) {
                    Text(
                        text = appUpdateUiState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = CrimsonError,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Language Switcher (Bangla / English)
            Text(tr("অ্যাপ ভাষা / App Language", "App Language / অ্যাপ ভাষা"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentLanguage == AppLanguage.BN,
                    onClick = { onSelectLanguage(AppLanguage.BN) },
                    label = { Text("বাংলা (Bangla)") },
                    modifier = Modifier.testTag("lang_chip_bn")
                )
                FilterChip(
                    selected = currentLanguage == AppLanguage.EN,
                    onClick = { onSelectLanguage(AppLanguage.EN) },
                    label = { Text("English") },
                    modifier = Modifier.testTag("lang_chip_en")
                )
            }

            // Theme Mode Switcher
            Text(tr("অ্যাপ থিম নির্বাচন", "App Theme"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = currentThemeMode == ThemeMode.SYSTEM,
                    onClick = { onSelectTheme(ThemeMode.SYSTEM) },
                    label = { Text(tr("সিস্টেম", "System")) }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.LIGHT,
                    onClick = { onSelectTheme(ThemeMode.LIGHT) },
                    label = { Text(tr("লাইট", "Light")) }
                )
                FilterChip(
                    selected = currentThemeMode == ThemeMode.DARK,
                    onClick = { onSelectTheme(ThemeMode.DARK) },
                    label = { Text(tr("ডার্ক", "Dark")) }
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
                            contentDescription = tr("আপডেট নটিফিকেশন", "Update Notifications"),
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Column {
                            Text(
                                text = tr("ফোনে আপডেট নটিফিকেশন", "Phone Update Notifications"),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = if (notifGranted) {
                                    tr(
                                        "চালু আছে — GitHub-এ আপডেট দিলেই নোটিফিকেশন পাবেন।",
                                        "Enabled — you'll get notified on every GitHub update."
                                    )
                                } else {
                                    tr(
                                        "ভবিষ্যতে GitHub-এ নতুন ভার্সন দিলে নোটিফিকেশন পেতে অনুমতি দিন।",
                                        "Allow notifications to be alerted whenever a new GitHub update is pushed."
                                    )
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
                            Text(tr("চালু করুন", "Enable"))
                        }
                    }
                }
            }

            // GitHub Repository + Raw JSON Config
            Text(tr("GitHub রিপোজিটরি ও অটো-সিঙ্ক", "GitHub Repository & Auto-Sync"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = tr(
                    "আপনার GitHub রিপোজিটরি (যেমন: username/NetViva-Pro) দিলে নতুন APK রিলিজ এবং নতুন প্রশ্ন — দুইটিরই আপডেট নটিফিকেশন স্বয়ংক্রিয়ভাবে পাবেন।",
                    "Enter your GitHub repository (e.g., username/NetViva-Pro) to receive automatic notifications for both new APK releases and new question packs."
                ),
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
                label = { Text(tr("ঐচ্ছিক Raw JSON URL (ফাঁকা রাখলে repo থেকে নেবে)", "Optional Raw JSON URL (auto-derived if empty)")) },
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
                Text(
                    if (syncState is SyncState.Syncing) {
                        tr("আপডেট যাচাই হচ্ছে...", "Checking updates...")
                    } else {
                        tr("GitHub আপডেট ও প্রশ্ন যাচাই করুন", "Check GitHub Updates & Sync")
                    }
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(12.dp)
            ) {
                Text(
                    text = tr(
                        "GitHub-এ নতুন আপডেট পাঠানোর নিয়ম:\n১) প্রশ্ন আপডেট: docs/questions_sync_template.json ফাইলে version বাড়িয়ে GitHub-এ push করুন — কোনো রি-ইনস্টল ছাড়াই লগইন স্ক্রিনে আপডেট বাটন আসবে।\n২) অ্যাপ APK আপডেট: v1.0.1 ট্যাগ পুশ করলে GitHub Actions নতুন APK বানাবে ও ব্যবহারকারীর অ্যাপ ও Gmail-এ নোটিফিকেশন পাঠাবে।",
                        "How to push updates via GitHub:\n1) Question/Content OTA: Bump version in docs/questions_sync_template.json and push — Login screen prompts Update with zero reinstall.\n2) App APK Release: Push tag v1.0.1 — GitHub Actions builds the APK and notifies users in-app & via Gmail."
                    ),
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = MonoCodeFamily)
                )
            }

            HorizontalDivider()

            // Share Install Link to Multiple Users via Gmail / Email BCC
            val validSlug = remember(repoInput) { syncHelper.normalizeRepoSlug(repoInput).getOrNull() }
            val installUrl = validSlug?.let { syncHelper.releasesPageUrlForRepo(it) }.orEmpty()

            Text(tr("একাধিক ইউজারকে ইনস্টল লিংক ইমেইল করুন", "Email Install Link to Multiple Users"), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            Text(
                text = tr(
                    "নিচে একাধিক ইউজারের Gmail ঠিকানা কমা (,) দিয়ে লিখুন এবং এক ক্লিকে সবার কাছে APK ইনস্টল লিংক পাঠান (গোপনীয়তার জন্য BCC-তে যাবে)।",
                    "Enter user Gmail addresses separated by commas (,) and send the APK install link via BCC in one tap."
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = inviteEmailsInput,
                onValueChange = { inviteEmailsInput = it },
                shape = RoundedCornerShape(12.dp),
                label = { Text(tr("ইউজারের Gmail তালিকা (কমা দিয়ে)", "User Gmail list (comma-separated)")) },
                placeholder = { Text("student1@gmail.com, student2@gmail.com") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("invite_emails_input")
            )

            shareFeedbackBn?.let { msg ->
                Text(
                    text = msg,
                    style = MaterialTheme.typography.labelMedium,
                    color = EmeraldSuccess
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        if (installUrl.isBlank()) {
                            shareFeedbackBn = tr(lang, "আগে উপরে আপনার GitHub Repo (username/repo) দিন।", "Please enter your GitHub Repo (username/repo) above first.")
                            return@OutlinedButton
                        }
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(ClipData.newPlainText("NetViva Pro Install Link", installUrl))
                        shareFeedbackBn = tr(lang, "ইনস্টল লিংক কপি হয়েছে!", "Install link copied!")
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("copy_install_link_button")
                ) {
                    Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("লিংক কপি", "Copy Link"))
                }

                Button(
                    onClick = {
                        if (installUrl.isBlank()) {
                            shareFeedbackBn = tr(lang, "আগে উপরে আপনার GitHub Repo (username/repo) দিন।", "Please enter your GitHub Repo (username/repo) above first.")
                            return@Button
                        }
                        val recipients = inviteEmailsInput
                            .split(",", ";", "\n", " ")
                            .map { it.trim() }
                            .filter { it.contains("@") && it.contains(".") }
                            .distinct()
                            .toTypedArray()

                        val emailBody = buildString {
                            appendLine("আসসালামু আলাইকুম / Hello,")
                            appendLine()
                            appendLine("NetViva Pro (Networking Viva & Interview Prep) অ্যাপটি আপনার Android ফোনে ইনস্টল করতে নিচের লিংকে ক্লিক করে সর্বশেষ .apk ফাইলটি ডাউনলোড করুন / Download the latest APK:")
                            appendLine(installUrl)
                            appendLine()
                            appendLine("ইনস্টল নিয়ম / Install steps:")
                            appendLine("1) Download NetVivaPro-*.apk from Releases.")
                            appendLine("2) Tap the file & allow 'Install unknown apps'.")
                            appendLine("3) Sign in with Google to sync your progress.")
                        }

                        val intent = Intent(Intent.ACTION_SENDTO).apply {
                            data = Uri.parse("mailto:")
                            if (recipients.isNotEmpty()) {
                                putExtra(Intent.EXTRA_BCC, recipients)
                            }
                            putExtra(Intent.EXTRA_SUBJECT, tr(lang, "NetViva Pro অ্যাপ ডাউনলোড ও ইনস্টল লিংক", "NetViva Pro Android App Download & Install Link"))
                            putExtra(Intent.EXTRA_TEXT, emailBody)
                        }
                        runCatching {
                            context.startActivity(Intent.createChooser(intent, tr(lang, "ইমেইল পাঠান", "Send Email")))
                        }.onFailure {
                            shareFeedbackBn = tr(lang, "ফোনে ইমেইল অ্যাপ খুঁজে পাওয়া যায়নি।", "No email app found on this device.")
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("send_install_email_button")
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(tr("Gmail-এ পাঠান", "Send via Gmail"))
                }
            }

            HorizontalDivider()

            OutlinedButton(
                onClick = { showLogoutConfirmDialog = true },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = CrimsonError),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(tr("Gmail অ্যাকাউন্ট থেকে লগআউট করুন", "Sign out from Google account"))
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
