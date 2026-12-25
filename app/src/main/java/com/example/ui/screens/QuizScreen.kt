package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.ChapterQuiz
import com.example.model.WhatStudyCurriculum
import com.example.ui.components.WhatStudyTopBar
import com.example.ui.theme.QuizCorrectBg
import com.example.ui.theme.QuizCorrectBgDark
import com.example.ui.theme.QuizCorrectBorder
import com.example.ui.theme.QuizWrongBg
import com.example.ui.theme.QuizWrongBgDark
import com.example.ui.theme.QuizWrongBorder

@Composable
fun QuizScreen(
    quiz: ChapterQuiz,
    onBack: () -> Unit,
    onQuizFinished: (score: Int, onSaved: (Boolean) -> Unit) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    var currentIndex by remember(quiz.id) { mutableIntStateOf(0) }
    var selectedOption by remember(quiz.id, currentIndex) { mutableStateOf<Int?>(null) }
    var score by remember(quiz.id) { mutableIntStateOf(0) }
    var isCompleted by remember(quiz.id) { mutableStateOf(false) }
    var scoreSaved by remember(quiz.id) { mutableStateOf<Boolean?>(null) }

    val total = quiz.questions.size
    val isDark = isSystemInDarkTheme()
    val correctBg = if (isDark) QuizCorrectBgDark else QuizCorrectBg
    val wrongBg = if (isDark) QuizWrongBgDark else QuizWrongBg

    fun restartQuiz() {
        currentIndex = 0
        selectedOption = null
        score = 0
        isCompleted = false
        scoreSaved = null
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            WhatStudyTopBar(
                title = "MCQ क्विज़ • अध्याय ${quiz.chapterNumber}",
                subtitle = WhatStudyCurriculum.classLabel(quiz.classLevel),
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
            if (isCompleted || total == 0) {
                val pct = if (total > 0) (score * 100) / total else 0
                val feedbackText = when {
                    pct >= 80 -> "शानदार प्रदर्शन! आपकी तैयारी बहुत अच्छी है।"
                    pct >= 50 -> "अच्छा प्रयास! थोड़े और अभ्यास से पूरे अंक मिलेंगे।"
                    else -> "चिंता न करें, नोट्स दोबारा पढ़ें और फिर प्रयास करें।"
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 560.dp),
                    contentPadding = PaddingValues(20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    item {
                        Spacer(Modifier.height(12.dp))
                        Surface(
                            shape = RoundedCornerShape(28.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            shadowElevation = 2.dp,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("quiz_summary_card"),
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(72.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.EmojiEvents,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.secondary,
                                            modifier = Modifier.size(38.dp),
                                        )
                                    }
                                }
                                Spacer(Modifier.height(16.dp))
                                Text(
                                    text = quiz.chapterTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "$score / $total",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Spacer(Modifier.height(4.dp))
                                Surface(
                                    shape = RoundedCornerShape(50.dp),
                                    color = if (pct >= 50) correctBg else wrongBg,
                                ) {
                                    Text(
                                        text = "सटीकता: $pct%",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (pct >= 50) QuizCorrectBorder else QuizWrongBorder,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                                    )
                                }
                                Spacer(Modifier.height(14.dp))
                                Text(
                                    text = feedbackText,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                )

                                if (scoreSaved != null) {
                                    Spacer(Modifier.height(12.dp))
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.tertiary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = if (scoreSaved == true) "स्कोर आपके खाते में सुरक्षित हो गया" else "स्कोर स्थानीय रूप से दिखाया गया",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Button(
                            onClick = ::restartQuiz,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("quiz_retry_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Replay,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("पुनः प्रयास करें (Retry)")
                        }
                    }
                    item {
                        OutlinedButton(
                            onClick = onBack,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("quiz_back_to_chapters_button"),
                        ) {
                            Text("अध्याय सूची पर वापस जाएँ")
                        }
                    }
                }
            } else {
                val q = quiz.questions[currentIndex]
                val answered = selectedOption != null
                val progress = (currentIndex + if (answered) 1 else 0).toFloat() / total.toFloat()

                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 680.dp),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    item(key = "progress") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "प्रश्न ${currentIndex + 1} / $total",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = "स्कोर: $score",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp)),
                                color = MaterialTheme.colorScheme.primary,
                                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                            )
                        }
                    }

                    item(key = "question_card") {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(modifier = Modifier.padding(20.dp)) {
                                Text(
                                    text = quiz.chapterTitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    text = q.question,
                                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }

                    q.options.forEachIndexed { optIdx, optionText ->
                        item(key = "opt_${currentIndex}_$optIdx") {
                            val isSelected = selectedOption == optIdx
                            val isCorrect = optIdx == q.correctIndex

                            val bgColor = when {
                                !answered -> MaterialTheme.colorScheme.surface
                                isCorrect -> correctBg
                                isSelected && !isCorrect -> wrongBg
                                else -> MaterialTheme.colorScheme.surface
                            }
                            val borderColor = when {
                                !answered -> MaterialTheme.colorScheme.outline
                                isCorrect -> QuizCorrectBorder
                                isSelected && !isCorrect -> QuizWrongBorder
                                else -> MaterialTheme.colorScheme.outline
                            }
                            val badgeLetter = ('A' + optIdx).toString()

                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = bgColor,
                                border = BorderStroke(if (answered && (isCorrect || isSelected)) 2.dp else 1.dp, borderColor),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable(enabled = !answered) {
                                        selectedOption = optIdx
                                        if (optIdx == q.correctIndex) {
                                            score++
                                        }
                                    }
                                    .testTag("quiz_option_$optIdx"),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = when {
                                            answered && isCorrect -> QuizCorrectBorder
                                            answered && isSelected && !isCorrect -> QuizWrongBorder
                                            else -> MaterialTheme.colorScheme.surfaceVariant
                                        },
                                        modifier = Modifier.size(32.dp),
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Text(
                                                text = badgeLetter,
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = if (answered && (isCorrect || isSelected)) {
                                                    MaterialTheme.colorScheme.onPrimary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                },
                                            )
                                        }
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Text(
                                        text = optionText,
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (answered && isCorrect) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "सही उत्तर",
                                            tint = QuizCorrectBorder,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    } else if (answered && isSelected && !isCorrect) {
                                        Icon(
                                            imageVector = Icons.Filled.Cancel,
                                            contentDescription = "गलत उत्तर",
                                            tint = QuizWrongBorder,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }

                    item(key = "explanation_and_next") {
                        AnimatedVisibility(visible = answered) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                val wasRight = selectedOption == q.correctIndex
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = if (wasRight) correctBg else wrongBg,
                                    border = BorderStroke(
                                        1.dp,
                                        (if (wasRight) QuizCorrectBorder else QuizWrongBorder).copy(alpha = 0.45f),
                                    ),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text(
                                            text = if (wasRight) "शाबाश! बिल्कुल सही उत्तर।" else "सही उत्तर: ${q.options.getOrNull(q.correctIndex).orEmpty()}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (wasRight) QuizCorrectBorder else QuizWrongBorder,
                                        )
                                        if (q.explanation.isNotBlank()) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = q.explanation,
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = MaterialTheme.colorScheme.onSurface,
                                            )
                                        }
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (currentIndex + 1 < total) {
                                            currentIndex++
                                            selectedOption = null
                                        } else {
                                            isCompleted = true
                                            onQuizFinished(score) { saved -> scoreSaved = saved }
                                        }
                                    },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                    ),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                        .testTag("quiz_next_button"),
                                ) {
                                    Text(if (currentIndex + 1 < total) "अगला प्रश्न" else "परिणाम देखें")
                                    Spacer(Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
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
}
