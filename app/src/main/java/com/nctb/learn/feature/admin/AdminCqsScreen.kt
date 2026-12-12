package com.nctb.learn.feature.admin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Layers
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
import androidx.compose.ui.window.Dialog
import com.nctb.learn.core.data.AdminCq
import com.nctb.learn.core.data.Repo
import com.nctb.learn.ui.components.AppButton
import com.nctb.learn.ui.components.AppCard
import com.nctb.learn.ui.components.BackHeader
import com.nctb.learn.ui.components.BtnStyle
import com.nctb.learn.ui.components.EmptyState
import com.nctb.learn.ui.components.ErrorBlock
import com.nctb.learn.ui.components.LoadingBlock
import com.nctb.learn.ui.components.StatusTag
import com.nctb.learn.ui.components.Tag
import com.nctb.learn.ui.components.TagTone
import com.nctb.learn.ui.components.mutedOrMuted
import com.nctb.learn.ui.theme.tones
import kotlinx.coroutines.launch

@Composable
fun AdminCqsScreen(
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
            cqs = Repo.adminCqs()
        } catch (e: Exception) {
            error = e.message ?: "Could not load creative questions."
        }
        loading = false
    }

    pendingDelete?.let { target ->
        Dialog(onDismissRequest = { pendingDelete = null }) {
            AppCard {
                Text("Delete this CQ?", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Students lose access to it immediately.",
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.mutedOrMuted(),
                    modifier = Modifier.padding(top = 6.dp)
                )
                Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppButton("Cancel", { pendingDelete = null }, style = BtnStyle.Ghost, small = true, modifier = Modifier.weight(1f))
                    AppButton(
                        "Delete",
                        {
                            pendingDelete = null
                            scope.launch {
                                try {
                                    Repo.adminDeleteCq(target.id)
                                    reload++
                                } catch (e: Exception) {
                                    error = e.message ?: "Could not delete."
                                }
                            }
                        },
                        style = BtnStyle.Danger,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 80.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                BackHeader(
                    title = "CQ bank",
                    onBack = onBack,
                    subtitle = "${cqs.size} creative questions"
                )
                AppButton("New", onNew, icon = Icons.Filled.Add, small = true)
            }
        }

        if (loading) item { LoadingBlock("Loading…") }

        error?.let { message ->
            item { ErrorBlock(message, onRetry = { reload++ }) }
        }

        if (!loading && cqs.isEmpty()) {
            item {
                EmptyState(
                    icon = Icons.Filled.Layers,
                    title = "No creative questions yet",
                    body = "Tap New to write the first one.",
                    actionLabel = "Add CQ",
                    onAction = onNew
                )
            }
        }

        items(cqs, key = { it.id }) { cq ->
            AppCard {
                Row(verticalAlignment = Alignment.Top) {
                    Text(
                        cq.stemBn,
                        style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.weight(1f)
                    )
                    StatusTag(cq.reviewStatus)
                }
                Row(
                    Modifier.padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    cq.chapterBn.takeIf { it.isNotBlank() }?.let { Tag(it, TagTone.Violet) }
                    Tag("${cq.subQuestions.size} parts", TagTone.Grey)
                    Tag("${cq.marks} marks", TagTone.Blue)
                }
                Row(
                    Modifier.padding(top = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AppButton(
                        "Edit",
                        { onEdit(cq.id) },
                        icon = Icons.Filled.Edit,
                        style = BtnStyle.Ghost,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
                    AppButton(
                        "Delete",
                        { pendingDelete = cq },
                        icon = Icons.Filled.Delete,
                        style = BtnStyle.Danger,
                        small = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}
