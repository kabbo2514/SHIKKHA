package com.nctb.learn.admin.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.admin.core.AdminCq
import com.nctb.learn.admin.core.AdminRepo
import com.nctb.learn.admin.ui.ErrorBox
import com.nctb.learn.admin.ui.GhostBtn
import com.nctb.learn.admin.ui.LoadingBox
import com.nctb.learn.admin.ui.PageHeader
import com.nctb.learn.admin.ui.Panel
import com.nctb.learn.admin.ui.Pill
import com.nctb.learn.admin.ui.PrimaryBtn
import com.nctb.learn.admin.ui.friendlyError
import com.nctb.learn.admin.ui.statusColor
import com.nctb.learn.admin.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun CqsScreen(
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
    onNew: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var cqs by remember { mutableStateOf<List<AdminCq>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reload by remember { mutableIntStateOf(0) }
    var pendingDelete by remember { mutableStateOf<AdminCq?>(null) }

    LaunchedEffect(reload) {
        error = null
        try {
            cqs = AdminRepo.cqs()
        } catch (e: Exception) {
            error = friendlyError(e)
        }
        loading = false
    }

    pendingDelete?.let { target ->
        Dialog(onDismissRequest = { pendingDelete = null }) {
            Panel {
                Text("Delete this CQ?", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                Text(
                    "Students lose access to it immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostBtn("Cancel", Modifier.weight(1f)) { pendingDelete = null }
                    PrimaryBtn("Delete", Modifier.weight(1f), danger = true) {
                        pendingDelete = null
                        scope.launch {
                            try {
                                AdminRepo.deleteCq(target.id)
                                reload++
                            } catch (e: Exception) {
                                error = friendlyError(e)
                            }
                        }
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            PageHeader(
                title = "CQ bank",
                subtitle = "${cqs.size} creative questions",
                onBack = onBack,
                action = { PrimaryBtn("New", icon = Icons.Filled.Add, onClick = onNew) }
            )
        }

        if (loading) item { LoadingBox("Loading…") }

        error?.let { message ->
            item { ErrorBox(message) { reload++ } }
        }

        if (!loading && cqs.isEmpty()) {
            item {
                Panel {
                    Text("No creative questions yet", style = MaterialTheme.typography.titleMedium, color = tones.ink)
                    Text(
                        "Tap New to write the first one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tones.muted,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
            }
        }

        items(cqs, key = { it.id }) { cq ->
            Panel {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        cq.stemBn,
                        style = MaterialTheme.typography.titleSmall,
                        color = tones.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Pill(cq.reviewStatus.uppercase(), statusColor(cq.reviewStatus))
                }
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (cq.chapterBn.isNotBlank()) {
                        Pill(cq.chapterBn.take(22), tones.lime)
                    }
                    Pill("${cq.subQuestions.size} parts", tones.muted)
                    Pill("${cq.marks} marks", tones.lime)
                }
                Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GhostBtn("Edit", Modifier.weight(1f)) { onEdit(cq.id) }
                    GhostBtn("Delete", Modifier.weight(1f)) { pendingDelete = cq }
                }
            }
        }
    }
}
