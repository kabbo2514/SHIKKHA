package com.nctb.learn.admin.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.nctb.learn.admin.ui.ChipRow
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.Field
import com.nctb.learn.admin.ui.GhostBtn
import com.nctb.learn.admin.ui.LoadingBox
import com.nctb.learn.admin.ui.PageHeader
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.SectionLabel
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.statusColor
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val filters = listOf("All", "Pending", "Approved", "Rejected", "Admins")

@Composable
fun UsersScreen(onBack: () -> Unit) {
    val scope = rememberCoroutineScope()
    var users by remember { mutableStateOf<List<AdminUser>>(emptyList()) }
    var search by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf("All") }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var busyId by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }

    LaunchedEffect(reload, search) {
        if (search.isNotEmpty()) delay(250)
        error = null
        try {
            users = AdminRepo.users(search.trim())
        } catch (e: Exception) {
            error = friendlyError(e)
        }
        loading = false
    }

    fun act(user: AdminUser, block: suspend () -> Unit) {
        scope.launch {
            busyId = user.id
            error = null
            try {
                block()
                users = AdminRepo.users(search.trim())
            } catch (e: Exception) {
                error = friendlyError(e)
            } finally {
                busyId = null
            }
        }
    }

    val visible = users.filter { user ->
        when (filter) {
            "Pending" -> user.status == "pending"
            "Approved" -> user.status == "approved"
            "Rejected" -> user.status == "rejected"
            "Admins" -> user.role == "admin"
            else -> true
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "Users",
                subtitle = "${users.size} accounts · ${users.count { it.role == "admin" }} admins",
                onBack = onBack
            )
        }

        item {
            Field(
                label = "Search",
                value = search,
                onValueChange = { search = it },
                placeholder = "Name or email"
            )
        }

        item { ChipRow(filters, filter) { filter = it } }

        if (loading) item { LoadingBox("Loading users…") }

        error?.let { message ->
            item { ErrorBox(message) { reload++ } }
        }

        if (!loading && visible.isEmpty()) {
            item {
                Panel {
                    Text("Nothing here", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Text(
                        "Try another filter or search.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        items(visible, key = { it.id }) { user ->
            Panel {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(tones.surface3),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            initialsOf(user.displayName),
                            style = MaterialTheme.typography.labelLarge,
                            color = tones.lime
                        )
                    }
                    Column(Modifier.weight(1f).padding(start = 11.dp)) {
                        Text(
                            user.displayName.ifBlank { "Student" },
                            style = MaterialTheme.typography.titleSmall,
                            color = tones.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            user.email ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.muted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            "Class ${user.classLevel} · ${if (user.medium == "english") "English" else "বাংলা"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tones.faint
                        )
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Pill(user.status.uppercase(), statusColor(user.status))
                        if (user.role == "admin") {
                            Box(Modifier.padding(top = 4.dp)) {
                                Pill("ADMIN", tones.lime)
                            }
                        }
                    }
                }

                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (user.status == "approved") {
                        GhostBtn(
                            "Suspend",
                            Modifier.weight(1f),
                            enabled = busyId != user.id
                        ) { act(user) { AdminRepo.setUserStatus(user.id, "suspended") } }
                    } else {
                        PrimaryBtn(
                            "Approve",
                            modifier = Modifier.weight(1f),
                            enabled = busyId != user.id
                        ) { act(user) { AdminRepo.setUserStatus(user.id, "approved") } }
                    }
                    GhostBtn(
                        "Reject",
                        Modifier.weight(1f),
                        enabled = busyId != user.id
                    ) { act(user) { AdminRepo.setUserStatus(user.id, "rejected") } }
                }

                Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp)
                        .height(1.dp)
                        .background(tones.line)
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (user.role == "admin") "Admin access" else "Student account",
                        style = MaterialTheme.typography.labelMedium,
                        color = tones.muted,
                        modifier = Modifier.weight(1f)
                    )
                    GhostBtn(
                        if (user.role == "admin") "Remove admin" else "Make admin",
                        enabled = busyId != user.id
                    ) {
                        act(user) {
                            AdminRepo.setRole(user.id, if (user.role == "admin") "student" else "admin")
                        }
                    }
                }
            }
        }

        item {
            SectionLabel("Note")
            Text(
                "Approve lets the account into the student app. Admin access only affects the old in-app admin tab.",
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
    }
}

private fun initialsOf(name: String): String {
    val cleaned = name.trim()
    if (cleaned.isEmpty()) return "?"
    return cleaned.split(" ").filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
}
