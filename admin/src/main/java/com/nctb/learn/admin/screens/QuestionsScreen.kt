package com.nctb.learn.admin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.admin.core.AdminQuestion
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.ui.ChipRow
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.Field
import com.nctb.learn.admin.ui.GhostBtn
import com.nctb.learn.admin.ui.LoadingBox
import com.nctb.learn.admin.ui.PageHeader
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.statusColor
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val questionFilters = listOf("All", "Approved", "Draft", "Archived")

@Composable
fun QuestionsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNew: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var questions by remember { mutableStateOf<List<AdminQuestion>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<AdminQuestion?>(null) }

    LaunchedEffect(reload, search) {
        if (search.isNotEmpty()) delay(250)
        error = null
        try {
            questions = AdminRepo.questions(search = search.trim())
        } catch (e: Exception) {
            error = friendlyError(e)
        }
        loading = false
    }

    val visible = questions.filter { q ->
        when (filter) {
            "Approved" -> q.reviewStatus == "approved"
            "Draft" -> q.reviewStatus == "draft"
            "Archived" -> q.reviewStatus == "archived"
            else -> true
        }
    }

    pendingDelete?.let { target ->
        Dialog(onDismissRequest = { pendingDelete = null }) {
            Panel {
                Text("Delete this question?", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                Text(
                    "It is removed from practice and exams. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostBtn("Cancel", Modifier.weight(1f)) { pendingDelete = null }
                    PrimaryBtn("Delete", Modifier.weight(1f), danger = true) {
                        pendingDelete = null
                        scope.launch {
                            try {
                                AdminRepo.deleteQuestion(target.id)
                                reload++
                            } catch (e: Exception) {
                                error = friendlyError(e)
                            }
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "Question bank",
                subtitle = "${questions.size} MCQs",
                onBack = onBack,
                action = {
                    PrimaryBtn("New", icon = Icons.Filled.Add, onClick = onNew)
                }
            )
        }

        item {
            Field(
                label = "Search",
                value = search,
                onValueChange = { search = it },
                placeholder = "Question text"
            )
        }

        item { ChipRow(questionFilters, filter) { filter = it } }

        if (loading) item { LoadingBox("Loading questions…") }

        error?.let { message ->
            item { ErrorBox(message) { reload++ } }
        }

        if (!loading && visible.isEmpty()) {
            item {
                Panel {
                    Text("No questions here", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Text(
                        "Tap New to add the first one, or change the filter.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        items(visible, key = { it.id }) { question ->
            Panel {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        question.questionBn,
                        style = MaterialTheme.typography.titleSmall,
                        color = tones.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(question.reviewStatus.uppercase(), statusColor(question.reviewStatus))
                }
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (question.chapterBn.isNotBlank()) {
                        Pill(question.chapterBn.take(22), tones.lime)
                    }
                    Pill("${question.options.size} options", tones.muted)
                    Pill("Ans ${'A' + question.correctIndex}", tones.lime)
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostBtn("Edit", Modifier.weight(1f)) { onEdit(question.id) }
                    GhostBtn("Delete", Modifier.weight(1f)) { pendingDelete = question }
                }
            }
        }

        item {
            Text(
                "Draft questions stay hidden from students until you publish them.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint
            )
        }
    }
}
