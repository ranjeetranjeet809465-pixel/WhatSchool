package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.ChapterQuiz
import com.example.model.QuizAttempt
import com.example.model.StudyNote
import com.example.model.WhatStudyCurriculum
import com.example.ui.components.EmptyContentState
import com.example.ui.components.WhatStudyTopBar

private data class ChapterRowItem(
    val chapterNumber: Int,
    val title: String,
    val bookId: String,
    val bookName: String,
    val note: StudyNote?,
    val quiz: ChapterQuiz?,
    val bestAttempt: QuizAttempt?,
)

@Composable
fun SubjectDetailScreen(
    classLevel: Int,
    subjectId: String,
    initialBookId: String?,
    allNotes: List<StudyNote>,
    allQuizzes: List<ChapterQuiz>,
    attempts: List<QuizAttempt>,
    onBack: () -> Unit,
    onOpenNote: (StudyNote) -> Unit,
    onOpenQuiz: (ChapterQuiz) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val subject = remember(classLevel, subjectId) {
        WhatStudyCurriculum.findSubject(classLevel, subjectId)
    }
    var selectedBookId by remember(classLevel, subjectId, initialBookId) {
        mutableStateOf(
            when {
                subject?.hasBooks == true -> initialBookId ?: subject.books.first().id
                else -> ""
            }
        )
    }
    var filterTab by remember { mutableStateOf(0) } // 0 = सभी, 1 = नोट्स, 2 = क्विज़

    val chapters = remember(classLevel, subjectId, selectedBookId, allNotes, allQuizzes, attempts) {
        val notesForSelection = allNotes.filter {
            it.classLevel == classLevel &&
                it.subjectId == subjectId &&
                (selectedBookId.isBlank() || it.bookId == selectedBookId)
        }
        val quizzesForSelection = allQuizzes.filter {
            it.classLevel == classLevel &&
                it.subjectId == subjectId &&
                (selectedBookId.isBlank() || it.bookId == selectedBookId)
        }
        val chapterNumbers = (notesForSelection.map { it.chapterNumber } + quizzesForSelection.map { it.chapterNumber })
            .distinct()
            .sorted()

        chapterNumbers.map { num ->
            val note = notesForSelection.firstOrNull { it.chapterNumber == num }
            val quiz = quizzesForSelection.firstOrNull { it.chapterNumber == num }
            val best = quiz?.let { q ->
                attempts.filter { it.quizId == q.id }.maxByOrNull { it.score }
            }
            ChapterRowItem(
                chapterNumber = num,
                title = note?.chapterTitle ?: quiz?.chapterTitle.orEmpty(),
                bookId = note?.bookId ?: quiz?.bookId.orEmpty(),
                bookName = note?.bookName ?: quiz?.bookName.orEmpty(),
                note = note,
                quiz = quiz,
                bestAttempt = best,
            )
        }
    }

    val filteredChapters = remember(chapters, filterTab) {
        when (filterTab) {
            1 -> chapters.filter { it.note != null }
            2 -> chapters.filter { it.quiz != null }
            else -> chapters
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            WhatStudyTopBar(
                title = subject?.nameHindi ?: subjectId,
                subtitle = WhatStudyCurriculum.classLabel(classLevel),
                onBack = onBack,
            )
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 720.dp),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Book selector for Class 11 & 12 Arts
                if (subject?.hasBooks == true) {
                    item(key = "book_selector") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(
                                text = "किताब चुनें",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(subject.books, key = { it.id }) { book ->
                                    val isSelected = selectedBookId == book.id
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surface,
                                        border = if (isSelected) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { selectedBookId = book.id }
                                            .testTag("select_book_${book.id}"),
                                    ) {
                                        Text(
                                            text = book.displayTitle,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (isSelected) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Filter tabs (All / Notes / Quiz)
                item(key = "filter_tabs") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            0 to "सभी (${chapters.size})",
                            1 to "नोट्स (${chapters.count { it.note != null }})",
                            2 to "क्विज़ (${chapters.count { it.quiz != null }})",
                        ).forEach { (idx, label) ->
                            val active = filterTab == idx
                            Surface(
                                shape = RoundedCornerShape(50.dp),
                                color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(
                                    1.dp,
                                    if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                ),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .clip(RoundedCornerShape(50.dp))
                                    .clickable { filterTab = idx }
                                    .testTag("chapter_filter_$idx"),
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                    ),
                                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }

                if (filteredChapters.isEmpty()) {
                    item(key = "empty") {
                        EmptyContentState(
                            title = "इस श्रेणी में अभी कोई अध्याय नहीं है",
                            subtitle = "एडमिन पैनल से नए हिंदी नोट्स और MCQ क्विज़ जोड़े जा सकते हैं। तब तक कक्षा 10 या 12 के अन्य विषय देखें।",
                        )
                    }
                } else {
                    items(filteredChapters, key = { "${it.bookId}_${it.chapterNumber}" }) { ch ->
                        ChapterCard(
                            chapter = ch,
                            onReadNote = { ch.note?.let(onOpenNote) },
                            onStartQuiz = { ch.quiz?.let(onOpenQuiz) },
                        )
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }
}

@Composable
private fun ChapterCard(
    chapter: ChapterRowItem,
    onReadNote: () -> Unit,
    onStartQuiz: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = "${chapter.chapterNumber}",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "अध्याय ${chapter.chapterNumber}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = chapter.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
            }

            // Badges row
            Spacer(Modifier.height(10.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (chapter.note?.examTip?.isNotBlank() == true) {
                    Surface(
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "एग्जाम टिप",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                chapter.bestAttempt?.let { best ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(50.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(13.dp),
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "सर्वश्रेष्ठ: ${best.score}/${best.totalQuestions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                            )
                        }
                    }
                }
                if (chapter.note?.isStarterFallback == true) {
                    Text(
                        text = "ऑफलाइन नमूना",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (chapter.note != null) {
                    FilledTonalButton(
                        onClick = onReadNote,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.filledTonalButtonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("read_note_ch_${chapter.chapterNumber}"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.MenuBook,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("नोट्स पढ़ें")
                    }
                }
                if (chapter.quiz != null) {
                    OutlinedButton(
                        onClick = onStartQuiz,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        colors = ButtonDefaults.outlinedButtonColors(
                            contentColor = MaterialTheme.colorScheme.secondary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("start_quiz_ch_${chapter.chapterNumber}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Quiz,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text("क्विज़ (${chapter.quiz.questions.size})")
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
