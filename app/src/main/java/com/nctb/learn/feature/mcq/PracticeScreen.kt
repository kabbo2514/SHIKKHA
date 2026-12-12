package com.nctb.learn.feature.mcq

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.McqQuestion
import com.nctb.learn.core.data.PracticeResult
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.OptionRow
import com.nctb.learn.ui.components.OptionState
import com.nctb.learn.ui.components.ProgressBar
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Amber
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.fmtClock
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

enum class PracticeMode { Chapter, Mixed, Mistakes }

private data class Attempt(val questionId: Long, val chosen: Int, val correct: Boolean)

@Composable
fun PracticeScreen(
    chapterId: Long,
    subjectId: Long,
    classLevel: Int,
    mode: PracticeMode,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var queue by remember { mutableStateOf<List<McqQuestion>>(emptyList()) }
    var chapterName by remember { mutableStateOf("Practice") }
    var subjectName by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }
    var loadError by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    var index by remember { mutableIntStateOf(0) }
    var selected by remember { mutableIntStateOf(-1) }
    var result by remember { mutableStateOf<PracticeResult?>(null) }
    var results by remember { mutableStateOf<Map<Long, PracticeResult>>(emptyMap()) }
    var answers by remember { mutableStateOf<List<Attempt>>(emptyList()) }
    var hiddenOptions by remember { mutableStateOf<Set<Int>>(emptySet()) }
    var hintUsedFor by remember { mutableStateOf<Set<Long>>(emptySet()) }
    var finished by remember { mutableStateOf(false) }
    var submitting by remember { mutableStateOf(false) }
    var answerError by remember { mutableStateOf<String?>(null) }
    var elapsed by remember { mutableIntStateOf(0) }
    var questionStart by remember { mutableStateOf(System.currentTimeMillis()) }

    fun resetRun() {
        index = 0
        selected = -1
        result = null
        results = emptyMap()
        answers = emptyList()
        hiddenOptions = emptySet()
        hintUsedFor = emptySet()
        finished = false
        submitting = false
        answerError = null
        elapsed = 0
        questionStart = System.currentTimeMillis()
    }

    LaunchedEffect(mode, chapterId, subjectId, reload) {
        loading = true
        loadError = null
        resetRun()
        try {
            val subjects = Repo.subjects()
            subjectName = subjects.firstOrNull { it.id == subjectId }?.nameEn ?: ""
            val chapters = Repo.allChapters(classLevel)
            when (mode) {
                PracticeMode.Chapter -> {
                    val chapter = chapters.firstOrNull { it.id == chapterId }
                    chapterName = chapter?.nameEn ?: "Practice"
                    subjectName = subjects.firstOrNull { it.id == chapter?.subjectId }?.nameEn ?: subjectName
                    queue = Repo.questionsForChapter(chapterId, 20).shuffled()
                }
                PracticeMode.Mixed -> {
                    chapterName = "Mixed practice"
                    val subjectChapters = chapters.filter { it.subjectId == subjectId }
                    queue = subjectChapters.flatMap { chapter ->
                        runCatching { Repo.questionsForChapter(chapter.id, 20) }.getOrDefault(emptyList())
                    }.shuffled().take(15)
                }
                PracticeMode.Mistakes -> {
                    chapterName = "Fix your mistakes"
                    val mistakes = Repo.mistakes()
                    queue = mistakes
                        .distinctBy { it.questionId }
                        .map {
                            McqQuestion(
                                id = it.questionId,
                                questionBn = it.questionBn,
                                options = it.options
                            )
                        }
                        .shuffled()
                        .take(15)
                }
            }
        } catch (e: Exception) {
            loadError = e.message ?: "Could not load questions."
        }
        loading = false
    }

    LaunchedEffect(loading, finished) {
        if (loading || finished) return@LaunchedEffect
        while (!finished) {
            delay(1000)
            elapsed += 1
        }
    }

    val question = queue.getOrNull(index)
    val currentResult = result

    if (loading) {
        LoadingBlock("Loading questions…")
        return
    }

    if (loadError != null) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            ErrorBlock(loadError!!, onRetry = { reload++ })
            Spacer(Modifier.height(10.dp))
            AppButton("Back", onBack, style = BtnStyle.Ghost, icon = Icons.AutoMirrored.Filled.ArrowBack)
        }
        return
    }

    if (queue.isEmpty()) {
        Column(Modifier.fillMaxSize().padding(16.dp)) {
            com.nctb.learn.ui.components.EmptyState(
                icon = Icons.Filled.AutoAwesome,
                title = "Nothing to practise yet",
                body = "This set has no questions. Ask an admin to publish some.",
                actionLabel = "Back",
                onAction = onBack
            )
        }
        return
    }

    if (finished) {
        PracticeResultView(
            answers = answers,
            queue = queue,
            results = results,
            seconds = elapsed,
            onRetry = { reload++ },
            onBack = onBack
        )
        return
    }

    if (question == null) {
        return
    }

    val letters = listOf("A", "B", "C", "D", "E", "F")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.nctb.learn.ui.components.BackHeader(
                    title = chapterName,
                    onBack = onBack,
                    subtitle = listOf(subjectName, modeLabel(mode)).filter { it.isNotBlank() }.joinToString(" · ")
                )
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(tones.surface2)
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Filled.Timer, contentDescription = null, tint = tones.mutedOrMuted(), modifier = Modifier.size(13.dp))
                    Text(
                        fmtClock(elapsed),
                        style = MaterialTheme.typography.labelLarge,
                        color = tones.mutedOrMuted(),
                        modifier = Modifier.padding(start = 5.dp)
                    )
                }
            }
        }

        item {
            Column {
                ProgressBar(percent = index * 100 / queue.size)
                Row(Modifier.padding(top = 6.dp)) {
                    Text(
                        "${answers.size} answered",
                        style = MaterialTheme.typography.labelSmall,
                        color = tones.faint,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${index + 1} / ${queue.size}",
                        style = MaterialTheme.typography.labelSmall,
                        color = tones.faint
                    )
                }
            }
        }

        item {
            AppCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Tag("Question ${index + 1}", TagTone.Blue)
                    Spacer(Modifier.width(6.dp))
                    Tag(
                        question.difficulty.replaceFirstChar { it.uppercase() },
                        when (question.difficulty) {
                            "easy" -> TagTone.Green
                            "hard" -> TagTone.Rose
                            else -> TagTone.Amber
                        }
                    )
                    Spacer(Modifier.width(6.dp))
                    Tag("${question.marks} mark", TagTone.Grey)
                    Spacer(Modifier.weight(1f))
                    Text("বাংলা", style = MaterialTheme.typography.labelSmall, color = tones.faint)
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
                        val state = when {
                            currentResult != null && i == currentResult.correctIndex -> OptionState.Correct
                            currentResult != null && i == selected -> OptionState.Wrong
                            currentResult != null -> OptionState.Dimmed
                            hiddenOptions.contains(i) -> OptionState.Dimmed
                            selected == i -> OptionState.Selected
                            else -> OptionState.Idle
                        }
                        OptionRow(
                            letter = letters.getOrElse(i) { "${i + 1}" },
                            text = option,
                            state = state,
                            onClick = if (currentResult == null && !hiddenOptions.contains(i)) {
                                { selected = i }
                            } else null
                        )
                    }
                }

                if (answerError != null) {
                    Box(Modifier.padding(top = 10.dp)) {
                        ErrorBlock(answerError!!)
                    }
                }

                currentResult?.let { res ->
                    Column(
                        Modifier
                            .padding(top = 14.dp)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (res.correct) Emerald.copy(alpha = 0.08f) else Rose.copy(alpha = 0.07f)
                            )
                            .padding(14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Filled.AutoAwesome,
                                contentDescription = null,
                                tint = if (res.correct) Emerald else Rose,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                if (res.correct) "Correct" else "Explanation",
                                style = MaterialTheme.typography.titleSmall,
                                color = if (res.correct) Emerald else Rose,
                                modifier = Modifier.padding(start = 6.dp)
                            )
                        }
                        res.explanationBn?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                        res.explanationEn?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.mutedOrMuted(),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                        question.sourceCitation?.takeIf { it.isNotBlank() }?.let {
                            Text(
                                it,
                                style = MaterialTheme.typography.labelSmall,
                                color = tones.faint,
                                modifier = Modifier.padding(top = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    Modifier.padding(top = 16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AppButton(
                        "Previous",
                        {
                            if (index > 0) {
                                index--
                                selected = answers.firstOrNull { it.questionId == queue[index].id }?.chosen ?: -1
                                result = results[queue[index].id]
                                hiddenOptions = emptySet()
                            }
                        },
                        style = BtnStyle.Ghost,
                        icon = Icons.AutoMirrored.Filled.ArrowBack,
                        small = true,
                        enabled = index > 0
                    )
                    if (currentResult == null) {
                        Spacer(Modifier.width(8.dp))
                        AppButton(
                            "50/50",
                            {
                                val correct = question.options.indices.filter { it != 0 }
                                hiddenOptions = correct.shuffled().take(2).toSet()
                                hintUsedFor = hintUsedFor + question.id
                            },
                            style = BtnStyle.Ghost,
                            icon = Icons.Filled.AutoAwesome,
                            small = true,
                            enabled = !hintUsedFor.contains(question.id) && selected >= 0
                        )
                    }
                    Spacer(Modifier.weight(1f))
                    if (currentResult == null) {
                        AppButton(
                            if (submitting) "Checking…" else "Check answer",
                            {
                                if (selected < 0 || submitting) return@AppButton
                                submitting = true
                                answerError = null
                                val seconds = ((System.currentTimeMillis() - questionStart) / 1000).toInt()
                                scope.launch {
                                    try {
                                        val r = Repo.answer(question.id, selected, seconds)
                                        result = r
                                        results = results + (question.id to r)
                                        answers = answers + Attempt(question.id, selected, r.correct)
                                    } catch (e: Exception) {
                                        answerError = e.message ?: "Could not save the answer"
                                    } finally {
                                        submitting = false
                                    }
                                }
                            },
                            enabled = selected >= 0 && !submitting
                        )
                    } else {
                        AppButton(
                            if (index == queue.size - 1) "Finish" else "Next",
                            {
                                if (index == queue.size - 1) {
                                    finished = true
                                } else {
                                    index++
                                    selected = -1
                                    result = null
                                    hiddenOptions = emptySet()
                                    answerError = null
                                    questionStart = System.currentTimeMillis()
                                }
                            },
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Practice gives instant feedback. Your answer is graded on the server, so your accuracy stays honest.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

private fun modeLabel(mode: PracticeMode): String = when (mode) {
    PracticeMode.Chapter -> "Chapter"
    PracticeMode.Mixed -> "Mixed"
    PracticeMode.Mistakes -> "Mistakes"
}

@Composable
private fun PracticeResultView(
    answers: List<Attempt>,
    queue: List<McqQuestion>,
    results: Map<Long, PracticeResult>,
    seconds: Int,
    onRetry: () -> Unit,
    onBack: () -> Unit
) {
    val correct = answers.count { it.correct }
    val total = queue.size
    val pct = if (total == 0) 0 else correct * 100 / total
    val tone = when {
        pct >= 70 -> Emerald
        pct >= 45 -> Amber
        else -> Rose
    }
    var expanded by remember { mutableStateOf<Set<Long>>(emptySet()) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            AppCard(padding = 0.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            androidx.compose.ui.graphics.Brush.verticalGradient(
                                listOf(
                                    tones.surface3.copy(alpha = 0.6f),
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
                        when {
                            pct >= 85 -> "Excellent"
                            pct >= 70 -> "Good"
                            pct >= 45 -> "Keep going"
                            else -> "Review needed"
                        },
                        when {
                            pct >= 70 -> TagTone.Green
                            pct >= 45 -> TagTone.Amber
                            else -> TagTone.Rose
                        },
                        modifier = Modifier.padding(top = 6.dp)
                    )
                    Row(
                        Modifier.padding(top = 18.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        ResultStat("Correct", "$correct", Emerald)
                        ResultStat("Wrong", "${total - correct}", Rose)
                        ResultStat("Time", fmtClock(seconds), MaterialTheme.colorScheme.onSurface)
                        ResultStat("XP", "+${correct * 8 + 5}", Blue)
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                AppButton(
                    "Try again",
                    onRetry,
                    icon = Icons.Filled.Refresh,
                    style = BtnStyle.Primary,
                    modifier = Modifier.weight(1f)
                )
                AppButton(
                    "Done",
                    onBack,
                    icon = Icons.Filled.CheckCircle,
                    style = BtnStyle.Ghost,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            AppCard {
                Text("ANSWER REVIEW", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp, color = tones.faint)
                Text(
                    "Tap a question to see your answer and the explanation.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 3.dp)
                )
            }
        }

        items(queue.size) { i ->
            val question = queue[i]
            val attempt = answers.firstOrNull { it.questionId == question.id }
            val res = results[question.id]
            val open = expanded.contains(question.id)
            AppCard(
                padding = 14.dp,
                onClick = {
                    expanded = if (open) expanded - question.id else expanded + question.id
                }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(RoundedCornerShape(7.dp))
                            .background(if (attempt?.correct == true) Emerald else Rose),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (attempt?.correct == true) Icons.Filled.CheckCircle else Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        "${i + 1}. ${question.questionBn}",
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = if (open) 4 else 2,
                        modifier = Modifier.weight(1f).padding(horizontal = 9.dp)
                    )
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = tones.faint,
                        modifier = Modifier.size(16.dp)
                    )
                }
                if (open) {
                    Column(Modifier.padding(top = 10.dp)) {
                        if (attempt != null) {
                            Text(
                                "Your answer: ${question.options.getOrNull(attempt.chosen) ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (attempt.correct) Emerald else Rose
                            )
                        }
                        res?.let {
                            Text(
                                "Correct answer: ${question.options.getOrNull(it.correctIndex) ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Emerald,
                                modifier = Modifier.padding(top = 3.dp)
                            )
                            it.explanationBn?.takeIf { e -> e.isNotBlank() }?.let { e ->
                                Text(
                                    e,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tones.mutedOrMuted(),
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.sp)
        Text(value, style = MaterialTheme.typography.titleLarge, color = color, modifier = Modifier.padding(top = 2.dp))
    }
}
