package com.nctb.learn.feature.exam

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Description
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.Exam
import com.nctb.learn.core.data.ExamLogEntry
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkEyebrow
import com.nctb.learn.ui.components.SkHero
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkStat
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope

/** Exam hall tab, laid out like the reference's battle page. */
@Composable
fun ExamsTabScreen(onStartExam: (Long) -> Unit, onOpenCq: () -> Unit) {
    var exams by remember { mutableStateOf<List<Exam>>(emptyList()) }
    var taken by remember { mutableStateOf<List<ExamLogEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                val e = async { runCatching { Repo.exams() }.getOrDefault(emptyList()) }
                val t = async { runCatching { Repo.examLog() }.getOrDefault(emptyList()) }
                exams = e.await()
                taken = t.await()
            }
        } catch (e: Exception) {
            // Silently handle errors - exams will remain empty
        }
        loading = false
    }

    val best = taken.maxOfOrNull { if (it.maxScore == 0) 0 else it.score * 100 / it.maxScore } ?: 0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SkEyebrow("Exam hall")
            Text(
                "Test yourself under the clock.",
                style = MaterialTheme.typography.headlineLarge,
                color = tones.ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            SkHero {
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        Modifier
                            .size(96.dp)
                            .clip(CircleShape)
                            .background(Lime),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Bolt, null, Modifier.size(36.dp), tint = tones.green)
                    }
                    Text(
                        "${exams.size} model tests ready",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                        modifier = Modifier.padding(top = 16.dp)
                    )
                    Text(
                        "Scored on the server · board standard",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.62f),
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Spacer(Modifier.height(16.dp))
                    SkButton(
                        "Start a test",
                        enabled = exams.isNotEmpty(),
                        icon = Icons.Filled.Description
                    ) { exams.firstOrNull()?.let { onStartExam(it.id) } }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkStat("Tests taken", "${taken.size}", Modifier.weight(1f))
                SkStat("Best score", "$best%", Modifier.weight(1f))
            }
        }

        item {
            Text(
                "Available tests",
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                color = tones.ink,
                modifier = Modifier.padding(top = 12.dp)
            )
        }

        item {
            SkCard {
                if (loading) {
                    Text("Loading tests…", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                } else if (exams.isEmpty()) {
                    Text(
                        "No published tests yet. An admin publishes them from the console.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tones.muted
                    )
                }
                exams.forEachIndexed { index, exam ->
                    if (index > 0) Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp))
                                .background(tones.soft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Description, null, Modifier.size(20.dp), tint = tones.ink)
                        }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                exam.titleEn.ifBlank { exam.titleBn },
                                style = MaterialTheme.typography.titleMedium,
                                color = tones.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                "${exam.questionCount} questions · ${exam.durationMinutes} min · ${exam.marksPerQuestion} mark each",
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted
                            )
                        }
                        SkPill("Start", PillTone.Lime)
                    }
                }
            }
        }

        item {
            SkCard(onClick = onOpenCq) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkPill("CQ", PillTone.GreenSoft)
                    Text(
                        "  Creative questions with model answers",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tones.ink,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
