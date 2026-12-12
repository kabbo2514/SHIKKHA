package com.nctb.learn.feature.home

import androidx.compose.foundation.background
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
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.AdminPanelSettings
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.R
import com.nctb.learn.core.data.Chapter
import com.nctb.learn.core.data.Mistake
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.SkAvatar
import com.nctb.learn.ui.components.SkBar
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkGlyph
import com.nctb.learn.ui.components.SkHero
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkTile
import com.nctb.learn.ui.components.SkWeekStrip
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.initialsOf
import com.nctb.learn.ui.theme.Green
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.currentHour
import com.nctb.learn.ui.util.dayKeyOf
import com.nctb.learn.ui.util.fmtNum
import com.nctb.learn.ui.util.parseIso
import com.nctb.learn.ui.util.streakFromDays
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** The Shikkha home tab: greeting, streak hero, quick actions, continue studying. */
@Composable
fun HomeScreen(
    profile: Profile?,
    isAdmin: Boolean,
    onOpenSubject: (Subject) -> Unit,
    onOpenChapter: (Long) -> Unit,
    onStartPractice: (Long) -> Unit,
    onMixedPractice: (Long) -> Unit,
    onOpenExams: () -> Unit,
    onOpenMistakes: () -> Unit,
    onOpenCq: () -> Unit,
    onOpenAdmin: () -> Unit
) {
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var chapters by remember { mutableStateOf<List<Chapter>>(emptyList()) }
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var mistakes by remember { mutableStateOf<List<Mistake>>(emptyList()) }
    var xp by remember { mutableStateOf(0L) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    val loadFailed = stringResource(R.string.home_load_failed)
    val studentLabel = stringResource(R.string.home_student)

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                val subjectsDeferred = async { Repo.subjects() }
                val chaptersDeferred = async { Repo.allChapters(profile?.classLevel ?: 9) }
                val attemptsDeferred = async { Repo.practiceLog() }
                val mistakesDeferred = async { runCatching { Repo.mistakes() }.getOrDefault(emptyList()) }
                val xpDeferred = async { runCatching { Repo.xpTotal() }.getOrDefault(0L) }
                subjects = subjectsDeferred.await()
                chapters = chaptersDeferred.await()
                attempts = attemptsDeferred.await()
                mistakes = mistakesDeferred.await()
                xp = xpDeferred.await()
            }
        } catch (e: Exception) {
            error = e.message ?: loadFailed
        }
        loading = false
    }

    val days = attempts.groupingBy { dayKeyOf(it.createdAt) }.eachCount()
    val streak = streakFromDays(days.keys)
    val todayKey = dayKeyOf(java.util.Date().toInstant().toString())
    val doneToday = attempts.count { dayKeyOf(it.createdAt) == todayKey }
    val dailyTarget = 10

    val subjectById = subjects.associateBy { it.id }
    val chapterById = chapters.associateBy { it.id }
    val lastAttempt = attempts.firstOrNull()
    val lastChapter = chapterById[lastAttempt?.chapterId]
    val lastSubject = subjectById[lastAttempt?.subjectId]

    val recentSubjects = subjects
        .map { subject ->
            val rows = attempts.filter { it.subjectId == subject.id }
            val chapterCount = chapters.count { it.subjectId == subject.id }
            val accuracy = if (rows.isEmpty()) 0 else rows.count { it.isCorrect } * 100 / rows.size
            Triple(subject, accuracy, chapterCount)
        }
        .sortedByDescending { subjectAccuracy(attempts, it.first.id) }
        .take(3)

    val calendar = Calendar.getInstance()
    val todayIndex = (calendar.get(Calendar.DAY_OF_WEEK) + 6) % 7 // Monday-first grid would shift; reference is Sun-first
    val doneThisWeek = (0..todayIndex).count { offset ->
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -(todayIndex - offset))
        days.containsKey(dayKeyOf(c.time.toInstant().toString()))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkAvatar(initialsOf(profile?.displayName ?: "Student"))
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        greetingLabel(currentHour()),
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted
                    )
                    Text(
                        profile?.displayName?.ifBlank { studentLabel } ?: studentLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = tones.ink
                    )
                }
                SkPill(stringResource(R.string.home_xp_pill, fmtNum(xp)), PillTone.Soft, icon = Icons.Filled.Bolt)
            }
        }

        item {
            SkHero {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    SkPill(
                        stringResource(R.string.home_badge, profile?.classLevel ?: 9),
                        PillTone.Ghost
                    )
                    Spacer(Modifier.weight(1f))
                    SkPill(
                        stringResource(R.string.home_streak, streak),
                        PillTone.Lime,
                        icon = Icons.Filled.LocalFireDepartment
                    )
                }
                Text(
                    stringResource(R.string.home_headline),
                    style = MaterialTheme.typography.headlineLarge,
                    color = Color.White,
                    modifier = Modifier.padding(top = 16.dp)
                )
                Text(
                    stringResource(R.string.home_progress, doneToday, dailyTarget),
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.62f),
                    modifier = Modifier.padding(top = 8.dp)
                )
                SkWeekStrip(
                    done = doneThisWeek,
                    today = todayIndex,
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
        }

        if (error != null) {
            item {
                SkCard {
                    Text(loadFailed, style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = tones.muted)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    icon = Icons.Filled.CenterFocusStrong,
                    title = stringResource(R.string.home_quick_practice),
                    sub = stringResource(R.string.home_quick_practice_sub),
                    modifier = Modifier.weight(1f),
                    dark = true
                ) {
                    val subject = lastSubject ?: subjects.firstOrNull()
                    if (subject != null) onMixedPractice(subject.id)
                }
                SkTile(
                    icon = Icons.Filled.Refresh,
                    title = stringResource(R.string.home_revision),
                    sub = if (mistakes.isEmpty()) {
                        stringResource(R.string.home_revision_none)
                    } else {
                        stringResource(R.string.home_revision_due, mistakes.size)
                    },
                    modifier = Modifier.weight(1f),
                    onClick = onOpenMistakes
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    icon = Icons.Filled.Description,
                    title = stringResource(R.string.home_model_test),
                    sub = stringResource(R.string.home_model_test_sub),
                    modifier = Modifier.weight(1f),
                    onClick = onOpenExams
                )
                SkTile(
                    icon = Icons.Filled.MenuBook,
                    title = stringResource(R.string.home_question_bank),
                    sub = stringResource(R.string.home_question_bank_sub, subjects.size),
                    modifier = Modifier.weight(1f),
                    onClick = { onOpenSubject(subjects.firstOrNull() ?: return@SkTile) }
                )
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_continue),
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                    color = tones.ink
                )
                Spacer(Modifier.weight(1f))
                Text(
                    stringResource(R.string.home_see_all),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
            }
        }

        item {
            SkCard {
                if (recentSubjects.isEmpty()) {
                    Text(
                        stringResource(R.string.home_no_subjects),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tones.muted
                    )
                }
                recentSubjects.forEachIndexed { index, (subject, accuracy, chapterCount) ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp)),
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
                                Text(
                                    "$accuracy%",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tones.muted
                                )
                            }
                            Text(
                                stringResource(R.string.home_chapters, chapterCount, subject.nameBn),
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

        if (lastChapter != null) {
            item {
                SkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tones.soft),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Bolt, null, Modifier.size(20.dp), tint = Lime)
                        }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                stringResource(R.string.home_pickup),
                                style = MaterialTheme.typography.titleMedium,
                                color = tones.ink
                            )
                            Text(
                                "${lastChapter.nameEn} · ${lastSubject?.nameEn ?: ""} · ${agoLabel(lastAttempt?.createdAt)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        SkPill(stringResource(R.string.home_resume), PillTone.Lime)
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkPill(stringResource(R.string.home_open_chapter), PillTone.Soft)
                        SkPill(stringResource(R.string.home_creative), PillTone.Soft)
                    }
                }
            }
        }

        if (isAdmin) {
            item {
                SkCard(onClick = onOpenAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(tones.green),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, null, Modifier.size(21.dp), tint = Lime)
                        }
                        Column(Modifier.padding(start = 12.dp).weight(1f)) {
                            Text(
                                stringResource(R.string.home_admin),
                                style = MaterialTheme.typography.titleMedium,
                                color = tones.ink
                            )
                            Text(
                                stringResource(R.string.home_admin_sub),
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted
                            )
                        }
                        SkPill(stringResource(R.string.home_open), PillTone.Lime)
                    }
                }
            }
        }

        if (loading) {
            item {
                Text(
                    stringResource(R.string.home_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
            }
        }
    }
}

@Composable
private fun greetingLabel(hour: Int): String = when {
    hour < 12 -> stringResource(R.string.home_greeting_morning)
    hour < 17 -> stringResource(R.string.home_greeting_afternoon)
    else -> stringResource(R.string.home_greeting_evening)
}

/** "2m ago" in the current language, falling back to a short date for older items. */
@Composable
private fun agoLabel(iso: String?): String {
    val date = parseIso(iso) ?: return stringResource(R.string.home_ago_now)
    val diff = ((System.currentTimeMillis() - date.time) / 1000).coerceAtLeast(0)
    return when {
        diff < 60 -> stringResource(R.string.home_ago_now)
        diff < 3600 -> stringResource(R.string.home_ago_min, diff / 60)
        diff < 86_400 -> stringResource(R.string.home_ago_hour, diff / 3600)
        else -> SimpleDateFormat("d MMM", Locale.US).format(date)
    }
}

private fun subjectAccuracy(attempts: List<PracticeLogEntry>, subjectId: Long): Int {
    val rows = attempts.filter { it.subjectId == subjectId }
    if (rows.isEmpty()) return 0
    return rows.count { it.isCorrect } * 100 / rows.size
}
