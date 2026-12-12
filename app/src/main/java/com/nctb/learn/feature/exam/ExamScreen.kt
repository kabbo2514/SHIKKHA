package com.nctb.learn.feature.exam

import com.nctb.learn.ui.components.mutedOrMuted


import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.Exam
import com.nctb.learn.core.data.ExamLogEntry
import com.nctb.learn.core.data.ExamResult
import com.nctb.learn.core.data.ExamStart
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.ListRow
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.OptionRow
import com.nctb.learn.ui.components.OptionState
import com.nctb.learn.ui.components.ProgressBar
import com.nctb.learn.ui.components.SectionHead
import com.nctb.learn.ui.components.StatCard
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Amber
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.Violet
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.fmtClock
import com.nctb.learn.ui.util.timeAgo
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun ExamListScreen(
    classLevel: Int,
    onStart: (Long) -> Unit
) {
    var exams by remember { mutableStateOf<List<Exam>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var history by remember { mutableStateOf<List<ExamLogEntry>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(classLevel) {
        try {
            val e = Repo.exams()
            val c = Repo.allChapters(classLevel)
            val s = Repo.subjects()
            val h = Repo.examLog()
            exams = e
            chapters = c
            subjects = s
            history = h
        } catch (e: Exception) {
            error = e.message ?: "Could not load exams."
        }
        loading = false
    }

    val chapterById = chapters.associateBy { it.id }
    val subjectById = subjects.associateBy { it.id }
    val best = history.maxOfOrNull { if (it.maxScore == 0) 0 else it.score * 100 / it.maxScore } ?: 0
    val avg = if (history.isEmpty()) 0 else history.sumOf {
        if (it.maxScore == 0) 0 else it.score * 100 / it.maxScore
    } / history.size

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHead(
                title = "Exams",
                subtitle = "Timed tests. Answers stay hidden until you submit."
            )
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    icon = Icons.Filled.Quiz,
                    label = "Tests taken",
                    value = "${history.size}",
                    tone = Blue,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.EmojiEvents,
                    label = "Best score",
                    value = "$best%",
                    tone = Emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (loading) item { LoadingBlock("Loading exams…") }
        error?.let { item { ErrorBlock(it) } }

        if (!loading && exams.isEmpty() && error == null) {
            item {
                EmptyState(
                    icon = Icons.Filled.Quiz,
                    title = "No exams published yet",
                    body = "An admin can publish chapter tests from the console."
                )
            }
        }

        items(exams) { exam ->
            val chapter = chapterById[exam.chapterId]
            val subject = chapter?.let { subjectById[it.subjectId] }
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF8B6BEA), Color(0xFF5738B5)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Quiz, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            exam.titleEn.ifBlank { exam.titleBn },
                            style = MaterialTheme.typography.titleSmall
                        )
                        Text(
                            listOfNotNull(subject?.nameEn, chapter?.nameEn).joinToString(" · "),
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                    Tag("${exam.durationMinutes} min", TagTone.Violet)
                }
                Row(
                    Modifier.padding(top = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Tag("${exam.questionCount} MCQs", TagTone.Blue)
                    Tag("${exam.marksPerQuestion * exam.questionCount} marks", TagTone.Grey)
                    Tag("Pass ${exam.passingPercent}%", TagTone.Green)
                }
                AppButton(
                    text = "Start test",
                    onClick = { onStart(exam.id) },
                    icon = Icons.Filled.Timer,
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp)
                )
            }
        }

        if (history.isNotEmpty()) {
            item {
                SectionHead(title = "History", subtitle = "Average $avg% across ${history.size} submitted tests")
            }
            items(history) { row ->
                AppCard(padding = 0.dp) {
                    ListRow(
                        title = row.titleEn.ifBlank { row.titleBn },
                        subtitle = "${row.score} / ${row.maxScore} · ${timeAgo(row.submittedAt)}",
                        leading = {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(toneFor(row).copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Filled.EmojiEvents,
                                    contentDescription = null,
                                    tint = toneFor(row),
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                        },
                        trailing = {
                            Tag(
                                "${if (row.maxScore == 0) 0 else row.score * 100 / row.maxScore}%",
                                when {
                                    row.maxScore == 0 -> TagTone.Grey
                                    row.score * 100 / row.maxScore >= 70 -> TagTone.Green
                                    row.score * 100 / row.maxScore >= 45 -> TagTone.Amber
                                    else -> TagTone.Rose
                                }
                            )
                        }
                    )
                }
            }
        }
    }
}

private fun toneFor(row: ExamLogEntry): Color {
    if (row.maxScore == 0) return Blue
    val pct = row.score * 100 / row.maxScore
    return if (pct >= 70) Emerald else if (pct >= 45) Amber else Rose
}

@Composable
fun ExamRunnerScreen(examId: Long, onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var exam by remember { mutableStateOf<ExamStart?>(null) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var index by remember { mutableIntStateOf(0) }
    var submitted by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ExamResult?>(null) }
    var secondsLeft by remember { mutableIntStateOf(0) }
    var submitting by remember { mutableStateOf(false) }
    var showPalette by remember { mutableStateOf(false) }
    var showConfirm by remember { mutableStateOf(false) }
    var restart by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    val flagged = remember { mutableStateMapOf<Int, Boolean>() }

    LaunchedEffect(examId, restart) {
        exam = null
        submitted = false
        result = null
        answers.clear()
        flagged.clear()
        index = 0
        try {
            val started = Repo.startExam(examId)
            exam = started
            secondsLeft = started.durationMinutes * 60
        } catch (e: Exception) {
            loadError = e.message ?: "Could not start the exam."
        }
    }

    fun submit() {
        val current = exam ?: return
        if (submitted || submitting) return
        submitting = true
        showConfirm = false
        scope.launch {
            try {
                val payload = answers.entries.associate { (i, choice) -> current.questions[i].id to choice }
                result = Repo.submitExam(current.attemptId, payload)
                submitted = true
            } catch (e: Exception) {
                error = e.message ?: "Could not submit the exam."
            } finally {
                submitting = false
            }
        }
    }

    LaunchedEffect(exam, submitted) {
        if (exam == null || submitted) return@LaunchedEffect
        while (secondsLeft > 0 && !submitted) {
            delay(1000)
            secondsLeft -= 1
        }
        if (secondsLeft <= 0 && !submitted) submit()
    }

    if (loadError != null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            ErrorBlock(loadError!!)
            Spacer(Modifier.height(10.dp))
            AppButton("Back to exams", onBack, style = BtnStyle.Ghost, icon = Icons.AutoMirrored.Filled.ArrowBack)
        }
        return
    }

    val current = exam
    if (current == null) {
        LoadingBlock("Preparing your exam…")
        return
    }

    if (submitted && result != null) {
        ExamResultView(
            result = result!!,
            exam = current,
            answered = answers.size,
            onBack = onBack,
            onRetry = { restart++ }
        )
        return
    }

    val question = current.questions.getOrNull(index) ?: return
    val letters = listOf("A", "B", "C", "D", "E", "F")
    val answeredCount = answers.size
    val low = secondsLeft <= 60

    Column(Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            com.nctb.learn.ui.components.BackHeader(
                title = "Question ${index + 1} / ${current.questions.size}",
                onBack = onBack
            )
            Spacer(Modifier.weight(1f))
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(if (low) Rose.copy(alpha = 0.12f) else tones.surface2)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.Timer,
                    contentDescription = null,
                    tint = if (low) Rose else tones.mutedOrMuted(),
                    modifier = Modifier.size(14.dp)
                )
                Text(
                    fmtClock(secondsLeft),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (low) Rose else tones.mutedOrMuted(),
                    modifier = Modifier.padding(start = 5.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            AppButton("Map", { showPalette = true }, style = BtnStyle.Ghost, small = true)
        }

        ProgressBar(
            percent = answeredCount * 100 / current.questions.size.coerceAtLeast(1),
            modifier = Modifier.padding(horizontal = 0.dp)
        )

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            error?.let { message ->
                item { ErrorBlock(message) }
            }

            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Tag("Question ${index + 1}", TagTone.Blue)
                        Spacer(Modifier.width(6.dp))
                        Tag("${question.marks} mark", TagTone.Grey)
                        Spacer(Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(7.dp))
                                .background(
                                    if (flagged[index] == true) Amber.copy(alpha = 0.14f) else tones.surface3
                                )
                                .clickable { flagged[index] = !(flagged[index] ?: false) }
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                if (flagged[index] == true) "Flagged" else "Flag",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (flagged[index] == true) Amber else tones.mutedOrMuted()
                            )
                        }
                    }
                    Text(
                        question.questionBn,
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.5.sp, lineHeight = 24.sp),
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    question.questionEn?.takeIf { it.isNotBlank() }?.let {
                        Text(
                            it,
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.mutedOrMuted(),
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                    Column(
                        Modifier.padding(top = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        question.options.forEachIndexed { i, option ->
                            OptionRow(
                                letter = letters.getOrElse(i) { "${i + 1}" },
                                text = option,
                                state = if (answers[index] == i) OptionState.Selected else OptionState.Idle,
                                onClick = { answers[index] = i }
                            )
                        }
                    }
                }
            }

            item {
                Text(
                    "Answers are graded on the server. Nothing is revealed until you submit.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tones.faint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surface)
                .padding(16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AppButton(
                "Previous",
                { if (index > 0) index -= 1 },
                style = BtnStyle.Ghost,
                icon = Icons.AutoMirrored.Filled.ArrowBack,
                small = true,
                enabled = index > 0,
                modifier = Modifier.weight(1f)
            )
            if (index < current.questions.size - 1) {
                AppButton(
                    "Next",
                    { index += 1 },
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    small = true,
                    modifier = Modifier.weight(1f)
                )
            } else {
                AppButton(
                    if (submitting) "Submitting…" else "Submit",
                    { showConfirm = true },
                    icon = Icons.Filled.CheckCircle,
                    small = true,
                    enabled = !submitting,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    if (showPalette) {
        Dialog(onDismissRequest = { showPalette = false }) {
            AppCard {
                Text("Question map", style = MaterialTheme.typography.titleMedium)
                Text(
                    "$answeredCount answered · ${current.questions.size} total",
                    style = MaterialTheme.typography.labelSmall,
                    color = tones.faint,
                    modifier = Modifier.padding(top = 2.dp)
                )
                Column(Modifier.padding(top = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    current.questions.indices.chunked(5).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { i ->
                                val answered = answers.containsKey(i)
                                val isFlagged = flagged[i] == true
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(
                                            when {
                                                i == index -> MaterialTheme.colorScheme.primary
                                                isFlagged -> Amber.copy(alpha = 0.2f)
                                                answered -> Emerald.copy(alpha = 0.16f)
                                                else -> tones.surface3
                                            }
                                        )
                                        .clickable {
                                            index = i
                                            showPalette = false
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        "${i + 1}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = when {
                                            i == index -> Color.White
                                            isFlagged -> Amber
                                            answered -> Emerald
                                            else -> tones.mutedOrMuted()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Close", { showPalette = false }, style = BtnStyle.Ghost, small = true, modifier = Modifier.weight(1f))
                    AppButton("Submit", { showConfirm = true }, small = true, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showConfirm) {
        Dialog(onDismissRequest = { showConfirm = false }) {
            AppCard {
                Text("Submit this test?", style = MaterialTheme.typography.titleMedium)
                Text(
                    "You answered $answeredCount of ${current.questions.size} questions. " +
                        "Answers cannot be changed after submitting.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Keep working", { showConfirm = false }, style = BtnStyle.Ghost, small = true, modifier = Modifier.weight(1f))
                    AppButton("Submit", { submit() }, small = true, enabled = !submitting, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun ExamResultView(
    result: ExamResult,
    exam: ExamStart,
    answered: Int,
    onBack: () -> Unit,
    onRetry: () -> Unit
) {
    val total = exam.questions.size
    val pct = if (result.maxScore == 0) 0 else result.score * 100 / result.maxScore
    val passed = pct >= exam.passingPercent
    val tone = if (passed) Emerald else Rose

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AppCard(padding = 0.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    tones.surface3.copy(alpha = 0.7f),
                                    MaterialTheme.colorScheme.surface
                                )
                            )
                        )
                        .padding(22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(
                            "$pct",
                            style = MaterialTheme.typography.headlineLarge.copy(fontSize = 46.sp),
                            color = tone
                        )
                        Text(
                            "%",
                            style = MaterialTheme.typography.headlineSmall,
                            color = tone,
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }
                    Tag(
                        if (passed) "Passed" else "Below pass mark",
                        if (passed) TagTone.Green else TagTone.Rose,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Text(
                        "Score ${result.score} of ${result.maxScore}",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                    Row(
                        Modifier.padding(top = 18.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResultCol("Correct", "${result.correct}", Emerald)
                        ResultCol("Answered", "$answered / $total", MaterialTheme.colorScheme.onSurface)
                        ResultCol("Pass mark", "${exam.passingPercent}%", Blue)
                        ResultCol("Duration", "${exam.durationMinutes}m", Violet)
                    }
                }
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Quiz, contentDescription = null, tint = Blue, modifier = Modifier.size(18.dp))
                    Text(
                        "Review",
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }
                Text(
                    "The server keeps correct answers hidden until an exam is reviewed, so this screen shows your score only. " +
                        "Your incorrect answers from practice are in the revision queue.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                AppButton("Back to exams", onBack, style = BtnStyle.Ghost, modifier = Modifier.weight(1f))
                AppButton("Try again", onRetry, icon = Icons.Filled.CheckCircle, modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun ResultCol(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.sp)
        Text(value, style = MaterialTheme.typography.titleMedium, color = color, modifier = Modifier.padding(top = 2.dp))
    }
}
