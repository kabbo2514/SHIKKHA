package com.nctb.learn.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.res.stringResource
import com.nctb.learn.R
import com.nctb.learn.core.data.ExamLogEntry
import com.nctb.learn.core.data.Mistake
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.data.Repo
import com.nctb.learn.core.data.Subject
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkAvatar
import com.nctb.learn.ui.components.SkBar
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkButtonKind
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkGlyph
import com.nctb.learn.ui.components.SkMenuRow
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkStat
import com.nctb.learn.ui.components.SkTile
import com.nctb.learn.ui.components.initialsOf
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.dayKeyOf
import com.nctb.learn.ui.util.fmtNum
import com.nctb.learn.ui.util.streakFromDays
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import java.util.Calendar

/** Me tab: profile, league, stats, this week's bars and the subject report card. */
@Composable
fun MeScreen(
    profile: Profile?,
    isAdmin: Boolean,
    onOpenMistakes: () -> Unit,
    onOpenExams: () -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenNotifications: () -> Unit,
    onOpenSettings: () -> Unit,
    onSignOut: () -> Unit
) {
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var examsTaken by remember { mutableStateOf<List<ExamLogEntry>>(emptyList()) }
    var mistakes by remember { mutableStateOf<List<Mistake>>(emptyList()) }
    var subjects by remember { mutableStateOf<List<Subject>>(emptyList()) }
    var serverXp by remember { mutableStateOf(0L) }

    LaunchedEffect(Unit) {
        coroutineScope {
            val a = async { Repo.practiceLog() }
            val e = async { Repo.examLog() }
            val m = async { runCatching { Repo.mistakes() }.getOrDefault(emptyList()) }
            val s = async { runCatching { Repo.subjects() }.getOrDefault(emptyList()) }
            val x = async { runCatching { Repo.xpTotal() }.getOrDefault(0L) }
            attempts = a.await()
            examsTaken = e.await()
            mistakes = m.await()
            subjects = s.await()
            serverXp = x.await()
        }
    }

    val correct = attempts.count { it.isCorrect }
    val total = attempts.size
    val accuracy = if (total == 0) 0 else correct * 100 / total
    // XP comes from the server ledger (xp_ledger), never from local arithmetic.
    val xp = serverXp
    val level = (xp / 500L).toInt() + 1
    val league = when {
        xp >= 10_000 -> "Platinum"
        xp >= 6_000 -> "Gold"
        xp >= 3_000 -> "Silver"
        xp >= 1_000 -> "Bronze"
        else -> "Iron"
    }
    val nextAt = when (league) {
        "Platinum" -> 10_000L
        "Gold" -> 10_000L
        "Silver" -> 6_000L
        "Bronze" -> 3_000L
        else -> 1_000L
    }
    val days = attempts.groupingBy { dayKeyOf(it.createdAt) }.eachCount()
    val streak = streakFromDays(days.keys)

    val week = (6 downTo 0).map { back ->
        val c = Calendar.getInstance()
        c.add(Calendar.DAY_OF_YEAR, -back)
        val key = dayKeyOf(c.time.toInstant().toString())
        val label = when (back) {
            0 -> "Today"
            else -> listOf("S", "M", "T", "W", "T", "F", "S")[(c.get(Calendar.DAY_OF_WEEK) - 1)]
        }
        label to (days[key] ?: 0)
    }
    val weekMax = (week.maxOfOrNull { it.second } ?: 0).coerceAtLeast(1)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SkAvatar(initialsOf(profile?.displayName ?: "Student"), size = 56.dp)
                Column(Modifier.padding(start = 12.dp).weight(1f)) {
                    Text(
                        profile?.displayName?.ifBlank { "Student" } ?: "Student",
                        style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                        color = tones.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        "Class ${profile?.classLevel ?: 9} · " +
                            (if (profile?.medium == "english") "English" else "Bangla") + " medium",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted
                    )
                }
                SkPill("Level $level", PillTone.Lime)
            }
        }

        item {
            SkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(tones.green),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.EmojiEvents, null, Modifier.size(21.dp), tint = Lime)
                    }
                    Column(Modifier.padding(start = 12.dp).weight(1f)) {
                        Text("$league league", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                        Text(
                            if (xp >= nextAt) "Top league reached"
                            else "${fmtNum((nextAt - xp).coerceAtLeast(0))} XP to the next league",
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.muted
                        )
                    }
                    SkPill("${fmtNum(xp)} XP", PillTone.Soft)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    Icons.Filled.CenterFocusStrong,
                    "Revision queue",
                    if (mistakes.isEmpty()) "Nothing due" else "${mistakes.size} due today",
                    Modifier.weight(1f),
                    onClick = onOpenMistakes
                )
                SkTile(
                    Icons.Filled.Description,
                    "Model tests",
                    "${examsTaken.size} taken",
                    Modifier.weight(1f),
                    onClick = onOpenExams
                )
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkTile(
                    Icons.Filled.Refresh,
                    "Report card",
                    "Accuracy by subject",
                    Modifier.weight(1f),
                    onClick = {}
                )
                if (isAdmin) {
                    SkTile(
                        Icons.Filled.AdminPanelSettings,
                        "Admin panel",
                        "Approve · questions",
                        Modifier.weight(1f),
                        dark = true,
                        onClick = onOpenAdmin
                    )
                } else {
                    SkTile(
                        Icons.Filled.EmojiEvents,
                        "Leagues",
                        league,
                        Modifier.weight(1f),
                        onClick = {}
                    )
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkStat("Questions solved", fmtNum(total), Modifier.weight(1f))
                SkStat("Accuracy", "$accuracy%", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SkStat("Current streak", "$streak days", Modifier.weight(1f))
                SkStat("Total XP", fmtNum(xp), Modifier.weight(1f))
            }
        }

        item {
            SkCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text("This week", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Spacer(Modifier.weight(1f))
                    Text(
                        "${week.sumOf { it.second }} questions",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted
                    )
                }
                Row(
                    Modifier
                        .padding(top = 16.dp)
                        .fillMaxWidth()
                        .height(120.dp),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    week.forEach { (label, count) ->
                        Column(
                            Modifier.weight(1f).fillMaxHeight(),
                            verticalArrangement = Arrangement.Bottom,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight((count.toFloat() / weekMax).coerceIn(0.06f, 1f))
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(if (count == weekMax && count > 0) tones.green else tones.soft)
                            )
                            Text(
                                label,
                                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp),
                                color = tones.muted,
                                modifier = Modifier.padding(top = 6.dp)
                            )
                        }
                    }
                }
            }
        }

        item {
            SkCard {
                Text("Report card", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                Spacer(Modifier.height(8.dp))
                if (subjects.isEmpty()) {
                    Text(
                        "No subjects loaded yet.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted
                    )
                }
                subjects.forEach { subject ->
                    val rows = attempts.filter { it.subjectId == subject.id }
                    val acc = if (rows.isEmpty()) 0 else rows.count { it.isCorrect } * 100 / rows.size
                    Column(Modifier.padding(top = 12.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            Text(
                                subject.nameEn,
                                style = MaterialTheme.typography.titleSmall,
                                color = tones.ink,
                                modifier = Modifier.weight(1f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text("$acc%", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                        }
                        SkBar(
                            acc / 100f,
                            Modifier.padding(top = 8.dp),
                            color = tones.lime
                        )
                    }
                }
            }
        }

        item {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SkGlyph("RI")
                Text(
                    "Answers are graded on the server. No service keys ship in the app.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            SkCard(padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    SkMenuRow(
                        icon = Icons.Filled.Notifications,
                        title = stringResource(R.string.me_notifications),
                        subtitle = stringResource(R.string.notif_empty_body),
                        onClick = onOpenNotifications
                    )
                    Box(Modifier.fillMaxWidth().height(1.dp).background(tones.line))
                    SkMenuRow(
                        icon = Icons.Filled.Settings,
                        title = stringResource(R.string.me_settings),
                        subtitle = stringResource(R.string.settings_privacy),
                        onClick = onOpenSettings
                    )
                }
            }
        }

        item {
            SkButton(
                stringResource(R.string.me_signout),
                kind = SkButtonKind.Outline,
                onClick = onSignOut
            )
        }
    }
}
