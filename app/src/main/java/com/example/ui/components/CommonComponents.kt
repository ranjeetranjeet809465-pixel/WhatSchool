package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.theme.ExamTipAccent
import com.example.ui.theme.ExamTipBg
import com.example.ui.theme.ExamTipBgDark
import com.example.ui.theme.ExamTipText
import com.example.ui.theme.ExamTipTextDark
import com.example.ui.theme.SaffronSoft
import com.example.ui.theme.SaffronWarm
import com.example.ui.theme.SageContainer
import com.example.ui.theme.SageEmerald
import com.example.ui.theme.ScholarIndigo
import com.example.ui.theme.ScholarIndigoContainer

fun subjectIconFor(subjectId: String): ImageVector = when (subjectId) {
    "hindi", "hindi_sahitya", "hindi_anivarya" -> Icons.AutoMirrored.Filled.MenuBook
    "english" -> Icons.Filled.Translate
    "maths" -> Icons.Filled.Calculate
    "science" -> Icons.Filled.Science
    "social_science" -> Icons.Filled.Public
    "sanskrit" -> Icons.Filled.HistoryEdu
    "geography" -> Icons.Filled.Public
    "political_science" -> Icons.Filled.AccountBalance
    else -> Icons.AutoMirrored.Filled.MenuBook
}

@Composable
fun subjectAccentColors(accentIndex: Int): Pair<Color, Color> {
    val isDark = isSystemInDarkTheme()
    return if (isDark) {
        when (accentIndex % 6) {
            0 -> Color(0xFF4D2B14) to Color(0xFFF3BA8B)
            1 -> Color(0xFF1F3559) to Color(0xFFA7C6F4)
            2 -> Color(0xFF282E4B) to Color(0xFFC2C9F8)
            3 -> Color(0xFF164232) to Color(0xFF8BD8BA)
            4 -> Color(0xFF3E2D18) to Color(0xFFF0C98D)
            else -> Color(0xFF3B2436) to Color(0xFFECB6DE)
        }
    } else {
        when (accentIndex % 6) {
            0 -> SaffronSoft to SaffronWarm
            1 -> ScholarIndigoContainer to ScholarIndigo
            2 -> Color(0xFFEBEBF8) to Color(0xFF3E4A89)
            3 -> SageContainer to SageEmerald
            4 -> Color(0xFFFBF1DF) to Color(0xFF9F6A16)
            else -> Color(0xFFF7EBF3) to Color(0xFF8B3F72)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatStudyTopBar(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    actions: @Composable () -> Unit = {},
) {
    CenterAlignedTopAppBar(
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
            navigationIconContentColor = MaterialTheme.colorScheme.onBackground,
        ),
        navigationIcon = {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("top_bar_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "वापस जाएँ",
                )
            }
        },
        title = {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        },
        actions = { actions() },
    )
}

@Composable
fun ExamTipCard(
    tipText: String,
    modifier: Modifier = Modifier,
) {
    val isDark = isSystemInDarkTheme()
    val bg = if (isDark) ExamTipBgDark else ExamTipBg
    val fg = if (isDark) ExamTipTextDark else ExamTipText

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("exam_tip_card"),
        shape = RoundedCornerShape(16.dp),
        color = bg,
        border = BorderStroke(1.dp, ExamTipAccent.copy(alpha = 0.45f)),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                modifier = Modifier
                    .width(4.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(ExamTipAccent),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Filled.Lightbulb,
                        contentDescription = null,
                        tint = ExamTipAccent,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "एग्जाम टिप",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = fg,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    text = tipText.trim(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = fg,
                )
            }
        }
    }
}

@Composable
fun RichHindiNoteRenderer(
    content: String,
    bodyFontSize: TextUnit = 16.5.sp,
    modifier: Modifier = Modifier,
) {
    val lines = remember(content) { content.lines() }
    val lineHeight = (bodyFontSize.value * 1.72f).sp

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        lines.forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.isEmpty() -> Spacer(Modifier.height(2.dp))
                line.startsWith("# ") -> {
                    Text(
                        text = parseBoldSpans(line.removePrefix("# ").trim()),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = (bodyFontSize.value * 1.55f + 6f).sp,
                        ),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 6.dp),
                    )
                }
                line.startsWith("## ") -> {
                    Text(
                        text = parseBoldSpans(line.removePrefix("## ").trim()),
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            lineHeight = (bodyFontSize.value * 1.55f + 2f).sp,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                line.startsWith("- ") || line.startsWith("• ") -> {
                    val bulletBody = line.drop(2).trim()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Text(
                            text = "•",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = bodyFontSize,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.padding(end = 10.dp, start = 4.dp),
                        )
                        Text(
                            text = parseBoldSpans(bulletBody),
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = bodyFontSize,
                                lineHeight = lineHeight,
                            ),
                            color = MaterialTheme.colorScheme.onBackground,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseBoldSpans(line),
                        style = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = bodyFontSize,
                            lineHeight = lineHeight,
                        ),
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

private fun parseBoldSpans(text: String): AnnotatedString = buildAnnotatedString {
    var cursor = 0
    while (cursor < text.length) {
        val start = text.indexOf("**", cursor)
        if (start == -1) {
            append(text.substring(cursor))
            break
        }
        val end = text.indexOf("**", start + 2)
        if (end == -1) {
            append(text.substring(cursor))
            break
        }
        if (start > cursor) {
            append(text.substring(cursor, start))
        }
        withStyle(SpanStyle(fontWeight = FontWeight.Bold)) {
            append(text.substring(start + 2, end))
        }
        cursor = end + 2
    }
}

@Composable
fun EmptyContentState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_empty_notes)
    } else {
        null
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 28.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = R.drawable.img_empty_notes,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .width(180.dp)
                .aspectRatio(4f / 3f)
                .clip(RoundedCornerShape(20.dp)),
        )
        Spacer(Modifier.height(14.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}
