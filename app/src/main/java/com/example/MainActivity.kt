package com.example

import android.Manifest
import android.app.Activity
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NewReleases
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.local.NetVivaDatabase
import com.example.data.local.PersistedAuthSession
import com.example.data.local.ThemePreferences
import com.example.data.remote.AuthManager
import com.example.data.remote.UserProgressRepository
import com.example.data.sync.ApkInstaller
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.GitHubSyncService
import com.example.data.sync.UpdateNotificationHelper
import com.example.data.sync.ValidatedReleaseUpdate
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.FormulaLabScreen
import com.example.ui.screens.InAppUpdateDialog
import com.example.ui.screens.ProgressReportScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.SyncAndProfileSheet
import com.example.ui.screens.UserHeaderBar
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.NetVivaTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.tr
import com.example.ui.viewmodel.AppUpdateViewModel
import com.example.ui.viewmodel.NetVivaViewModel
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.UpdateNotificationEvent
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_QUESTIONS = "questions"
const val ROUTE_LAB = "formula_lab"
const val ROUTE_EXAM = "exam"
const val ROUTE_REPORTS = "reports"

private data class NavTabItem(
    val route: String,
    val labelBn: String,
    val labelEn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabItem(
        route = ROUTE_DASHBOARD,
        labelBn = "হোম",
        labelEn = "Home",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavTabItem(
        route = ROUTE_QUESTIONS,
        labelBn = "প্রশ্নব্যাংক",
        labelEn = "Questions",
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_questions"
    ),
    NavTabItem(
        route = ROUTE_LAB,
        labelBn = "ফর্মুলা",
        labelEn = "Formulas",
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_lab"
    ),
    NavTabItem(
        route = ROUTE_EXAM,
        labelBn = "এক্সাম",
        labelEn = "Exam",
        selectedIcon = Icons.Rounded.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_exam"
    ),
    NavTabItem(
        route = ROUTE_REPORTS,
        labelBn = "রিপোর্ট",
        labelEn = "Reports",
        selectedIcon = Icons.Rounded.Assessment,
        unselectedIcon = Icons.Outlined.Assessment,
        testTag = "nav_reports"
    )
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            NetVivaRootApp()
        }
    }
}

internal fun resolveActiveAuthSession(
    firebaseSession: PersistedAuthSession?,
    persistedSession: PersistedAuthSession?
): PersistedAuthSession? {
    if (firebaseSession != null && firebaseSession.isLoggedIn && firebaseSession.uid.isNotBlank()) {
        return firebaseSession.copy(
            displayName = firebaseSession.displayName.ifBlank { persistedSession?.displayName.orEmpty() },
            email = firebaseSession.email.ifBlank { persistedSession?.email.orEmpty() },
            photoUrl = firebaseSession.photoUrl.ifBlank { persistedSession?.photoUrl.orEmpty() }
        )
    }
    if (persistedSession == null) return null
    return if (persistedSession.isLoggedIn && persistedSession.uid.isNotBlank()) {
        persistedSession
    } else {
        PersistedAuthSession(isLoggedIn = false)
    }
}

@Composable
fun NetVivaRootApp() {
    val context = LocalContext.current
    val themePrefs = remember(context) { ThemePreferences(context) }
    val updateViewModel: AppUpdateViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                AppUpdateViewModel(app)
            }
        }
    )
    val updateUiState by updateViewModel.updateState.collectAsStateWithLifecycle()
    val latestAvailableRelease by updateViewModel.latestAvailableRelease.collectAsStateWithLifecycle()

    val firebaseAuth = remember(context) { AuthManager.getAuthOrNull(context) }
    val persistedTheme by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val persistedLanguage by themePrefs.appLanguageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)
    val persistedSession by themePrefs.authSessionFlow.collectAsStateWithLifecycle(initialValue = null)
    val notificationPrompted by themePrefs.notificationPromptedFlow.collectAsStateWithLifecycle(initialValue = true)
    val currentUser by AuthManager.authStateFlow(firebaseAuth)
        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var autoLaunchedInstallerPath by remember { mutableStateOf<String?>(null) }
    var lastNotifiedReleaseCode by remember { mutableStateOf<Int?>(null) }
    var offlineStudyMode by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            latestAvailableRelease?.let { release ->
                UpdateNotificationHelper.showAppUpdateNotification(context, release)
            }
        }
    }

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        updateViewModel.onPermissionSettingsReturned()
    }

    val apkInstallerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_CANCELED) {
            updateViewModel.onInstallerResult(null)
        }
    }

    fun launchVerifiedApkInstaller(apkFile: java.io.File) {
        if (!ApkInstaller.canRequestPackageInstalls(context)) {
            updateViewModel.onPermissionSettingsReturned()
            return
        }
        runCatching {
            val installIntent = ApkInstaller.buildInstallIntent(context, apkFile)
            apkInstallerLauncher.launch(installIntent)
        }.onFailure { err ->
            updateViewModel.onInstallerResult(
                err.localizedMessage ?: "Unable to launch Android package installer."
            )
        }
    }

    // Trigger startup release check once per app launch after initial UI renders
    LaunchedEffect(Unit) {
        updateViewModel.triggerStartupCheckOnce()
    }

    // Retry automatic check on foreground resume only when the initial startup check failed offline
    DisposableEffect(lifecycleOwner, updateViewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                updateViewModel.recheckOnResumeIfNeeded()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    // Request POST_NOTIFICATIONS politely once on Android 13+ so OS update alerts can appear
    LaunchedEffect(notificationPrompted) {
        if (!notificationPrompted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            themePrefs.markNotificationPrompted()
            if (!UpdateNotificationHelper.hasNotificationPermission(context)) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Emit a one-shot Android system notification whenever a newer verified GitHub APK release is detected
    LaunchedEffect(latestAvailableRelease?.versionCode) {
        val release = latestAvailableRelease ?: return@LaunchedEffect
        if (lastNotifiedReleaseCode != release.versionCode) {
            lastNotifiedReleaseCode = release.versionCode
            UpdateNotificationHelper.showAppUpdateNotification(context, release)
        }
    }

    // Auto-launch Android package installer once immediately after SHA-256 verification passes
    LaunchedEffect(updateUiState) {
        val ready = updateUiState as? AppUpdateUiState.ReadyToInstall
        if (ready != null && autoLaunchedInstallerPath != ready.apkFile.absolutePath) {
            autoLaunchedInstallerPath = ready.apkFile.absolutePath
            launchVerifiedApkInstaller(ready.apkFile)
        } else if (updateUiState is AppUpdateUiState.Downloading) {
            autoLaunchedInstallerPath = null
        }
    }

    LaunchedEffect(
        currentUser?.uid,
        currentUser?.displayName,
        currentUser?.email,
        currentUser?.photoUrl
    ) {
        currentUser?.let { themePrefs.saveAuthSession(it) }
    }

    val firebaseSession = currentUser?.let { user ->
        PersistedAuthSession(
            isLoggedIn = true,
            uid = user.uid,
            displayName = user.displayName.orEmpty(),
            email = user.email.orEmpty(),
            photoUrl = user.photoUrl?.toString().orEmpty()
        )
    }
    val activeSession = resolveActiveAuthSession(firebaseSession, persistedSession)

    CompositionLocalProvider(LocalAppLanguage provides persistedLanguage) {
        NetVivaTheme(themeMode = persistedTheme) {
            when {
                activeSession == null -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Brush.verticalGradient(listOf(DeepNavy, DeepBluePrimary)))
                            .testTag("session_restoring_loader"),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = BrightCyan)
                    }
                }
                (!activeSession.isLoggedIn || firebaseAuth == null) && !offlineStudyMode -> {
                    AuthScreen(
                        themePrefs = themePrefs,
                        validatedRelease = latestAvailableRelease,
                        isFirebaseConfigured = firebaseAuth != null,
                        onRequestApkUpdate = { release -> updateViewModel.startDownload(release) },
                        onContinueOffline = { offlineStudyMode = true },
                        onAuthSuccess = { /* AuthStateListener & saved session update reactively */ }
                    )
                }
                else -> {
                    val effectiveSession = if (activeSession.isLoggedIn && firebaseAuth != null) {
                        activeSession
                    } else {
                        PersistedAuthSession(
                            isLoggedIn = true,
                            uid = "offline_local_user",
                            displayName = tr("NetViva শিক্ষার্থী", "NetViva Learner"),
                            email = "Offline Study Mode"
                        )
                    }
                    key(effectiveSession.uid) {
                        NetVivaMainShell(
                            activeSession = effectiveSession,
                            firebaseAuth = firebaseAuth,
                            firebaseUser = currentUser,
                            themePrefs = themePrefs,
                            appUpdateUiState = updateUiState,
                            latestAvailableRelease = latestAvailableRelease,
                            onCheckAppUpdates = { repo -> updateViewModel.checkManually(repo) },
                            onStartApkUpdate = { release -> updateViewModel.startDownload(release) },
                            onExitOfflineMode = { offlineStudyMode = false }
                        )
                    }
                }
            }

            InAppUpdateDialog(
                state = updateUiState,
                onDownloadUpdate = { release -> updateViewModel.startDownload(release) },
                onInstallVerifiedApk = { apkFile -> launchVerifiedApkInstaller(apkFile) },
                onOpenUnknownSourcesSettings = {
                    runCatching {
                        unknownSourcesLauncher.launch(ApkInstaller.buildUnknownAppSourcesIntent(context))
                    }.onFailure { err ->
                        updateViewModel.onInstallerResult(
                            err.localizedMessage ?: "Unable to open Unknown App Sources settings."
                        )
                    }
                },
                onCancelDownload = updateViewModel::cancelDownload,
                onDismissLater = updateViewModel::dismissForSession
            )
        }
    }
}

@Composable
private fun NetVivaMainShell(
    activeSession: PersistedAuthSession,
    firebaseAuth: FirebaseAuth?,
    firebaseUser: FirebaseUser?,
    themePrefs: ThemePreferences,
    appUpdateUiState: AppUpdateUiState,
    latestAvailableRelease: ValidatedReleaseUpdate?,
    onCheckAppUpdates: (String) -> Unit,
    onStartApkUpdate: (ValidatedReleaseUpdate) -> Unit,
    onExitOfflineMode: () -> Unit
) {
    val currentUserId = activeSession.uid
    val viewModel: NetVivaViewModel = viewModel(
        key = "${currentUserId}_${firebaseAuth != null}",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val firestoreDb = if (firebaseAuth != null) {
                    runCatching {
                        val databaseId = app.getString(R.string.firestore_database_id)
                        FirebaseFirestore.getInstance(databaseId)
                    }.getOrNull()
                } else {
                    null
                }
                val roomDb = NetVivaDatabase.getInstance(app)
                NetVivaViewModel(
                    dao = roomDb.netVivaDao(),
                    userRepo = UserProgressRepository(db = firestoreDb, auth = firebaseAuth),
                    syncService = GitHubSyncService(),
                    themePrefs = themePrefs,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mainLifecycleOwner = LocalLifecycleOwner.current
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }

    LaunchedEffect(currentUserId, firebaseAuth, firebaseUser, credentialManager) {
        if (firebaseAuth != null && firebaseUser == null && credentialManager != null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    DisposableEffect(mainLifecycleOwner, viewModel) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.syncContentOnResumeIfStale()
            }
        }
        mainLifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            mainLifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    var showSyncSheet by remember { mutableStateOf(false) }

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val githubRepo by viewModel.githubRepo.collectAsStateWithLifecycle()
    val githubUrl by viewModel.githubSyncUrl.collectAsStateWithLifecycle()
    val syncedVersion by viewModel.syncedVersion.collectAsStateWithLifecycle()
    val appUpdateInfo by viewModel.appUpdateInfo.collectAsStateWithLifecycle()
    val contentUpdateNotice by viewModel.contentUpdateNotice.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel, context) {
        viewModel.updateNotificationEvents.collect { event ->
            when (event) {
                is UpdateNotificationEvent.AppReleaseAvailable -> {
                    UpdateNotificationHelper.showAppUpdateNotification(context, event.release)
                }
                is UpdateNotificationEvent.ContentSynced -> {
                    UpdateNotificationHelper.showContentSyncNotification(
                        context = context,
                        remoteVersion = event.version,
                        questionCount = event.questions,
                        formulaCount = event.formulas
                    )
                }
            }
        }
    }

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val examAttemptsState by viewModel.examAttemptsState.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val attemptedIds by viewModel.attemptedIds.collectAsStateWithLifecycle()
    val unseenExamCount by viewModel.unseenExamCount.collectAsStateWithLifecycle()
    val totalQuestions by viewModel.totalQuestionCount.collectAsStateWithLifecycle()
    val topicCounts by viewModel.topicCounts.collectAsStateWithLifecycle()

    val questions by viewModel.questions.collectAsStateWithLifecycle()
    val filteredMatchCount by viewModel.filteredMatchCount.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedTopic by viewModel.selectedTopic.collectAsStateWithLifecycle()
    val selectedType by viewModel.selectedType.collectAsStateWithLifecycle()
    val selectedDifficulty by viewModel.selectedDifficulty.collectAsStateWithLifecycle()
    val attemptedFilter by viewModel.attemptedFilter.collectAsStateWithLifecycle()
    val bookmarkedOnly by viewModel.bookmarkedOnly.collectAsStateWithLifecycle()

    val formulas by viewModel.formulas.collectAsStateWithLifecycle()
    val formulaTopic by viewModel.formulaTopic.collectAsStateWithLifecycle()
    val formulaQuery by viewModel.formulaQuery.collectAsStateWithLifecycle()
    val subnetIp by viewModel.subnetIp.collectAsStateWithLifecycle()
    val subnetPrefix by viewModel.subnetPrefix.collectAsStateWithLifecycle()
    val subnetResult by viewModel.subnetResult.collectAsStateWithLifecycle()
    val packetBytes by viewModel.packetBytes.collectAsStateWithLifecycle()
    val bandwidthMbps by viewModel.bandwidthMbps.collectAsStateWithLifecycle()
    val distanceKm by viewModel.distanceKm.collectAsStateWithLifecycle()
    val delayResult by viewModel.delayResult.collectAsStateWithLifecycle()
    val examUiState by viewModel.examUiState.collectAsStateWithLifecycle()
    val studentLevel by viewModel.studentLevel.collectAsStateWithLifecycle()

    val profileData = (userProfileState as? UiState.Success)?.data
    val displayName = profileData?.displayName?.ifBlank { null }
        ?: firebaseUser?.displayName?.ifBlank { null }
        ?: activeSession.displayName.ifBlank { null }
        ?: tr("NetViva শিক্ষার্থী", "NetViva Learner")
    val email = profileData?.email?.ifBlank { null }
        ?: firebaseUser?.email?.ifBlank { null }
        ?: activeSession.email
    val photoUrl = profileData?.photoUrl?.ifBlank { null }
        ?: firebaseUser?.photoUrl?.toString()?.ifBlank { null }
        ?: activeSession.photoUrl.ifBlank { null }
    val examAttempts = (examAttemptsState as? UiState.Success)?.data ?: emptyList()

    fun navigateToTab(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                UserHeaderBar(
                    displayName = displayName,
                    email = email,
                    photoUrl = photoUrl,
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    syncState = syncState,
                    hasUpdateNotification = latestAvailableRelease != null || contentUpdateNotice != null,
                    onToggleTheme = {
                        val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        viewModel.setThemeMode(next)
                    },
                    onToggleLanguage = viewModel::toggleAppLanguage,
                    onOpenSyncAndProfile = {
                        viewModel.clearSyncBanner()
                        showSyncSheet = true
                    }
                )
            },
            bottomBar = {
                if (!useNavRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = tr(tab.labelBn, tab.labelEn)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = {
                                    Text(
                                        text = tabLabel,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        navTabs.forEach { tab ->
                            val selected = currentRoute == tab.route
                            val tabLabel = tr(tab.labelBn, tab.labelEn)
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tabLabel
                                    )
                                },
                                label = { Text(tabLabel) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    AnimatedVisibility(visible = latestAvailableRelease != null) {
                        latestAvailableRelease?.let { release ->
                            Surface(
                                color = EmeraldSuccess.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 6.dp)
                                    .testTag("in_app_release_update_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.SystemUpdate,
                                        contentDescription = tr("নতুন অ্যাপ আপডেট", "New App Update"),
                                        tint = EmeraldSuccess
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tr("নতুন আপডেট: v${release.versionName}", "New Update: v${release.versionName}"),
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = EmeraldSuccess
                                        )
                                        Text(
                                            text = tr("SHA-256 যাচাইকৃত APK আপডেট প্রস্তুত", "Verified APK update ready to download"),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Button(
                                        onClick = { onStartApkUpdate(release) },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                                        modifier = Modifier.testTag("banner_download_update_button")
                                    ) {
                                        Text(tr("আপডেট", "Update"), style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = contentUpdateNotice != null) {
                        contentUpdateNotice?.let { notice ->
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 4.dp)
                                    .testTag("in_app_content_update_banner")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NewReleases,
                                        contentDescription = tr("নতুন প্রশ্ন আপডেট", "New question update"),
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = notice,
                                        style = MaterialTheme.typography.labelSmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = viewModel::dismissContentUpdateNotice,
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = tr("বন্ধ করুন", "Dismiss"),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_DASHBOARD
                        ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                displayName = displayName,
                                totalQuestions = totalQuestions,
                                attemptedCount = attemptedIds.size,
                                bookmarkCount = bookmarkedIds.size,
                                examAttempts = examAttempts,
                                studentLevel = studentLevel,
                                topicCounts = topicCounts,
                                onOpenTopicQuestions = { topicKey ->
                                    viewModel.selectTopicFilter(topicKey)
                                    navigateToTab(ROUTE_QUESTIONS)
                                },
                                onStartQuickExam = { navigateToTab(ROUTE_EXAM) },
                                onOpenSubnetLab = { navigateToTab(ROUTE_LAB) },
                                onOpenReports = { navigateToTab(ROUTE_REPORTS) }
                            )
                        }
                        composable(ROUTE_QUESTIONS) {
                            QuestionBankScreen(
                                questions = questions,
                                totalMatchedCount = filteredMatchCount,
                                searchQuery = searchQuery,
                                selectedTopic = selectedTopic,
                                selectedType = selectedType,
                                selectedDifficulty = selectedDifficulty,
                                attemptedFilter = attemptedFilter,
                                bookmarkedOnly = bookmarkedOnly,
                                bookmarkedIds = bookmarkedIds,
                                attemptedIds = attemptedIds,
                                onSearchChange = viewModel::updateSearchQuery,
                                onSelectTopic = viewModel::selectTopicFilter,
                                onSelectType = viewModel::selectTypeFilter,
                                onSelectDifficulty = viewModel::selectDifficultyFilter,
                                onSelectAttemptedFilter = viewModel::selectAttemptedFilter,
                                onToggleBookmarkedOnly = viewModel::toggleBookmarkedOnly,
                                onToggleBookmark = viewModel::toggleBookmark,
                                onLoadMore = viewModel::loadMoreQuestions
                            )
                        }
                        composable(ROUTE_LAB) {
                            FormulaLabScreen(
                                subnetIp = subnetIp,
                                subnetPrefix = subnetPrefix,
                                subnetResult = subnetResult,
                                packetBytes = packetBytes,
                                bandwidthMbps = bandwidthMbps,
                                distanceKm = distanceKm,
                                delayResult = delayResult,
                                formulas = formulas,
                                formulaTopic = formulaTopic,
                                formulaQuery = formulaQuery,
                                onIpChange = viewModel::updateSubnetIp,
                                onPrefixChange = viewModel::updateSubnetPrefix,
                                onDelayInputChange = viewModel::updateDelayInputs,
                                onFormulaTopicChange = viewModel::updateFormulaTopic,
                                onFormulaQueryChange = viewModel::updateFormulaQuery
                            )
                        }
                        composable(ROUTE_EXAM) {
                            ExamScreen(
                                displayName = displayName,
                                studentLevel = studentLevel,
                                examState = examUiState,
                                unseenCountForConfig = unseenExamCount,
                                attemptedTotalCount = attemptedIds.size,
                                onUpdateConfig = viewModel::updateExamConfig,
                                onStartExam = viewModel::startTimedExam,
                                onSelectAnswer = viewModel::selectExamAnswer,
                                onUpdateWrittenAnswer = viewModel::updateWrittenAnswer,
                                onGoToQuestion = viewModel::goToExamQuestion,
                                onSubmitExam = viewModel::submitExam,
                                onToggleResultOutcome = viewModel::toggleResultQuestionOutcome,
                                onResetExam = viewModel::resetExamToSetup,
                                onOpenProgressReport = { navigateToTab(ROUTE_REPORTS) }
                            )
                        }
                        composable(ROUTE_REPORTS) {
                            ProgressReportScreen(
                                attemptsState = examAttemptsState,
                                studentLevel = studentLevel,
                                onStartExamClick = { navigateToTab(ROUTE_EXAM) }
                            )
                        }
                    }
                    }
                }
            }
        }
    }

    if (showSyncSheet) {
        SyncAndProfileSheet(
            displayName = displayName,
            email = email,
            currentThemeMode = themeMode,
            currentLanguage = appLanguage,
            currentGithubRepo = githubRepo,
            currentGithubUrl = githubUrl,
            syncedVersion = syncedVersion,
            syncState = syncState,
            appUpdateUiState = appUpdateUiState,
            latestAvailableRelease = latestAvailableRelease,
            onDismiss = { showSyncSheet = false },
            onSelectTheme = viewModel::setThemeMode,
            onSelectLanguage = viewModel::setAppLanguage,
            onCheckUpdatesAndSync = { repo, url ->
                viewModel.checkGitHubUpdates(repo, url, silent = false, includeReleaseCheck = false)
            },
            onCheckAppUpdates = onCheckAppUpdates,
            onOpenApkUpdateDialog = { release ->
                showSyncSheet = false
                onStartApkUpdate(release)
            },
            onSignOut = {
                showSyncSheet = false
                onExitOfflineMode()
                if (firebaseAuth != null) {
                    scope.launch {
                        themePrefs.clearAuthSession()
                        val cm = credentialManager
                        if (cm != null) {
                            AuthManager.signOut(cm, scope)
                        } else {
                            runCatching { firebaseAuth.signOut() }
                        }
                    }
                }
            }
        )
    }
}
