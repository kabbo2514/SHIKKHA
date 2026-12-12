package com.nctb.learn.feature.notifications

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nctb.learn.R
import com.nctb.learn.core.data.NotificationItem
import com.nctb.learn.core.i18n.LocalAppLanguage
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkBackHeader
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.SkButton
import com.nctb.learn.ui.components.SkButtonKind
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones
import kotlinx.serialization.json.jsonPrimitive

/**
 * The in-app notification inbox.
 *
 * Notifications are rows in the notifications table, written only by server
 * functions. The title comes from the payload when the server supplies one and
 * otherwise falls back to a readable version of the event kind.
 */
@Composable
fun NotificationsScreen(
    onBack: () -> Unit,
    onOpenLink: (String) -> Unit,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SkBackHeader(stringResource(R.string.notif_title), onBack)
        }

        if (state.unread > 0) {
            item {
                SkButton(
                    stringResource(R.string.notif_mark_all),
                    kind = SkButtonKind.Outline,
                    onClick = { viewModel.markAllRead() }
                )
            }
        }

        if (state.items.isEmpty() && !state.loading) {
            item {
                SkCard(padding = 20.dp) {
                    Box(
                        Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(tones.soft),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Filled.NotificationsNone,
                            null,
                            Modifier.size(22.dp),
                            tint = tones.ink
                        )
                    }
                    Text(
                        stringResource(R.string.notif_empty_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = tones.ink,
                        modifier = Modifier.padding(top = 14.dp)
                    )
                    Text(
                        stringResource(R.string.notif_empty_body),
                        style = MaterialTheme.typography.bodyMedium,
                        color = tones.muted,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }

        items(state.items) { item ->
            NotificationRow(
                item = item,
                onOpen = {
                    if (item.isUnread) viewModel.markRead(item.id)
                    item.deepLink?.let(onOpenLink)
                }
            )
        }
    }

    // Language is read so Bangla dates/numbers re-render on switch.
    @Suppress("UNUSED_EXPRESSION")
    language
}

@Composable
private fun NotificationRow(item: NotificationItem, onOpen: () -> Unit) {
    val title = item.payload["title"]?.jsonPrimitive?.contentOrNullSafe()
        ?: if (item.kind.isNotEmpty()) item.kind.replace('_', ' ').replaceFirstChar { it.uppercase() } else "Notice"
    val body = item.payload["body"]?.jsonPrimitive?.contentOrNullSafe()

    SkCard(
        padding = 14.dp,
        onClick = onOpen
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(if (item.isUnread) Lime else tones.line)
            )
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = tones.ink,
                modifier = Modifier.padding(start = 10.dp).weight(1f)
            )
            if (item.isUnread) {
                SkPill(stringResource(R.string.notif_unread), PillTone.Lime)
            }
        }
        if (!body.isNullOrBlank()) {
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                modifier = Modifier.padding(start = 19.dp, top = 4.dp)
            )
        }
        item.createdAt?.let { stamp ->
            Text(
                stamp.take(16).replace('T', ' '),
                style = MaterialTheme.typography.bodySmall,
                color = tones.faint,
                modifier = Modifier.padding(start = 19.dp, top = 6.dp)
            )
        }
    }
}

/** Payload values are untrusted text; never let a bad value crash the list. */
private fun kotlinx.serialization.json.JsonPrimitive.contentOrNullSafe(): String? =
    runCatching { content }.getOrNull()
