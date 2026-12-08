package com.example.data.remote

import com.example.data.local.NetVivaDao
import com.example.data.local.QuestionEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalCoroutinesApi::class)
class UserProgressRepository(
    private val db: FirebaseFirestore?,
    private val auth: FirebaseAuth? = runCatching { Firebase.auth }.getOrNull()
) {
    private fun requireUserId(): String {
        return auth?.currentUser?.uid
            ?: throw IllegalStateException("Firestore ব্যবহারের আগে Gmail দিয়ে সাইন-ইন করুন।")
    }

    fun isAuthenticatedFor(userId: String): Boolean =
        db != null && auth?.currentUser?.uid == userId && userId.isNotBlank()

    private fun authenticatedUidMatchesFlow(userId: String): Flow<Boolean> =
        AuthManager.authStateFlow(auth)
            .map { it?.uid == userId }
            .distinctUntilChanged()

    fun observeUserProfile(userId: String): Flow<UserProfile?> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val firestore = db ?: return flowOf(null)
        val path = "users/$userId"
        return authenticatedUidMatchesFlow(userId).flatMapLatest { isAuthed ->
            if (!isAuthed) {
                flowOf(null)
            } else {
                firestore.collection("users").document(userId)
                    .snapshots()
                    .map { snapshot ->
                        if (snapshot.exists()) {
                            snapshot.toObject(
                                UserProfile::class.java,
                                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                            )
                        } else null
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.GET, path)
                        }
                        throw error
                    }
            }
        }
    }

    fun observeExamAttempts(userId: String): Flow<List<ExamAttempt>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val firestore = db ?: return flowOf(emptyList())
        val path = "users/$userId/examAttempts"
        return authenticatedUidMatchesFlow(userId).flatMapLatest { isAuthed ->
            if (!isAuthed) {
                flowOf(emptyList())
            } else {
                firestore.collection("users").document(userId).collection("examAttempts")
                    .orderBy("completedAt", Query.Direction.DESCENDING)
                    .limit(50)
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ExamAttempt::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            }
        }
    }

    fun observeBookmarks(userId: String): Flow<List<UserBookmark>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val firestore = db ?: return flowOf(emptyList())
        val path = "users/$userId/bookmarks"
        return authenticatedUidMatchesFlow(userId).flatMapLatest { isAuthed ->
            if (!isAuthed) {
                flowOf(emptyList())
            } else {
                firestore.collection("users").document(userId).collection("bookmarks")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            UserBookmark::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            }
        }
    }

    fun observeAttemptedQuestions(userId: String): Flow<List<AttemptedQuestionRecord>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val firestore = db ?: return flowOf(emptyList())
        val path = "users/$userId/attemptedQuestions"
        return authenticatedUidMatchesFlow(userId).flatMapLatest { isAuthed ->
            if (!isAuthed) {
                flowOf(emptyList())
            } else {
                firestore.collection("users").document(userId).collection("attemptedQuestions")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            AttemptedQuestionRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            }
        }
    }

    fun observeReadQuestions(userId: String): Flow<List<ReadQuestionRecord>> {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val firestore = db ?: return flowOf(emptyList())
        val path = "users/$userId/readQuestions"
        return authenticatedUidMatchesFlow(userId).flatMapLatest { isAuthed ->
            if (!isAuthed) {
                flowOf(emptyList())
            } else {
                firestore.collection("users").document(userId).collection("readQuestions")
                    .snapshots()
                    .map { snapshot ->
                        snapshot.toObjects(
                            ReadQuestionRecord::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val exceptionToLog = firestoreError ?: (error as? Exception)
                        if (exceptionToLog != null && auth?.currentUser?.uid == userId) {
                            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                        }
                        throw error
                    }
            }
        }
    }

    suspend fun ensureUserProfile(user: FirebaseUser): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firebase unconfigured"))
        val path = "users/${user.uid}"
        return try {
            val uid = requireUserId()
            check(uid == user.uid) { "Authenticated user mismatch" }
            val docRef = firestore.collection("users").document(uid)
            val snap = docRef.get().await()
            val safeName = (user.displayName ?: user.email?.substringBefore("@") ?: "Student").take(80)
            val safeEmail = (user.email ?: "student@gmail.com").take(150)
            val safePhoto = user.photoUrl?.toString()?.take(500)

            if (snap.exists()) {
                val updateMap = mutableMapOf<String, Any>(
                    "displayName" to safeName,
                    "email" to safeEmail,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (!safePhoto.isNullOrBlank()) {
                    updateMap["photoUrl"] = safePhoto
                }
                docRef.update(updateMap).await()
            } else {
                val createMap = buildMap<String, Any> {
                    put("userId", uid)
                    put("displayName", safeName)
                    put("email", safeEmail)
                    if (!safePhoto.isNullOrBlank()) {
                        put("photoUrl", safePhoto)
                    }
                    put("preferredTheme", "SYSTEM")
                    put("lastSyncedVersion", 1L)
                    put("createdAt", FieldValue.serverTimestamp())
                    put("updatedAt", FieldValue.serverTimestamp())
                }
                docRef.set(createMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateThemePreference(userId: String, themeName: String): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val allowed = setOf("SYSTEM", "LIGHT", "DARK")
            val validTheme = if (themeName in allowed) themeName else "SYSTEM"
            firestore.collection("users").document(uid)
                .update(
                    mapOf(
                        "preferredTheme" to validTheme,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateGithubSyncConfig(
        userId: String,
        githubSyncUrl: String,
        syncedVersion: Int
    ): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updateMap = mutableMapOf<String, Any>(
                "lastSyncedVersion" to syncedVersion.coerceAtLeast(0).toLong(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (githubSyncUrl.isNotBlank()) {
                updateMap["githubSyncUrl"] = githubSyncUrl.take(500)
            }
            firestore.collection("users").document(uid).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveExamAttempt(
        userId: String,
        topicFilter: String,
        difficultyFilter: String,
        examMode: String,
        totalQuestions: Int,
        correctCount: Int,
        scorePercent: Int,
        durationSeconds: Int,
        topicBreakdown: Map<String, Int>,
        attemptId: String = "att_${System.currentTimeMillis()}"
    ): Result<String> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firebase unconfigured"))
        val safeAttemptId = attemptId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank {
            "att_${System.currentTimeMillis()}"
        }.take(128)
        val path = "users/$userId/examAttempts/$safeAttemptId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val clampedTotal = totalQuestions.coerceIn(1, 200000)
            val clampedCorrect = correctCount.coerceIn(0, clampedTotal)
            val clampedPercent = scorePercent.coerceIn(0, 100)
            val clampedDuration = durationSeconds.coerceIn(0, 86400)
            val allowedModes = setOf("MIXED", "MCQ", "WRITTEN", "VIVA")
            val safeMode = if (examMode in allowedModes) examMode else "MIXED"

            val payload = mapOf(
                "userId" to uid,
                "topicFilter" to topicFilter.ifBlank { "ALL" }.take(50),
                "difficultyFilter" to difficultyFilter.ifBlank { "ALL" }.take(20),
                "examMode" to safeMode,
                "totalQuestions" to clampedTotal.toLong(),
                "correctCount" to clampedCorrect.toLong(),
                "scorePercent" to clampedPercent.toLong(),
                "durationSeconds" to clampedDuration.toLong(),
                "topicBreakdown" to topicBreakdown.entries.take(30).associate { (k, v) ->
                    k to v.coerceIn(0, 100).toLong()
                },
                "completedAt" to FieldValue.serverTimestamp()
            )
            firestore.collection("users").document(uid)
                .collection("examAttempts").document(safeAttemptId)
                .set(payload)
                .await()
            Result.success(safeAttemptId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteExamAttempt(userId: String, attemptId: String): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val path = "users/$userId/examAttempts/$attemptId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            firestore.collection("users").document(uid)
                .collection("examAttempts").document(attemptId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleBookmark(
        userId: String,
        questionId: String,
        topic: String,
        currentlyBookmarked: Boolean
    ): Result<Unit> {
        val firestore = db ?: return Result.failure(IllegalStateException("Firebase unconfigured"))
        val safeId = questionId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val path = "users/$userId/bookmarks/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = firestore.collection("users").document(uid)
                .collection("bookmarks").document(safeId)

            if (currentlyBookmarked) {
                docRef.delete().await()
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "questionId" to safeId,
                    "topic" to topic.ifBlank { "OSI" }.take(50),
                    "createdAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyBookmarked) OperationType.DELETE else OperationType.CREATE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun markQuestionsAttempted(
        userId: String,
        items: List<AttemptedQuestionInput>
    ): Result<Unit> {
        if (items.isEmpty()) return Result.success(Unit)
        val firestore = db ?: return Result.success(Unit)
        val path = "users/$userId/attemptedQuestions"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val col = firestore.collection("users").document(uid).collection("attemptedQuestions")
            items.chunked(400).forEach { chunk ->
                val batch = firestore.batch()
                chunk.forEach { item ->
                    val safeId = item.questionId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
                    val safeType = com.example.data.local.QuestionType.fromKey(item.questionType).key
                    val payload = mapOf(
                        "userId" to uid,
                        "questionId" to safeId,
                        "topic" to item.topic.ifBlank { "OSI" }.take(50),
                        "questionType" to safeType,
                        "attemptCount" to item.attemptCount.coerceIn(1, 1000).toLong(),
                        "lastCorrect" to item.lastCorrect,
                        "lastAttemptedAt" to FieldValue.serverTimestamp()
                    )
                    batch.set(col.document(safeId), payload)
                }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleReadQuestion(
        userId: String,
        question: QuestionEntity,
        currentlyRead: Boolean
    ): Result<Unit> {
        val firestore = db ?: return Result.success(Unit)
        val safeId = question.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val path = "users/$userId/readQuestions/$safeId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = firestore.collection("users").document(uid)
                .collection("readQuestions").document(safeId)

            if (currentlyRead) {
                docRef.delete().await()
            } else {
                val safeTrack = if (question.track == com.example.data.local.StudyTrack.COMPUTER_OPERATOR.key) {
                    com.example.data.local.StudyTrack.COMPUTER_OPERATOR.key
                } else {
                    com.example.data.local.StudyTrack.NETWORKING.key
                }
                val safeType = com.example.data.local.QuestionType.fromKey(question.questionType).key
                val safeDiff = com.example.data.local.Difficulty.fromKey(question.difficulty).key
                val payload = mapOf(
                    "userId" to uid,
                    "questionId" to safeId,
                    "track" to safeTrack,
                    "topic" to question.topic.ifBlank { "OSI" }.take(50),
                    "questionType" to safeType,
                    "difficulty" to safeDiff,
                    "questionBn" to question.questionBn.ifBlank { "Question" }.take(800),
                    "answerBn" to question.answerBn.ifBlank { "Answer" }.take(1500),
                    "explanationBn" to question.explanationBn.take(1500),
                    "englishFormulaOrCli" to question.englishFormulaOrCli.take(500),
                    "readAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(
                e,
                if (currentlyRead) OperationType.DELETE else OperationType.WRITE,
                path
            )
            Result.failure(e)
        }
    }

    suspend fun syncPublicQuestionsFromFirestore(
        dao: NetVivaDao,
        pageSize: Int = 100,
        maxPages: Int = 10
    ): Result<Int> {
        val firestore = db ?: return Result.success(0)
        val path = "publicQuestions"
        return try {
            requireUserId()
            var totalSynced = 0
            var lastDoc: DocumentSnapshot? = null
            var pages = 0

            while (pages < maxPages) {
                var query = firestore.collection(path)
                    .whereEqualTo("published", true)
                    .limit(pageSize.toLong())
                if (lastDoc != null) {
                    query = query.startAfter(lastDoc)
                }

                val snapshot = query.get().await()
                if (snapshot.isEmpty) break

                val dtos = snapshot.toObjects(
                    PublicQuestionDto::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                val entities = dtos.filter { it.id.isNotBlank() && it.questionBn.isNotBlank() }
                    .map { dto ->
                        QuestionEntity(
                            id = dto.id,
                            topic = dto.topic.ifBlank { "OSI" },
                            questionType = com.example.data.local.QuestionType.fromKey(dto.questionType).key,
                            difficulty = dto.difficulty.ifBlank { "MEDIUM" },
                            questionBn = dto.questionBn,
                            answerBn = dto.answerBn,
                            explanationBn = dto.explanationBn,
                            englishFormulaOrCli = dto.englishFormulaOrCli,
                            mcqOptionsJoined = dto.mcqOptionsJoined,
                            correctOptionIndex = dto.correctOptionIndex.toInt().coerceIn(0, 3),
                            tags = dto.tags,
                            version = dto.version.toInt().coerceAtLeast(1)
                        )
                    }
                if (entities.isNotEmpty()) {
                    dao.upsertQuestions(entities)
                    totalSynced += entities.size
                }

                lastDoc = snapshot.documents.lastOrNull()
                pages++
                if (snapshot.size() < pageSize || lastDoc == null) break
            }
            Result.success(totalSynced)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, path)
            Result.failure(e)
        }
    }
}

data class AttemptedQuestionInput(
    val questionId: String,
    val topic: String,
    val questionType: String,
    val attemptCount: Int,
    val lastCorrect: Boolean
)
