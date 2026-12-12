package com.nctb.learn.feature.curriculum

import com.nctb.learn.ui.components.mutedOrMuted


import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.CqQuestion
import com.nctb.learn.core.data.McqQuestion
import com.nctb.learn.core.data.Mistake
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.CardHead
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.ListRow
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.Ring
import com.nctb.learn.ui.components.SubjectGlyph
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun ChapterDetailScreen(
    chapterId: Long,
    classLevel: Int,
    onBack: () -> Unit,
    onStartPractice: (Long) -> Unit,
    onOpenCq: (Long) -> Unit,
    onOpenExams: () -> Unit
) {
    var chapter by remember { mutableStateOf<Chapter?>(null) }
    var subject by remember { mutableStateOf<Subject?>(null) }
    var questions by remember { mutableStateOf<List<McqQuestion>>(emptyList()) }
    var cqs by remember { mutableStateOf<List<CqQuestion>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var mistakes by remember { mutableStateOf<List<Mistake>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(chapterId) {
        try {
            coroutineScope {
                val chaptersDeferred = async { Repo.allChapters(classLevel) }
                val subjectsDeferred = async { Repo.subjects() }
                val questionsDeferred = async { Repo.questionsForChapter(chapterId, 100) }
                val cqsDeferred = async { runCatching { Repo.cqs() }.getOrDefault(emptyList()) }
                val logDeferred = async { Repo.practiceLog() }
                val mistakesDeferred = async { runCatching { Repo.mistakes() }.getOrDefault(emptyList()) }
                val loaded = chaptersDeferred.await().firstOrNull { it.id == chapterId }
                chapter = loaded
                val subjects = subjectsDeferred.await()
                subject = subjects.firstOrNull { it.id == loaded?.subjectId }
                questions = questionsDeferred.await()
                cqs = cqsDeferred.await().filter { it.chapterId == chapterId }
                attempts = logDeferred.await().filter { it.chapterId == chapterId }
                mistakes = mistakesDeferred.await()
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load this chapter."
        }
        loading = false
    }

    val accuracy = if (attempts.isEmpty()) 0 else attempts.count { it.isCorrect } * 100 / attempts.size
    val masteryLabel = when {
        accuracy >= 85 -> "Strong"
        accuracy >= 60 -> "Improving"
        accuracy > 0 -> "Needs practice"
        else -> "Not started"
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BackHeader(
                title = chapter?.nameEn ?: "Chapter",
                onBack = onBack,
                subtitle = subject?.nameEn
            )
        }

        if (loading) item { LoadingBlock("Loading chapter…") }
        error?.let { item { ErrorBlock(it) } }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.Top) {
                    SubjectGlyph(
                        subject?.nameEn?.take(1)?.uppercase() ?: "C",
                        (subject?.id ?: 0L).toInt(),
                        size = 46.dp
                    )
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            (subject?.nameEn ?: "").uppercase(),
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                        Text(
                            chapter?.nameEn ?: "",
                            style = MaterialTheme.typography.headlineSmall.copy(fontSize = 24.sp),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Text(
                            chapter?.nameBn ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.mutedOrMuted(),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Row(
                    Modifier.padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    MiniStat("Questions", "${questions.size + cqs.size}", "${questions.size} MCQ · ${cqs.size} CQ", Modifier.weight(1f))
                    MiniStat("Accuracy", "$accuracy%", "${attempts.size} sessions", Modifier.weight(1f))
                    MiniStat(
                        "Mistakes",
                        "${mistakes.count { it.questionId in questions.map { q -> q.id } }}",
                        "in revision",
                        Modifier.weight(1f)
                    )
                }

                Row(
                    Modifier.padding(top = 18.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    AppButton(
                        "Start practice",
                        { onStartPractice(chapterId) },
                        icon = Icons.Filled.PlayArrow,
                        enabled = questions.isNotEmpty()
                    )
                    AppButton(
                        "Chapter test",
                        onOpenExams,
                        style = BtnStyle.Ghost,
                        icon = Icons.Filled.Quiz,
                        small = true
                    )
                }
            }
        }

        item {
            AppCard {
                Text("MASTERY", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
                Row(
                    Modifier.padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Ring(percent = accuracy, size = 64.dp, color = if (accuracy >= 70) Emerald else Blue)
                    Column(Modifier.padding(start = 14.dp)) {
                        Text(masteryLabel, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Based on accuracy across your sessions in this chapter.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }

        item {
            AppCard {
                CardHead("Creative questions")
                if (cqs.isEmpty()) {
                    Text(
                        "No creative questions for this chapter yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.faint,
                        modifier = Modifier.padding(top = 10.dp)
                    )
                } else {
                    Column(Modifier.padding(top = 6.dp)) {
                        cqs.forEach { cq ->
                            ListRow(
                                title = cq.stemBn,
                                subtitle = "${cq.subQuestions.size} parts · ${cq.marks} marks",
                                leading = { Tag("${cq.marks}", TagTone.Violet) },
                                onClick = { onOpenCq(cq.id) }
                            )
                        }
                    }
                }
            }
        }

        if (!loading && chapter == null && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.Layers,
                    title = "Chapter not found",
                    body = "It may belong to a different class."
                )
            }
        }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(tones.surface2)
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.EmojiEvents, contentDescription = null, tint = com.nctb.learn.ui.theme.Amber, modifier = Modifier.size(18.dp))
                    Text(
                        "Tips",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    "Practice reveals the answer and explanation instantly. Exams never reveal answers before you submit.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniStat(label: String, value: String, sub: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(tones.surface2)
            .padding(12.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = tones.faint)
        Text(value, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 20.sp), modifier = Modifier.padding(top = 2.dp))
        Text(sub, style = MaterialTheme.typography.labelSmall, color = tones.faint)
    }
}

