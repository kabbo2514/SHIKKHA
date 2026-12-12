package com.nctb.learn.feature.admin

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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
import androidx.compose.ui.unit.dp
import com.nctb.learn.core.data.AdminUser
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkAvatar
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkButtonKind
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkChevron
import com.nctb.learn.ui.components.SkEyebrow
import com.nctb.learn.ui.components.SkGlyph
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkStat
import com.nctb.learn.ui.components.initialsOf
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun AdminHomeScreen(
    onOpenUsers: () -> Unit,
    onOpenQuestions: () -> Unit,
    onOpenCqs: () -> Unit,
    onAddQuestion: () -> Unit,
    onAddCq: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload) {
        error = null
        try {
            users = Repo.adminUsers()
        } catch (e: Exception) {
            error = e.message ?: "Could not load accounts."
        }
        loading = false
    }

    fun setStatus(user: AdminUser, status: String) {
        scope.launch {
            busyId = user.id
            try {
                Repo.adminSetUserStatus(user.id, status)
                reload++
            } catch (e: Exception) {
                error = e.message ?: "Could not update the account."
            } finally {
                busyId = null
            }
        }
    }

    val pending = users.filter { it.status == "pending" }
    val approved = users.count { it.status == "approved" }
    val admins = users.count { it.role == "admin" }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkEyebrow("ADMIN PANEL")
                    Spacer(Modifier.width(8.dp))
                    SkPill("Live", PillTone.Lime)
                }
                Spacer(Modifier.height(8.dp))
                Text("Overview", style = MaterialTheme.typography.headlineMedium, color = tones.ink)
                Text(
                    "Approve students, publish questions, promote admins.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tones.muted
                )
            }
        }

        error?.let { message ->
            item {
                SkCard {
                    Text("Something went wrong", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Text(message, style = MaterialTheme.typography.bodySmall, color = tones.muted)
                    Spacer(Modifier.height(10.dp))
                    SkButton("Try again", kind = SkButtonKind.Outline) { reload++ }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkStat("Pending", if (loading) "—" else "${pending.size}", Modifier.weight(1f))
                SkStat("Approved", if (loading) "—" else "$approved", Modifier.weight(1f))
            }
        }
        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                SkStat("Admins", if (loading) "—" else "$admins", Modifier.weight(1f))
                SkStat("Accounts", if (loading) "—" else "${users.size}", Modifier.weight(1f))
            }
        }

        item {
            SkCard {
                SkEyebrow("CREATE CONTENT")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkButton("Add MCQ", Modifier.weight(1f), icon = Icons.Filled.Add, onClick = onAddQuestion)
                    SkButton(
                        "Add CQ",
                        Modifier.weight(1f),
                        kind = SkButtonKind.Outline,
                        icon = Icons.Filled.Add,
                        onClick = onAddCq
                    )
                }
            }
        }

        item {
            SkCard(padding = 0.dp) {
                AdminLink("MCQ", "Question bank", "Browse, edit and delete MCQs", onOpenQuestions)
                AdminLink("CQ", "CQ bank", "Creative questions and model answers", onOpenCqs)
                AdminLink("USR", "Users and roles", "Approve, suspend and promote", onOpenUsers)
            }
        }

        item {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Waiting for approval", style = MaterialTheme.typography.titleLarge, color = tones.ink)
                    Text(
                        if (pending.isEmpty()) "Nothing pending" else "${pending.size} new sign-ups",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted
                    )
                }
                SkPill("${pending.size}", PillTone.Orange)
            }
        }

        if (!loading && pending.isEmpty()) {
            item {
                SkCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        SkGlyph("✓", lime = true)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("No pending accounts", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                            Text(
                                "New sign-ups appear here and stay locked until you approve them.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tones.muted
                            )
                        }
                    }
                }
            }
        }

        items(pending, key = { it.id }) { user ->
            SkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkAvatar(initialsOf(user.displayName.ifBlank { "Student" }), size = 40.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            user.displayName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleMedium,
                            color = tones.ink
                        )
                        Text(user.email ?: "", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                        Text(
                            "Class ${user.classLevel} · ${if (user.medium == "english") "English" else "বাংলা"} medium",
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.muted
                        )
                    }
                    SkPill("Pending", PillTone.Orange)
                }
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SkButton(
                        if (busyId == user.id) "Working…" else "Approve",
                        Modifier.weight(1f),
                        enabled = busyId != user.id,
                        icon = Icons.Filled.Check
                    ) { setStatus(user, "approved") }
                    SkButton(
                        "Reject",
                        Modifier.weight(1f),
                        kind = SkButtonKind.Outline,
                        enabled = busyId != user.id,
                        icon = Icons.Filled.Close
                    ) { setStatus(user, "rejected") }
                }
            }
        }

        item {
            Text("Recently joined", style = MaterialTheme.typography.titleLarge, color = tones.ink)
        }

        items(users.filter { it.status != "pending" }.take(6), key = { "u-" + it.id }) { user ->
            SkCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    SkAvatar(initialsOf(user.displayName.ifBlank { "Student" }), size = 36.dp)
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            user.displayName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleMedium,
                            color = tones.ink
                        )
                        Text(user.email ?: "", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                    }
                    if (user.role == "admin") {
                        SkPill("Admin", PillTone.GreenSoft)
                        Spacer(Modifier.width(6.dp))
                    }
                    SkPill(
                        if (user.status == "approved") "Approved" else "Rejected",
                        if (user.status == "approved") PillTone.Lime else PillTone.Soft
                    )
                }
            }
        }

        item {
            Text(
                "Every admin action is re-checked on the server, not just hidden in the app.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
    }
}

@Composable
private fun AdminLink(badge: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SkGlyph(badge, size = 38.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tones.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tones.muted)
        }
        SkChevron()
    }
}
