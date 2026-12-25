package com.example.data

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import com.example.R
import com.example.model.ChapterQuiz
import com.example.model.QuizAttempt
import com.example.model.StudyNote
import com.example.model.WhatStudyCurriculum
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.Date
import java.util.UUID

class WhatStudyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
    private val prefs: SharedPreferences? = null,
) {
    constructor(context: Context) : this(
        db = createConfiguredFirestore(context.applicationContext),
        auth = Firebase.auth,
        prefs = context.applicationContext.getSharedPreferences(LOCAL_PREFS_NAME, Context.MODE_PRIVATE),
    )

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("यह कार्य करने के लिए एडमिन Google साइन इन आवश्यक है।")
        }
        return uid
    }

    fun observePublishedNotes(): Flow<List<StudyNote>> =
        db.collection(NOTES_COLLECTION)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    StudyNote::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, NOTES_COLLECTION)
                throw error
            }

    fun observeAllNotesForAdmin(): Flow<List<StudyNote>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(NOTES_COLLECTION)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        StudyNote::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
                }
                .catch { error ->
                    if (auth.currentUser?.uid == uid) {
                        logFlowError(error, OperationType.LIST, NOTES_COLLECTION)
                    }
                    throw error
                }
        )
    }

    fun observePublishedQuizzes(): Flow<List<ChapterQuiz>> =
        db.collection(QUIZZES_COLLECTION)
            .whereEqualTo("published", true)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    ChapterQuiz::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
            }
            .catch { error ->
                logFlowError(error, OperationType.LIST, QUIZZES_COLLECTION)
                throw error
            }

    fun observeAllQuizzesForAdmin(): Flow<List<ChapterQuiz>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(QUIZZES_COLLECTION)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChapterQuiz::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    ).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
                }
                .catch { error ->
                    if (auth.currentUser?.uid == uid) {
                        logFlowError(error, OperationType.LIST, QUIZZES_COLLECTION)
                    }
                    throw error
                }
        )
    }

    fun observeQuizAttempts(userId: String): Flow<List<QuizAttempt>> {
        val path = "$USERS_COLLECTION/$userId/$ATTEMPTS_SUBCOLLECTION"
        return db.collection(USERS_COLLECTION)
            .document(userId)
            .collection(ATTEMPTS_SUBCOLLECTION)
            .snapshots()
            .map { snapshot ->
                snapshot.toObjects(
                    QuizAttempt::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                ).sortedByDescending { it.completedAt?.toDate()?.time ?: 0L }
            }
            .catch { error ->
                if (auth.currentUser?.uid == userId) {
                    logFlowError(error, OperationType.LIST, path)
                }
                throw error
            }
    }

    fun loadLocalQuizAttempts(): List<QuizAttempt> {
        val raw = prefs?.getString(KEY_LOCAL_ATTEMPTS, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val millis = obj.optLong("completedAtMillis", 0L)
                    add(
                        QuizAttempt(
                            id = obj.optString("id", UUID.randomUUID().toString()),
                            quizId = obj.optString("quizId", ""),
                            chapterTitle = obj.optString("chapterTitle", ""),
                            classLevel = obj.optInt("classLevel", 10),
                            subjectId = obj.optString("subjectId", "science"),
                            bookId = obj.optString("bookId", ""),
                            score = obj.optInt("score", 0),
                            totalQuestions = obj.optInt("totalQuestions", 0),
                            completedAt = if (millis > 0L) Timestamp(Date(millis)) else null,
                        )
                    )
                }
            }.sortedByDescending { it.completedAt?.toDate()?.time ?: 0L }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveLocalQuizAttempt(quiz: ChapterQuiz, score: Int): List<QuizAttempt> {
        val nowMillis = System.currentTimeMillis()
        val entry = QuizAttempt(
            id = "local_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            quizId = quiz.id.ifBlank { "local_${quiz.classLevel}_${quiz.subjectId}_${quiz.chapterNumber}" },
            chapterTitle = quiz.chapterTitle.trim().take(150),
            classLevel = quiz.classLevel,
            subjectId = quiz.subjectId,
            bookId = quiz.bookId,
            score = score.coerceIn(0, quiz.questions.size),
            totalQuestions = quiz.questions.size,
            completedAt = Timestamp(Date(nowMillis)),
        )
        val updated = (listOf(entry) + loadLocalQuizAttempts()).take(MAX_LOCAL_ATTEMPTS)
        try {
            val arr = JSONArray()
            updated.forEach { a ->
                arr.put(
                    JSONObject().apply {
                        put("id", a.id)
                        put("quizId", a.quizId)
                        put("chapterTitle", a.chapterTitle)
                        put("classLevel", a.classLevel)
                        put("subjectId", a.subjectId)
                        put("bookId", a.bookId)
                        put("score", a.score)
                        put("totalQuestions", a.totalQuestions)
                        put("completedAtMillis", a.completedAt?.toDate()?.time ?: nowMillis)
                    }
                )
            }
            prefs?.edit()?.putString(KEY_LOCAL_ATTEMPTS, arr.toString())?.apply()
        } catch (_: Exception) {
            // Keep in-memory list even if prefs fail
        }
        return updated
    }

    suspend fun checkAdminMarker(userId: String): Boolean {
        val path = "$ADMINS_COLLECTION/$userId"
        return try {
            val snap = db.collection(ADMINS_COLLECTION).document(userId).get().await()
            snap.exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, path)
            false
        }
    }

    suspend fun saveNote(note: StudyNote): Result<Unit> {
        var docPath = NOTES_COLLECTION
        return try {
            val uid = requireUserId()
            validateNoteFields(note)

            val isExistingLive = note.id.isNotBlank() && !note.isStarterFallback
            val docRef = if (note.id.isNotBlank()) {
                db.collection(NOTES_COLLECTION).document(note.id)
            } else {
                db.collection(NOTES_COLLECTION).document()
            }
            docPath = docRef.path

            val bookName = if (note.bookId.isNotBlank()) {
                WhatStudyCurriculum.findBook(note.classLevel, note.subjectId, note.bookId)?.nameHindi
                    ?: note.bookName.trim()
            } else {
                ""
            }

            if (isExistingLive) {
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    val updatePayload = mutableMapOf<String, Any>(
                        "classLevel" to note.classLevel,
                        "subjectId" to note.subjectId.trim(),
                        "bookId" to note.bookId.trim(),
                        "bookName" to bookName,
                        "chapterNumber" to note.chapterNumber,
                        "chapterTitle" to note.chapterTitle.trim(),
                        "content" to note.content.trim(),
                        "examTip" to note.examTip.trim(),
                        "published" to note.published,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    docRef.update(updatePayload).await()
                    return Result.success(Unit)
                }
            }

            val createPayload = mapOf(
                "classLevel" to note.classLevel,
                "subjectId" to note.subjectId.trim(),
                "bookId" to note.bookId.trim(),
                "bookName" to bookName,
                "chapterNumber" to note.chapterNumber,
                "chapterTitle" to note.chapterTitle.trim(),
                "content" to note.content.trim(),
                "examTip" to note.examTip.trim(),
                "published" to note.published,
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(createPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteNote(noteId: String): Result<Unit> {
        val docPath = "$NOTES_COLLECTION/$noteId"
        return try {
            requireUserId()
            require(noteId.isNotBlank() && VALID_ID_REGEX.matches(noteId)) {
                "अमान्य नोट आईडी।"
            }
            db.collection(NOTES_COLLECTION).document(noteId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun saveQuiz(quiz: ChapterQuiz): Result<Unit> {
        var docPath = QUIZZES_COLLECTION
        return try {
            val uid = requireUserId()
            validateQuizFields(quiz)

            val isExistingLive = quiz.id.isNotBlank() && !quiz.isStarterFallback
            val docRef = if (quiz.id.isNotBlank()) {
                db.collection(QUIZZES_COLLECTION).document(quiz.id)
            } else {
                db.collection(QUIZZES_COLLECTION).document()
            }
            docPath = docRef.path

            val bookName = if (quiz.bookId.isNotBlank()) {
                WhatStudyCurriculum.findBook(quiz.classLevel, quiz.subjectId, quiz.bookId)?.nameHindi
                    ?: quiz.bookName.trim()
            } else {
                ""
            }

            val nativeQuestions: List<Map<String, Any>> = quiz.questions.map { q ->
                val map = mutableMapOf<String, Any>(
                    "question" to q.question.trim(),
                    "options" to q.options.map { it.trim() },
                    "correctIndex" to q.correctIndex,
                )
                if (q.explanation.isNotBlank()) {
                    map["explanation"] = q.explanation.trim().take(600)
                }
                map
            }

            if (isExistingLive) {
                val existingSnap = docRef.get().await()
                if (existingSnap.exists()) {
                    val updatePayload = mapOf<String, Any>(
                        "classLevel" to quiz.classLevel,
                        "subjectId" to quiz.subjectId.trim(),
                        "bookId" to quiz.bookId.trim(),
                        "bookName" to bookName,
                        "chapterNumber" to quiz.chapterNumber,
                        "chapterTitle" to quiz.chapterTitle.trim(),
                        "questions" to nativeQuestions,
                        "published" to quiz.published,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                    docRef.update(updatePayload).await()
                    return Result.success(Unit)
                }
            }

            val createPayload = mapOf<String, Any>(
                "classLevel" to quiz.classLevel,
                "subjectId" to quiz.subjectId.trim(),
                "bookId" to quiz.bookId.trim(),
                "bookName" to bookName,
                "chapterNumber" to quiz.chapterNumber,
                "chapterTitle" to quiz.chapterTitle.trim(),
                "questions" to nativeQuestions,
                "published" to quiz.published,
                "authorId" to uid,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(createPayload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteQuiz(quizId: String): Result<Unit> {
        val docPath = "$QUIZZES_COLLECTION/$quizId"
        return try {
            requireUserId()
            require(quizId.isNotBlank() && VALID_ID_REGEX.matches(quizId)) {
                "अमान्य क्विज़ आईडी।"
            }
            db.collection(QUIZZES_COLLECTION).document(quizId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun recordQuizAttemptIfSignedIn(
        quiz: ChapterQuiz,
        score: Int,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            return Result.success(Unit)
        }
        var docPath = "$USERS_COLLECTION/$uid/$ATTEMPTS_SUBCOLLECTION"
        return try {
            val total = quiz.questions.size
            require(total in 1..50) { "अमान्य प्रश्नों की संख्या।" }
            require(score in 0..total) { "अमान्य स्कोर।" }

            val docRef = db.collection(USERS_COLLECTION)
                .document(uid)
                .collection(ATTEMPTS_SUBCOLLECTION)
                .document()
            docPath = docRef.path

            val payload = mapOf<String, Any>(
                "quizId" to quiz.id.ifBlank { "local_${quiz.classLevel}_${quiz.subjectId}_${quiz.chapterNumber}" },
                "chapterTitle" to quiz.chapterTitle.trim().take(150),
                "classLevel" to quiz.classLevel,
                "subjectId" to quiz.subjectId,
                "bookId" to quiz.bookId,
                "score" to score,
                "totalQuestions" to total,
                "completedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun seedStarterContentToFirestore(): Result<Int> {
        return try {
            requireUserId()
            var count = 0
            for (note in StarterContent.notes) {
                val res = saveNote(note.copy(isStarterFallback = false, published = true))
                if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Seeding failed"))
                count++
            }
            for (quiz in StarterContent.quizzes) {
                val res = saveQuiz(quiz.copy(isStarterFallback = false, published = true))
                if (res.isFailure) return Result.failure(res.exceptionOrNull() ?: IllegalStateException("Seeding failed"))
                count++
            }
            Result.success(count)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "$NOTES_COLLECTION/$QUIZZES_COLLECTION")
            Result.failure(e)
        }
    }

    private fun validateNoteFields(note: StudyNote) {
        require(note.classLevel in 6..12) { "कक्षा 6 से 12 के बीच होनी चाहिए।" }
        require(note.subjectId in ALLOWED_SUBJECT_IDS) { "कृपया मान्य विषय चुनें।" }
        require(note.chapterNumber in 1..100) { "अध्याय संख्या 1 से 100 के बीच होनी चाहिए।" }
        require(note.chapterTitle.trim().length in 1..150) { "अध्याय का शीर्षक आवश्यक है (अधिकतम 150 अक्षर)।" }
        require(note.content.trim().length in 1..30000) { "नोट्स की सामग्री आवश्यक है (अधिकतम 30,000 अक्षर)।" }
        require(note.examTip.trim().length <= 2000) { "एग्जाम टिप अधिकतम 2000 अक्षर का हो सकता है।" }
    }

    private fun validateQuizFields(quiz: ChapterQuiz) {
        require(quiz.classLevel in 6..12) { "कक्षा 6 से 12 के बीच होनी चाहिए।" }
        require(quiz.subjectId in ALLOWED_SUBJECT_IDS) { "कृपया मान्य विषय चुनें।" }
        require(quiz.chapterNumber in 1..100) { "अध्याय संख्या 1 से 100 के बीच होनी चाहिए।" }
        require(quiz.chapterTitle.trim().length in 1..150) { "अध्याय का शीर्षक आवश्यक है (अधिकतम 150 अक्षर)।" }
        require(quiz.questions.size in 1..50) { "क्विज़ में 1 से 50 प्रश्न होने चाहिए।" }
        quiz.questions.forEachIndexed { idx, q ->
            require(q.question.trim().length in 1..500) { "प्रश्न ${idx + 1} खाली या बहुत बड़ा है।" }
            require(q.options.size in 2..6) { "प्रश्न ${idx + 1} में 2 से 6 विकल्प होने चाहिए।" }
            require(q.correctIndex in q.options.indices) { "प्रश्न ${idx + 1} का सही विकल्प क्रमांक अमान्य है।" }
        }
    }

    private fun logFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: (error as? Exception) ?: return
        handleFirestoreError(toLog, op, path)
    }

    companion object {
        const val NOTES_COLLECTION = "notes"
        const val QUIZZES_COLLECTION = "quizzes"
        const val USERS_COLLECTION = "users"
        const val ATTEMPTS_SUBCOLLECTION = "quiz_attempts"
        const val ADMINS_COLLECTION = "admins"
        const val OWNER_ADMIN_EMAIL = "ranjeetranjeet809465@gmail.com"

        private const val LOCAL_PREFS_NAME = "whatstudy_local_cache"
        private const val KEY_LOCAL_ATTEMPTS = "local_quiz_attempts"
        private const val MAX_LOCAL_ATTEMPTS = 25

        private val VALID_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]{1,128}$")
        private val ALLOWED_SUBJECT_IDS = setOf(
            "hindi", "english", "maths", "science", "social_science", "sanskrit",
            "hindi_sahitya", "hindi_anivarya", "geography", "political_science",
        )

        @Volatile
        private var configuredDbId: String? = null

        fun createConfiguredFirestore(context: Context): FirebaseFirestore {
            val databaseId = context.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(databaseId)
            if (configuredDbId != databaseId) {
                synchronized(this) {
                    if (configuredDbId != databaseId) {
                        try {
                            val settings = FirebaseFirestoreSettings.Builder()
                                .setLocalCacheSettings(
                                    PersistentCacheSettings.newBuilder()
                                        .setSizeBytes(50L * 1024L * 1024L)
                                        .build()
                                )
                                .build()
                            db.firestoreSettings = settings
                        } catch (e: IllegalStateException) {
                            Log.w("WhatStudyRepo", "Firestore settings already initialized: ${e.message}")
                        }
                        configuredDbId = databaseId
                    }
                }
            }
            return db
        }
    }
}
