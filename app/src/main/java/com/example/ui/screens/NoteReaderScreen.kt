package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.TextDecrease
import androidx.compose.material.icons.filled.TextIncrease
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChapterQuiz
import com.example.model.StudyNote
import com.example.model.WhatStudyCurriculum
import com.example.ui.components.ExamTipCard
import com.example.ui.components.RichHindiNoteRenderer
import com.example.ui.components.WhatStudyTopBar

@Composable
fun NoteReaderScreen(
    note: StudyNote,
    linkedQuiz: ChapterQuiz?,
    onBack: () -> Unit,
    onStartQuiz: (ChapterQuiz) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var fontSizeSp by remember { mutableFloatStateOf(17f) }
    val subject = remember(note.classLevel, note.subjectId) {
        WhatStudyCurriculum.findSubject(note.classLevel, note.subjectId)
    }
    val breadcrumb = remember(note, subject) {
        buildString {
            append(WhatStudyCurriculum.classLabel(note.classLevel))
            if (subject != null) {
                append(" • ${subject.nameHindi}")
            }
            if (note.bookName.isNotBlank()) {
                append(" • ${note.bookName}")
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            WhatStudyTopBar(
                title = "अध्याय ${note.chapterNumber}",
                subtitle = subject?.nameHindi,
                onBack = onBack,
                actions = {
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp - 1.5f).coerceAtLeast(14f) },
                        modifier = Modifier.testTag("font_decrease_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextDecrease,
                            contentDescription = "अक्षर छोटे करें",
                        )
                    }
                    IconButton(
                        onClick = { fontSizeSp = (fontSizeSp + 1.5f).coerceAtMost(24f) },
                        modifier = Modifier.testTag("font_increase_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.TextIncrease,
                            contentDescription = "अक्षर बड़े करें",
                        )
                    }
                },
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
                    .widthIn(max = 680.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                item(key = "note_header") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer,
                            shape = RoundedCornerShape(50.dp),
                        ) {
                            Text(
                                text = breadcrumb,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                            )
                        }
                        Text(
                            text = note.chapterTitle,
                            style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }

                item(key = "note_content_card") {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        RichHindiNoteRenderer(
                            content = note.content,
                            bodyFontSize = fontSizeSp.sp,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 20.dp),
                        )
                    }
                }

                if (note.examTip.isNotBlank()) {
                    item(key = "exam_tip") {
                        ExamTipCard(tipText = note.examTip)
                    }
                }

                if (linkedQuiz != null) {
                    item(key = "linked_quiz_cta") {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = "अपनी तैयारी परखें!",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                                Text(
                                    text = "इस अध्याय पर आधारित ${linkedQuiz.questions.size} वस्तुनिष्ठ (MCQ) प्रश्नों का अभ्यास करें।",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.9f),
                                )
                                Button(
                                    onClick = { onStartQuiz(linkedQuiz) },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.secondary,
                                        contentColor = MaterialTheme.colorScheme.onSecondary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(50.dp)
                                        .testTag("note_reader_start_quiz_button"),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Quiz,
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text("अध्याय का क्विज़ शुरू करें")
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_space") {
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
}
