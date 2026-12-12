package com.nctb.learn.feature.curriculum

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Layers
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.DividerLine
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.SectionHead
import com.nctb.learn.ui.components.SubjectGlyph
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

@Composable
fun SubjectsScreen(
    classLevel: Int,
    medium: String,
    onOpenSubject: (Subject) -> Unit,
    onOpenCq: () -> Unit,
    onOpenExams: () -> Unit
) {
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(classLevel) {
        try {
            coroutineScope {
                val s = async { Repo.subjects() }
                val c = async { Repo.allChapters(classLevel) }
                val a = async { Repo.practiceLog() }
                subjects = s.await()
                chapters = c.await()
                attempts = a.await()
            }
        } catch (e: Exception) {
            error = e.message ?: "Could not load subjects."
        }
        loading = false
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHead(
                title = "Subjects",
                subtitle = "Class $classLevel · " +
                    if (medium == "english") "English medium" else "বাংলা মাধ্যম"
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("All subjects", active = true)
                Chip("CQ", icon = Icons.Filled.Layers, onClick = onOpenCq)
                Chip("Exams", icon = Icons.Filled.Quiz, onClick = onOpenExams)
            }
        }

        if (loading) item { LoadingBlock("Loading subjects…") }
        error?.let { item { ErrorBlock(it) } }

        if (!loading && subjects.isEmpty() && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.AutoAwesome,
                    title = "No subjects yet",
                    body = "An admin can publish chapters and questions from the admin console."
                )
            }
        }

        items(subjects) { subject ->
            val subjectChapters = chapters.filter { it.subjectId == subject.id }
            val subjectAttempts = attempts.filter { it.subjectId == subject.id }
            val accuracy = if (subjectAttempts.isEmpty()) 0
            else subjectAttempts.count { it.isCorrect } * 100 / subjectAttempts.size
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SubjectGlyph(subject.nameEn.take(1).uppercase(), subject.id.toInt(), size = 46.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(subject.nameEn, style = MaterialTheme.typography.titleMedium)
                        Text(
                            "${subjectChapters.size} chapters · ${subjectAttempts.size} sessions",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                    when {
                        accuracy >= 70 -> Tag("$accuracy%", TagTone.Green)
                        accuracy > 0 -> Tag("$accuracy%", TagTone.Amber)
                        else -> Tag("New", TagTone.Grey)
                    }
                }

                Column(Modifier.padding(top = 10.dp)) {
                    subjectChapters.forEach { chapter ->
                        val rows = attempts.filter { it.chapterId == chapter.id }
                        val pct = if (rows.isEmpty()) 0 else rows.count { it.isCorrect } * 100 / rows.size
                        DividerLine()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(if (rows.isEmpty()) tones.faint else Emerald)
                            )
                            Text(
                                chapter.nameEn,
                                style = MaterialTheme.typography.bodySmall,
                                maxLines = 1,
                                modifier = Modifier.weight(1f).padding(start = 9.dp)
                            )
                            if (rows.isNotEmpty()) {
                                Text(
                                    "$pct%",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (pct >= 70) Emerald else com.nctb.learn.ui.theme.Amber
                                )
                            } else {
                                Text(
                                    "${rows.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tones.faint
                                )
                            }
                        }
                    }
                    if (subjectChapters.isEmpty()) {
                        Text(
                            "No chapters for your class yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.faint
                        )
                    }
                }

                AppButton(
                    text = "View all",
                    onClick = { onOpenSubject(subject) },
                    style = BtnStyle.Ghost,
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    small = true,
                    modifier = Modifier.padding(top = 10.dp)
                )
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                            .background(Emerald.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Layers, contentDescription = null, tint = Emerald, modifier = Modifier.size(19.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text("Creative questions, with model answers", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Write against ক–ঘ, then check the model answer.",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                    AppButton("CQ", onOpenCq, small = true)
                }
            }
        }
    }
}
