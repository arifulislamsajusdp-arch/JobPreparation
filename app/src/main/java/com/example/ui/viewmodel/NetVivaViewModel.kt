package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AttemptedQuestionEntity
import com.example.data.local.BookmarkEntity
import com.example.data.local.ExamAttemptEntity
import com.example.data.local.FormulaEntity
import com.example.data.local.NetTopic
import com.example.data.local.NetVivaDao
import com.example.data.local.QuestionEntity
import com.example.data.local.QuestionType
import com.example.data.local.ReadQuestionEntity
import com.example.data.local.SeedFormulas
import com.example.data.local.SeedNetworkingGranularQuestions
import com.example.data.local.SeedOperatorFormulas
import com.example.data.local.SeedOperatorQuestions
import com.example.data.local.SeedProtocolPortsQuestions
import com.example.data.local.SeedQuestionsPart1
import com.example.data.local.SeedQuestionsPart2
import com.example.data.local.SeedQuestionsPart3
import com.example.data.local.StudyTrack
import com.example.data.local.SyncStatus
import com.example.data.local.ThemePreferences
import com.example.data.local.TopicCountRow
import com.example.data.remote.AttemptedQuestionInput
import com.example.data.remote.ExamAttempt
import com.example.data.remote.UserProfile
import com.example.data.remote.UserProgressRepository
import com.example.data.sync.GitHubSyncService
import com.example.domain.DelayResult
import com.example.domain.HybridAnswerGrader
import com.example.domain.SkillLevelCalculator
import com.example.domain.StudentSkillLevel
import com.example.domain.SubnetCalculator
import com.example.domain.SubnetResult
import com.example.domain.ProceduralQuestionGenerator
import com.example.domain.VirtualExamDeck
import com.example.domain.WrittenGradeResult
import com.example.ui.theme.AppLanguage
import com.example.ui.theme.ThemeMode
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class NetVivaViewModel(
    private val dao: NetVivaDao,
    private val userRepo: UserProgressRepository,
    @Suppress("unused") private val syncService: GitHubSyncService,
    private val themePrefs: ThemePreferences,
    val currentUserId: String,
    val isOnline: StateFlow<Boolean> = MutableStateFlow(true),
    private val isOnlineNow: () -> Boolean = { isOnline.value },
    private val firebaseAuth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull(),
    private val answerGrader: HybridAnswerGrader = HybridAnswerGrader(isOnlineProvider = isOnlineNow)
) : ViewModel() {

    private val syncMutex = Mutex()

    // Separate independent browse filters for Networking and Computer Operator tabs
    private val _netFilter = MutableStateFlow(TrackBrowseFilter())
    val netFilter: StateFlow<TrackBrowseFilter> = _netFilter.asStateFlow()

    private val _opFilter = MutableStateFlow(TrackBrowseFilter())
    val opFilter: StateFlow<TrackBrowseFilter> = _opFilter.asStateFlow()

    // Read Archive ("পড়া হয়েছে") filter state
    private val _readTrackFilter = MutableStateFlow("ALL")
    val readTrackFilter: StateFlow<String> = _readTrackFilter.asStateFlow()

    private val _readTopicFilter = MutableStateFlow("ALL")
    val readTopicFilter: StateFlow<String> = _readTopicFilter.asStateFlow()

    private val _readSearchQuery = MutableStateFlow("")
    val readSearchQuery: StateFlow<String> = _readSearchQuery.asStateFlow()

    // Formula Lab state (Networking + Computer Operator)
    private val _netFormulaTopic = MutableStateFlow("ALL")
    val netFormulaTopic: StateFlow<String> = _netFormulaTopic.asStateFlow()

    private val _netFormulaQuery = MutableStateFlow("")
    val netFormulaQuery: StateFlow<String> = _netFormulaQuery.asStateFlow()

    private val _opFormulaTopic = MutableStateFlow("ALL")
    val opFormulaTopic: StateFlow<String> = _opFormulaTopic.asStateFlow()

    private val _opFormulaQuery = MutableStateFlow("")
    val opFormulaQuery: StateFlow<String> = _opFormulaQuery.asStateFlow()

    // Subnet & Delay Lab state (Networking)
    private val _subnetIp = MutableStateFlow("192.168.10.25")
    val subnetIp: StateFlow<String> = _subnetIp.asStateFlow()

    private val _subnetPrefix = MutableStateFlow(26)
    val subnetPrefix: StateFlow<Int> = _subnetPrefix.asStateFlow()

    val subnetResult: StateFlow<SubnetResult> = combine(_subnetIp, _subnetPrefix) { ip, prefix ->
        SubnetCalculator.calculate(ip, prefix)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SubnetCalculator.calculate("192.168.10.25", 26)
    )

    private val _packetBytes = MutableStateFlow("1500")
    val packetBytes: StateFlow<String> = _packetBytes.asStateFlow()

    private val _bandwidthMbps = MutableStateFlow("10")
    val bandwidthMbps: StateFlow<String> = _bandwidthMbps.asStateFlow()

    private val _distanceKm = MutableStateFlow("10")
    val distanceKm: StateFlow<String> = _distanceKm.asStateFlow()

    val delayResult: StateFlow<DelayResult> = combine(
        _packetBytes,
        _bandwidthMbps,
        _distanceKm
    ) { bytesStr, bwStr, distStr ->
        SubnetCalculator.calculateDelay(
            packetBytes = bytesStr.toDoubleOrNull() ?: 1500.0,
            bandwidthMbps = bwStr.toDoubleOrNull() ?: 10.0,
            distanceKm = distStr.toDoubleOrNull() ?: 10.0
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = SubnetCalculator.calculateDelay(1500.0, 10.0, 10.0)
    )

    // Timed Exam State
    private val _examUiState = MutableStateFlow(ExamUiState())
    val examUiState: StateFlow<ExamUiState> = _examUiState.asStateFlow()
    private var examTimerJob: Job? = null
    private var aiGradingJob: Job? = null
    private var saveReviewJob: Job? = null
    private var lastSavedAttemptId: String? = null
    private var lastSavedAttemptCreatedAtMs: Long? = null

    // Theme & Language
    val themeMode: StateFlow<ThemeMode> = themePrefs.themeModeFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ThemeMode.SYSTEM)

    val appLanguage: StateFlow<AppLanguage> = themePrefs.appLanguageFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), AppLanguage.BN)

    // Pending offline sync count
    val pendingSyncCount: StateFlow<Int> = dao.observePendingSyncCount(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    // Profile stream (gracefully falls back to null offline)
    val userProfileState: StateFlow<UiState<UserProfile?>> = userRepo.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Profile offline or error", firestoreError ?: error)
            emit(UiState.Success(null))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Success(null))

    // Room-first Exam Attempts (works 100% offline & syncs seamlessly with Firestore)
    val examAttemptsState: StateFlow<UiState<List<ExamAttempt>>> = dao.observeExamAttempts(currentUserId)
        .map<List<ExamAttemptEntity>, UiState<List<ExamAttempt>>> { entities ->
            UiState.Success(entities.map { it.toExamAttempt() })
        }
        .catch { error ->
            if (error is CancellationException) throw error
            Log.w(TAG, "Error observing local exam attempts", error)
            emit(UiState.Success(emptyList()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), UiState.Loading)

    val studentLevel: StateFlow<StudentSkillLevel> = examAttemptsState
        .map { state ->
            val attempts = (state as? UiState.Success)?.data ?: emptyList()
            SkillLevelCalculator.fromAttempts(attempts)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = SkillLevelCalculator.fromAttempts(emptyList())
        )

    // Room-first Bookmarks
    val bookmarkedIds: StateFlow<Set<String>> = dao.observeBookmarkedIds(currentUserId)
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    // Local / User Attempted & Read Question IDs
    val attemptedIds: StateFlow<Set<String>> = dao.observeAttemptedQuestionIds(currentUserId)
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val readIds: StateFlow<Set<String>> = dao.observeReadQuestionIds(currentUserId)
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptySet())

    val readArchiveQuestions: StateFlow<List<ReadQuestionEntity>> = combine(
        _readTrackFilter,
        _readTopicFilter,
        _readSearchQuery
    ) { track, topic, q ->
        Triple(track, topic, q.trim())
    }.flatMapLatest { (track, topic, query) ->
        dao.observeReadQuestions(currentUserId, track, topic, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val totalReadCount: StateFlow<Int> = dao.observeReadCount(currentUserId, "ALL")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    // Track counts & question lists (2,000,000,000 offline questions per track)
    val netTotalQuestionCount: StateFlow<Int> = dao.observeTotalQuestionCount(StudyTrack.NETWORKING.key)
        .map { maxOf(it, OFFLINE_POOL_PER_TRACK) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OFFLINE_POOL_PER_TRACK)

    val opTotalQuestionCount: StateFlow<Int> = dao.observeTotalQuestionCount(StudyTrack.COMPUTER_OPERATOR.key)
        .map { maxOf(it, OFFLINE_POOL_PER_TRACK) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OFFLINE_POOL_PER_TRACK)

    val netTopicCounts: StateFlow<List<TopicCountRow>> = dao.observeTopicCounts(StudyTrack.NETWORKING.key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val opTopicCounts: StateFlow<List<TopicCountRow>> = dao.observeTopicCounts(StudyTrack.COMPUTER_OPERATOR.key)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val netBrowsePage: StateFlow<Pair<List<QuestionEntity>, Int>> = combine(
        _netFilter.flatMapLatest { f ->
            dao.observeFilteredQuestions(
                userId = currentUserId,
                track = StudyTrack.NETWORKING.key,
                topic = f.selectedTopic,
                type = f.selectedType,
                difficulty = f.selectedDifficulty,
                attemptedFilter = f.attemptedFilter,
                readFilter = f.readFilter,
                searchQuery = "",
                limit = 500
            )
        },
        _netFilter,
        bookmarkedIds,
        attemptedIds,
        readIds
    ) { curatedList, filter, savedIds, attemptedSet, readSet ->
        buildOfflineTrackPage(
            trackKey = StudyTrack.NETWORKING.key,
            curatedList = curatedList,
            filter = filter,
            savedIds = savedIds,
            attemptedSet = attemptedSet,
            readSet = readSet
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            emptyList<QuestionEntity>() to OFFLINE_POOL_PER_TRACK
        )

    val netFilteredCount: StateFlow<Int> = netBrowsePage
        .map { it.second }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OFFLINE_POOL_PER_TRACK)

    val netQuestions: StateFlow<List<QuestionEntity>> = netBrowsePage
        .map { it.first }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private val opBrowsePage: StateFlow<Pair<List<QuestionEntity>, Int>> = combine(
        _opFilter.flatMapLatest { f ->
            dao.observeFilteredQuestions(
                userId = currentUserId,
                track = StudyTrack.COMPUTER_OPERATOR.key,
                topic = f.selectedTopic,
                type = f.selectedType,
                difficulty = f.selectedDifficulty,
                attemptedFilter = f.attemptedFilter,
                readFilter = f.readFilter,
                searchQuery = "",
                limit = 500
            )
        },
        _opFilter,
        bookmarkedIds,
        attemptedIds,
        readIds
    ) { curatedList, filter, savedIds, attemptedSet, readSet ->
        buildOfflineTrackPage(
            trackKey = StudyTrack.COMPUTER_OPERATOR.key,
            curatedList = curatedList,
            filter = filter,
            savedIds = savedIds,
            attemptedSet = attemptedSet,
            readSet = readSet
        )
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            emptyList<QuestionEntity>() to OFFLINE_POOL_PER_TRACK
        )

    val opFilteredCount: StateFlow<Int> = opBrowsePage
        .map { it.second }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), OFFLINE_POOL_PER_TRACK)

    val opQuestions: StateFlow<List<QuestionEntity>> = opBrowsePage
        .map { it.first }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    private fun matchesSearchTokens(q: QuestionEntity, query: String): Boolean {
        val rawTokens = query.trim().lowercase()
            .split(Regex("[\\s,+]+"))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        if (rawTokens.isEmpty()) return true
        val haystack = buildString {
            append(q.questionBn).append(' ')
            append(q.answerBn).append(' ')
            append(q.explanationBn).append(' ')
            append(q.englishFormulaOrCli).append(' ')
            append(q.keywordsEnOrBn).append(' ')
            append(q.tags).append(' ')
            append(q.topic)
        }.lowercase()
        return rawTokens.all { token ->
            if (haystack.contains(token)) {
                true
            } else {
                when (token) {
                    "number", "numbers" -> haystack.contains("নম্বর") || haystack.contains("port")
                    "why", "keno" -> haystack.contains("কেন") || haystack.contains("why")
                    "multiple", "ekadhik" -> haystack.contains("একাধিক") || haystack.contains("multiple")
                    "all", "sob" -> haystack.contains("সকল") || haystack.contains("সব") || haystack.contains("port")
                    else -> false
                }
            }
        }
    }

    private fun buildOfflineTrackPage(
        trackKey: String,
        curatedList: List<QuestionEntity>,
        filter: TrackBrowseFilter,
        savedIds: Set<String>,
        attemptedSet: Set<String>,
        readSet: Set<String>
    ): Pair<List<QuestionEntity>, Int> {
        val query = filter.searchQuery.trim()
        val matchingCurated = if (query.isBlank()) {
            curatedList
        } else {
            curatedList.filter { matchesSearchTokens(it, query) }
        }

        if (filter.bookmarkedOnly) {
            val saved = matchingCurated.filter { q ->
                val safeId = sanitizeDocId(q.id)
                q.id in savedIds || safeId in savedIds
            }
            return saved.take(filter.limit.coerceIn(30, 250)) to saved.size
        }

        val pageLimit = filter.limit.coerceIn(30, 150)
        val pageStart = filter.pageStart.coerceIn(0, OFFLINE_POOL_PER_TRACK - 1)
        val seed = stableBrowseSeed(
            trackKey = trackKey,
            topic = filter.selectedTopic,
            type = filter.selectedType,
            difficulty = filter.selectedDifficulty
        )

        if (query.isBlank() && filter.attemptedFilter == "ALL" && filter.readFilter == "ALL") {
            val windowEnd = minOf(OFFLINE_POOL_PER_TRACK.toLong(), pageStart.toLong() + pageLimit.toLong()).toInt()
            val results = ArrayList<QuestionEntity>(windowEnd - pageStart)
            for (idx in pageStart until windowEnd) {
                if (idx < matchingCurated.size) {
                    results.add(matchingCurated[idx])
                } else {
                    results.add(
                        ProceduralQuestionGenerator.generateIndexedQuestion(
                            id = "vbank_${trackKey.lowercase()}_${filter.selectedTopic.lowercase()}_${filter.selectedType.lowercase()}_${filter.selectedDifficulty.lowercase()}_$idx",
                            trackFilter = trackKey,
                            topicFilter = filter.selectedTopic,
                            difficultyFilter = filter.selectedDifficulty,
                            forcedTypeKey = filter.selectedType,
                            seed = seed,
                            index = idx.toLong()
                        )
                    )
                }
            }
            return results to maxOf(matchingCurated.size, OFFLINE_POOL_PER_TRACK)
        }

        if (filter.attemptedFilter == "ATTEMPTED" || filter.readFilter == "READ") {
            return matchingCurated.take(pageLimit) to matchingCurated.size
        }

        val results = matchingCurated.drop(pageStart).take(pageLimit).toMutableList()
        var hasMoreSearchMatches = matchingCurated.drop(pageStart).size > pageLimit
        if (results.size >= pageLimit && hasMoreSearchMatches) {
            return results to maxOf(matchingCurated.size, pageStart + results.size + 30)
        }

        val maxScan = if (query.isNotBlank()) 3500 else pageLimit * 3
        val scanBase = maxOf(pageStart, matchingCurated.size)
        var scanned = 0
        var offset = 0
        while (scanned < maxScan) {
            val idx = scanBase + offset
            if (idx >= OFFLINE_POOL_PER_TRACK) break
            offset++
            scanned++
            val candidate = ProceduralQuestionGenerator.generateIndexedQuestion(
                id = "vbank_${trackKey.lowercase()}_${filter.selectedTopic.lowercase()}_${filter.selectedType.lowercase()}_${filter.selectedDifficulty.lowercase()}_$idx",
                trackFilter = trackKey,
                topicFilter = filter.selectedTopic,
                difficultyFilter = filter.selectedDifficulty,
                forcedTypeKey = filter.selectedType,
                seed = seed,
                index = idx.toLong()
            )
            val safeId = sanitizeDocId(candidate.id)
            if (filter.attemptedFilter == "UNSEEN" && (candidate.id in attemptedSet || safeId in attemptedSet)) continue
            if (filter.readFilter == "UNREAD" && (candidate.id in readSet || safeId in readSet)) continue
            if (query.isNotBlank() && !matchesSearchTokens(candidate, query)) continue

            if (results.size < pageLimit) {
                results.add(candidate)
            } else {
                hasMoreSearchMatches = true
                break
            }
        }
        val totalMatched = if (query.isNotBlank()) {
            if (hasMoreSearchMatches) pageStart + results.size + 30 else pageStart + results.size
        } else {
            OFFLINE_POOL_PER_TRACK
        }
        return results to totalMatched
    }

    val netFormulas: StateFlow<List<FormulaEntity>> = combine(_netFormulaTopic, _netFormulaQuery) { t, q ->
        t to q.trim()
    }.flatMapLatest { (topic, query) ->
        dao.observeFormulas(StudyTrack.NETWORKING.key, topic, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val opFormulas: StateFlow<List<FormulaEntity>> = combine(_opFormulaTopic, _opFormulaQuery) { t, q ->
        t to q.trim()
    }.flatMapLatest { (topic, query) ->
        dao.observeFormulas(StudyTrack.COMPUTER_OPERATOR.key, topic, query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), emptyList())

    val unseenExamCount: StateFlow<Int> = _examUiState
        .map { Triple(it.configTrack, it.configTopic, it.configDifficulty) }
        .distinctUntilChanged()
        .flatMapLatest { (track, topic, diff) ->
            dao.observeUnattemptedCountForExam(currentUserId, track, topic, diff, ExamMode.MIXED.key)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), 0)

    init {
        bootstrapContent()
        if (firebaseAuth != null) {
            syncAttemptedQuestionsFromCloud()
            syncReadQuestionsFromCloud()
            syncBookmarksFromCloud()
            syncExamAttemptsFromCloud()
            observeConnectivityAndAuthSync()
        }
    }

    private fun observeConnectivityAndAuthSync() {
        val auth = firebaseAuth ?: return
        val authFlow = flowOf(auth.currentUser)
        viewModelScope.launch {
            combine(isOnline, authFlow) { online, user ->
                online to user
            }
                .distinctUntilChanged { old, new ->
                    old.first == new.first && old.second?.uid == new.second?.uid
                }
                .collect { (online, user) ->
                    if (online && user != null && user.uid == currentUserId) {
                        userRepo.ensureUserProfile(user)
                        userRepo.syncPublicQuestionsFromFirestore(dao)
                        flushPendingSyncToCloud()
                    }
                }
        }
    }

    private fun bootstrapContent() {
        viewModelScope.launch {
            val allQuestions = SeedQuestionsPart1.items +
                SeedQuestionsPart2.items +
                SeedQuestionsPart3.items +
                SeedProtocolPortsQuestions.items +
                SeedNetworkingGranularQuestions.items +
                SeedOperatorQuestions.items
            dao.upsertQuestions(allQuestions)
            val allFormulas = SeedFormulas.items + SeedOperatorFormulas.items
            dao.upsertFormulas(allFormulas)
        }
    }

    private fun syncAttemptedQuestionsFromCloud() {
        viewModelScope.launch {
            userRepo.observeAttemptedQuestions(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error syncing attempted questions from Firestore", firestoreError ?: error)
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        val localMap = dao.getAllAttemptedOnce(currentUserId).associateBy { it.questionId }
                        val toUpsert = records.mapNotNull { rec ->
                            val existing = localMap[rec.questionId]
                            if (existing != null && existing.syncState != SyncStatus.SYNCED) {
                                null
                            } else {
                                AttemptedQuestionEntity(
                                    userId = currentUserId,
                                    questionId = rec.questionId,
                                    topic = rec.topic,
                                    questionType = rec.questionType,
                                    attemptCount = rec.attemptCount.toInt().coerceAtLeast(1),
                                    lastCorrect = rec.lastCorrect,
                                    lastAttemptedAtMs = rec.lastAttemptedAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    syncState = SyncStatus.SYNCED
                                )
                            }
                        }
                        if (toUpsert.isNotEmpty()) {
                            dao.upsertAttemptedQuestions(toUpsert)
                        }
                    }
                }
        }
    }

    private fun syncReadQuestionsFromCloud() {
        viewModelScope.launch {
            userRepo.observeReadQuestions(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error syncing read questions from Firestore", firestoreError ?: error)
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        val localMap = dao.getAllReadOnce(currentUserId).associateBy { it.questionId }
                        val toUpsert = records.mapNotNull { rec ->
                            val existing = localMap[rec.questionId]
                            if (existing != null && existing.syncState != SyncStatus.SYNCED) {
                                null
                            } else {
                                ReadQuestionEntity(
                                    userId = currentUserId,
                                    questionId = rec.questionId,
                                    track = rec.track,
                                    topic = rec.topic,
                                    questionType = rec.questionType,
                                    difficulty = rec.difficulty,
                                    questionBn = rec.questionBn,
                                    answerBn = rec.answerBn,
                                    explanationBn = rec.explanationBn,
                                    englishFormulaOrCli = rec.englishFormulaOrCli,
                                    readAtMs = rec.readAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    syncState = SyncStatus.SYNCED
                                )
                            }
                        }
                        if (toUpsert.isNotEmpty()) {
                            dao.upsertReadQuestions(toUpsert)
                        }
                    }
                }
        }
    }

    private fun syncBookmarksFromCloud() {
        viewModelScope.launch {
            userRepo.observeBookmarks(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error syncing bookmarks from Firestore", firestoreError ?: error)
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        val localMap = dao.getAllBookmarksOnce(currentUserId).associateBy { it.questionId }
                        val toUpsert = records.mapNotNull { rec ->
                            val safeId = sanitizeDocId(rec.questionId.ifBlank { rec.id })
                            val existing = localMap[safeId]
                            if (existing != null && existing.syncState != SyncStatus.SYNCED) {
                                null
                            } else {
                                BookmarkEntity(
                                    userId = currentUserId,
                                    questionId = safeId,
                                    topic = rec.topic.ifBlank { "OSI" },
                                    createdAtMs = rec.createdAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    syncState = SyncStatus.SYNCED
                                )
                            }
                        }
                        if (toUpsert.isNotEmpty()) {
                            dao.upsertBookmarks(toUpsert)
                        }
                    }
                }
        }
    }

    private fun syncExamAttemptsFromCloud() {
        viewModelScope.launch {
            userRepo.observeExamAttempts(currentUserId)
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error syncing exam attempts from Firestore", firestoreError ?: error)
                }
                .collect { records ->
                    if (records.isNotEmpty()) {
                        val localMap = dao.getAllExamAttemptsOnce(currentUserId).associateBy { it.id }
                        val toUpsert = records.mapNotNull { rec ->
                            if (rec.id.isBlank()) return@mapNotNull null
                            val existing = localMap[rec.id]
                            if (existing != null && existing.syncState != SyncStatus.SYNCED) {
                                null
                            } else {
                                ExamAttemptEntity(
                                    id = rec.id,
                                    userId = currentUserId,
                                    topicFilter = rec.topicFilter,
                                    difficultyFilter = rec.difficultyFilter,
                                    examMode = rec.examMode,
                                    totalQuestions = rec.totalQuestions.toInt(),
                                    correctCount = rec.correctCount.toInt(),
                                    scorePercent = rec.scorePercent.toInt(),
                                    durationSeconds = rec.durationSeconds.toInt(),
                                    topicBreakdownEncoded = ExamAttemptEntity.encodeTopicBreakdown(
                                        rec.topicBreakdown.mapValues { it.value.toInt() }
                                    ),
                                    completedAtMs = rec.completedAt?.toDate()?.time ?: System.currentTimeMillis(),
                                    syncState = SyncStatus.SYNCED
                                )
                            }
                        }
                        if (toUpsert.isNotEmpty()) {
                            dao.upsertExamAttempts(toUpsert)
                        }
                    }
                }
        }
    }

    fun triggerCloudSyncIfOnline() {
        viewModelScope.launch {
            flushPendingSyncToCloud()
        }
    }

    private suspend fun flushPendingSyncToCloud() {
        if (!isOnlineNow() || !userRepo.isAuthenticatedFor(currentUserId)) return
        syncMutex.withLock {
            if (!isOnlineNow() || !userRepo.isAuthenticatedFor(currentUserId)) return@withLock

            // 1. Flush attempted questions
            val pendingAttempted = dao.getPendingAttemptedQuestions(currentUserId)
                .filter { it.syncState == SyncStatus.PENDING_UPSERT }
            if (pendingAttempted.isNotEmpty()) {
                val inputs = pendingAttempted.map { e ->
                    AttemptedQuestionInput(
                        questionId = e.questionId,
                        topic = e.topic,
                        questionType = e.questionType,
                        attemptCount = e.attemptCount,
                        lastCorrect = e.lastCorrect
                    )
                }
                userRepo.markQuestionsAttempted(currentUserId, inputs).onSuccess {
                    dao.upsertAttemptedQuestions(
                        pendingAttempted.map { it.copy(syncState = SyncStatus.SYNCED) }
                    )
                }
            }

            // 2. Flush read questions ("পড়া হয়েছে")
            val pendingReads = dao.getPendingReadQuestions(currentUserId)
            for (item in pendingReads) {
                val qStub = QuestionEntity(
                    id = item.questionId,
                    track = item.track,
                    topic = item.topic,
                    questionType = item.questionType,
                    difficulty = item.difficulty,
                    questionBn = item.questionBn,
                    answerBn = item.answerBn,
                    explanationBn = item.explanationBn,
                    englishFormulaOrCli = item.englishFormulaOrCli,
                    mcqOptionsJoined = "",
                    correctOptionIndex = 0,
                    tags = "",
                    version = 1
                )
                if (item.syncState == SyncStatus.PENDING_DELETE) {
                    userRepo.toggleReadQuestion(currentUserId, qStub, currentlyRead = true).onSuccess {
                        dao.deleteReadQuestion(currentUserId, item.questionId)
                    }
                } else if (item.syncState == SyncStatus.PENDING_UPSERT) {
                    userRepo.toggleReadQuestion(currentUserId, qStub, currentlyRead = false).onSuccess {
                        dao.upsertReadQuestions(listOf(item.copy(syncState = SyncStatus.SYNCED)))
                    }
                }
            }

            // 3. Flush bookmarks
            val pendingBookmarks = dao.getPendingBookmarks(currentUserId)
            for (bm in pendingBookmarks) {
                if (bm.syncState == SyncStatus.PENDING_DELETE) {
                    userRepo.toggleBookmark(
                        userId = currentUserId,
                        questionId = bm.questionId,
                        topic = bm.topic,
                        currentlyBookmarked = true
                    ).onSuccess {
                        dao.deleteBookmarkPermanent(currentUserId, bm.questionId)
                    }
                } else if (bm.syncState == SyncStatus.PENDING_UPSERT) {
                    userRepo.toggleBookmark(
                        userId = currentUserId,
                        questionId = bm.questionId,
                        topic = bm.topic,
                        currentlyBookmarked = false
                    ).onSuccess {
                        dao.upsertBookmarks(listOf(bm.copy(syncState = SyncStatus.SYNCED)))
                    }
                }
            }

            // 4. Flush exam attempts
            val pendingAttempts = dao.getPendingExamAttempts(currentUserId)
            for (att in pendingAttempts) {
                if (att.syncState == SyncStatus.PENDING_DELETE) {
                    userRepo.deleteExamAttempt(currentUserId, att.id).onSuccess {
                        dao.deleteExamAttemptPermanent(currentUserId, att.id)
                    }
                } else if (att.syncState == SyncStatus.PENDING_UPSERT) {
                    userRepo.saveExamAttempt(
                        userId = currentUserId,
                        topicFilter = att.topicFilter,
                        difficultyFilter = att.difficultyFilter,
                        examMode = att.examMode,
                        totalQuestions = att.totalQuestions,
                        correctCount = att.correctCount,
                        scorePercent = att.scorePercent,
                        durationSeconds = att.durationSeconds,
                        topicBreakdown = att.topicBreakdownMap(),
                        attemptId = att.id
                    ).onSuccess {
                        dao.upsertExamAttempts(listOf(att.copy(syncState = SyncStatus.SYNCED)))
                    }
                }
            }
        }
    }

    // Track Filter Controls
    fun updateTrackFilter(track: StudyTrack, transform: (TrackBrowseFilter) -> TrackBrowseFilter) {
        val target = if (track == StudyTrack.COMPUTER_OPERATOR) _opFilter else _netFilter
        target.update(transform)
    }

    fun updateNetFormulaTopic(topic: String) {
        _netFormulaTopic.value = topic
    }

    fun updateNetFormulaQuery(query: String) {
        _netFormulaQuery.value = query
    }

    fun updateOpFormulaTopic(topic: String) {
        _opFormulaTopic.value = topic
    }

    fun updateOpFormulaQuery(query: String) {
        _opFormulaQuery.value = query
    }

    fun updateSubnetIp(ip: String) {
        _subnetIp.value = ip
    }

    fun updateSubnetPrefix(prefix: Int) {
        _subnetPrefix.value = prefix.coerceIn(0, 32)
    }

    fun updateDelayInputs(bytes: String? = null, bw: String? = null, dist: String? = null) {
        bytes?.let { _packetBytes.value = it }
        bw?.let { _bandwidthMbps.value = it }
        dist?.let { _distanceKm.value = it }
    }

    // Read Archive filters & offline-first toggle ("পড়া হয়েছে")
    fun updateReadTrackFilter(track: String) {
        _readTrackFilter.value = track
        _readTopicFilter.value = "ALL"
    }

    fun updateReadTopicFilter(topic: String) {
        _readTopicFilter.value = topic
    }

    fun updateReadSearchQuery(query: String) {
        _readSearchQuery.value = query
    }

    fun toggleReadQuestion(question: QuestionEntity) {
        val safeId = sanitizeDocId(question.id)
        val currentlyRead = question.id in readIds.value || safeId in readIds.value
        val useCloudSync = firebaseAuth != null
        viewModelScope.launch {
            val existing = dao.getAllReadOnce(currentUserId).firstOrNull {
                it.questionId == safeId || it.questionId == question.id
            }
            if (currentlyRead) {
                if (!useCloudSync || existing?.syncState == SyncStatus.PENDING_UPSERT) {
                    dao.deleteReadQuestion(currentUserId, safeId)
                    dao.deleteReadQuestion(currentUserId, question.id)
                    existing?.let { dao.deleteReadQuestion(currentUserId, it.questionId) }
                } else {
                    dao.markReadQuestionPendingDelete(currentUserId, safeId)
                    dao.markReadQuestionPendingDelete(currentUserId, question.id)
                }
            } else {
                dao.upsertReadQuestions(
                    listOf(
                        ReadQuestionEntity(
                            userId = currentUserId,
                            questionId = safeId,
                            track = question.track.ifBlank { NetTopic.fromKey(question.topic).track.key },
                            topic = question.topic,
                            questionType = QuestionType.fromKey(question.questionType).key,
                            difficulty = question.difficulty,
                            questionBn = question.questionBn,
                            answerBn = question.answerBn,
                            explanationBn = question.explanationBn,
                            englishFormulaOrCli = question.englishFormulaOrCli,
                            readAtMs = System.currentTimeMillis(),
                            syncState = if (useCloudSync) SyncStatus.PENDING_UPSERT else SyncStatus.SYNCED
                        )
                    )
                )
            }
            if (useCloudSync) {
                flushPendingSyncToCloud()
            }
        }
    }

    fun markQuestionUnread(readItem: ReadQuestionEntity) {
        val useCloudSync = firebaseAuth != null
        viewModelScope.launch {
            if (!useCloudSync || readItem.syncState == SyncStatus.PENDING_UPSERT) {
                dao.deleteReadQuestion(currentUserId, readItem.questionId)
            } else {
                dao.markReadQuestionPendingDelete(currentUserId, readItem.questionId)
            }
            if (useCloudSync) {
                flushPendingSyncToCloud()
            }
        }
    }

    fun toggleBookmark(question: QuestionEntity) {
        val safeId = sanitizeDocId(question.id)
        val isSaved = question.id in bookmarkedIds.value || safeId in bookmarkedIds.value
        val useCloudSync = firebaseAuth != null
        viewModelScope.launch {
            val existing = dao.getAllBookmarksOnce(currentUserId).firstOrNull {
                it.questionId == safeId || it.questionId == question.id
            }
            if (isSaved) {
                if (!useCloudSync || existing?.syncState == SyncStatus.PENDING_UPSERT) {
                    dao.deleteBookmarkPermanent(currentUserId, safeId)
                    dao.deleteBookmarkPermanent(currentUserId, question.id)
                    existing?.let { dao.deleteBookmarkPermanent(currentUserId, it.questionId) }
                } else {
                    dao.markBookmarkPendingDelete(currentUserId, safeId)
                    dao.markBookmarkPendingDelete(currentUserId, question.id)
                }
            } else {
                if (question.id.startsWith("vbank_") || question.id.startsWith("gen_") || question.id.startsWith("vex_")) {
                    dao.upsertQuestions(listOf(question.copy(id = safeId)))
                }
                dao.upsertBookmarks(
                    listOf(
                        BookmarkEntity(
                            userId = currentUserId,
                            questionId = safeId,
                            topic = question.topic.ifBlank { "OSI" },
                            createdAtMs = System.currentTimeMillis(),
                            syncState = if (useCloudSync) SyncStatus.PENDING_UPSERT else SyncStatus.SYNCED
                        )
                    )
                )
            }
            if (useCloudSync) {
                flushPendingSyncToCloud()
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            themePrefs.setThemeMode(mode)
            if (isOnlineNow() && userRepo.isAuthenticatedFor(currentUserId)) {
                userRepo.updateThemePreference(currentUserId, mode.name)
            }
        }
    }

    fun toggleAppLanguage() {
        viewModelScope.launch {
            themePrefs.setAppLanguage(appLanguage.value.toggled())
        }
    }

    // --- Custom-Count Virtual Exam Engine (O(1) memory even for 80,000+ questions) ---
    fun updateExamConfig(
        track: String? = null,
        topic: String? = null,
        difficulty: String? = null,
        mcqCount: Int? = null,
        writtenCount: Int? = null,
        vivaCount: Int? = null,
        durationMinutes: Int? = null
    ) {
        _examUiState.update { state ->
            val nextTrack = track ?: state.configTrack
            val nextTopic = if (track != null && track != state.configTrack) "ALL" else (topic ?: state.configTopic)
            state.copy(
                configTrack = nextTrack,
                configTopic = nextTopic,
                configDifficulty = difficulty ?: state.configDifficulty,
                configMcqCount = mcqCount?.coerceIn(0, 2_000_000_000) ?: state.configMcqCount,
                configWrittenCount = writtenCount?.coerceIn(0, 2_000_000_000) ?: state.configWrittenCount,
                configVivaCount = vivaCount?.coerceIn(0, 2_000_000_000) ?: state.configVivaCount,
                configDurationMinutes = durationMinutes?.coerceIn(1, 1440) ?: state.configDurationMinutes,
                errorMessageBn = null
            )
        }
    }

    fun startTimedExam() {
        val cfg = _examUiState.value
        val totalRequested = cfg.configTotalCount
        if (totalRequested <= 0) {
            _examUiState.update {
                it.copy(errorMessageBn = "কমপক্ষে ১টি প্রশ্ন (MCQ, Written বা Viva) সংখ্যা দিন।")
            }
            return
        }
        viewModelScope.launch {
            val curatedMcq = if (cfg.configMcqCount > 0) {
                dao.getUnattemptedExamQuestions(
                    userId = currentUserId,
                    track = cfg.configTrack,
                    topic = cfg.configTopic,
                    difficulty = cfg.configDifficulty,
                    examMode = ExamMode.MCQ.key,
                    limit = cfg.configMcqCount.coerceAtMost(150)
                )
            } else emptyList()

            val curatedWritten = if (cfg.configWrittenCount > 0) {
                dao.getUnattemptedExamQuestions(
                    userId = currentUserId,
                    track = cfg.configTrack,
                    topic = cfg.configTopic,
                    difficulty = cfg.configDifficulty,
                    examMode = ExamMode.WRITTEN.key,
                    limit = cfg.configWrittenCount.coerceAtMost(100)
                )
            } else emptyList()

            val curatedViva = if (cfg.configVivaCount > 0) {
                dao.getUnattemptedExamQuestions(
                    userId = currentUserId,
                    track = cfg.configTrack,
                    topic = cfg.configTopic,
                    difficulty = cfg.configDifficulty,
                    examMode = ExamMode.VIVA.key,
                    limit = cfg.configVivaCount.coerceAtMost(100)
                )
            } else emptyList()

            val deck = VirtualExamDeck(
                seed = System.nanoTime(),
                trackFilter = cfg.configTrack,
                topicFilter = cfg.configTopic,
                difficultyFilter = cfg.configDifficulty,
                mcqCount = cfg.configMcqCount,
                writtenCount = cfg.configWrittenCount,
                vivaCount = cfg.configVivaCount,
                curatedMcq = curatedMcq,
                curatedWritten = curatedWritten,
                curatedViva = curatedViva
            )

            val firstQuestion = deck.questionAt(0L)
            val totalSeconds = cfg.configDurationMinutes * 60
            lastSavedAttemptId = null
            lastSavedAttemptCreatedAtMs = null
            aiGradingJob?.cancel()
            _examUiState.value = cfg.copy(
                stage = ExamStage.RUNNING,
                deck = deck,
                totalQuestionCount = deck.totalCount,
                autoGeneratedCount = deck.autoGeneratedCount,
                currentIndex = 0L,
                currentQuestion = firstQuestion,
                currentIsMcq = deck.isMcqSlot(0L),
                answeredIndices = emptySet(),
                selectedAnswers = emptyMap(),
                writtenAnswers = emptyMap(),
                writtenGrades = emptyMap(),
                questionOutcomes = emptyMap(),
                reviewItems = emptyList(),
                remainingSeconds = totalSeconds,
                totalDurationSeconds = totalSeconds,
                elapsedSeconds = 0,
                scorePercent = 0,
                correctCount = 0,
                writtenMarksEarned = 0,
                writtenMarksPossible = 0,
                isAiGradingInProgress = false,
                aiStatusMessage = null,
                errorMessageBn = null
            )
            startCountdownTimer()
        }
    }

    private fun startCountdownTimer() {
        examTimerJob?.cancel()
        examTimerJob = viewModelScope.launch {
            while (_examUiState.value.stage == ExamStage.RUNNING && _examUiState.value.remainingSeconds > 0) {
                delay(1000L)
                _examUiState.update { state ->
                    val next = (state.remainingSeconds - 1).coerceAtLeast(0)
                    state.copy(remainingSeconds = next)
                }
                if (_examUiState.value.remainingSeconds == 0) {
                    submitExam()
                    break
                }
            }
        }
    }

    fun selectExamAnswer(questionId: String, optionIndex: Int) {
        _examUiState.update { state ->
            state.copy(
                selectedAnswers = state.selectedAnswers + (questionId to optionIndex),
                answeredIndices = state.answeredIndices + state.currentIndex
            )
        }
    }

    fun updateWrittenAnswer(questionId: String, text: String) {
        _examUiState.update { state ->
            val nextWritten = state.writtenAnswers + (questionId to text)
            val nextIndices = if (text.isNotBlank()) {
                state.answeredIndices + state.currentIndex
            } else {
                state.answeredIndices - state.currentIndex
            }
            state.copy(
                writtenAnswers = nextWritten,
                answeredIndices = nextIndices
            )
        }
    }

    fun goToExamQuestion(index: Long) {
        _examUiState.update { state ->
            val deck = state.deck ?: return@update state
            val clamped = index.coerceIn(0L, (deck.totalCount - 1L).coerceAtLeast(0L))
            state.copy(
                currentIndex = clamped,
                currentQuestion = deck.questionAt(clamped),
                currentIsMcq = deck.isMcqSlot(clamped)
            )
        }
    }

    fun submitExam() {
        examTimerJob?.cancel()
        val state = _examUiState.value
        val deck = state.deck ?: return
        if (state.stage != ExamStage.RUNNING || deck.totalCount <= 0L) return

        val indicesToReview: List<Long> = if (deck.totalCount <= 100L) {
            (0L until deck.totalCount).toList()
        } else {
            val baseIndices = (0L until minOf(deck.totalCount, 30L)).toSet()
            (state.answeredIndices + baseIndices).toList().sorted().take(200)
        }

        val reviewList = indicesToReview.map { idx ->
            ExamReviewEntry(
                index = idx,
                question = deck.questionAt(idx),
                isMcq = deck.isMcqSlot(idx)
            )
        }

        val outcomes = mutableMapOf<String, Boolean>()
        val writtenGrades = mutableMapOf<String, WrittenGradeResult>()

        reviewList.forEach { entry ->
            val q = entry.question
            if (entry.isMcq) {
                outcomes[q.id] = state.selectedAnswers[q.id] == q.correctOptionIndex
            } else {
                val written = state.writtenAnswers[q.id].orEmpty()
                val instant = answerGrader.evaluateInstant(q, written)
                writtenGrades[q.id] = instant
                outcomes[q.id] = instant.isCorrect
            }
        }

        val elapsedSeconds = (state.totalDurationSeconds - state.remainingSeconds).coerceAtLeast(1)
        val metrics = computeScoreMetrics(deck.totalCount, reviewList, outcomes, writtenGrades)

        val aiPendingItems = reviewList.filter { entry ->
            !entry.isMcq && state.writtenAnswers[entry.question.id].orEmpty().trim().length >= 3
        }.take(MAX_AUTO_AI_BATCH)

        val onlineNow = isOnlineNow()
        val shouldRunAutoAi = onlineNow && aiPendingItems.isNotEmpty()
        val initialAiMessage = when {
            shouldRunAutoAi -> "Gemini AI দিয়ে ${aiPendingItems.size}টি লিখিত উত্তর মূল্যায়ন করা হচ্ছে..."
            !onlineNow && aiPendingItems.isNotEmpty() ->
                "অফলাইন মোডে তাৎক্ষণিক মূল্যায়ন সম্পন্ন। ইন্টারনেটে যুক্ত হলে ১-ট্যাপে AI মূল্যায়ন করতে পারবেন।"
            else -> null
        }

        _examUiState.update {
            it.copy(
                stage = ExamStage.RESULT,
                reviewItems = reviewList,
                questionOutcomes = outcomes,
                writtenGrades = writtenGrades,
                correctCount = metrics.correctCount,
                scorePercent = metrics.scorePercent,
                writtenMarksEarned = metrics.writtenEarned,
                writtenMarksPossible = metrics.writtenPossible,
                topicBreakdown = metrics.breakdown,
                elapsedSeconds = elapsedSeconds,
                isAiGradingInProgress = shouldRunAutoAi,
                aiStatusMessage = initialAiMessage,
                isSavingResult = true
            )
        }

        viewModelScope.launch {
            val persistedQuestions = reviewList
                .filter { entry ->
                    state.selectedAnswers.containsKey(entry.question.id) ||
                        !state.writtenAnswers[entry.question.id].isNullOrBlank() ||
                        deck.totalCount <= 100L
                }
                .map { it.question }
                .take(200)
            saveAttemptedQuestionsLocallyAndEnqueueSync(persistedQuestions, outcomes)
            persistExamAttemptLocalAndEnqueueSync(
                topicFilter = state.configTopic,
                difficultyFilter = state.configDifficulty,
                examMode = state.configExamMode.key,
                totalQuestions = deck.totalCount,
                correctCount = metrics.correctCount,
                scorePercent = metrics.scorePercent,
                elapsedSeconds = elapsedSeconds,
                breakdown = metrics.breakdown
            )
        }

        if (shouldRunAutoAi) {
            runBatchAiGrading(aiPendingItems)
        }
    }

    fun regradeAllWrittenWithAi() {
        val state = _examUiState.value
        if (state.stage != ExamStage.RESULT) return
        val pendingItems = state.reviewItems.filter { entry ->
            !entry.isMcq &&
                state.writtenAnswers[entry.question.id].orEmpty().trim().length >= 3 &&
                state.writtenGrades[entry.question.id]?.gradedByAi != true
        }.take(MAX_AUTO_AI_BATCH)

        if (pendingItems.isEmpty()) return

        if (!isOnlineNow()) {
            _examUiState.update {
                it.copy(
                    isAiGradingInProgress = false,
                    aiStatusMessage = "ইন্টারনেট সংযোগ নেই — অনলাইন হলে ১-ট্যাপে AI মূল্যায়ন করতে পারবেন।"
                )
            }
            return
        }

        _examUiState.update {
            it.copy(
                isAiGradingInProgress = true,
                aiStatusMessage = "Gemini AI দিয়ে ${pendingItems.size}টি লিখিত উত্তর মূল্যায়ন করা হচ্ছে..."
            )
        }
        runBatchAiGrading(pendingItems)
    }

    private fun runBatchAiGrading(items: List<ExamReviewEntry>) {
        aiGradingJob?.cancel()
        aiGradingJob = viewModelScope.launch {
            var aiSuccessCount = 0
            var lastErrorMsg: String? = null
            for (entry in items) {
                val q = entry.question
                val answerText = _examUiState.value.writtenAnswers[q.id].orEmpty()
                val aiRes = withContext(Dispatchers.IO) {
                    answerGrader.evaluateWithAi(q, answerText)
                }
                aiRes.onSuccess { grade ->
                    aiSuccessCount++
                    applyWrittenGradeUpdate(q.id, grade)
                }.onFailure { err ->
                    lastErrorMsg = err.localizedMessage ?: "AI সংযোগ ব্যর্থ হয়েছে; অফলাইন নম্বর দেখানো হচ্ছে।"
                }
            }
            _examUiState.update { state ->
                val status = when {
                    aiSuccessCount > 0 && lastErrorMsg == null ->
                        "Gemini AI মূল্যায়ন সম্পন্ন ($aiSuccessCount/${items.size}টি লিখিত উত্তর)।"
                    aiSuccessCount > 0 ->
                        "AI মূল্যায়ন আংশিক সম্পন্ন ($aiSuccessCount/${items.size}); বাকিগুলোর অফলাইন নম্বর বহাল আছে।"
                    else -> lastErrorMsg
                }
                state.copy(
                    isAiGradingInProgress = false,
                    aiStatusMessage = status
                )
            }
            saveCurrentResultUpdate()
        }
    }

    fun gradeSingleQuestionWithAi(question: QuestionEntity) {
        val answerText = _examUiState.value.writtenAnswers[question.id].orEmpty()
        if (answerText.trim().length < 3) return
        if (!isOnlineNow()) {
            _examUiState.update { state ->
                val existing = state.writtenGrades[question.id] ?: answerGrader.evaluateInstant(question, answerText)
                state.copy(
                    writtenGrades = state.writtenGrades + (
                        question.id to existing.copy(
                            isAiPending = false,
                            aiErrorMessage = "ইন্টারনেট সংযোগ নেই — অনলাইন হলে ১-ট্যাপে AI মূল্যায়ন করতে পারবেন।"
                        )
                        )
                )
            }
            return
        }
        viewModelScope.launch {
            _examUiState.update { state ->
                val currentGrade = state.writtenGrades[question.id] ?: answerGrader.evaluateInstant(question, answerText)
                state.copy(
                    writtenGrades = state.writtenGrades + (question.id to currentGrade.copy(isAiPending = true, aiErrorMessage = null))
                )
            }
            val result = withContext(Dispatchers.IO) {
                answerGrader.evaluateWithAi(question, answerText)
            }
            result.onSuccess { grade ->
                applyWrittenGradeUpdate(question.id, grade)
                saveCurrentResultUpdate()
            }.onFailure { err ->
                _examUiState.update { state ->
                    val existing = state.writtenGrades[question.id] ?: answerGrader.evaluateInstant(question, answerText)
                    state.copy(
                        writtenGrades = state.writtenGrades + (
                            question.id to existing.copy(
                                isAiPending = false,
                                aiErrorMessage = err.localizedMessage ?: "AI মূল্যায়ন ব্যর্থ হয়েছে"
                            )
                            )
                    )
                }
            }
        }
    }

    private fun applyWrittenGradeUpdate(questionId: String, grade: WrittenGradeResult) {
        _examUiState.update { state ->
            val deck = state.deck ?: return@update state
            val updatedGrades = state.writtenGrades + (questionId to grade)
            val updatedOutcomes = state.questionOutcomes + (questionId to grade.isCorrect)
            val metrics = computeScoreMetrics(deck.totalCount, state.reviewItems, updatedOutcomes, updatedGrades)
            state.copy(
                writtenGrades = updatedGrades,
                questionOutcomes = updatedOutcomes,
                correctCount = metrics.correctCount,
                scorePercent = metrics.scorePercent,
                writtenMarksEarned = metrics.writtenEarned,
                writtenMarksPossible = metrics.writtenPossible,
                topicBreakdown = metrics.breakdown
            )
        }
    }

    fun toggleResultQuestionOutcome(questionId: String, isCorrect: Boolean) {
        val current = _examUiState.value
        val deck = current.deck ?: return
        if (current.stage != ExamStage.RESULT) return

        val updatedOutcomes = current.questionOutcomes + (questionId to isCorrect)
        val metrics = computeScoreMetrics(deck.totalCount, current.reviewItems, updatedOutcomes, current.writtenGrades)

        _examUiState.update {
            it.copy(
                questionOutcomes = updatedOutcomes,
                correctCount = metrics.correctCount,
                scorePercent = metrics.scorePercent,
                writtenMarksEarned = metrics.writtenEarned,
                writtenMarksPossible = metrics.writtenPossible,
                topicBreakdown = metrics.breakdown,
                isSavingResult = true
            )
        }
        saveCurrentResultUpdate()
    }

    private fun saveCurrentResultUpdate() {
        val current = _examUiState.value
        val deck = current.deck ?: return
        saveReviewJob?.cancel()
        saveReviewJob = viewModelScope.launch {
            delay(300L)
            persistExamAttemptLocalAndEnqueueSync(
                topicFilter = current.configTopic,
                difficultyFilter = current.configDifficulty,
                examMode = current.configExamMode.key,
                totalQuestions = deck.totalCount,
                correctCount = current.correctCount,
                scorePercent = current.scorePercent,
                elapsedSeconds = current.elapsedSeconds.coerceAtLeast(1),
                breakdown = current.topicBreakdown
            )
        }
    }

    private suspend fun saveAttemptedQuestionsLocallyAndEnqueueSync(
        questions: List<QuestionEntity>,
        outcomes: Map<String, Boolean>
    ) {
        if (questions.isEmpty()) return
        val useCloudSync = firebaseAuth != null
        val existingMap = dao.getAllAttemptedOnce(currentUserId).associateBy { it.questionId }
        val nowMs = System.currentTimeMillis()
        val localEntities = questions.map { q ->
            val safeId = sanitizeDocId(q.id)
            val prevCount = existingMap[safeId]?.attemptCount ?: 0
            AttemptedQuestionEntity(
                userId = currentUserId,
                questionId = safeId,
                topic = q.topic,
                questionType = QuestionType.fromKey(q.questionType).key,
                attemptCount = (prevCount + 1).coerceAtMost(1000),
                lastCorrect = outcomes[q.id] == true,
                lastAttemptedAtMs = nowMs,
                syncState = if (useCloudSync) SyncStatus.PENDING_UPSERT else SyncStatus.SYNCED
            )
        }
        dao.upsertAttemptedQuestions(localEntities)
        if (useCloudSync) {
            flushPendingSyncToCloud()
        }
    }

    private suspend fun persistExamAttemptLocalAndEnqueueSync(
        topicFilter: String,
        difficultyFilter: String,
        examMode: String,
        totalQuestions: Long,
        correctCount: Int,
        scorePercent: Int,
        elapsedSeconds: Int,
        breakdown: Map<String, Int>
    ) {
        val useCloudSync = firebaseAuth != null
        val nowMs = System.currentTimeMillis()
        val attemptId = lastSavedAttemptId ?: "att_$nowMs"
        val createdAtMs = lastSavedAttemptCreatedAtMs ?: nowMs
        lastSavedAttemptId = attemptId
        lastSavedAttemptCreatedAtMs = createdAtMs

        val boundedTotal = totalQuestions.coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
        val entity = ExamAttemptEntity(
            id = attemptId,
            userId = currentUserId,
            topicFilter = topicFilter.ifBlank { "ALL" }.take(50),
            difficultyFilter = difficultyFilter.ifBlank { "ALL" }.take(20),
            examMode = examMode,
            totalQuestions = boundedTotal,
            correctCount = correctCount.coerceIn(0, boundedTotal.coerceAtLeast(1)),
            scorePercent = scorePercent.coerceIn(0, 100),
            durationSeconds = elapsedSeconds.coerceIn(0, 86_400),
            topicBreakdownEncoded = ExamAttemptEntity.encodeTopicBreakdown(breakdown),
            completedAtMs = createdAtMs,
            syncState = if (useCloudSync) SyncStatus.PENDING_UPSERT else SyncStatus.SYNCED
        )
        dao.upsertExamAttempts(listOf(entity))
        _examUiState.update { it.copy(isSavingResult = false) }
        if (useCloudSync) {
            flushPendingSyncToCloud()
        }
    }

    private data class ScoreMetrics(
        val correctCount: Int,
        val scorePercent: Int,
        val writtenEarned: Int,
        val writtenPossible: Int,
        val breakdown: Map<String, Int>
    )

    private fun computeScoreMetrics(
        totalDeckCount: Long,
        reviewItems: List<ExamReviewEntry>,
        outcomes: Map<String, Boolean>,
        writtenGrades: Map<String, WrittenGradeResult>
    ): ScoreMetrics {
        var correctCount = 0
        var writtenEarned = 0
        var writtenPossible = 0
        val topicTotals = mutableMapOf<String, Int>()
        val topicCorrects = mutableMapOf<String, Int>()

        reviewItems.forEach { entry ->
            val q = entry.question
            topicTotals[q.topic] = (topicTotals[q.topic] ?: 0) + 1
            if (outcomes[q.id] == true) {
                correctCount++
                topicCorrects[q.topic] = (topicCorrects[q.topic] ?: 0) + 1
            }
            if (!entry.isMcq) {
                writtenPossible += 10
                writtenEarned += writtenGrades[q.id]?.scoreOutOf10 ?: 0
            }
        }
        val denom = totalDeckCount.coerceAtLeast(1L).toDouble()
        val scorePercent = ((correctCount * 100.0) / denom).toInt().coerceIn(0, 100)
        val breakdown = topicTotals.mapValues { (topic, count) ->
            val hits = topicCorrects[topic] ?: 0
            ((hits * 100.0) / count).toInt().coerceIn(0, 100)
        }
        return ScoreMetrics(correctCount, scorePercent, writtenEarned, writtenPossible, breakdown)
    }

    fun resetExamToSetup() {
        examTimerJob?.cancel()
        aiGradingJob?.cancel()
        saveReviewJob?.cancel()
        lastSavedAttemptId = null
        lastSavedAttemptCreatedAtMs = null
        _examUiState.update {
            ExamUiState(
                configTrack = it.configTrack,
                configTopic = it.configTopic,
                configDifficulty = it.configDifficulty,
                configMcqCount = it.configMcqCount,
                configWrittenCount = it.configWrittenCount,
                configVivaCount = it.configVivaCount,
                configDurationMinutes = it.configDurationMinutes
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        examTimerJob?.cancel()
        aiGradingJob?.cancel()
        saveReviewJob?.cancel()
    }

    private companion object {
        const val TAG = "NetVivaVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
        const val MAX_AUTO_AI_BATCH = 10
        const val OFFLINE_POOL_PER_TRACK = 2_000_000_000

        fun stableBrowseSeed(
            trackKey: String,
            topic: String,
            type: String,
            difficulty: String
        ): Long {
            var h = 1125899906842597L
            for (part in listOf(trackKey, topic, type, difficulty)) {
                h = h * 1315423911L xor part.hashCode().toLong()
            }
            return h
        }

        fun sanitizeDocId(raw: String): String =
            raw.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
    }
}
