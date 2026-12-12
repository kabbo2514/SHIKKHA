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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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

private val cqReviewStates = listOf("Draft", "Approved", "Archived")

@Composable
fun CqEditorScreen(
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
            chapters = AdminRepo.chapters()
            if (cqId != null) {
                val q = AdminRepo.cq(cqId)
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
            error = friendlyError(e)
        }
        loading = false
    }

    val selectedChapter = chapters.firstOrNull { it.id == chapterId }

    if (showPicker) {
        Dialog(onDismissRequest = { showPicker = false }) {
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
                                .clickable {
                                    chapterId = chapter.id
                                    showPicker = false
                                }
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
                GhostBtn("Cancel", Modifier.padding(top = 8.dp), onClick = { showPicker = false })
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
                title = if (cqId == null) "New CQ" else "Edit CQ",
                subtitle = "Creative questions",
                onBack = onBack
            )
            Pill(if (cqId == null) "NEW" else "EDIT", tones.lime)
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
                label = "Stem (Bangla) *",
                value = stem,
                onValueChange = { stem = it },
                minLines = 3
            )
            Box(Modifier.padding(top = 12.dp)) {
                Field(
                    label = "Sub-questions — one per line *",
                    value = subQuestions,
                    onValueChange = { subQuestions = it },
                    minLines = 4
                )
            }
            Box(Modifier.padding(top = 12.dp)) {
                Field(
                    label = "Model answers — one per line",
                    value = modelAnswers,
                    onValueChange = { modelAnswers = it },
                    placeholder = "Leave a line empty to skip an answer",
                    minLines = 4
                )
            }
        }

        Panel {
            SectionLabel("Marks & publishing")
            Field(
                label = "Marks",
                value = marksText,
                onValueChange = { marksText = it.filter(Char::isDigit).take(3) },
                keyboardType = KeyboardType.Number
            )
            Text(
                "Publish state",
                style = MaterialTheme.typography.labelMedium,
                color = tones.muted,
                modifier = Modifier.padding(top = 14.dp, bottom = 6.dp)
            )
            ChipRow(
                cqReviewStates,
                cqReviewStates.firstOrNull { it.lowercase() == reviewStatus } ?: "Draft"
            ) { picked -> reviewStatus = picked.lowercase() }
        }

        PrimaryBtn(
            text = if (saving) "Saving…" else "Save creative question",
            modifier = Modifier.fillMaxWidth(),
            enabled = !saving,
            icon = Icons.Filled.Save,
            onClick = {
                val subs = subQuestions.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val answers = modelAnswers.lines().map { it.trim() }.filter { it.isNotEmpty() }
                val problem = when {
                    chapterId == null -> "Choose a chapter first."
                    stem.isBlank() -> "Write the stem."
                    subs.isEmpty() -> "Add at least one sub-question."
                    else -> null
                }
                error = problem
                if (problem == null) {
                    saving = true
                    scope.launch {
                        try {
                            AdminRepo.saveCq(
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
                            error = friendlyError(e)
                        } finally {
                            saving = false
                        }
                    }
                }
            }
        )
    }
}
