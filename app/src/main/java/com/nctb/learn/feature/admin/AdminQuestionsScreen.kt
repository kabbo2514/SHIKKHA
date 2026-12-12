package com.nctb.learn.feature.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Quiz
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
import androidx.compose.ui.unit.dp
import com.nctb.learn.core.data.AdminQuestion
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.AppField
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.StatusTag
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.components.mutedOrMuted
import com.nctb.learn.ui.theme.tones
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Text as MText
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val questionFilters = listOf("All", "Approved", "Draft", "Archived")

@Composable
fun AdminQuestionsScreen(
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
            questions = Repo.adminQuestions(search = search.trim())
        } catch (e: Exception) {
            error = e.message ?: "Could not load questions."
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
            AppCard {
                MText("Delete this question?", style = MaterialTheme.typography.titleMedium)
                MText(
                    "It is removed from practice and exams. This cannot be undone.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Cancel", { pendingDelete = null }, style = BtnStyle.Ghost, small = true, modifier = Modifier.weight(1f))
                    AppButton(
                        "Delete",
                        {
                            pendingDelete = null
                            scope.launch {
                                try {
                                    Repo.adminDeleteQuestion(target.id)
                                    reload++
                                } catch (e: Exception) {
                                    error = e.message ?: "Could not delete."
                                }
                            }
                        },
                        style = BtnStyle.Danger,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackHeader(
                    title = "Question bank",
                    onBack = onBack,
                    subtitle = "${questions.size} MCQs"
                )
                AppButton("New", onNew, icon = Icons.Filled.Add, small = true)
            }
        }

        item {
            AppField(
                label = "Search",
                value = search,
                onValueChange = { search = it },
                placeholder = "Question text"
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                questionFilters.forEach { name ->
                    Chip(name, active = filter == name, onClick = { filter = name })
                }
            }
        }

        if (loading) item { LoadingBlock("Loading questions…") }

        error?.let { message ->
            item { ErrorBlock(message, onRetry = { reload++ }) }
        }

        if (!loading && visible.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Quiz,
                    title = "No questions here",
                    body = "Tap New to add the first one, or change the filter.",
                    actionLabel = "Add MCQ",
                    onAction = onNew
                )
            }
        }

        items(visible, key = { it.id }) { question ->
            AppCard {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        question.questionBn,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    StatusTag(question.reviewStatus)
                }
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    question.chapterBn.takeIf { it.isNotBlank() }?.let {
                        Tag(it, TagTone.Blue)
                    }
                    Tag("${question.options.size} options", TagTone.Grey)
                    Tag("Ans ${'A' + question.correctIndex}", TagTone.Green)
                }
                Row(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppButton(
                        "Edit",
                        { onEdit(question.id) },
                        icon = Icons.Filled.Edit,
                        style = BtnStyle.Ghost,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        "Delete",
                        { pendingDelete = question },
                        icon = Icons.Filled.Delete,
                        style = BtnStyle.Danger,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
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
