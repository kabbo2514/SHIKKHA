package com.nctb.learn.feature.admin

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.People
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
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.AppField
import com.nctb.learn.ui.components.Avatar
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.Chip
import com.nctb.learn.ui.components.DividerLine
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.StatusTag
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.components.mutedOrMuted
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private val userFilters = listOf("All", "Pending", "Approved", "Rejected", "Admins")

@Composable
fun AdminUsersScreen(onBack: () -> Unit) {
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
            users = Repo.adminUsers(search.trim())
        } catch (e: Exception) {
            error = e.message ?: "Could not load accounts."
        }
        loading = false
    }

    fun act(user: AdminUser, block: suspend () -> Unit) {
        scope.launch {
            busyId = user.id
            error = null
            try {
                block()
                users = Repo.adminUsers(search.trim())
            } catch (e: Exception) {
                error = e.message ?: "The server refused that change."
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
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            BackHeader(title = "Users", onBack = onBack, subtitle = "${users.size} accounts · ${users.count { it.role == "admin" }} admins")
        }

        item {
            AppField(
                label = "Search",
                value = search,
                onValueChange = { search = it },
                placeholder = "Name, email or username"
            )
        }

        item {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                userFilters.forEach { name ->
                    Chip(name, active = filter == name, onClick = { filter = name })
                }
            }
        }

        if (loading) item { LoadingBlock("Loading users…") }

        error?.let { message ->
            item { ErrorBlock(message, onRetry = { reload++ }) }
        }

        if (!loading && visible.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.People,
                    title = "Nothing here",
                    body = "Try another filter or search."
                )
            }
        }

        items(visible, key = { it.id }) { user ->
            AppCard(padding = 0.dp) {
                Column(Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Avatar(user.displayName.ifBlank { "Student" }, size = 42.dp)
                        Column(Modifier.weight(1f).padding(start = 11.dp)) {
                            Text(
                                user.displayName.ifBlank { "Student" },
                                style = MaterialTheme.typography.titleSmall
                            )
                            Text(
                                user.email ?: "",
                                style = MaterialTheme.typography.labelSmall,
                                color = tones.faint
                            )
                            Text(
                                "Class ${user.classLevel} · ${if (user.medium == "english") "English" else "বাংলা"}",
                                style = MaterialTheme.typography.labelSmall,
                                color = tones.faint
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusTag(user.status)
                            if (user.role == "admin") {
                                Tag("Admin", TagTone.Violet, Modifier.padding(top = 4.dp))
                            }
                        }
                    }

                    Row(
                        Modifier.padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (user.status == "approved") {
                            AppButton(
                                "Suspend",
                                { act(user) { Repo.adminSetUserStatus(user.id, "suspended") } },
                                style = BtnStyle.Danger,
                                small = true,
                                enabled = busyId != user.id,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            AppButton(
                                "Approve",
                                { act(user) { Repo.adminSetUserStatus(user.id, "approved") } },
                                icon = Icons.Filled.CheckCircle,
                                small = true,
                                enabled = busyId != user.id,
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (user.status != "rejected") {
                            AppButton(
                                "Reject",
                                { act(user) { Repo.adminSetUserStatus(user.id, "rejected") } },
                                style = BtnStyle.Ghost,
                                small = true,
                                enabled = busyId != user.id,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                DividerLine()
                Row(
                    Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (user.role == "admin") "Full console access" else "Student account",
                        style = MaterialTheme.typography.labelMedium,
                        color = tones.mutedOrMuted(),
                        modifier = Modifier.weight(1f)
                    )
                    if (user.role == "admin") {
                        AppButton(
                            "Remove admin",
                            { act(user) { Repo.adminSetRole(user.id, "student") } },
                            style = BtnStyle.Ghost,
                            small = true,
                            enabled = busyId != user.id
                        )
                    } else {
                        AppButton(
                            "Make admin",
                            { act(user) { Repo.adminSetRole(user.id, "admin") } },
                            style = BtnStyle.Soft,
                            small = true,
                            enabled = busyId != user.id
                        )
                    }
                }
            }
        }

        item {
            Text(
                "Only admins reach this screen, and the server re-checks the role on every change.",
                style = MaterialTheme.typography.labelSmall,
                color = tones.faint
            )
        }
    }
}
