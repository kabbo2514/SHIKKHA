package com.nctb.learn.feature.social

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nctb.learn.R
import com.nctb.learn.core.data.LeaderRow
import com.nctb.learn.core.data.Profile
import com.nctb.learn.core.i18n.LocalAppLanguage
import com.nctb.learn.core.i18n.forLanguage
import com.nctb.learn.ui.components.SkAvatar
import com.nctb.learn.ui.components.SkCard
import com.nctb.learn.ui.components.SkEyebrow
import com.nctb.learn.ui.components.SkField
import com.nctb.learn.ui.components.SkPill
import com.nctb.learn.ui.components.PillTone
import com.nctb.learn.ui.components.SkRankRow
import com.nctb.learn.ui.components.SkSeg
import com.nctb.learn.ui.components.initialsOf
import com.nctb.learn.ui.theme.Lime
import com.nctb.learn.ui.theme.tones

/**
 * Social tab, exactly as the demo splits it: Ranks | Friends | Chats.
 *
 * Ranks is live (server leaderboard). Friends and Chats show real empty states
 * until their phases land, instead of pretending to have data.
 */
@Composable
fun SocialScreen(
    profile: Profile?,
    viewModel: SocialViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val language = LocalAppLanguage.current

    // A chat takes over the whole tab; back returns to the friend list.
    val chattingWith = state.chatWith
    if (chattingWith != null) {
        ChatScreen(
            friend = chattingWith,
            state = state,
            onBack = viewModel::closeChat,
            onRefresh = viewModel::refreshThread,
            onSendText = viewModel::sendText,
            onSendAttachment = viewModel::sendAttachment,
            onSendVoice = viewModel::sendVoice
        )
        return
    }

    val segments = listOf(
        stringResource(R.string.seg_ranks),
        stringResource(R.string.seg_friends),
        stringResource(R.string.seg_chats)
    )
    val current = when (state.segment) {
        SocialSegment.Ranks -> segments[0]
        SocialSegment.Friends -> segments[1]
        SocialSegment.Chats -> segments[2]
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 18.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            SkEyebrow(stringResource(R.string.social_eyebrow))
            Text(
                stringResource(R.string.social_title),
                style = MaterialTheme.typography.headlineLarge,
                color = tones.ink,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        item {
            SkSeg(segments, current) { picked ->
                viewModel.selectSegment(
                    when (picked) {
                        segments[1] -> SocialSegment.Friends
                        segments[2] -> SocialSegment.Chats
                        else -> SocialSegment.Ranks
                    }
                )
            }
        }

        when (state.segment) {
            SocialSegment.Ranks -> ranksItems(state, profile, language, viewModel)
            SocialSegment.Friends -> friendsItems(state, viewModel)
            SocialSegment.Chats -> chatsItems(state, viewModel)
        }

        item {
            Text(
                stringResource(R.string.social_privacy_note),
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                modifier = Modifier.padding(top = 4.dp)
            )
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.chatsItems(
    state: SocialUiState,
    viewModel: SocialViewModel
) {
    // Three different situations used to render as the same "No chats yet"
    // card: still loading, the friends call failed (missing friends.sql), and
    // genuinely no friends. Only the last one is an empty state.
    if (!state.friendsLoaded) {
        item {
            Text(
                stringResource(R.string.chat_loading),
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted
            )
        }
        return
    }

    state.friendsErrorText?.let { message ->
        item {
            Column {
                Text(
                    stringResource(R.string.chats_failed) + "\n" + message,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
                Box(Modifier.padding(top = 8.dp)) {
                    TappablePill(stringResource(R.string.friends_retry), PillTone.Soft) {
                        viewModel.loadFriends()
                    }
                }
            }
        }
    }

    if (state.friends.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Filled.Forum,
                title = stringResource(R.string.chats_empty_title),
                body = stringResource(R.string.chats_empty_body),
                showComingSoon = false
            )
        }
        return
    }

    item { SectionTitle(stringResource(R.string.chats_pick)) }
    item {
        SkCard {
            state.friends.forEachIndexed { index, row ->
                if (index > 0) Spacer(Modifier.height(10.dp))
                PersonRow(
                    name = row.displayName.ifBlank { "@${row.username}" },
                    subtitle = "@${row.username}",
                    actionLabel = stringResource(R.string.chat_open),
                    actionTone = PillTone.Lime,
                    onAction = { viewModel.openChat(row) }
                )
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.friendsItems(
    state: SocialUiState,
    viewModel: SocialViewModel
) {
    val enough = state.query.trim().length >= 2

    item {
        Column {
            SkField(
                value = state.query,
                onValueChange = viewModel::onQueryChange,
                placeholder = stringResource(R.string.friends_search_placeholder)
            )
            val hint = when {
                !enough -> stringResource(R.string.friends_search_hint)
                state.searching -> stringResource(R.string.friends_searching)
                state.results.isEmpty() -> stringResource(R.string.friends_search_empty)
                else -> null
            }
            if (hint != null) {
                Text(
                    hint,
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted,
                    modifier = Modifier.padding(top = 8.dp, start = 4.dp)
                )
            }
        }
    }

    if (state.friendsNotice != null) {
        item {
            val notice = when (state.friendsNotice) {
                "sent" -> stringResource(R.string.friends_notice_sent)
                "accepted" -> stringResource(R.string.friends_notice_accepted)
                "already_friends" -> stringResource(R.string.friends_notice_already_friends)
                "already_sent" -> stringResource(R.string.friends_notice_already_sent)
                else -> null
            }
            if (notice != null) SkPill(notice, PillTone.Lime)
        }
    }
    if (state.friendsError) {
        item {
            Column {
                Text(
                    stringResource(R.string.friends_failed) +
                        (state.friendsErrorText?.let { "\n$it" } ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
                Box(Modifier.padding(top = 8.dp)) {
                    TappablePill(stringResource(R.string.friends_retry), PillTone.Soft) {
                        viewModel.loadFriends()
                    }
                }
            }
        }
    }

    if (enough && state.results.isNotEmpty()) {
        item {
            SkCard {
                state.results.forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    val subtitle = "@${row.username} · " +
                        stringResource(R.string.friends_class, row.classLevel)
                    when (row.relationship) {
                        "friends" -> PersonRow(
                            name = row.displayName,
                            subtitle = subtitle,
                            actionLabel = stringResource(R.string.friends_is_friend),
                            onAction = null
                        )
                        "request_sent" -> PersonRow(
                            name = row.displayName,
                            subtitle = subtitle,
                            actionLabel = stringResource(R.string.friends_requested),
                            onAction = null
                        )
                        "request_received" -> PersonRow(
                            name = row.displayName,
                            subtitle = subtitle,
                            actionLabel = stringResource(R.string.friends_accept),
                            actionTone = PillTone.Lime,
                            onAction = { viewModel.sendRequest(row.username) }
                        )
                        else -> PersonRow(
                            name = row.displayName,
                            subtitle = subtitle,
                            actionLabel = stringResource(R.string.friends_add),
                            actionTone = PillTone.Lime,
                            onAction = { viewModel.sendRequest(row.username) }
                        )
                    }
                }
            }
        }
    }

    if (state.incoming.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.friends_requests)) }
        item {
            SkCard {
                state.incoming.forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    PersonRow(
                        name = row.displayName,
                        subtitle = "@${row.username} · " +
                            stringResource(R.string.friends_class, row.classLevel),
                        actionLabel = stringResource(R.string.friends_accept),
                        actionTone = PillTone.Lime,
                        onAction = { viewModel.accept(row.id) },
                        secondLabel = stringResource(R.string.friends_decline),
                        onSecond = { viewModel.decline(row.id) }
                    )
                }
            }
        }
    }

    if (state.outgoing.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.friends_pending)) }
        item {
            SkCard {
                state.outgoing.forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    PersonRow(
                        name = row.displayName,
                        subtitle = "@${row.username} · " +
                            stringResource(R.string.friends_class, row.classLevel),
                        actionLabel = stringResource(R.string.friends_cancel),
                        onAction = { viewModel.cancel(row.id) }
                    )
                }
            }
        }
    }

    item { SectionTitle(stringResource(R.string.friends_your_friends)) }

    if (state.friendsLoaded && state.friends.isEmpty()) {
        item {
            EmptyStateCard(
                icon = Icons.Filled.GroupAdd,
                title = stringResource(R.string.friends_empty_title),
                body = stringResource(R.string.friends_empty_body),
                showComingSoon = false
            )
        }
    } else if (state.friends.isNotEmpty()) {
        item {
            SkCard {
                state.friends.forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    PersonRow(
                        name = row.displayName,
                        subtitle = "@${row.username} · " +
                            stringResource(R.string.friends_class, row.classLevel),
                        actionLabel = stringResource(R.string.friends_block),
                        onAction = { viewModel.block(row.id) }
                    )
                }
            }
        }
    }

    if (state.blocked.isNotEmpty()) {
        item { SectionTitle(stringResource(R.string.friends_blocked)) }
        item {
            SkCard {
                state.blocked.forEachIndexed { index, row ->
                    if (index > 0) Spacer(Modifier.height(12.dp))
                    PersonRow(
                        name = row.displayName,
                        subtitle = "@${row.username}",
                        actionLabel = stringResource(R.string.friends_unblock),
                        onAction = { viewModel.unblock(row.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = tones.ink,
        modifier = Modifier.padding(top = 6.dp)
    )
}

@Composable
private fun PersonRow(
    name: String,
    subtitle: String,
    actionLabel: String? = null,
    actionTone: PillTone = PillTone.Soft,
    onAction: (() -> Unit)? = null,
    secondLabel: String? = null,
    onSecond: (() -> Unit)? = null
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        SkAvatar(initialsOf(name), size = 40.dp)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleMedium,
                color = tones.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = tones.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (secondLabel != null) {
            TappablePill(secondLabel, PillTone.Soft, onSecond)
            Spacer(Modifier.size(6.dp))
        }
        if (actionLabel != null) {
            TappablePill(actionLabel, actionTone, onAction)
        }
    }
}

@Composable
private fun TappablePill(label: String, tone: PillTone, onClick: (() -> Unit)?) {
    SkPill(
        label,
        tone,
        modifier = if (onClick == null) {
            Modifier
        } else {
            Modifier.clip(RoundedCornerShape(999.dp)).clickable { onClick() }
        }
    )
}

private fun androidx.compose.foundation.lazy.LazyListScope.ranksItems(
    state: SocialUiState,
    profile: Profile?,
    language: String,
    viewModel: SocialViewModel
) {
    item {
        val labels = listOf(
            stringResourceForRanks(R.string.ranks_today),
            stringResourceForRanks(R.string.ranks_week),
            stringResourceForRanks(R.string.ranks_all)
        )
        val selected = when (state.period) {
            "today" -> labels[0]
            "all" -> labels[2]
            else -> labels[1]
        }
        SkSeg(labels, selected) { picked ->
            viewModel.selectPeriod(
                when (picked) {
                    labels[0] -> "today"
                    labels[2] -> "all"
                    else -> "week"
                }
            )
        }
    }

    if (state.rows.size >= 3) {
        item {
            Row(
                Modifier.fillMaxWidth().padding(top = 12.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Podium(state.rows[1], 2, 70.dp, language, Modifier.weight(1f))
                Podium(state.rows[0], 1, 96.dp, language, Modifier.weight(1.1f))
                Podium(state.rows[2], 3, 54.dp, language, Modifier.weight(1f))
            }
        }
    }

    item {
        SkCard {
            when {
                state.loading -> Text(
                    stringResourceForRanks(R.string.ranks_loading),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
                // Never hide a broken call: the server's own text is the fix list.
                state.error != null -> Text(
                    stringResourceForRanks(R.string.ranks_failed) + "\n" + (state.error ?: ""),
                    style = MaterialTheme.typography.bodySmall,
                    color = tones.muted
                )
                state.rows.isEmpty() -> Text(
                    stringResourceForRanks(R.string.ranks_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = tones.muted
                )
            }
            val me = profile?.displayName ?: ""
            // With fewer than three students there is no podium, so list
            // everyone. Before, one or two rows rendered an empty card.
            val listed = if (state.rows.size >= 3) state.rows.drop(3) else state.rows
            listed.forEach { row ->
                SkRankRow(
                    rank = "${row.rank}".forLanguage(language),
                    initials = initialsOf(row.displayName),
                    name = row.displayName,
                    xp = "${row.xp.forLanguage(language)} XP",
                    me = row.displayName == me
                )
            }
        }
    }
}

@Composable
private fun stringResourceForRanks(id: Int): String = stringResource(id)

@Composable
private fun EmptyStateCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String,
    showComingSoon: Boolean = true
) {
    SkCard(padding = 20.dp) {
        Box(
            Modifier
                .size(46.dp)
                .clip(RoundedCornerShape(15.dp))
                .background(tones.soft),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(22.dp), tint = tones.ink)
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineSmall,
            color = tones.ink,
            modifier = Modifier.padding(top = 14.dp)
        )
        Text(
            body,
            style = MaterialTheme.typography.bodyMedium,
            color = tones.muted,
            modifier = Modifier.padding(top = 6.dp)
        )
        if (showComingSoon) {
            SkPill(
                stringResource(R.string.common_soon),
                PillTone.Soft,
                modifier = Modifier.padding(top = 14.dp)
            )
        }
    }
}

@Composable
private fun Podium(
    row: LeaderRow,
    rank: Int,
    height: androidx.compose.ui.unit.Dp,
    language: String,
    modifier: Modifier = Modifier
) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        SkAvatar(initialsOf(row.displayName), size = 46.dp)
        Text(
            row.displayName.split(" ").firstOrNull() ?: row.displayName,
            style = MaterialTheme.typography.bodySmall,
            color = tones.ink,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            "${row.xp.forLanguage(language)} XP",
            style = MaterialTheme.typography.bodySmall,
            color = tones.muted
        )
        Box(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp)
                .height(height)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = 6.dp,
                        bottomEnd = 6.dp
                    )
                )
                .background(if (rank == 1) tones.green else tones.soft),
            contentAlignment = Alignment.Center
        ) {
            Text(
                "$rank".forLanguage(language),
                style = MaterialTheme.typography.headlineMedium.copy(fontSize = 22.sp),
                color = if (rank == 1) Lime else tones.ink
            )
        }
    }
}
