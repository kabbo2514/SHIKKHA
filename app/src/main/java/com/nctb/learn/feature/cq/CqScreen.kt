package com.nctb.learn.feature.cq

import com.nctb.learn.ui.components.mutedOrMuted


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.CqQuestion
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.SectionHead
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Violet
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun CqListScreen(classLevel: Int = 9, onOpen: (Long) -> Unit) {
    var questions by remember { mutableStateOf<List<CqQuestion>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var subjectFilter by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                val q = async { Repo.cqs() }
                val c = async { Repo.allChapters(classLevel) }
                val s = async { Repo.subjects() }
                questions = q.await()
                chapters = c.await()
                subjects = s.await()
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load creative questions."
        }
        loading = false
    }

    val chapterById = chapters.associateBy { it.id }
    val displayed = if (subjectFilter == null) questions else questions.filter {
        chapterById[it.chapterId]?.subjectId == subjectFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHead(
                title = "Creative questions",
                subtitle = "Read the stem, write your answer, then check the model answer."
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("All", active = subjectFilter == null, onClick = { subjectFilter = null })
                subjects.take(4).forEach { subject ->
                    Chip(
                        subject.nameEn,
                        active = subjectFilter == subject.id,
                        onClick = { subjectFilter = if (subjectFilter == subject.id) null else subject.id }
                    )
                }
            }
        }

        if (loading) item { com.nctb.learn.ui.components.LoadingBlock("Loading creative questions…") }
        error?.let { item { ErrorBlock(it) } }

        if (!loading && questions.isEmpty() && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.Layers,
                    title = "No creative questions yet",
                    body = "An admin can add them from the console."
                )
            }
        }

        items(displayed) { cq ->
            val chapter = chapterById[cq.chapterId]
            AppCard(onClick = { onOpen(cq.id) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag("${cq.marks} marks", TagTone.Violet)
                    Text(
                        chapter?.nameEn ?: "CQ",
                        style = MaterialTheme.typography.labelSmall,
                        color = tones.faint,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    cq.stemBn,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 14.sp, lineHeight = 22.sp),
                    modifier = Modifier.padding(top = 8.dp)
                )
                Text(
                    "${cq.subQuestions.size} parts · model answers included",
                    style = MaterialTheme.typography.labelSmall,
                    color = tones.faint,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
fun CqDetailScreen(cqId: Long, classLevel: Int = 9, onBack: () -> Unit) {
    var cq by remember { mutableStateOf<CqQuestion?>(null) }
    var chapter by remember { mutableStateOf<Chapter?>(null) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var showAnswers by remember { mutableStateOf(false) }
    var revealedParts by remember { mutableStateOf<Set<Int>>(emptySet()) }

    LaunchedEffect(cqId) {
        try {
            val all = Repo.cqs()
            cq = all.firstOrNull { it.id == cqId }
            val chapters = Repo.allChapters(classLevel)
            chapter = chapters.firstOrNull { it.id == cq?.chapterId }
        } catch (e: Exception) {
            error = e.message ?: "Could not load this question."
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BackHeader(
                title = "Creative question",
                onBack = onBack,
                subtitle = chapter?.nameEn
            )
        }

        if (loading) item { com.nctb.learn.ui.components.LoadingBlock("Loading…") }
        error?.let { item { ErrorBlock(it) } }

        cq?.let { question ->
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tag("${question.marks} marks", TagTone.Violet)
                        Text(
                            chapter?.nameEn ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint,
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                    Text(
                        question.stemBn,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 15.5.sp, lineHeight = 24.sp),
                        modifier = Modifier.padding(top = 10.dp)
                    )
                    Text(
                        "ক, খ, গ, ঘ — write each part, then compare with the model answer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = tones.faint,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }

            items(question.subQuestions.size) { i ->
                val label = listOf("ক", "খ", "গ", "ঘ", "ঙ").getOrElse(i) { "${i + 1}" }
                val answer = question.modelAnswers.getOrNull(i)
                val open = revealedParts.contains(i)
                AppCard {
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            "$label.",
                            style = MaterialTheme.typography.titleMedium,
                            color = Blue
                        )
                        Text(
                            question.subQuestions[i],
                            style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp, lineHeight = 21.sp),
                            modifier = Modifier.weight(1f).padding(start = 8.dp)
                        )
                    }
                    if (open && answer != null) {
                        Column(
                            Modifier
                                .padding(top = 10.dp)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(tones.surface2)
                                .padding(11.dp)
                        ) {
                            Text("MODEL ANSWER", style = MaterialTheme.typography.labelSmall, color = Emerald)
                            Text(
                                answer,
                                style = MaterialTheme.typography.bodySmall.copy(lineHeight = 20.sp),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }
                    if (answer != null) {
                        AppButton(
                            if (open) "Hide model answer" else "Show model answer",
                            {
                                revealedParts = if (open) revealedParts - i else revealedParts + i
                            },
                            style = BtnStyle.Soft,
                            small = true,
                            modifier = Modifier.padding(top = 10.dp)
                        )
                    }
                }
            }

            item {
                AppButton(
                    if (showAnswers) "Hide all model answers" else "Show all model answers",
                    {
                        showAnswers = !showAnswers
                        revealedParts = if (showAnswers) {
                            question.subQuestions.indices.toSet()
                        } else {
                            emptySet()
                        }
                    },
                    style = BtnStyle.Ghost,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            item {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Violet.copy(alpha = 0.08f))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Self-assessment tip: aim for the key points, not word-for-word memorising. " +
                            "Write first, then compare.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.mutedOrMuted()
                    )
                }
            }
        }

        if (!loading && cq == null && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.Layers,
                    title = "Question not available",
                    body = "It may have been unpublished."
                )
            }
        }
    }
}

