package com.example.ui.viewmodel

import android.util.Log
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.StarterContent
import com.example.data.WhatStudyRepository
import com.example.model.ChapterQuiz
import com.example.model.QuizAttempt
import com.example.model.StudyNote
import com.example.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@Immutable
sealed interface AppRoute {
    data object Home : AppRoute

    data class SubjectDetail(
        val classLevel: Int,
        val subjectId: String,
        val initialBookId: String? = null,
    ) : AppRoute

    data class NoteReader(
        val note: StudyNote,
    ) : AppRoute

    data class QuizPlayer(
        val quiz: ChapterQuiz,
    ) : AppRoute

    data object Admin : AppRoute
}

@Immutable
data class StatusBannerMessage(
    val text: String,
    val isError: Boolean,
)

@Immutable
data class AuthSession(
    val userId: String? = null,
    val email: String? = null,
    val isEmailVerified: Boolean = false,
) {
    val isSignedIn: Boolean get() = !userId.isNullOrBlank()
    val isOwnerAdmin: Boolean
        get() = isSignedIn &&
            isEmailVerified &&
            email.equals(WhatStudyRepository.OWNER_ADMIN_EMAIL, ignoreCase = true)
}

class WhatStudyViewModel(
    private val repository: WhatStudyRepository,
) : ViewModel() {

    private val _authSession = MutableStateFlow(AuthSession())
    val authSession: StateFlow<AuthSession> = _authSession.asStateFlow()

    private val _selectedJuniorClass = MutableStateFlow(10)
    val selectedJuniorClass: StateFlow<Int> = _selectedJuniorClass.asStateFlow()

    private val _selectedSeniorClass = MutableStateFlow(12)
    val selectedSeniorClass: StateFlow<Int> = _selectedSeniorClass.asStateFlow()

    private val _backStack = MutableStateFlow<List<AppRoute>>(listOf(AppRoute.Home))
    val backStack: StateFlow<List<AppRoute>> = _backStack.asStateFlow()

    private val _localAttempts = MutableStateFlow(repository.loadLocalQuizAttempts())

    // Locked strictly to the single verified Admin email
    val isAdmin: StateFlow<Boolean> = _authSession
        .map { session -> session.isOwnerAdmin }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = false,
        )

    private val _adminLoginError = MutableStateFlow<String?>(null)
    val adminLoginError: StateFlow<String?> = _adminLoginError.asStateFlow()

    private val _adminStatusMessage = MutableStateFlow<StatusBannerMessage?>(null)
    val adminStatusMessage: StateFlow<StatusBannerMessage?> = _adminStatusMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    fun setAdminLoginError(message: String?) {
        _adminLoginError.value = message
    }

    fun updateAuthSession(userId: String?, email: String?, isEmailVerified: Boolean) {
        val next = AuthSession(userId = userId, email = email, isEmailVerified = isEmailVerified)
        if (_authSession.value == next) return
        _authSession.value = next
        if (next.isOwnerAdmin) {
            _adminLoginError.value = null
        }
    }

    // Public read-only student catalog — works completely without logging in
    val liveNotesState: StateFlow<UiState<List<StudyNote>>> = repository.observePublishedNotes()
        .map<List<StudyNote>, UiState<List<StudyNote>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing published notes", root)
            emit(UiState.Error(root.localizedMessage ?: "नोट्स लोड करने में समस्या आई।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    val liveQuizzesState: StateFlow<UiState<List<ChapterQuiz>>> = repository.observePublishedQuizzes()
        .map<List<ChapterQuiz>, UiState<List<ChapterQuiz>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = unwrapFirestoreError(error)
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            Log.w(TAG, "Error observing published quizzes", root)
            emit(UiState.Error(root.localizedMessage ?: "क्विज़ लोड करने में समस्या आई।"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    @Suppress("OPT_IN_USAGE")
    val adminNotesState: StateFlow<UiState<List<StudyNote>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<StudyNote>>>(UiState.Success(emptyList()))
            } else {
                repository.observeAllNotesForAdmin()
                    .map<List<StudyNote>, UiState<List<StudyNote>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing admin notes", root)
                        emit(UiState.Error(root.localizedMessage ?: "एडमिन नोट्स लोड नहीं हो पाए।"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    @Suppress("OPT_IN_USAGE")
    val adminQuizzesState: StateFlow<UiState<List<ChapterQuiz>>> = isAdmin
        .flatMapLatest { admin ->
            if (!admin) {
                flowOf<UiState<List<ChapterQuiz>>>(UiState.Success(emptyList()))
            } else {
                repository.observeAllQuizzesForAdmin()
                    .map<List<ChapterQuiz>, UiState<List<ChapterQuiz>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = unwrapFirestoreError(error)
                        if (firestoreError == null && error is CancellationException) throw error
                        val root = firestoreError ?: error
                        Log.w(TAG, "Error observing admin quizzes", root)
                        emit(UiState.Error(root.localizedMessage ?: "एडमिन क्विज़ लोड नहीं हो पाए।"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading,
        )

    // Local quiz attempts work offline without sign-in; merge with Firestore attempts only when signed in
    @Suppress("OPT_IN_USAGE")
    private val cloudAttemptsFlow = _authSession.flatMapLatest { session ->
        val uid = session.userId
        if (uid.isNullOrBlank()) {
            flowOf(emptyList())
        } else {
            repository.observeQuizAttempts(uid)
                .catch { error ->
                    val firestoreError = unwrapFirestoreError(error)
                    if (firestoreError == null && error is CancellationException) throw error
                    Log.w(TAG, "Error observing cloud quiz attempts", firestoreError ?: error)
                    emit(emptyList())
                }
        }
    }

    val quizAttempts: StateFlow<List<QuizAttempt>> = combine(_localAttempts, cloudAttemptsFlow) { local, cloud ->
        if (cloud.isEmpty()) local else cloud
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = _localAttempts.value,
    )

    val effectiveNotes: StateFlow<List<StudyNote>> = liveNotesState
        .map { state ->
            val live = (state as? UiState.Success)?.data.orEmpty()
            val liveKeys = live.map { noteKey(it.classLevel, it.subjectId, it.bookId, it.chapterNumber) }.toSet()
            val fallbacks = StarterContent.notes.filter {
                noteKey(it.classLevel, it.subjectId, it.bookId, it.chapterNumber) !in liveKeys
            }
            (live + fallbacks).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StarterContent.notes,
        )

    val effectiveQuizzes: StateFlow<List<ChapterQuiz>> = liveQuizzesState
        .map { state ->
            val live = (state as? UiState.Success)?.data.orEmpty()
            val liveKeys = live.map { noteKey(it.classLevel, it.subjectId, it.bookId, it.chapterNumber) }.toSet()
            val fallbacks = StarterContent.quizzes.filter {
                noteKey(it.classLevel, it.subjectId, it.bookId, it.chapterNumber) !in liveKeys
            }
            (live + fallbacks).sortedWith(compareBy({ it.classLevel }, { it.subjectId }, { it.bookId }, { it.chapterNumber }))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = StarterContent.quizzes,
        )

    val isUsingStarterOnlyNotes: StateFlow<Boolean> = liveNotesState
        .map { state -> (state as? UiState.Success)?.data.isNullOrEmpty() }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = true,
        )

    fun selectJuniorClass(classLevel: Int) {
        _selectedJuniorClass.value = classLevel
    }

    fun selectSeniorClass(classLevel: Int) {
        _selectedSeniorClass.value = classLevel
    }

    fun navigateTo(route: AppRoute) {
        _backStack.value = _backStack.value + route
    }

    fun navigateBack(): Boolean {
        val current = _backStack.value
        if (current.size <= 1) return false
        _backStack.value = current.dropLast(1)
        return true
    }

    fun findQuizForNote(note: StudyNote): ChapterQuiz? {
        return effectiveQuizzes.value.firstOrNull {
            it.classLevel == note.classLevel &&
                it.subjectId == note.subjectId &&
                it.bookId == note.bookId &&
                it.chapterNumber == note.chapterNumber
        }
    }

    fun clearAdminStatus() {
        _adminStatusMessage.value = null
    }

    fun recordQuizCompletion(quiz: ChapterQuiz, score: Int, onSaved: (Boolean) -> Unit = {}) {
        // Always save locally so students keep recent scores with zero login
        _localAttempts.value = repository.saveLocalQuizAttempt(quiz, score)
        if (_authSession.value.isSignedIn) {
            viewModelScope.launch {
                val result = repository.recordQuizAttemptIfSignedIn(quiz, score)
                onSaved(result.isSuccess)
            }
        } else {
            onSaved(true)
        }
    }

    fun saveNote(note: StudyNote, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            _adminStatusMessage.value = null
            val res = repository.saveNote(note)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = "नोट सफलतापूर्वक सहेजा गया!",
                        isError = false,
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = e.localizedMessage ?: "नोट सहेजने में त्रुटि आई।",
                        isError = true,
                    )
                },
            )
        }
    }

    fun deleteNote(noteId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _adminStatusMessage.value = null
            val res = repository.deleteNote(noteId)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = "नोट सफलतापूर्वक हटाया गया।",
                        isError = false,
                    )
                },
                onFailure = { e ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = e.localizedMessage ?: "नोट हटाने में त्रुटि आई।",
                        isError = true,
                    )
                },
            )
        }
    }

    fun saveQuiz(quiz: ChapterQuiz, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            _adminStatusMessage.value = null
            val res = repository.saveQuiz(quiz)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = "क्विज़ सफलतापूर्वक सहेजा गया!",
                        isError = false,
                    )
                    onSuccess()
                },
                onFailure = { e ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = e.localizedMessage ?: "क्विज़ सहेजने में त्रुटि आई।",
                        isError = true,
                    )
                },
            )
        }
    }

    fun deleteQuiz(quizId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            _adminStatusMessage.value = null
            val res = repository.deleteQuiz(quizId)
            _isBusy.value = false
            res.fold(
                onSuccess = {
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = "क्विज़ सफलतापूर्वक हटाया गया।",
                        isError = false,
                    )
                },
                onFailure = { e ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = e.localizedMessage ?: "क्विज़ हटाने में त्रुटि आई।",
                        isError = true,
                    )
                },
            )
        }
    }

    fun seedStarterContent() {
        viewModelScope.launch {
            _isBusy.value = true
            _adminStatusMessage.value = null
            val res = repository.seedStarterContentToFirestore()
            _isBusy.value = false
            res.fold(
                onSuccess = { count ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = "$count नमूना नोट्स व क्विज़ Firestore में अपलोड हो गए!",
                        isError = false,
                    )
                },
                onFailure = { e ->
                    _adminStatusMessage.value = StatusBannerMessage(
                        text = e.localizedMessage ?: "नमूना डेटा अपलोड करने में त्रुटि आई।",
                        isError = true,
                    )
                },
            )
        }
    }

    private fun noteKey(classLevel: Int, subjectId: String, bookId: String, chapterNumber: Int): String =
        "${classLevel}_${subjectId}_${bookId}_$chapterNumber"

    private fun unwrapFirestoreError(error: Throwable): FirebaseFirestoreException? =
        generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()

    private companion object {
        const val TAG = "WhatStudyVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
