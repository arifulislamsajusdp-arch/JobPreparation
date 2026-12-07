package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.BuildConfig
import com.example.R
import com.example.data.local.NetVivaDatabase
import com.example.data.local.ThemePreferences
import com.example.data.remote.AuthManager
import com.example.data.sync.GitHubSyncService
import com.example.data.sync.RemoteManifestStatus
import com.example.data.sync.UpdateNotificationHelper
import com.example.data.sync.ValidatedReleaseUpdate
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.DisplaySansFamily
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.tr
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    themePrefs: ThemePreferences,
    validatedRelease: ValidatedReleaseUpdate? = null,
    isFirebaseConfigured: Boolean = true,
    onRequestApkUpdate: (ValidatedReleaseUpdate) -> Unit = {},
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val syncService = remember { GitHubSyncService() }
    val currentLanguage = LocalAppLanguage.current

    var isLoading by remember { mutableStateOf(false) }
    var isUpdating by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var updateSuccessMessage by remember { mutableStateOf<String?>(null) }

    var pendingOtaManifest by remember { mutableStateOf<RemoteManifestStatus?>(null) }
    var pendingJsonUrl by remember { mutableStateOf("") }

    // Pre-login GitHub OTA Question Pack check (APK release checks are coordinated once by AppUpdateViewModel)
    LaunchedEffect(Unit) {
        val repoSlug = themePrefs.githubRepoFlow.first().trim()
        val savedJsonUrl = themePrefs.githubUrlFlow.first().trim()
        val currentVersion = themePrefs.syncedVersionFlow.first()

        var effectiveJsonUrl = savedJsonUrl
        if (repoSlug.isNotBlank() && effectiveJsonUrl.isBlank()) {
            val slug = syncService.normalizeRepoSlug(repoSlug).getOrNull()
            if (slug != null) {
                effectiveJsonUrl = syncService.defaultRawJsonUrlForRepo(slug)
            }
        }

        if (effectiveJsonUrl.isNotBlank()) {
            pendingJsonUrl = effectiveJsonUrl
            syncService.checkRemoteManifestStatus(effectiveJsonUrl, currentVersion).onSuccess { status ->
                if (status != null && status.hasUpdate) {
                    pendingOtaManifest = status
                    UpdateNotificationHelper.showContentSyncNotification(
                        context = context,
                        remoteVersion = status.remoteVersion,
                        questionCount = status.questionCount,
                        formulaCount = status.formulaCount
                    )
                }
            }
        }

        // Only auto sign-in when no OTA update is waiting on the Login screen
        if (pendingOtaManifest == null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = onAuthSuccess,
                onUnauthenticated = { /* Interactive Sign in with Google button stays ready */ }
            )
        }
    }

    val isLoginLockedForUpdate = pendingOtaManifest != null

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(DeepNavy, DeepBluePrimary, MaterialTheme.colorScheme.background)
                )
            )
            .safeDrawingPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Subtle top-right Language Toggle Pill on Login screen
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color.White.copy(alpha = 0.14f),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(16.dp)
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(14.dp))
                .clickable {
                    scope.launch { themePrefs.setAppLanguage(currentLanguage.toggled()) }
                }
                .testTag("auth_language_toggle_button")
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Translate,
                    contentDescription = tr("ভাষা পরিবর্তন", "Switch Language"),
                    tint = BrightCyan,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (currentLanguage == AppLanguage.BN) "বাংলা → EN" else "English → বাং",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 460.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Hero Banner Card with Overlapping Emblem
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_auth_hero),
                        contentDescription = "NetViva Pro নেটওয়ার্ক টপোলজি ব্যানার",
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(210.dp)
                            .clip(RoundedCornerShape(24.dp))
                            .border(1.dp, CyanAccent.copy(alpha = 0.45f), RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                    Surface(
                        shape = CircleShape,
                        shadowElevation = 8.dp,
                        color = DeepNavy,
                        modifier = Modifier
                            .padding(bottom = 14.dp)
                            .size(82.dp)
                            .border(2.dp, BrightCyan, CircleShape)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_app_icon_fg),
                            contentDescription = "NetViva Pro লোগো",
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(6.dp)
                                .clip(CircleShape),
                            contentScale = ContentScale.Crop
                        )
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = "NetViva Pro",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontFamily = DisplaySansFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(24.dp))

                // Shown ONLY when a verified newer APK release exists on GitHub
                AnimatedVisibility(visible = validatedRelease != null) {
                    validatedRelease?.let { release ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = EmeraldSuccess.copy(alpha = 0.16f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("auth_apk_release_card")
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
                                        tint = BrightCyan
                                    )
                                    Text(
                                        text = tr(
                                            "নতুন অ্যাপ আপডেট (v${release.versionName})",
                                            "New App Update (v${release.versionName})"
                                        ),
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                                Button(
                                    onClick = { onRequestApkUpdate(release) },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccess,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("auth_apk_update_button")
                                ) {
                                    Text(
                                        tr("নতুন APK ডাউনলোড ও আপডেট করুন", "Download & Update APK"),
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Shown ONLY when an in-app GitHub push update (OTA) is waiting before Login
                AnimatedVisibility(visible = pendingOtaManifest != null) {
                    pendingOtaManifest?.let { manifest ->
                        Card(
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.96f)
                            ),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                                .testTag("auth_ota_update_card")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = tr(
                                        "নতুন আপডেট পাওয়া গেছে (v${manifest.remoteVersion})",
                                        "Update Available (v${manifest.remoteVersion})"
                                    ),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = tr(
                                        "পুনরায় ইনস্টল ছাড়াই অ্যাপটি আপডেট করুন (${manifest.questionCount}টি প্রশ্ন, ${manifest.formulaCount}টি ফর্মুলা)। আপডেট সফল হলে লগইন বাটন চালু হবে।",
                                        "Update inside the app without reinstalling (${manifest.questionCount} questions, ${manifest.formulaCount} formulas). Login activates once updated."
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Button(
                                    onClick = {
                                        errorMessage = null
                                        isUpdating = true
                                        scope.launch {
                                            val dao = NetVivaDatabase.getInstance(context).netVivaDao()
                                            val currentVer = themePrefs.syncedVersionFlow.first()
                                            val res = syncService.syncFromGitHub(pendingJsonUrl, dao, currentVer)
                                            isUpdating = false
                                            res.onSuccess { summary ->
                                                themePrefs.setGithubConfig(pendingJsonUrl, summary.remoteVersion)
                                                pendingOtaManifest = null
                                                updateSuccessMessage = tr(
                                                    currentLanguage,
                                                    "আপডেট v${summary.remoteVersion} সম্পন্ন হয়েছে! এখন লগইন বাটন সক্রিয়।",
                                                    "Update v${summary.remoteVersion} complete! Sign in is now active."
                                                )
                                            }.onFailure { err ->
                                                errorMessage = err.localizedMessage ?: tr(
                                                    currentLanguage,
                                                    "আপডেট সম্পন্ন করা যায়নি। ইন্টারনেট যাচাই করে আবার চেষ্টা করুন।",
                                                    "Could not complete update. Check your internet and try again."
                                                )
                                            }
                                        }
                                    },
                                    enabled = !isUpdating,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = EmeraldSuccess,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("auth_update_button")
                                ) {
                                    if (isUpdating) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            color = Color.White,
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(tr("আপডেট হচ্ছে...", "Updating..."), fontWeight = FontWeight.Bold)
                                    } else {
                                        Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            tr("আপডেট করুন (v${manifest.remoteVersion})", "Update Now (v${manifest.remoteVersion})"),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                AnimatedVisibility(visible = updateSuccessMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = EmeraldSuccess.copy(alpha = 0.2f)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp)
                            .testTag("auth_update_success_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = tr("আপডেট সফল", "Update successful"),
                                tint = BrightCyan
                            )
                            Text(
                                text = updateSuccessMessage.orEmpty(),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                if (!isFirebaseConfigured) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = tr(
                                "সতর্কতা: এই বিল্ডে Firebase google-services.json পাওয়া যায়নি। Google Sign-In চালু করতে GitHub রিপোতে app/google-services.json যোগ করে নতুন APK বিল্ড করুন।",
                                "Warning: Firebase google-services.json is missing in this build. Commit app/google-services.json to enable Google Sign-In."
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                AnimatedVisibility(visible = errorMessage != null) {
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 14.dp)
                    ) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }

                // Visible Interactive Google Sign-In Button (locked until pending OTA update completes)
                Button(
                    onClick = {
                        errorMessage = null
                        isLoading = true
                        AuthManager.onGoogleSignInClicked(
                            context = context,
                            credentialManager = credentialManager,
                            scope = scope,
                            onAuthSuccess = {
                                isLoading = false
                                onAuthSuccess()
                            },
                            onAuthError = { msg ->
                                isLoading = false
                                errorMessage = msg
                            },
                            onAuthCancelled = {
                                isLoading = false
                            }
                        )
                    },
                    enabled = !isLoading && !isUpdating && !isLoginLockedForUpdate,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BrightCyan,
                        contentColor = DeepNavy,
                        disabledContainerColor = BrightCyan.copy(alpha = 0.35f),
                        disabledContentColor = Color.White.copy(alpha = 0.7f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .testTag("google_sign_in_button")
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = DeepNavy,
                            strokeWidth = 2.5.dp
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = tr("Gmail যাচাই করা হচ্ছে...", "Verifying Gmail..."),
                            style = MaterialTheme.typography.titleMedium
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = "Google Sign-In",
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (isLoginLockedForUpdate) {
                                tr("আগে আপডেট করুন — তারপর Login চালু হবে", "Update first to enable Login")
                            } else {
                                "Sign in with Google"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
