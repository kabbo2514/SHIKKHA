package com.nctb.learn.admin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.core.ChapterOption
import com.nctb.learn.admin.ui.ChipRow
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.Field
import com.nctb.learn.admin.ui.GhostBtn
import com.nctb.learn.admin.ui.LoadingBox
import com.nctb.learn.admin.ui.PageHeader
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.SectionLabel
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.launch

private val difficulties = listOf("Easy", "Medium", "Hard")
private val reviewStates = listOf("Draft", "Approved", "Archived")

@Composable
fun QuestionEditorScreen(
    questionId: Long?,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var chapters by remember { mutableStateOf<List<ChapterOption>>(emptyList()) }
    var chapterId by remember { mutableStateOf<Long?>(null) }
    var questionBn by remember { mutableStateOf("") }
    var questionEn by remember { mutableStateOf("") }
    var options by remember { mutableStateOf(listOf("", "", "", "")) }
    var correctIndex by remember { mutableIntStateOf(0) }
    var explanationBn by remember { mutableStateOf("") }
    var explanationEn by remember { mutableStateOf("") }
    var difficulty by remember { mutableStateOf("medium") }
    var marksText by remember { mutableStateOf("1") }
    var reviewStatus by remember { mutableStateOf("approved") }
    var loading by remember { mutableStateOf(questionId != null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(questionId) {
        try {
            chapters = AdminRepo.chapters()
            if (questionId != null) {
                val q = AdminRepo.question(questionId)
                chapterId = q.chapterId
                questionBn = q.questionBn
                questionEn = q.questionEn.orEmpty()
                val loaded = q.options.toMutableList()
                while (loaded.size < 4) loaded.add("")
                options = loaded
                correctIndex = q.correctIndex.coerceIn(0, loaded.lastIndex)
                explanationBn = q.explanationBn.orEmpty()
                explanationEn = q.explanationEn.orEmpty()
                difficulty = q.difficulty
                marksText = q.marks.toString()
                reviewStatus = q.reviewStatus
            } else {
                chapterId = chapters.firstOrNull()?.id
            }
        } catch (e: Exception) {
            error = friendlyError(e)
        }
        loading = false
    }

    val selectedChapter = chapters.firstOrNull { it.id == chapterId }

    if (showPicker) {
        ChapterPickerDialog(
            chapters = chapters,
            onDismiss = { showPicker = false },
            onPick = {
                chapterId = it.id
                showPicker = false
            }
        )
    }

    if (confirmDelete && questionId != null) {
        Dialog(onDismissRequest = { confirmDelete = false }) {
            Panel {
                Text("Delete this question?", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                Text(
                    "It is removed from practice and exams. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostBtn("Cancel", Modifier.weight(1f)) { confirmDelete = false }
                    PrimaryBtn("Delete", Modifier.weight(1f), danger = true) {
                        confirmDelete = false
                        scope.launch {
                            try {
                                AdminRepo.deleteQuestion(questionId)
                                onDone()
                            } catch (e: Exception) {
                                error = friendlyError(e)
                            }
                        }
                    }
                }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PageHeader(
                title = if (questionId == null) "New MCQ" else "Edit MCQ",
                subtitle = "Question bank",
                onBack = onBack
            )
            Pill(if (questionId == null) "NEW" else "EDIT", tones.lime)
        }

        if (loading) LoadingBox("Loading…")
        error?.let { message -> ErrorBox(message) }

        Panel {
            SectionLabel("Chapter")
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    selectedChapter?.label ?: "Choose a chapter",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedChapter == null) tones.faint else tones.ink,
                    modifier = Modifier.weight(1f)
                )
                GhostBtn("Change", enabled = chapters.isNotEmpty()) { showPicker = true }
            }
        }

        Panel {
            SectionLabel("Question")
            Field(
                label = "Question (Bangla) *",
                value = questionBn,
                onValueChange = { questionBn = it },
                placeholder = "প্রশ্ন লিখুন…",
                minLines = 3
            )
            Box(Modifier.padding(top = 12.dp)) {
                Field(
                    label = "Question (English, optional)",
                    value = questionEn,
                    onValueChange = { questionEn = it },
                    minLines = 2
                )
            }
        }

        Panel {
            SectionLabel("Options")
            Text(
                "Tap a letter to mark the correct answer.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.muted
            )
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { index, value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(if (correctIndex == index) tones.lime else tones.surface3)
                                .clickable { correctIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${'A' + index}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (correctIndex == index) tones.green else tones.muted
                            )
                        }
                        Box(Modifier.weight(1f).padding(start = 8.dp)) {
                            Field(
                                label = "Option ${'A' + index}",
                                value = value,
                                onValueChange = { text ->
                                    options = options.toMutableList().also { it[index] = text }
                                }
                            )
                        }
                        if (options.size > 2) {
                            Box(Modifier.padding(start = 6.dp)) {
                                GhostBtn("−") {
                                    options = options.toMutableList().also { it.removeAt(index) }
                                    if (correctIndex > options.lastIndex) correctIndex = options.lastIndex
                                }
                            }
                        }
                    }
                }
                if (options.size < 6) {
                    GhostBtn("Add option") { options = options + "" }
                }
            }
        }

        Panel {
            SectionLabel("Answer key")
            Field(
                label = "Explanation (Bangla)",
                value = explanationBn,
                onValueChange = { explanationBn = it },
                minLines = 3
            )
            Box(Modifier.padding(top = 10.dp)) {
                Field(
                    label = "Explanation (English, optional)",
                    value = explanationEn,
                    onValueChange = { explanationEn = it },
                    minLines = 2
                )
            }
            Text(
                "Difficulty",
                style = MaterialTheme.typography.labelMedium,
                color = tones.muted,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
            )
            ChipRow(difficulties, difficulties.firstOrNull { it.lowercase() == difficulty } ?: "Medium") { picked ->
                difficulty = picked.lowercase()
            }
            Text(
                "Publish state",
                style = MaterialTheme.typography.labelMedium,
                color = tones.muted,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
            )
            ChipRow(reviewStates, reviewStates.firstOrNull { it.lowercase() == reviewStatus } ?: "Draft") { picked ->
                reviewStatus = picked.lowercase()
            }
            Box(Modifier.padding(top = 12.dp)) {
                Field(
                    label = "Marks",
                    value = marksText,
                    onValueChange = { marksText = it.filter(Char::isDigit).take(2) },
                    keyboardType = KeyboardType.Number
                )
            }
        }

        PrimaryBtn(
            text = if (saving) "Saving…" else "Save question",
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
            icon = Icons.Filled.Save,
            onClick = {
                val cleaned = options.map { it.trim() }
                val problem = when {
                    chapterId == null -> "Choose a chapter first."
                    questionBn.isBlank() -> "Write the question text."
                    cleaned.any { it.isBlank() } -> "Fill every option, or remove the empty ones."
                    else -> null
                }
                error = problem
                if (problem == null) {
                    saving = true
                    scope.launch {
                        try {
                            AdminRepo.saveQuestion(
                                id = questionId,
                                chapterId = chapterId ?: 0L,
                                questionBn = questionBn,
                                questionEn = questionEn,
                                options = cleaned,
                                correctIndex = correctIndex,
                                explanationBn = explanationBn,
                                explanationEn = explanationEn,
                                difficulty = difficulty,
                                marks = marksText.toIntOrNull() ?: 1,
                                reviewStatus = reviewStatus
                            )
                            onDone()
                        } catch (e: Exception) {
                            error = friendlyError(e)
                        } finally {
                            saving = false
                        }
                    }
                }
            }
        )

        if (questionId != null) {
            GhostBtn("Delete question", Modifier.fillMaxWidth()) { confirmDelete = true }
        }
    }
}

@Composable
private fun ChapterPickerDialog(
    chapters: List<ChapterOption>,
    onDismiss: () -> Unit,
    onPick: (ChapterOption) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Panel {
            Text("Choose a chapter", style = MaterialTheme.typography.titleMedium, color = tones.ink)
            LazyColumn(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .padding(top = 8.dp)
            ) {
                items(chapters, key = { it.id }) { chapter ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(chapter) }
                            .padding(vertical = 9.dp, horizontal = 4.dp)
                    ) {
                        Text(chapter.nameBn, style = MaterialTheme.typography.titleSmall, color = tones.ink)
                        Text(
                            "${chapter.subjectBn} · Class ${chapter.classLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                }
            }
            GhostBtn("Cancel", Modifier.padding(top = 8.dp), onClick = onDismiss)
        }
    }
}
