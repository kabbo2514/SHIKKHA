package com.nctb.learn.feature.admin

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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.core.data.ChapterOption
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.AppField
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.DividerLine
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.Segmented
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.components.mutedOrMuted
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.launch

private val difficulties = listOf("Easy", "Medium", "Hard")
private val reviewStates = listOf("Draft", "Approved", "Archived")

@Composable
private fun ChapterPickerDialog(
    chapters: List<ChapterOption>,
    onDismiss: () -> Unit,
    onPick: (ChapterOption) -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        AppCard {
            Text("Choose a chapter", style = MaterialTheme.typography.titleMedium)
            LazyColumn(Modifier.heightIn(max = 380.dp).padding(top = 8.dp)) {
                items(chapters, key = { it.id }) { chapter ->
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onPick(chapter) }
                            .padding(vertical = 9.dp, horizontal = 4.dp)
                    ) {
                        Text(chapter.nameBn, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${chapter.subjectBn} · Class ${chapter.classLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                }
            }
            AppButton("Cancel", onDismiss, style = BtnStyle.Ghost, small = true, modifier = Modifier.padding(top = 8.dp))
        }
    }
}

@Composable
private fun DeleteDialog(title: String, onDismiss: () -> Unit, onConfirm: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        AppCard {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                "This cannot be undone.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.mutedOrMuted(),
                modifier = Modifier.padding(top = 6.dp)
            )
            Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppButton("Cancel", onDismiss, style = BtnStyle.Ghost, small = true, modifier = Modifier.weight(1f))
                AppButton("Delete", onConfirm, style = BtnStyle.Danger, small = true, modifier = Modifier.weight(1f))
            }
        }
    }
}

/* ------------------------------------------------------------------ */
/* MCQ                                                                 */
/* ------------------------------------------------------------------ */

@Composable
fun AdminQuestionEditorScreen(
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
            chapters = Repo.adminChapters()
            if (questionId != null) {
                val q = Repo.adminQuestion(questionId)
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
            error = e.message ?: "Could not load this question."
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
        DeleteDialog(
            title = "Delete this question?",
            onDismiss = { confirmDelete = false },
            onConfirm = {
                confirmDelete = false
                scope.launch {
                    try {
                        Repo.adminDeleteQuestion(questionId)
                        onDone()
                    } catch (e: Exception) {
                        error = e.message ?: "Could not delete."
                    }
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 90.dp)
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackHeader(
                title = if (questionId == null) "New MCQ" else "Edit MCQ",
                onBack = onBack,
                subtitle = "Question bank"
            )
            Tag(if (questionId == null) "NEW" else "EDIT", TagTone.Blue)
        }

        if (loading) LoadingBlock("Loading…")
        error?.let {
            Box(Modifier.padding(top = 10.dp)) { ErrorBlock(it) }
        }

        AppCard(modifier = Modifier.padding(top = 12.dp)) {
            Text("CHAPTER", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
            Row(
                Modifier.padding(top = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selectedChapter?.label ?: "Choose a chapter",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedChapter == null) tones.faint else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    "Change",
                    { showPicker = true },
                    style = BtnStyle.Ghost,
                    small = true,
                    enabled = chapters.isNotEmpty()
                )
            }
        }

        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppField(
                label = "Question (Bangla) *",
                value = questionBn,
                onValueChange = { questionBn = it },
                placeholder = "প্রশ্নের texto এখানে…",
                minLines = 3
            )
            AppField(
                label = "Question (English, optional)",
                value = questionEn,
                onValueChange = { questionEn = it },
                minLines = 2
            )
        }

        AppCard(modifier = Modifier.padding(top = 14.dp)) {
            Text("OPTIONS", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
            Text(
                "Tap a letter to mark the correct answer.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.mutedOrMuted(),
                modifier = Modifier.padding(top = 2.dp)
            )
            Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                options.forEachIndexed { index, value ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(
                                    if (correctIndex == index) MaterialTheme.colorScheme.primary
                                    else tones.surface3
                                )
                                .clickable { correctIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                "${'A' + index}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (correctIndex == index) androidx.compose.ui.graphics.Color.White
                                else tones.mutedOrMuted()
                            )
                        }
                        Box(Modifier.weight(1f).padding(start = 8.dp)) {
                            AppField(
                                label = "Option ${'A' + index}",
                                value = value,
                                onValueChange = { text ->
                                    options = options.toMutableList().also { it[index] = text }
                                }
                            )
                        }
                        if (options.size > 2) {
                            Box(Modifier.padding(start = 6.dp)) {
                                AppButton(
                                    "−",
                                    {
                                        options = options.toMutableList().also { it.removeAt(index) }
                                        if (correctIndex > options.lastIndex) correctIndex = options.lastIndex
                                    },
                                    style = BtnStyle.Ghost,
                                    small = true
                                )
                            }
                        }
                    }
                }
                if (options.size < 6) {
                    AppButton(
                        "Add option",
                        { options = options + "" },
                        style = BtnStyle.Soft,
                        small = true
                    )
                }
            }
        }

        AppCard(modifier = Modifier.padding(top = 14.dp)) {
            AppField(
                label = "Explanation (Bangla)",
                value = explanationBn,
                onValueChange = { explanationBn = it },
                minLines = 3
            )
            Box(Modifier.padding(top = 10.dp)) {
                AppField(
                    label = "Explanation (English, optional)",
                    value = explanationEn,
                    onValueChange = { explanationEn = it },
                    minLines = 2
                )
            }
            Text(
                "DIFFICULTY",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(top = 14.dp)
            )
            Segmented(
                options = difficulties,
                selected = difficulties.indexOfFirst { it.lowercase() == difficulty }.coerceAtLeast(1),
                modifier = Modifier.padding(top = 6.dp),
                onSelect = { difficulty = difficulties[it].lowercase() }
            )
            Text(
                "PUBLISH STATE",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(top = 14.dp)
            )
            Segmented(
                options = reviewStates,
                selected = reviewStates.indexOfFirst { it.lowercase() == reviewStatus }.coerceAtLeast(0),
                modifier = Modifier.padding(top = 6.dp),
                onSelect = { reviewStatus = reviewStates[it].lowercase() }
            )
            Box(Modifier.padding(top = 12.dp)) {
                AppField(
                    label = "Marks",
                    value = marksText,
                    onValueChange = { marksText = it.filter(Char::isDigit).take(2) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
        }

        AppButton(
            text = if (saving) "Saving…" else "Save question",
            onClick = {
                val cleaned = options.map { it.trim() }
                error = when {
                    chapterId == null -> "Choose a chapter first."
                    questionBn.isBlank() -> "Write the question text."
                    cleaned.any { it.isBlank() } -> "Fill every option, or remove the empty ones."
                    else -> null
                }
                if (error != null) return@AppButton

                saving = true
                scope.launch {
                    try {
                        Repo.adminSaveQuestion(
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
                        error = e.message ?: "Could not save. Check your connection."
                    } finally {
                        saving = false
                    }
                }
            },
            icon = Icons.Filled.Save,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
        )

        if (questionId != null) {
            AppButton(
                "Delete question",
                { confirmDelete = true },
                icon = Icons.Filled.Delete,
                style = BtnStyle.Danger,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
    }
}

/* ------------------------------------------------------------------ */
/* CQ                                                                  */
/* ------------------------------------------------------------------ */

@Composable
fun AdminCqEditorScreen(
    cqId: Long?,
    onBack: () -> Unit,
    onDone: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var chapters by remember { mutableStateOf<List<ChapterOption>>(emptyList()) }
    var chapterId by remember { mutableStateOf<Long?>(null) }
    var stem by remember { mutableStateOf("") }
    var subQuestions by remember { mutableStateOf("") }
    var modelAnswers by remember { mutableStateOf("") }
    var marksText by remember { mutableStateOf("10") }
    var reviewStatus by remember { mutableStateOf("approved") }
    var loading by remember { mutableStateOf(cqId != null) }
    var saving by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var showPicker by remember { mutableStateOf(false) }

    LaunchedEffect(cqId) {
        try {
            chapters = Repo.adminChapters()
            if (cqId != null) {
                val q = Repo.adminCq(cqId)
                chapterId = q.chapterId
                stem = q.stemBn
                subQuestions = q.subQuestions.joinToString("\n")
                modelAnswers = q.modelAnswers.joinToString("\n")
                marksText = q.marks.toString()
                reviewStatus = q.reviewStatus
            } else {
                chapterId = chapters.firstOrNull()?.id
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load this CQ."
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

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, bottom = 90.dp)
    ) {
        Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            BackHeader(
                title = if (cqId == null) "New CQ" else "Edit CQ",
                onBack = onBack,
                subtitle = "Creative questions"
            )
            Tag(if (cqId == null) "NEW" else "EDIT", TagTone.Violet)
        }

        if (loading) LoadingBlock("Loading…")
        error?.let { Box(Modifier.padding(top = 10.dp)) { ErrorBlock(it) } }

        AppCard(modifier = Modifier.padding(top = 12.dp)) {
            Text("CHAPTER", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
            Row(
                Modifier.padding(top = 8.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    selectedChapter?.label ?: "Choose a chapter",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (selectedChapter == null) tones.faint else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                AppButton("Change", { showPicker = true }, style = BtnStyle.Ghost, small = true, enabled = chapters.isNotEmpty())
            }
        }

        Column(Modifier.padding(top = 14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            AppField(
                label = "Stem (Bangla) *",
                value = stem,
                onValueChange = { stem = it },
                minLines = 3
            )
            AppField(
                label = "Sub-questions — one per line *",
                value = subQuestions,
                onValueChange = { subQuestions = it },
                hint = "ক, খ, গ, ঘ — one line each",
                minLines = 5
            )
            AppField(
                label = "Model answers — one per line",
                value = modelAnswers,
                onValueChange = { modelAnswers = it },
                hint = "Match the order of the sub-questions",
                minLines = 5
            )
        }

        AppCard(modifier = Modifier.padding(top = 14.dp)) {
            Box {
                AppField(
                    label = "Marks",
                    value = marksText,
                    onValueChange = { marksText = it.filter(Char::isDigit).take(3) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                )
            }
            Text(
                "PUBLISH STATE",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                letterSpacing = 1.4.sp,
                modifier = Modifier.padding(top = 14.dp)
            )
            Segmented(
                options = reviewStates,
                selected = reviewStates.indexOfFirst { it.lowercase() == reviewStatus }.coerceAtLeast(0),
                modifier = Modifier.padding(top = 6.dp),
                onSelect = { reviewStatus = reviewStates[it].lowercase() }
            )
        }

        DividerLine(Modifier.padding(top = 4.dp))

        AppButton(
            text = if (saving) "Saving…" else "Save creative question",
            onClick = {
                val subs = subQuestions.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val answers = modelAnswers.lines().map { it.trim() }.filter { it.isNotEmpty() }
                error = when {
                    chapterId == null -> "Choose a chapter first."
                    stem.isBlank() -> "Write the stem."
                    subs.isEmpty() -> "Add at least one sub-question."
                    else -> null
                }
                if (error != null) return@AppButton

                saving = true
                scope.launch {
                    try {
                        Repo.adminSaveCq(
                            id = cqId,
                            chapterId = chapterId ?: 0L,
                            stemBn = stem,
                            subQuestions = subs,
                            modelAnswers = answers,
                            marks = marksText.toIntOrNull() ?: 10,
                            reviewStatus = reviewStatus
                        )
                        onDone()
                    } catch (e: Exception) {
                        error = e.message ?: "Could not save. Check your connection."
                    } finally {
                        saving = false
                    }
                }
            },
            icon = Icons.Filled.Save,
            enabled = !saving,
            modifier = Modifier.fillMaxWidth().padding(top = 14.dp)
        )
    }
}
