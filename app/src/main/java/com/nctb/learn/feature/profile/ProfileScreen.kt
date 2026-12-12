package com.nctb.learn.feature.profile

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
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nctb.learn.core.data.ExamLogEntry
import com.nctb.learn.core.data.PracticeLogEntry
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.Avatar
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.DividerLine
import com.nctb.learn.ui.components.ProgressBar
import com.nctb.learn.ui.components.Ring
import com.nctb.learn.ui.components.SectionHead
import com.nctb.learn.ui.components.StatCard
import com.nctb.learn.ui.components.StatusTag
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.theme.Amber
import com.nctb.learn.ui.theme.Blue
import com.nctb.learn.ui.theme.Emerald
import com.nctb.learn.ui.theme.Rose
import com.nctb.learn.ui.theme.Violet
import com.nctb.learn.ui.theme.tones
import com.nctb.learn.ui.util.dayKeyOf
import com.nctb.learn.ui.util.fmtNum
import com.nctb.learn.ui.util.streakFromDays
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlin.math.sqrt

@Composable
fun ProfileScreen(
    profile: Profile?,
    isAdmin: Boolean,
    darkTheme: Boolean,
    onToggleTheme: () -> Unit,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit
) {
    var attempts by remember { mutableStateOf<List<PracticeLogEntry>>(emptyList()) }
    var exams by remember { mutableStateOf<List<ExamLogEntry>>(emptyList()) }
    var mistakesCount by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        runCatching {
            coroutineScope {
                val a = async { Repo.practiceLog() }
                val e = async { Repo.examLog() }
                val m = async { runCatching { Repo.mistakes().size }.getOrDefault(0) }
                attempts = a.await()
                exams = e.await()
                mistakesCount = m.await()
            }
        }
    }

    val total = attempts.size
    val correct = attempts.count { it.isCorrect }
    val accuracy = if (total == 0) 0 else correct * 100 / total
    val xp = correct * 8 + total * 5 + exams.size * 20
    val level = sqrt((xp / 120f).toDouble()).toInt() + 1
    val baseXp = (level - 1) * (level - 1) * 120
    val nextXp = level * level * 120
    val levelProgress = if (nextXp == baseXp) 100
    else ((xp - baseXp) * 100 / (nextXp - baseXp)).coerceIn(0, 100)
    val days = attempts.groupingBy { dayKeyOf(it.createdAt) }.eachCount()
    val streak = streakFromDays(days.keys)
    val name = profile?.displayName?.takeIf { it.isNotBlank() } ?: "Student"

    val achievements = listOf(
        "First practice" to (total >= 1),
        "50 answers" to (total >= 50),
        "70% accuracy" to (accuracy >= 70),
        "7-day streak" to (streak >= 7),
        "5 exams" to (exams.size >= 5),
        "Admin" to isAdmin
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHead(title = "Profile", subtitle = "Your learning record")
        }

        item {
            AppCard(padding = 0.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(tones.surface3.copy(alpha = 0.75f), MaterialTheme.colorScheme.surface)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(name, size = 68.dp)
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text(name, style = MaterialTheme.typography.headlineSmall.copy(fontSize = 21.sp))
                            Text(
                                "@${profile?.username ?: "-"}",
                                style = MaterialTheme.typography.labelMedium,
                                color = tones.faint
                            )
                            Row(
                                Modifier.padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Tag("Level $level", TagTone.Blue)
                                if (isAdmin) Tag("Admin", TagTone.Violet)
                                StatusTag(profile?.status ?: "pending")
                            }
                        }
                        Ring(percent = levelProgress, size = 58.dp, color = Violet, label = "L$level")
                    }

                    Row(Modifier.padding(top = 18.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "${fmtNum(xp)} XP",
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                "${(nextXp - xp).coerceAtLeast(0)} XP to level ${level + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tones.faint
                            )
                        }
                        Text(
                            "$levelProgress%",
                            style = MaterialTheme.typography.labelLarge,
                            color = Violet
                        )
                    }
                    ProgressBar(percent = levelProgress, color = Violet, modifier = Modifier.padding(top = 8.dp))
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    icon = Icons.Filled.School,
                    label = "Answered",
                    value = "$total",
                    sub = "$correct correct",
                    tone = Blue,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.EmojiEvents,
                    label = "Accuracy",
                    value = "$accuracy%",
                    tone = Emerald,
                    modifier = Modifier.weight(1f)
                )
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatCard(
                    icon = Icons.Filled.EmojiEvents,
                    label = "Exams",
                    value = "${exams.size}",
                    sub = "submitted",
                    tone = Amber,
                    modifier = Modifier.weight(1f)
                )
                StatCard(
                    icon = Icons.Filled.DarkMode,
                    label = "Streak",
                    value = "$streak",
                    sub = "days in a row",
                    tone = Rose,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            AppCard {
                Text("ACHIEVEMENTS", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
                Column(Modifier.padding(top = 10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    achievements.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            row.forEach { (label, unlocked) ->
                                Box(Modifier.weight(1f)) {
                                    Tag(
                                        (if (unlocked) "✓ " else "") + label,
                                        if (unlocked) TagTone.Green else TagTone.Grey
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item {
            AppCard(padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("ACCOUNT", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
                }
                DividerLine()
                Column(Modifier.padding(horizontal = 16.dp)) {
                    ProfileRow("Email", profile?.email ?: "-")
                    DividerLine()
                    ProfileRow("Class", "Class ${profile?.classLevel ?: 9}")
                    DividerLine()
                    ProfileRow("Medium", if (profile?.medium == "english") "English" else "বাংলা")
                    DividerLine()
                    ProfileRow("Video access", if (profile?.canWatchVideos == true) "Granted" else "Off")
                    DividerLine()
                    ProfileRow("Revision queue", "$mistakesCount cards")
                }
            }
        }

        item {
            AppCard(padding = 0.dp) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    Text("APPEARANCE", style = MaterialTheme.typography.labelSmall, color = tones.faint, letterSpacing = 1.4.sp)
                }
                DividerLine()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        if (darkTheme) Icons.Filled.DarkMode else Icons.Filled.LightMode,
                        contentDescription = null,
                        tint = tones.mutedOrMuted(),
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        if (darkTheme) "Dark theme" else "Light theme",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f).padding(start = 10.dp)
                    )
                    Switch(
                        checked = darkTheme,
                        onCheckedChange = { onToggleTheme() },
                        colors = SwitchDefaults.colors(checkedTrackColor = Emerald)
                    )
                }
                DividerLine()
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "Language",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "English · বাংলা",
                        style = MaterialTheme.typography.labelMedium,
                        color = tones.faint
                    )
                }
            }
        }

        if (isAdmin) {
            item {
                AppCard(onClick = onOpenAdmin) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(Violet.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = Violet, modifier = Modifier.size(19.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text("Admin console", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Questions, users and roles",
                                style = MaterialTheme.typography.labelSmall,
                                color = tones.faint
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = tones.faint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        item {
            AppButton(
                "Log out",
                onSignOut,
                style = BtnStyle.Danger,
                icon = Icons.AutoMirrored.Filled.Logout,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item {
            Text(
                "NCTB Learn · answers are graded on the server, so your record can't be edited from the phone.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint,
                modifier = Modifier.fillMaxWidth(),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun ProfileRow(label: String, value: String) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tones.mutedOrMuted(), modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.titleSmall, maxLines = 1)
    }
}
