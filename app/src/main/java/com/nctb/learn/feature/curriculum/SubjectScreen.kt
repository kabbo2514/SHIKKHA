package com.nctb.learn.feature.curriculum

import com.nctb.learn.ui.components.mutedOrMuted


import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.PlayArrow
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.ProgressBar
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.components.subjectBrush
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun SubjectDetailScreen(
    subjectId: Long,
    classLevel: Int,
    onBack: () -> Unit,
    onOpenChapter: (Chapter) -> Unit,
    onMixedPractice: (Long) -> Unit,
    onOpenCq: () -> Unit
) {
    var subject by remember { mutableStateOf<Subject?>(null) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var questionCounts by remember { mutableStateOf<Map<Long, Int>>(emptyMap()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(subjectId) {
        try {
            coroutineScope {
                val subjectsDeferred = async { Repo.subjects() }
                val chaptersDeferred = async { Repo.chapters(subjectId, classLevel) }
                val attemptsDeferred = async { Repo.practiceLog() }
                subject = subjectsDeferred.await().firstOrNull { it.id == subjectId }
                chapters = chaptersDeferred.await()
                attempts = attemptsDeferred.await()
                questionCounts = coroutineScope {
                    chapters.associate { chapter ->
                        chapter.id to async {
                            runCatching { Repo.questionsForChapter(chapter.id, 100).size }.getOrDefault(0)
                        }.await()
                    }
                }
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load this subject."
        }
        loading = false
    }

    val current = subject
    val rows = attempts.filter { it.subjectId == subjectId }
    val accuracy = if (rows.isEmpty()) 0 else rows.count { it.isCorrect } * 100 / rows.size
    val gradient = subjectBrush(subjectId.toInt())

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            com.nctb.learn.ui.components.BackHeader(
                title = current?.nameEn ?: "Subject",
                onBack = onBack,
                subtitle = "Class $classLevel · NCTB"
            )
        }

        if (loading) item { LoadingBlock("Loading chapters…") }
        error?.let { item { ErrorBlock(it) } }

        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(gradient)
            ) {
                Box {
                    Canvas(Modifier.matchParentSize()) {
                        drawCircle(
                            color = Color.White.copy(alpha = 0.10f),
                            radius = size.width * 0.5f,
                            center = Offset(size.width * 0.95f, 0f)
                        )
                    }
                    Column(Modifier.padding(22.dp)) {
                        Text(
                            "CLASS $classLevel · NCTB",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = Color.White.copy(alpha = 0.65f)
                        )
                        Text(
                            current?.nameEn ?: "",
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                        Text(
                            current?.nameBn ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.8f),
                            modifier = Modifier.padding(top = 2.dp)
                        )
                        Row(
                            Modifier.padding(top = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(22.dp)
                        ) {
                            listOf(
                                "${chapters.size}" to "chapters",
                                "${questionCounts.values.sum()}" to "questions",
                                "$accuracy%" to "accuracy",
                                "${rows.size}" to "sessions"
                            ).forEach { (value, label) ->
                                Column {
                                    Text(value, style = MaterialTheme.typography.titleLarge, color = Color.White)
                                    Text(
                                        label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.7f)
                                    )
                                }
                            }
                        }
                        Row(
                            Modifier.padding(top = 18.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AppButton(
                                "Mixed practice",
                                { onMixedPractice(subjectId) },
                                style = BtnStyle.HeroGhost,
                                icon = Icons.Filled.PlayArrow,
                                small = true
                            )
                            AppButton(
                                "CQ",
                                onOpenCq,
                                style = BtnStyle.HeroGhost,
                                icon = Icons.Filled.Layers,
                                small = true
                            )
                        }
                    }
                }
            }
        }

        itemsIndexed(chapters) { index, chapter ->
            val chapterRows = attempts.filter { it.chapterId == chapter.id }
            val pct = if (chapterRows.isEmpty()) 0 else chapterRows.count { it.isCorrect } * 100 / chapterRows.size
            AppCard(onClick = { onOpenChapter(chapter) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tones.surface3),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "%02d".format(index + 1),
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.mutedOrMuted()
                        )
                    }
                    Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                        Text(chapter.nameEn, style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${questionCounts[chapter.id] ?: 0} questions · ${chapterRows.size} sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                        if (chapterRows.isNotEmpty()) {
                            ProgressBar(
                                percent = pct,
                                color = if (pct >= 70) Emerald else com.nctb.learn.ui.theme.Amber,
                                modifier = Modifier.padding(top = 7.dp)
                            )
                        }
                    }
                    if (chapterRows.isNotEmpty()) {
                        Tag("$pct%", if (pct >= 70) TagTone.Green else TagTone.Amber)
                    } else {
                        Tag("Start", TagTone.Blue)
                    }
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tones.faint,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        if (!loading && chapters.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Layers,
                    title = "No chapters yet",
                    body = "Chapters for class $classLevel will appear here once an admin adds them."
                )
            }
        }
    }
}
