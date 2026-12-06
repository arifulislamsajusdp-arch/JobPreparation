package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.outlined.Assessment
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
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
import com.example.data.local.ThemePreferences
import com.example.data.remote.AuthManager
import com.example.data.remote.UserProgressRepository
import com.example.data.sync.GitHubSyncService
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ExamScreen
import com.example.ui.screens.FormulaLabScreen
import com.example.ui.screens.ProgressReportScreen
import com.example.ui.screens.QuestionBankScreen
import com.example.ui.screens.SyncAndProfileSheet
import com.example.ui.screens.UserHeaderBar
import com.example.ui.theme.NetVivaTheme
import com.example.ui.theme.ThemeMode
import com.example.ui.viewmodel.NetVivaViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

const val ROUTE_DASHBOARD = "dashboard"
const val ROUTE_QUESTIONS = "questions"
const val ROUTE_LAB = "formula_lab"
const val ROUTE_EXAM = "exam"
const val ROUTE_REPORTS = "reports"

private data class NavTabItem(
    val route: String,
    val labelBn: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val navTabs = listOf(
    NavTabItem(
        route = ROUTE_DASHBOARD,
        labelBn = "হোম",
        selectedIcon = Icons.Rounded.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_home"
    ),
    NavTabItem(
        route = ROUTE_QUESTIONS,
        labelBn = "প্রশ্নব্যাংক",
        selectedIcon = Icons.AutoMirrored.Rounded.MenuBook,
        unselectedIcon = Icons.AutoMirrored.Outlined.MenuBook,
        testTag = "nav_questions"
    ),
    NavTabItem(
        route = ROUTE_LAB,
        labelBn = "ফর্মুলা",
        selectedIcon = Icons.Rounded.Calculate,
        unselectedIcon = Icons.Outlined.Calculate,
        testTag = "nav_lab"
    ),
    NavTabItem(
        route = ROUTE_EXAM,
        labelBn = "এক্সাম",
        selectedIcon = Icons.Rounded.Timer,
        unselectedIcon = Icons.Outlined.Timer,
        testTag = "nav_exam"
    ),
    NavTabItem(
        route = ROUTE_REPORTS,
        labelBn = "রিপোর্ট",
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

@Composable
fun NetVivaRootApp() {
    val context = LocalContext.current
    val themePrefs = remember(context) { ThemePreferences(context) }
    val persistedTheme by themePrefs.themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val currentUser by AuthManager.authStateFlow(Firebase.auth)
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    NetVivaTheme(themeMode = persistedTheme) {
        val user = currentUser
        if (user == null) {
            AuthScreen(
                onAuthSuccess = { /* AuthStateListener updates currentUser reactively */ }
            )
        } else {
            key(user.uid) {
                NetVivaMainShell(
                    firebaseUser = user,
                    themePrefs = themePrefs
                )
            }
        }
    }
}

@Composable
private fun NetVivaMainShell(
    firebaseUser: FirebaseUser,
    themePrefs: ThemePreferences
) {
    val currentUserId = firebaseUser.uid
    val viewModel: NetVivaViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestoreDb = FirebaseFirestore.getInstance(databaseId)
                val roomDb = NetVivaDatabase.getInstance(app)
                NetVivaViewModel(
                    dao = roomDb.netVivaDao(),
                    userRepo = UserProgressRepository(firestoreDb),
                    syncService = GitHubSyncService(),
                    themePrefs = themePrefs,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    var showSyncSheet by remember { mutableStateOf(false) }

    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val syncState by viewModel.syncState.collectAsStateWithLifecycle()
    val githubUrl by viewModel.githubSyncUrl.collectAsStateWithLifecycle()
    val syncedVersion by viewModel.syncedVersion.collectAsStateWithLifecycle()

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
        ?: firebaseUser.displayName
        ?: "NetViva শিক্ষার্থী"
    val email = profileData?.email?.ifBlank { null }
        ?: firebaseUser.email
        ?: ""
    val photoUrl = profileData?.photoUrl?.ifBlank { null }
        ?: firebaseUser.photoUrl?.toString()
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
                    syncState = syncState,
                    onToggleTheme = {
                        val next = if (themeMode == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
                        viewModel.setThemeMode(next)
                    },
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
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn
                                    )
                                },
                                label = {
                                    Text(
                                        text = tab.labelBn,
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
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelBn
                                    )
                                },
                                label = { Text(tab.labelBn) },
                                modifier = Modifier.testTag(tab.testTag)
                            )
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

    if (showSyncSheet) {
        SyncAndProfileSheet(
            displayName = displayName,
            email = email,
            currentThemeMode = themeMode,
            currentGithubUrl = githubUrl,
            syncedVersion = syncedVersion,
            syncState = syncState,
            onDismiss = { showSyncSheet = false },
            onSelectTheme = viewModel::setThemeMode,
            onSyncNow = { url -> viewModel.syncFromGitHub(url, silent = false) },
            onSignOut = {
                showSyncSheet = false
                AuthManager.signOut(credentialManager, scope)
            }
        )
    }
}
