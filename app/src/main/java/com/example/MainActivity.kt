package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Computer
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.DoneAll
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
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
import com.example.data.local.StudyTrack
import com.example.data.local.ThemePreferences
import com.example.data.remote.AuthManager
import com.example.data.remote.NetworkMonitor
import com.example.data.remote.UserProgressRepository
import com.example.data.remote.configureAppCheck
import com.example.data.sync.ApkInstaller
import com.example.data.sync.AppUpdateUiState
import com.example.data.sync.GitHubSyncService
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.ProgressReportScreen
import com.example.ui.screens.ReadArchiveScreen
import com.example.ui.screens.TrackHubScreen
import com.example.ui.screens.UserHeaderBar
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.BrightCyan
import com.example.ui.theme.DeepBluePrimary
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.NetVivaTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.tr
import com.example.ui.viewmodel.AppUpdateViewModel
import com.example.ui.viewmodel.NetVivaViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

const val ROUTE_NETWORKING = "networking"
const val ROUTE_OPERATOR = "operator"
const val ROUTE_READ = "read_archive"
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
        route = ROUTE_NETWORKING,
        labelBn = "নেটওয়ার্কিং",
        labelEn = "Networking",
        selectedIcon = Icons.Rounded.Hub,
        unselectedIcon = Icons.Outlined.Hub,
        testTag = "nav_networking"
    ),
    NavTabItem(
        route = ROUTE_OPERATOR,
        labelBn = "অপারেটর",
        labelEn = "Operator",
        selectedIcon = Icons.Rounded.Computer,
        unselectedIcon = Icons.Outlined.Computer,
        testTag = "nav_operator"
    ),
    NavTabItem(
        route = ROUTE_READ,
        labelBn = "পড়া হয়েছে",
        labelEn = "Read",
        selectedIcon = Icons.Rounded.DoneAll,
        unselectedIcon = Icons.Outlined.DoneAll,
        testTag = "nav_read"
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
        configureAppCheck(this, intent)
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
    val networkMonitor = remember(context) { NetworkMonitor(context.applicationContext) }
    DisposableEffect(networkMonitor) {
        onDispose { networkMonitor.unregister() }
    }
    val persistedTheme by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val persistedLanguage by themePrefs.appLanguageFlow.collectAsStateWithLifecycle(initialValue = AppLanguage.BN)
    val persistedSession by themePrefs.authSessionFlow.collectAsStateWithLifecycle(initialValue = null)
    val currentUser by AuthManager.authStateFlow(firebaseAuth)
        .collectAsStateWithLifecycle(initialValue = firebaseAuth?.currentUser)

    val scope = rememberCoroutineScope()
    val lifecycleOwner = LocalLifecycleOwner.current

    var autoLaunchedInstallerPath by remember { mutableStateOf<String?>(null) }
    var offlineStudyMode by remember { mutableStateOf(false) }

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
            unknownSourcesLauncher.launch(ApkInstaller.buildUnknownAppSourcesIntent(context))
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

    // Retry automatic release check on foreground resume so logged-in users are locked immediately when a new update publishes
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

    // Auto-launch Android package installer or permission settings when ready.
    LaunchedEffect(updateUiState) {
        when (val state = updateUiState) {
            is AppUpdateUiState.ReadyToInstall -> {
                if (autoLaunchedInstallerPath != state.apkFile.absolutePath) {
                    autoLaunchedInstallerPath = state.apkFile.absolutePath
                    launchVerifiedApkInstaller(state.apkFile)
                }
            }
            is AppUpdateUiState.PermissionRequired -> {
                unknownSourcesLauncher.launch(ApkInstaller.buildUnknownAppSourcesIntent(context))
            }
            is AppUpdateUiState.Downloading -> {
                autoLaunchedInstallerPath = null
            }
            else -> Unit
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
                latestAvailableRelease != null || ((!activeSession.isLoggedIn || firebaseAuth == null) && !offlineStudyMode) -> {
                    AuthScreen(
                        themePrefs = themePrefs,
                        validatedRelease = latestAvailableRelease,
                        updateUiState = updateUiState,
                        isFirebaseConfigured = firebaseAuth != null,
                        onRequestApkUpdate = { release ->
                            val ready = updateUiState as? AppUpdateUiState.ReadyToInstall
                            if (ready != null && ready.release.versionCode == release.versionCode) {
                                launchVerifiedApkInstaller(ready.apkFile)
                            } else {
                                updateViewModel.startDownload(release)
                            }
                        },
                        onInstallVerifiedApk = { apkFile -> launchVerifiedApkInstaller(apkFile) },
                        onOpenUnknownSourcesSettings = {
                            unknownSourcesLauncher.launch(ApkInstaller.buildUnknownAppSourcesIntent(context))
                        },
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
                            networkMonitor = networkMonitor,
                            onExitOfflineMode = { offlineStudyMode = false }
                        )
                    }
                }
            }


        }
    }
}

@Composable
private fun NetVivaMainShell(
    activeSession: PersistedAuthSession,
    firebaseAuth: FirebaseAuth?,
    firebaseUser: FirebaseUser?,
    themePrefs: ThemePreferences,
    networkMonitor: NetworkMonitor,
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
                    currentUserId = currentUserId,
                    isOnline = networkMonitor.isOnline,
                    isOnlineNow = networkMonitor::isCurrentlyOnline,
                    firebaseAuth = firebaseAuth
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) {
        runCatching { CredentialManager.create(context) }.getOrNull()
    }
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()

    LaunchedEffect(isOnline, currentUserId, firebaseAuth, firebaseUser, credentialManager) {
        if (isOnline && firebaseAuth != null && firebaseUser == null && credentialManager != null) {
            AuthManager.attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = {},
                onUnauthenticated = {}
            )
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_NETWORKING

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val appLanguage by viewModel.appLanguage.collectAsStateWithLifecycle()

    val userProfileState by viewModel.userProfileState.collectAsStateWithLifecycle()
    val examAttemptsState by viewModel.examAttemptsState.collectAsStateWithLifecycle()
    val bookmarkedIds by viewModel.bookmarkedIds.collectAsStateWithLifecycle()
    val attemptedIds by viewModel.attemptedIds.collectAsStateWithLifecycle()
    val readIds by viewModel.readIds.collectAsStateWithLifecycle()
    val readArchiveQuestions by viewModel.readArchiveQuestions.collectAsStateWithLifecycle()
    val totalReadCount by viewModel.totalReadCount.collectAsStateWithLifecycle()
    val readTrackFilter by viewModel.readTrackFilter.collectAsStateWithLifecycle()
    val readTopicFilter by viewModel.readTopicFilter.collectAsStateWithLifecycle()
    val readSearchQuery by viewModel.readSearchQuery.collectAsStateWithLifecycle()

    val unseenExamCount by viewModel.unseenExamCount.collectAsStateWithLifecycle()
    val netTotalQuestions by viewModel.netTotalQuestionCount.collectAsStateWithLifecycle()
    val opTotalQuestions by viewModel.opTotalQuestionCount.collectAsStateWithLifecycle()
    val netTopicCounts by viewModel.netTopicCounts.collectAsStateWithLifecycle()
    val opTopicCounts by viewModel.opTopicCounts.collectAsStateWithLifecycle()

    val netFilter by viewModel.netFilter.collectAsStateWithLifecycle()
    val netQuestions by viewModel.netQuestions.collectAsStateWithLifecycle()
    val netFilteredCount by viewModel.netFilteredCount.collectAsStateWithLifecycle()
    val opFilter by viewModel.opFilter.collectAsStateWithLifecycle()
    val opQuestions by viewModel.opQuestions.collectAsStateWithLifecycle()
    val opFilteredCount by viewModel.opFilteredCount.collectAsStateWithLifecycle()

    val netFormulas by viewModel.netFormulas.collectAsStateWithLifecycle()
    val netFormulaTopic by viewModel.netFormulaTopic.collectAsStateWithLifecycle()
    val netFormulaQuery by viewModel.netFormulaQuery.collectAsStateWithLifecycle()
    val opFormulas by viewModel.opFormulas.collectAsStateWithLifecycle()
    val opFormulaTopic by viewModel.opFormulaTopic.collectAsStateWithLifecycle()
    val opFormulaQuery by viewModel.opFormulaQuery.collectAsStateWithLifecycle()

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
    val activeEmail = profileData?.email?.ifBlank { null }
        ?: firebaseUser?.email?.ifBlank { null }
        ?: activeSession.email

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
                    themeMode = themeMode,
                    appLanguage = appLanguage,
                    onToggleTheme = {
                        val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        viewModel.setThemeMode(next)
                    },
                    onToggleLanguage = viewModel::toggleAppLanguage,
                    onSignOut = {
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
                    Box(modifier = Modifier.weight(1f)) {
                        NavHost(
                            navController = navController,
                            startDestination = ROUTE_NETWORKING
                        ) {
                            composable(ROUTE_NETWORKING) {
                                TrackHubScreen(
                                    track = StudyTrack.NETWORKING,
                                    displayName = displayName,
                                    totalTrackQuestions = netTotalQuestions,
                                    trackReadCount = totalReadCount,
                                    bookmarkCount = bookmarkedIds.size,
                                    studentLevel = studentLevel,
                                    topicCounts = netTopicCounts,
                                    filterState = netFilter,
                                    questions = netQuestions,
                                    filteredMatchedCount = netFilteredCount,
                                    bookmarkedIds = bookmarkedIds,
                                    attemptedIds = attemptedIds,
                                    readIds = readIds,
                                    formulas = netFormulas,
                                    formulaTopic = netFormulaTopic,
                                    formulaQuery = netFormulaQuery,
                                    subnetIp = subnetIp,
                                    subnetPrefix = subnetPrefix,
                                    subnetResult = subnetResult,
                                    packetBytes = packetBytes,
                                    bandwidthMbps = bandwidthMbps,
                                    distanceKm = distanceKm,
                                    delayResult = delayResult,
                                    onUpdateFilter = { transform ->
                                        viewModel.updateTrackFilter(StudyTrack.NETWORKING, transform)
                                    },
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onToggleRead = viewModel::toggleReadQuestion,
                                    onIpChange = viewModel::updateSubnetIp,
                                    onPrefixChange = viewModel::updateSubnetPrefix,
                                    onDelayInputChange = viewModel::updateDelayInputs,
                                    onFormulaTopicChange = viewModel::updateNetFormulaTopic,
                                    onFormulaQueryChange = viewModel::updateNetFormulaQuery,
                                    onStartTrackExam = { trackKey ->
                                        viewModel.updateExamConfig(track = trackKey)
                                        navigateToTab(ROUTE_EXAM)
                                    }
                                )
                            }
                            composable(ROUTE_OPERATOR) {
                                TrackHubScreen(
                                    track = StudyTrack.COMPUTER_OPERATOR,
                                    displayName = displayName,
                                    totalTrackQuestions = opTotalQuestions,
                                    trackReadCount = totalReadCount,
                                    bookmarkCount = bookmarkedIds.size,
                                    studentLevel = studentLevel,
                                    topicCounts = opTopicCounts,
                                    filterState = opFilter,
                                    questions = opQuestions,
                                    filteredMatchedCount = opFilteredCount,
                                    bookmarkedIds = bookmarkedIds,
                                    attemptedIds = attemptedIds,
                                    readIds = readIds,
                                    formulas = opFormulas,
                                    formulaTopic = opFormulaTopic,
                                    formulaQuery = opFormulaQuery,
                                    onUpdateFilter = { transform ->
                                        viewModel.updateTrackFilter(StudyTrack.COMPUTER_OPERATOR, transform)
                                    },
                                    onToggleBookmark = viewModel::toggleBookmark,
                                    onToggleRead = viewModel::toggleReadQuestion,
                                    onFormulaTopicChange = viewModel::updateOpFormulaTopic,
                                    onFormulaQueryChange = viewModel::updateOpFormulaQuery,
                                    onStartTrackExam = { trackKey ->
                                        viewModel.updateExamConfig(track = trackKey)
                                        navigateToTab(ROUTE_EXAM)
                                    }
                                )
                            }
                            composable(ROUTE_READ) {
                                ReadArchiveScreen(
                                    activeEmail = activeEmail,
                                    readItems = readArchiveQuestions,
                                    totalReadCount = totalReadCount,
                                    trackFilter = readTrackFilter,
                                    topicFilter = readTopicFilter,
                                    searchQuery = readSearchQuery,
                                    isOnline = isOnline,
                                    pendingSyncCount = pendingSyncCount,
                                    onTrackFilterChange = viewModel::updateReadTrackFilter,
                                    onTopicFilterChange = viewModel::updateReadTopicFilter,
                                    onSearchChange = viewModel::updateReadSearchQuery,
                                    onMarkUnread = viewModel::markQuestionUnread
                                )
                            }
                            composable(ROUTE_EXAM) {
                                ExamScreen(
                                    displayName = displayName,
                                    studentLevel = studentLevel,
                                    examState = examUiState,
                                    unseenCountForConfig = unseenExamCount,
                                    attemptedTotalCount = attemptedIds.size,
                                    readIds = readIds,
                                    isOnline = isOnline,
                                    pendingSyncCount = pendingSyncCount,
                                    onUpdateConfig = viewModel::updateExamConfig,
                                    onStartExam = viewModel::startTimedExam,
                                    onSelectAnswer = viewModel::selectExamAnswer,
                                    onUpdateWrittenAnswer = viewModel::updateWrittenAnswer,
                                    onGoToQuestion = viewModel::goToExamQuestion,
                                    onSubmitExam = viewModel::submitExam,
                                    onToggleResultOutcome = viewModel::toggleResultQuestionOutcome,
                                    onGradeWithAi = viewModel::gradeSingleQuestionWithAi,
                                    onRegradeAllWithAi = viewModel::regradeAllWrittenWithAi,
                                    onToggleRead = viewModel::toggleReadQuestion,
                                    onResetExam = viewModel::resetExamToSetup,
                                    onOpenProgressReport = { navigateToTab(ROUTE_REPORTS) }
                                )
                            }
                            composable(ROUTE_REPORTS) {
                                ProgressReportScreen(
                                    attemptsState = examAttemptsState,
                                    studentLevel = studentLevel,
                                    isOnline = isOnline,
                                    pendingSyncCount = pendingSyncCount,
                                    onStartExamClick = { navigateToTab(ROUTE_EXAM) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

}
