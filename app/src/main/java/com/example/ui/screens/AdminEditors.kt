package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.model.ChapterQuiz
import com.example.model.McqJsonCodec
import com.example.model.StudyNote
import com.example.model.WhatStudyCurriculum

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorDialog(
    initialNote: StudyNote?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (StudyNote) -> Unit,
) {
    var classLevel by remember(initialNote) { mutableIntStateOf(initialNote?.classLevel ?: 10) }
    var subjectId by remember(initialNote) {
        mutableStateOf(
            initialNote?.subjectId ?: WhatStudyCurriculum.subjectsForClass(classLevel).first().id
        )
    }
    var bookId by remember(initialNote) { mutableStateOf(initialNote?.bookId.orEmpty()) }
    var chapterNumText by remember(initialNote) { mutableStateOf((initialNote?.chapterNumber ?: 1).toString()) }
    var chapterTitle by remember(initialNote) { mutableStateOf(initialNote?.chapterTitle.orEmpty()) }
    var content by remember(initialNote) { mutableStateOf(initialNote?.content.orEmpty()) }
    var examTip by remember(initialNote) { mutableStateOf(initialNote?.examTip.orEmpty()) }
    var published by remember(initialNote) { mutableStateOf(initialNote?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableSubjects = remember(classLevel) { WhatStudyCurriculum.subjectsForClass(classLevel) }
    val activeSubject = remember(classLevel, subjectId) {
        availableSubjects.firstOrNull { it.id == subjectId } ?: availableSubjects.first().also {
            subjectId = it.id
        }
    }
    val activeBooks = activeSubject.books
    if (activeBooks.isEmpty() && bookId.isNotEmpty()) {
        bookId = ""
    } else if (activeBooks.isNotEmpty() && activeBooks.none { it.id == bookId }) {
        bookId = activeBooks.first().id
    }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 760.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (initialNote == null) "नया नोट जोड़ें" else "नोट संपादित करें",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )

                ClassPickerRow(
                    selectedClass = classLevel,
                    onSelectClass = { newClass ->
                        classLevel = newClass
                        val subjects = WhatStudyCurriculum.subjectsForClass(newClass)
                        if (subjects.none { it.id == subjectId }) {
                            subjectId = subjects.first().id
                        }
                        val nextBooks = WhatStudyCurriculum.findSubject(newClass, subjectId)?.books.orEmpty()
                        bookId = nextBooks.firstOrNull()?.id.orEmpty()
                    },
                )

                SubjectDropdown(
                    selectedSubjectName = activeSubject.nameHindi,
                    subjects = availableSubjects.map { it.id to it.nameHindi },
                    onSelect = { newId ->
                        subjectId = newId
                        bookId = WhatStudyCurriculum.findSubject(classLevel, newId)?.books?.firstOrNull()?.id.orEmpty()
                    },
                )

                if (activeBooks.isNotEmpty()) {
                    BookDropdown(
                        selectedBookName = activeBooks.firstOrNull { it.id == bookId }?.displayTitle ?: activeBooks.first().displayTitle,
                        books = activeBooks.map { it.id to it.displayTitle },
                        onSelect = { bookId = it },
                    )
                }

                OutlinedTextField(
                    value = chapterNumText,
                    onValueChange = { chapterNumText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("अध्याय संख्या (1-100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it.take(150) },
                    label = { Text("अध्याय का शीर्षक") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_note_title_input"),
                )

                OutlinedTextField(
                    value = content,
                    onValueChange = { content = it.take(30000) },
                    label = { Text("नोट्स सामग्री (# शीर्षक, - बिंदु, **बोल्ड**)") },
                    minLines = 5,
                    maxLines = 9,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_note_content_input"),
                )

                OutlinedTextField(
                    value = examTip,
                    onValueChange = { examTip = it.take(2000) },
                    label = { Text("एग्जाम टिप (वैकल्पिक)") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "विद्यार्थियों के लिए प्रकाशित करें",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it },
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBox(validationError.orEmpty())
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("रद्द करें")
                    }
                    Button(
                        onClick = {
                            val chNum = chapterNumText.toIntOrNull()
                            when {
                                chNum == null || chNum !in 1..100 -> validationError = "अध्याय संख्या 1 से 100 के बीच दर्ज करें।"
                                chapterTitle.isBlank() -> validationError = "अध्याय का शीर्षक आवश्यक है।"
                                content.isBlank() -> validationError = "नोट्स की सामग्री आवश्यक है।"
                                else -> {
                                    validationError = null
                                    val bookName = activeBooks.firstOrNull { it.id == bookId }?.nameHindi.orEmpty()
                                    onSave(
                                        (initialNote ?: StudyNote()).copy(
                                            classLevel = classLevel,
                                            subjectId = subjectId,
                                            bookId = bookId,
                                            bookName = bookName,
                                            chapterNumber = chNum,
                                            chapterTitle = chapterTitle.trim(),
                                            content = content.trim(),
                                            examTip = examTip.trim(),
                                            published = published,
                                        )
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_note_save_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("सहेजें")
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizEditorDialog(
    initialQuiz: ChapterQuiz?,
    isBusy: Boolean,
    onDismiss: () -> Unit,
    onSave: (ChapterQuiz) -> Unit,
) {
    var classLevel by remember(initialQuiz) { mutableIntStateOf(initialQuiz?.classLevel ?: 10) }
    var subjectId by remember(initialQuiz) {
        mutableStateOf(
            initialQuiz?.subjectId ?: WhatStudyCurriculum.subjectsForClass(classLevel).first().id
        )
    }
    var bookId by remember(initialQuiz) { mutableStateOf(initialQuiz?.bookId.orEmpty()) }
    var chapterNumText by remember(initialQuiz) { mutableStateOf((initialQuiz?.chapterNumber ?: 1).toString()) }
    var chapterTitle by remember(initialQuiz) { mutableStateOf(initialQuiz?.chapterTitle.orEmpty()) }
    var jsonText by remember(initialQuiz) {
        mutableStateOf(
            if (initialQuiz != null && initialQuiz.questions.isNotEmpty()) {
                McqJsonCodec.toPrettyJson(initialQuiz.questions)
            } else {
                McqJsonCodec.SAMPLE_JSON
            }
        )
    }
    var published by remember(initialQuiz) { mutableStateOf(initialQuiz?.published ?: true) }
    var validationError by remember { mutableStateOf<String?>(null) }

    val availableSubjects = remember(classLevel) { WhatStudyCurriculum.subjectsForClass(classLevel) }
    val activeSubject = remember(classLevel, subjectId) {
        availableSubjects.firstOrNull { it.id == subjectId } ?: availableSubjects.first().also {
            subjectId = it.id
        }
    }
    val activeBooks = activeSubject.books
    if (activeBooks.isEmpty() && bookId.isNotEmpty()) {
        bookId = ""
    } else if (activeBooks.isNotEmpty() && activeBooks.none { it.id == bookId }) {
        bookId = activeBooks.first().id
    }

    val liveParseResult = remember(jsonText) { McqJsonCodec.parse(jsonText) }

    Dialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 780.dp),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = if (initialQuiz == null) "नया क्विज़ जोड़ें" else "क्विज़ संपादित करें",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                )

                ClassPickerRow(
                    selectedClass = classLevel,
                    onSelectClass = { newClass ->
                        classLevel = newClass
                        val subjects = WhatStudyCurriculum.subjectsForClass(newClass)
                        if (subjects.none { it.id == subjectId }) {
                            subjectId = subjects.first().id
                        }
                        bookId = WhatStudyCurriculum.findSubject(newClass, subjectId)?.books?.firstOrNull()?.id.orEmpty()
                    },
                )

                SubjectDropdown(
                    selectedSubjectName = activeSubject.nameHindi,
                    subjects = availableSubjects.map { it.id to it.nameHindi },
                    onSelect = { newId ->
                        subjectId = newId
                        bookId = WhatStudyCurriculum.findSubject(classLevel, newId)?.books?.firstOrNull()?.id.orEmpty()
                    },
                )

                if (activeBooks.isNotEmpty()) {
                    BookDropdown(
                        selectedBookName = activeBooks.firstOrNull { it.id == bookId }?.displayTitle ?: activeBooks.first().displayTitle,
                        books = activeBooks.map { it.id to it.displayTitle },
                        onSelect = { bookId = it },
                    )
                }

                OutlinedTextField(
                    value = chapterNumText,
                    onValueChange = { chapterNumText = it.filter { ch -> ch.isDigit() }.take(3) },
                    label = { Text("अध्याय संख्या (1-100)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = chapterTitle,
                    onValueChange = { chapterTitle = it.take(150) },
                    label = { Text("अध्याय का शीर्षक") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_quiz_title_input"),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.Code,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "MCQ JSON सूची",
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    TextButton(
                        onClick = { jsonText = McqJsonCodec.SAMPLE_JSON },
                    ) {
                        Text("नमूना JSON")
                    }
                }

                OutlinedTextField(
                    value = jsonText,
                    onValueChange = { jsonText = it },
                    textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                    minLines = 7,
                    maxLines = 12,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_quiz_json_input"),
                )

                liveParseResult.fold(
                    onSuccess = { list ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "मान्य JSON: ${list.size} प्रश्न तैयार हैं।",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.tertiary,
                            )
                        }
                    },
                    onFailure = { err ->
                        ValidationErrorBox(err.localizedMessage ?: "अमान्य JSON प्रारूप")
                    },
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "विद्यार्थियों के लिए प्रकाशित करें",
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Switch(
                        checked = published,
                        onCheckedChange = { published = it },
                    )
                }

                if (!validationError.isNullOrBlank()) {
                    ValidationErrorBox(validationError.orEmpty())
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    OutlinedButton(
                        onClick = onDismiss,
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                    ) {
                        Text("रद्द करें")
                    }
                    Button(
                        onClick = {
                            val chNum = chapterNumText.toIntOrNull()
                            val questions = liveParseResult.getOrNull()
                            when {
                                chNum == null || chNum !in 1..100 -> validationError = "अध्याय संख्या 1 से 100 के बीच दर्ज करें।"
                                chapterTitle.isBlank() -> validationError = "अध्याय का शीर्षक आवश्यक है।"
                                questions == null -> validationError = liveParseResult.exceptionOrNull()?.localizedMessage ?: "कृपया सही JSON दर्ज करें।"
                                else -> {
                                    validationError = null
                                    val bookName = activeBooks.firstOrNull { it.id == bookId }?.nameHindi.orEmpty()
                                    onSave(
                                        (initialQuiz ?: ChapterQuiz()).copy(
                                            classLevel = classLevel,
                                            subjectId = subjectId,
                                            bookId = bookId,
                                            bookName = bookName,
                                            chapterNumber = chNum,
                                            chapterTitle = chapterTitle.trim(),
                                            questions = questions,
                                            published = published,
                                        )
                                    )
                                }
                            }
                        },
                        enabled = !isBusy,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("admin_quiz_save_button"),
                    ) {
                        if (isBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("सहेजें")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClassPickerRow(
    selectedClass: Int,
    onSelectClass: (Int) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "कक्षा चुनें",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            WhatStudyCurriculum.allClasses.forEach { cls ->
                FilterChip(
                    selected = selectedClass == cls,
                    onClick = { onSelectClass(cls) },
                    label = { Text("$cls") },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SubjectDropdown(
    selectedSubjectName: String,
    subjects: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        OutlinedTextField(
            value = selectedSubjectName,
            onValueChange = {},
            readOnly = true,
            label = { Text("विषय") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            subjects.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookDropdown(
    selectedBookName: String,
    books: List<Pair<String, String>>,
    onSelect: (String) -> Unit,
) {
    var expanded by remember { mutableStateOf(false) }
    ExposedDropdownMenuBox(
        expanded = expanded,
        onExpandedChange = { expanded = !expanded },
    ) {
        OutlinedTextField(
            value = selectedBookName,
            onValueChange = {},
            readOnly = true,
            label = { Text("किताब (Book)") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable),
        )
        ExposedDropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
        ) {
            books.forEach { (id, name) ->
                DropdownMenuItem(
                    text = { Text(name) },
                    onClick = {
                        onSelect(id)
                        expanded = false
                    },
                )
            }
        }
    }
}

@Composable
private fun ValidationErrorBox(message: String) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Filled.ErrorOutline,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
            )
        }
    }
}
