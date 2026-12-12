package com.nctb.learn.admin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.core.AdminUser
import com.nctb.learn.admin.ui.Brand
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.GhostBtn
import com.nctb.learn.admin.ui.LoadingBox
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.SectionLabel
import com.nctb.learn.admin.ui.Stat
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun DashboardScreen(
    onOpenUsers: () -> Unit,
    onOpenQuestions: () -> Unit,
    onOpenCqs: () -> Unit,
    onNewQuestion: () -> Unit,
    onNewCq: () -> Unit,
    onSignOut: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var mcqCount by remember { mutableIntStateOf(0) }
    var cqCount by remember { mutableIntStateOf(0) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    val email = remember { AdminRepo.email() }

    LaunchedEffect(reload) {
        loading = true
        error = null
        try {
            users = AdminRepo.users()
            mcqCount = AdminRepo.questions().size
            cqCount = AdminRepo.cqs().size
        } catch (e: Exception) {
            error = friendlyError(e)
        }
        loading = false
    }

    fun setStatus(user: AdminUser, status: String) {
        scope.launch {
            busyId = user.id
            error = null
            try {
                AdminRepo.setUserStatus(user.id, status)
                users = AdminRepo.users()
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                busyId = null
            }
        }
    }

    val pending = users.filter { it.status == "pending" }
    val approved = users.count { it.status == "approved" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp)
            .padding(top = 20.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Brand(46.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text("SHIKKHA CONSOLE", style = MaterialTheme.typography.labelSmall, color = tones.lime)
                Text("Admin overview", style = MaterialTheme.typography.headlineMedium, color = tones.ink)
            }
            Pill("OPEN ACCESS", tones.lime)
        }
        Text(
            email ?: "Signed in",
            style = MaterialTheme.typography.bodySmall,
            color = tones.muted
        )

        error?.let { message -> ErrorBox(message) { reload++ } }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(
                value = if (loading) "—" else "${pending.size}",
                label = "Pending",
                modifier = Modifier.weight(1f),
                accent = tones.orange
            )
            Stat(
                value = if (loading) "—" else "$approved",
                label = "Approved",
                modifier = Modifier.weight(1f),
                accent = tones.lime
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Stat(
                value = if (loading) "—" else "$mcqCount",
                label = "MCQ questions",
                modifier = Modifier.weight(1f)
            )
            Stat(
                value = if (loading) "—" else "$cqCount",
                label = "Creative questions",
                modifier = Modifier.weight(1f)
            )
        }

        Panel {
            SectionLabel("Create content")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryBtn(
                    "New MCQ",
                    modifier = Modifier.weight(1f),
                    icon = Icons.Filled.Add,
                    onClick = onNewQuestion
                )
                GhostBtn("New CQ", Modifier.weight(1f), onClick = onNewCq)
            }
        }

        Panel(padding = 0.dp) {
            LinkRow("USR", "Users & roles", "Approve, suspend, promote", onOpenUsers)
            Divider()
            LinkRow("MCQ", "Question bank", "Browse, edit and delete MCQs", onOpenQuestions)
            Divider()
            LinkRow("CQ", "CQ bank", "Creative questions & answers", onOpenCqs)
        }

        Row(
            Modifier.fillMaxWidth().padding(top = 4.dp),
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
            Pill("${pending.size}", tones.orange)
        }

        if (loading) {
            LoadingBox("Loading accounts…")
        } else if (pending.isEmpty()) {
            Panel {
                Text("No pending accounts", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                Text(
                    "New sign-ups stay locked in the student app until you approve them here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
        }

        pending.take(6).forEach { user ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tones.surface3),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            initials(user.displayName),
                            style = MaterialTheme.typography.labelLarge,
                            color = tones.lime
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 12.dp)) {
                        Text(
                            user.displayName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleMedium,
                            color = tones.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(user.email ?: "", style = MaterialTheme.typography.bodySmall, color = tones.muted)
                        Text(
                            "Class ${user.classLevel} · ${if (user.medium == "english") "English" else "বাংলা"} medium",
                            style = MaterialTheme.typography.bodySmall,
                            color = tones.muted
                        )
                    }
                    Pill("Pending", tones.orange)
                }
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    PrimaryBtn(
                        if (busyId == user.id) "Working…" else "Approve",
                        modifier = Modifier.weight(1f),
                        enabled = busyId != user.id,
                        icon = Icons.Filled.Check
                    ) { setStatus(user, "approved") }
                    GhostBtn(
                        "Reject",
                        Modifier.weight(1f),
                        enabled = busyId != user.id
                    ) { setStatus(user, "rejected") }
                }
            }
        }

        GhostBtn("Sign out", Modifier.fillMaxWidth(), onClick = onSignOut)

        Text(
            "Any signed-in account can use this console. Actions are still checked and stored by Postgres.",
            style = MaterialTheme.typography.labelSmall,
            color = tones.faint
        )
    }
}

@Composable
private fun LinkRow(badge: String, title: String, subtitle: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(tones.surface3),
            contentAlignment = Alignment.Center
        ) {
            Text(badge, style = MaterialTheme.typography.labelSmall, color = tones.lime)
        }
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = tones.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tones.muted)
        }
        Text("›", style = MaterialTheme.typography.headlineSmall, color = tones.muted)
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(tones.line))
}

private fun initials(name: String): String {
    val cleaned = name.trim()
    if (cleaned.isEmpty()) return "?"
    return cleaned.split(" ")
        .filter { it.isNotBlank() }
        .take(2)
        .joinToString("") { it.first().uppercase() }
}
