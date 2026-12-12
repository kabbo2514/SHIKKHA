package com.nctb.learn.feature.mistakes

import com.nctb.learn.ui.components.mutedOrMuted


import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Mistake
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.SectionHead
import com.nctb.learn.ui.components.StatCard
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Amber
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.timeAgo
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun MistakesScreen(onPractise: () -> Unit) {
    var mistakes by remember { mutableStateOf<List<Mistake>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var log by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var subjectFilter by remember { mutableStateOf<Long?>(null) }
    var expanded by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                val m = async { Repo.mistakes() }
                val s = async { Repo.subjects() }
                val l = async { Repo.practiceLog() }
                mistakes = m.await()
                subjects = s.await()
                log = l.await()
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load your mistakes."
        }
        loading = false
    }

    val subjectOfQuestion = log.associate { it.questionId to it.subjectId }
    val filtered = if (subjectFilter == null) mistakes else mistakes.filter {
        subjectOfQuestion[it.questionId] == subjectFilter
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHead(
                title = "Mistakes",
                subtitle = "Every question you answered wrong lands here."
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    icon = Icons.Filled.FactCheck,
                    label = "In queue",
                    value = "${mistakes.size}",
                    tone = Rose,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.Refresh,
                    label = "Subjects",
                    value = "${mistakes.mapNotNull { subjectOfQuestion[it.questionId] }.distinct().size}",
                    tone = Amber,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (mistakes.isNotEmpty()) {
            item {
                AppButton(
                    "Practise these ${mistakes.size} questions",
                    onPractise,
                    icon = Icons.Filled.PlayArrow,
                    modifier = Modifier.fillMaxWidth()
                )
            }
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

        if (loading) item { LoadingBlock("Loading your mistakes…") }
        error?.let { item { ErrorBlock(it) } }

        if (!loading && mistakes.isEmpty() && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.FactCheck,
                    title = "No mistakes yet",
                    body = "Nice work — or go practise something and this list will fill itself."
                )
            }
        }

        if (!loading && filtered.isEmpty() && mistakes.isNotEmpty()) {
            item {
                Text(
                    "Nothing in this subject.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.faint
                )
            }
        }

        items(filtered) { mistake ->
            val open = expanded.contains(mistake.questionId)
            AppCard(
                onClick = {
                    expanded = if (open) expanded - mistake.questionId else expanded + mistake.questionId
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag("${sumFor(mistake, log)}×", TagTone.Rose)
                    Text(
                        mistake.questionBn,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 13.5.sp),
                        modifier = Modifier.weight(1f).padding(horizontal = 9.dp)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tones.faint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    timeAgo(mistake.createdAt),
                    style = MaterialTheme.typography.labelSmall,
                    color = tones.faint,
                    modifier = Modifier.padding(top = 4.dp)
                )
                if (open) {
                    Column(Modifier.padding(top = 10.dp)) {
                        Text(
                            "You chose: ${mistake.options.getOrNull(mistake.chosenIndex) ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Rose
                        )
                        Text(
                            "Correct: ${mistake.options.getOrNull(mistake.correctIndex) ?: "-"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Emerald,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        mistake.explanationBn?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.mutedOrMuted(),
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                } else {
                    Text(
                        "Tap to reveal the correct answer",
                        style = MaterialTheme.typography.labelSmall,
                        color = tones.faint,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
}

private fun sumFor(mistake: Mistake, log: List<PracticeLogEntry>): Int =
    log.count { it.questionId == mistake.questionId && !it.isCorrect }.coerceAtLeast(1)

