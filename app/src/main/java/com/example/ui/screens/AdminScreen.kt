package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.WhatStudyRepository
import com.example.model.ChapterQuiz
import com.example.model.StudyNote
import com.example.model.UiState
import com.example.model.WhatStudyCurriculum
import com.example.ui.auth.GoogleSignInButton
import com.example.ui.components.EmptyContentState
import com.example.ui.components.WhatStudyTopBar
import com.example.ui.viewmodel.StatusBannerMessage

@Composable
fun AdminScreen(
    isSignedIn: Boolean,
    isAdmin: Boolean,
    userEmail: String?,
    userId: String?,
    loginErrorMessage: String?,
    adminNotesState: UiState<List<StudyNote>>,
    adminQuizzesState: UiState<List<ChapterQuiz>>,
    statusMessage: StatusBannerMessage?,
    isBusy: Boolean,
    onBack: () -> Unit,
    onDismissStatus: () -> Unit,
    onSetLoginError: (String?) -> Unit,
    onSaveNote: (StudyNote, () -> Unit) -> Unit,
    onDeleteNote: (String) -> Unit,
    onSaveQuiz: (ChapterQuiz, () -> Unit) -> Unit,
    onDeleteQuiz: (String) -> Unit,
    onSeedStarter: () -> Unit,
    onSignInSuccess: () -> Unit,
    onUnauthorizedSignOut: () -> Unit,
    onSignOutAndSwitch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = नोट्स, 1 = क्विज़
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var showNoteDialog by remember { mutableStateOf(false) }
    var editingQuiz by remember { mutableStateOf<ChapterQuiz?>(null) }
    var showQuizDialog by remember { mutableStateOf(false) }
    var deleteNoteTarget by remember { mutableStateOf<StudyNote?>(null) }
    var deleteQuizTarget by remember { mutableStateOf<ChapterQuiz?>(null) }

    // If any unauthorized Google account is signed in, deny access and sign out immediately
    androidx.compose.runtime.LaunchedEffect(isSignedIn, isAdmin, userId) {
        if (isSignedIn && !isAdmin) {
            onSetLoginError("आप Admin नहीं हैं। केवल अधिकृत Admin ही बदलाव कर सकते हैं।")
            onUnauthorizedSignOut()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            WhatStudyTopBar(
                title = "Admin Panel",
                subtitle = when {
                    !isSignedIn || !isAdmin -> "एडमिन लॉगिन"
                    else -> "सामग्री प्रबंधन"
                },
                onBack = onBack,
                actions = {
                    if (isSignedIn && isAdmin) {
                        IconButton(
                            onClick = onSignOutAndSwitch,
                            modifier = Modifier.testTag("admin_switch_account_button"),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Logout,
                                contentDescription = "साइन आउट करें",
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (isSignedIn && isAdmin) {
                FloatingActionButton(
                    onClick = {
                        if (selectedTab == 0) {
                            editingNote = null
                            showNoteDialog = true
                        } else {
                            editingQuiz = null
                            showQuizDialog = true
                        }
                    },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("admin_add_fab"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Add,
                        contentDescription = if (selectedTab == 0) "नया नोट जोड़ें" else "नया क्विज़ जोड़ें",
                    )
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (!isSignedIn || !isAdmin) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 520.dp)
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.size(64.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.AdminPanelSettings,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(34.dp),
                                    )
                                }
                            }
                            Text(
                                text = "Admin लॉगिन",
                                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Text(
                                text = "विद्यार्थियों के लिए लॉगिन आवश्यक नहीं है। केवल अधिकृत Admin Google खाता ही लॉगिन करके सामग्री बदल सकता है।",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(4.dp))
                            GoogleSignInButton(
                                onAuthSuccess = {
                                    onSetLoginError(null)
                                    onSignInSuccess()
                                },
                                onAuthError = { msg -> onSetLoginError(msg) },
                                onAuthCancelled = {
                                    onSetLoginError("साइन इन रद्द कर दिया गया। कृपया पुनः प्रयास करें।")
                                },
                                label = "Sign In with Google",
                            )
                            if (!loginErrorMessage.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .testTag("admin_login_error_banner"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.Lock,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.error,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = loginErrorMessage,
                                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                        )
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = onBack,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                            ) {
                                Text("होम पर वापस जाएँ")
                            }
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp),
                ) {
                    // Admin Account Card + Seed Action
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AdminPanelSettings,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "सत्यापित एडमिन",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                    Text(
                                        text = userEmail ?: userId.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                OutlinedButton(
                                    onClick = onSeedStarter,
                                    enabled = !isBusy,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.testTag("admin_seed_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.CloudUpload,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("नमूना अपलोड")
                                }
                            }
                        }
                    }

                    // Inline Save / Error Status Banner
                    AnimatedVisibility(visible = statusMessage != null) {
                        statusMessage?.let { msg ->
                            val bg = if (msg.isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
                            val fg = if (msg.isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = bg,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 4.dp)
                                    .testTag("admin_status_banner"),
                            ) {
                                Row(
                                    modifier = Modifier.padding(start = 12.dp, top = 6.dp, bottom = 6.dp, end = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = if (msg.isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                        color = fg,
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(onClick = onDismissStatus) {
                                        Icon(
                                            imageVector = Icons.Filled.Close,
                                            contentDescription = "बंद करें",
                                            tint = fg,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    SecondaryTabRow(
                        selectedTabIndex = selectedTab,
                        containerColor = MaterialTheme.colorScheme.background,
                    ) {
                        Tab(
                            selected = selectedTab == 0,
                            onClick = { selectedTab = 0 },
                            text = {
                                val count = (adminNotesState as? UiState.Success)?.data?.size ?: 0
                                Text("नोट्स ($count)")
                            },
                            icon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null) },
                            modifier = Modifier.testTag("admin_tab_notes"),
                        )
                        Tab(
                            selected = selectedTab == 1,
                            onClick = { selectedTab = 1 },
                            text = {
                                val count = (adminQuizzesState as? UiState.Success)?.data?.size ?: 0
                                Text("क्विज़ ($count)")
                            },
                            icon = { Icon(Icons.Filled.Quiz, contentDescription = null) },
                            modifier = Modifier.testTag("admin_tab_quizzes"),
                        )
                    }

                    if (selectedTab == 0) {
                        when (adminNotesState) {
                            is UiState.Loading -> LoadingBox()
                            is UiState.Error -> ErrorBox(adminNotesState.message)
                            is UiState.Success -> {
                                val notes = adminNotesState.data
                                if (notes.isEmpty()) {
                                    EmptyContentState(
                                        title = "Firestore में अभी कोई नोट नहीं है",
                                        subtitle = "ऊपर 'नमूना अपलोड' दबाएँ या '+' बटन से पहला हिंदी नोट जोड़ें।",
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(notes, key = { it.id }) { note ->
                                            val subjName = WhatStudyCurriculum.findSubject(note.classLevel, note.subjectId)?.nameHindi ?: note.subjectId
                                            AdminItemCard(
                                                title = "अध्याय ${note.chapterNumber}: ${note.chapterTitle}",
                                                meta = buildString {
                                                    append("कक्षा ${note.classLevel} • $subjName")
                                                    if (note.bookName.isNotBlank()) append(" • ${note.bookName}")
                                                },
                                                published = note.published,
                                                onEdit = {
                                                    editingNote = note
                                                    showNoteDialog = true
                                                },
                                                onDelete = { deleteNoteTarget = note },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        when (adminQuizzesState) {
                            is UiState.Loading -> LoadingBox()
                            is UiState.Error -> ErrorBox(adminQuizzesState.message)
                            is UiState.Success -> {
                                val quizzes = adminQuizzesState.data
                                if (quizzes.isEmpty()) {
                                    EmptyContentState(
                                        title = "Firestore में अभी कोई क्विज़ नहीं है",
                                        subtitle = "ऊपर 'नमूना अपलोड' दबाएँ या '+' बटन से JSON MCQ क्विज़ जोड़ें।",
                                    )
                                } else {
                                    LazyColumn(
                                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 92.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        items(quizzes, key = { it.id }) { quiz ->
                                            val subjName = WhatStudyCurriculum.findSubject(quiz.classLevel, quiz.subjectId)?.nameHindi ?: quiz.subjectId
                                            AdminItemCard(
                                                title = "अध्याय ${quiz.chapterNumber}: ${quiz.chapterTitle}",
                                                meta = buildString {
                                                    append("कक्षा ${quiz.classLevel} • $subjName")
                                                    if (quiz.bookName.isNotBlank()) append(" • ${quiz.bookName}")
                                                    append(" • ${quiz.questions.size} प्रश्न")
                                                },
                                                published = quiz.published,
                                                onEdit = {
                                                    editingQuiz = quiz
                                                    showQuizDialog = true
                                                },
                                                onDelete = { deleteQuizTarget = quiz },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNoteDialog) {
        NoteEditorDialog(
            initialNote = editingNote,
            isBusy = isBusy,
            onDismiss = { showNoteDialog = false },
            onSave = { note ->
                onSaveNote(note) { showNoteDialog = false }
            },
        )
    }

    if (showQuizDialog) {
        QuizEditorDialog(
            initialQuiz = editingQuiz,
            isBusy = isBusy,
            onDismiss = { showQuizDialog = false },
            onSave = { quiz ->
                onSaveQuiz(quiz) { showQuizDialog = false }
            },
        )
    }

    deleteNoteTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteNoteTarget = null },
            title = { Text("नोट हटाएँ?") },
            text = { Text("क्या आप '${target.chapterTitle}' को Firestore से स्थायी रूप से हटाना चाहते हैं?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteNote(target.id)
                        deleteNoteTarget = null
                    },
                ) {
                    Text("हटाएँ", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteNoteTarget = null }) {
                    Text("रद्द करें")
                }
            },
        )
    }

    deleteQuizTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteQuizTarget = null },
            title = { Text("क्विज़ हटाएँ?") },
            text = { Text("क्या आप '${target.chapterTitle}' क्विज़ को स्थायी रूप से हटाना चाहते हैं?") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteQuiz(target.id)
                        deleteQuizTarget = null
                    },
                ) {
                    Text("हटाएँ", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteQuizTarget = null }) {
                    Text("रद्द करें")
                }
            },
        )
    }
}

@Composable
private fun AdminItemCard(
    title: String,
    meta: String,
    published: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(4.dp))
                Surface(
                    shape = RoundedCornerShape(50.dp),
                    color = if (published) MaterialTheme.colorScheme.tertiaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Text(
                        text = if (published) "प्रकाशित" else "ड्राफ्ट",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (published) MaterialTheme.colorScheme.onTertiaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
            IconButton(onClick = onEdit) {
                Icon(
                    imageVector = Icons.Filled.Edit,
                    contentDescription = "संपादित करें",
                    tint = MaterialTheme.colorScheme.primary,
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Filled.Delete,
                    contentDescription = "हटाएँ",
                    tint = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@Composable
private fun LoadingBox() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(40.dp),
        contentAlignment = Alignment.Center,
    ) {
        CircularProgressIndicator()
    }
}

@Composable
private fun ErrorBox(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onErrorContainer,
            modifier = Modifier.padding(16.dp),
        )
    }
}
