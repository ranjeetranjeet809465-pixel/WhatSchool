package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.WhatStudyRepository
import com.example.ui.auth.signOutUser
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoteReaderScreen
import com.example.ui.screens.QuizScreen
import com.example.ui.screens.SubjectDetailScreen
import com.example.ui.theme.WhatStudyTheme
import com.example.ui.viewmodel.AppRoute
import com.example.ui.viewmodel.WhatStudyViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            WhatStudyTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    WhatStudyApp()
                }
            }
        }
    }
}

@Composable
private fun WhatStudyApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val viewModel: WhatStudyViewModel = viewModel(
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                WhatStudyViewModel(repository = WhatStudyRepository(app.applicationContext))
            }
        },
    )

    // Keep ViewModel synced with optional Admin Google Sign-In state without blocking student UX
    LaunchedEffect(currentUser?.uid, currentUser?.email, currentUser?.isEmailVerified) {
        viewModel.updateAuthSession(
            userId = currentUser?.uid,
            email = currentUser?.email,
            isEmailVerified = currentUser?.isEmailVerified ?: false,
        )
    }

    val backStack by viewModel.backStack.collectAsStateWithLifecycle()
    val currentRoute = backStack.lastOrNull() ?: AppRoute.Home
    val selectedJuniorClass by viewModel.selectedJuniorClass.collectAsStateWithLifecycle()
    val selectedSeniorClass by viewModel.selectedSeniorClass.collectAsStateWithLifecycle()
    val effectiveNotes by viewModel.effectiveNotes.collectAsStateWithLifecycle()
    val effectiveQuizzes by viewModel.effectiveQuizzes.collectAsStateWithLifecycle()
    val isUsingStarterOnly by viewModel.isUsingStarterOnlyNotes.collectAsStateWithLifecycle()
    val attempts by viewModel.quizAttempts.collectAsStateWithLifecycle()

    val authSession by viewModel.authSession.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val adminLoginError by viewModel.adminLoginError.collectAsStateWithLifecycle()
    val adminNotesState by viewModel.adminNotesState.collectAsStateWithLifecycle()
    val adminQuizzesState by viewModel.adminQuizzesState.collectAsStateWithLifecycle()
    val adminStatusMessage by viewModel.adminStatusMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()

    val handleSignOut: () -> Unit = {
        signOutUser(credentialManager = credentialManager, scope = scope)
    }

    AnimatedContent(
        targetState = currentRoute,
        transitionSpec = {
            fadeIn(animationSpec = tween(220)) togetherWith fadeOut(animationSpec = tween(180))
        },
        label = "WhatStudyRouteTransition",
    ) { route ->
        when (route) {
            is AppRoute.Home -> {
                HomeScreen(
                    selectedJuniorClass = selectedJuniorClass,
                    selectedSeniorClass = selectedSeniorClass,
                    notes = effectiveNotes,
                    quizzes = effectiveQuizzes,
                    recentAttempts = attempts,
                    isUsingStarterOnly = isUsingStarterOnly,
                    userEmail = authSession.email,
                    onSelectJuniorClass = viewModel::selectJuniorClass,
                    onSelectSeniorClass = viewModel::selectSeniorClass,
                    onOpenSubject = { classLevel, subjectId, bookId ->
                        viewModel.navigateTo(AppRoute.SubjectDetail(classLevel, subjectId, bookId))
                    },
                    onOpenAdmin = {
                        viewModel.clearAdminStatus()
                        viewModel.navigateTo(AppRoute.Admin)
                    },
                    onSignOut = handleSignOut,
                    modifier = Modifier
                        .statusBarsPadding()
                        .navigationBarsPadding(),
                )
            }

            is AppRoute.SubjectDetail -> {
                SubjectDetailScreen(
                    classLevel = route.classLevel,
                    subjectId = route.subjectId,
                    initialBookId = route.initialBookId,
                    allNotes = effectiveNotes,
                    allQuizzes = effectiveQuizzes,
                    attempts = attempts,
                    onBack = { viewModel.navigateBack() },
                    onOpenNote = { note -> viewModel.navigateTo(AppRoute.NoteReader(note)) },
                    onOpenQuiz = { quiz -> viewModel.navigateTo(AppRoute.QuizPlayer(quiz)) },
                )
            }

            is AppRoute.NoteReader -> {
                val linkedQuiz = remember(route.note, effectiveQuizzes) {
                    viewModel.findQuizForNote(route.note)
                }
                NoteReaderScreen(
                    note = route.note,
                    linkedQuiz = linkedQuiz,
                    onBack = { viewModel.navigateBack() },
                    onStartQuiz = { quiz -> viewModel.navigateTo(AppRoute.QuizPlayer(quiz)) },
                )
            }

            is AppRoute.QuizPlayer -> {
                QuizScreen(
                    quiz = route.quiz,
                    onBack = { viewModel.navigateBack() },
                    onQuizFinished = { score, onSaved ->
                        viewModel.recordQuizCompletion(route.quiz, score, onSaved)
                    },
                )
            }

            is AppRoute.Admin -> {
                AdminScreen(
                    isSignedIn = authSession.isSignedIn,
                    isAdmin = isAdmin,
                    userEmail = authSession.email,
                    userId = authSession.userId,
                    loginErrorMessage = adminLoginError,
                    adminNotesState = adminNotesState,
                    adminQuizzesState = adminQuizzesState,
                    statusMessage = adminStatusMessage,
                    isBusy = isBusy,
                    onBack = { viewModel.navigateBack() },
                    onDismissStatus = viewModel::clearAdminStatus,
                    onSetLoginError = viewModel::setAdminLoginError,
                    onSaveNote = viewModel::saveNote,
                    onDeleteNote = viewModel::deleteNote,
                    onSaveQuiz = viewModel::saveQuiz,
                    onDeleteQuiz = viewModel::deleteQuiz,
                    onSeedStarter = viewModel::seedStarterContent,
                    onSignInSuccess = {
                        val user = Firebase.auth.currentUser
                        val email = user?.email
                        val verified = user?.isEmailVerified ?: false
                        val isAuthorized = verified && email.equals(WhatStudyRepository.OWNER_ADMIN_EMAIL, ignoreCase = true)
                        if (!isAuthorized) {
                            viewModel.setAdminLoginError("आप Admin नहीं हैं। केवल अधिकृत Admin ही बदलाव कर सकते हैं।")
                            handleSignOut()
                        } else {
                            viewModel.setAdminLoginError(null)
                            viewModel.updateAuthSession(
                                userId = user?.uid,
                                email = email,
                                isEmailVerified = true,
                            )
                        }
                    },
                    onUnauthorizedSignOut = handleSignOut,
                    onSignOutAndSwitch = {
                        viewModel.setAdminLoginError(null)
                        handleSignOut()
                    },
                )
            }
        }
    }
}
