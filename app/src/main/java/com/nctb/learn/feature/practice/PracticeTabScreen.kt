package com.nctb.learn.feature.practice

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkBar
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkEyebrow
import com.nctb.learn.ui.components.SkGlyph
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkTile
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Practice tab: the subject question bank plus the four exam modes. */
@Composable
fun PracticeTabScreen(
    profile: Profile?,
    onOpenSubject: (Subject) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onMixedPractice: (Long) -> Unit,
    onOpenExams: () -> Unit,
    onOpenCq: () -> Unit,
    onOpenMistakes: () -> Unit
) {
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val s = async { runCatching { Repo.subjects() }.getOrDefault(emptyList()) }
            val c = async { runCatching { Repo.allChapters(profile?.classLevel ?: 9) }.getOrDefault(emptyList()) }
            val a = async { Repo.practiceLog() }
            subjects = s.await()
            chapters = c.await()
            attempts = a.await()
        }
    }

    val firstChapter = chapters.firstOrNull()
    val firstSubject = subjects.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SkEyebrow("Question bank")
            Text(
                "What are we practising today?",
                style = MaterialTheme.typography.headlineLarge,
                color = tones.ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkPill("Class ${profile?.classLevel ?: 9} · NCTB", PillTone.Lime)
                SkPill(if (profile?.medium == "english") "English medium" else "বাংলা মাধ্যম", PillTone.Soft)
                SkPill("${subjects.size} subjects", PillTone.Soft)
            }
        }

        item {
            SkCard(padding = 16.dp) {
                if (subjects.isEmpty()) {
                    Text(
                        "No subjects yet. An admin seeds the question bank.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tones.muted
                    )
                }
                subjects.forEachIndexed { index, subject ->
                    if (index > 0) Spacer(Modifier.height(14.dp))
                    val rows = attempts.filter { it.subjectId == subject.id }
                    val accuracy = if (rows.isEmpty()) 0 else rows.count { it.isCorrect } * 100 / rows.size
                    val lastChapter = chapters.lastOrNull { it.subjectId == subject.id }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onOpenSubject(subject) },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        SkGlyph(subject.nameEn.take(2))
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    subject.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = tones.ink,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text("$accuracy%", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                            }
                            Text(
                                lastChapter?.nameEn ?: subject.nameBn,
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(top = 2.dp, bottom = 8.dp)
                            )
                            SkBar(accuracy / 100f)
                        }
                    }
                }
            }
        }

        item {
            Text(
                "Exam modes",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = tones.ink,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    Icons.Filled.CenterFocusStrong,
                    "Topic drill",
                    "Untimed, with explanations",
                    Modifier.weight(1f),
                    dark = true
                ) {
                    if (firstChapter != null) onOpenChapter(firstChapter.id)
                    else if (firstSubject != null) onOpenSubject(firstSubject)
                }
                SkTile(
                    Icons.Filled.Schedule,
                    "Timed test",
                    "Race against the clock",
                    Modifier.weight(1f),
                    onClick = onOpenExams
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    Icons.Filled.Description,
                    "Creative questions",
                    "ক খ গ ঘ · model answers",
                    Modifier.weight(1f),
                    onClick = onOpenCq
                )
                SkTile(
                    Icons.Filled.Refresh,
                    "Revision queue",
                    "Your past mistakes",
                    Modifier.weight(1f),
                    onClick = onOpenMistakes
                )
            }
        }

        if (firstSubject != null) {
            item {
                SkCard(onClick = { onMixedPractice(firstSubject.id) }, padding = 14.dp) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkPill("Mixed", PillTone.Lime)
                        Text(
                            "  Quick practice across every subject",
                            style = MaterialTheme.typography.bodyMedium,
                            color = tones.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}
