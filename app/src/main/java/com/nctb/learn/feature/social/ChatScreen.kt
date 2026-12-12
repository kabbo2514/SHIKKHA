package com.nctb.learn.feature.social

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.MimeTypeMap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.AttachFile
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Movie
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Send
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.nctb.learn.R
import com.nctb.learn.core.data.ChatMessage
import com.nctb.learn.core.data.FriendRow
import com.nctb.learn.core.permissions.AppPermissions
import com.nctb.learn.ui.components.SkPermissionDialog
import com.nctb.learn.ui.components.initialsOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/** 25 MB keeps one upload inside a single request on a phone connection. */
private const val MAX_UPLOAD_BYTES = 25 * 1024 * 1024

/** Documents the picker offers. Nothing else is read from the phone. */
private val DOCUMENT_TYPES = arrayOf(
    "application/pdf",
    "application/msword",
    "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
    "application/vnd.ms-powerpoint",
    "application/vnd.openxmlformats-officedocument.presentationml.presentation",
    "application/vnd.ms-excel",
    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
    "text/plain"
)

// Chat colours taken from the approved design. The chat keeps the cream and
// dark-green look in both app themes, exactly like the picture.
private val ChatPage = Color(0xFFFBF4DC)
private val ChatHeader = Color(0xFF12513A)
private val ChatInk = Color(0xFF17342A)
private val ChatMuted = Color(0xFF7F8C79)
private val ChatTime = Color(0xFF7E8B7A)
private val BubbleIn = Color(0xFFFFFFFF)
private val BubbleOut = Color(0xFFE6F7B8)
private val BubbleLine = Color(0xFFEDE6CE)
private val ChatTrack = Color(0xFFE9F0DA)
private val TickBlue = Color(0xFF3E7BFA)
private val DocRed = Color(0xFFE8453C)
private val DocBlue = Color(0xFF2F6BFF)

/**
 * One-to-one chat, built to the approved picture: green header, cream page,
 * white and light-green bubbles, voice notes and document cards.
 *
 * Text goes straight to chat_send(). A picked photo, video, document or voice
 * note is uploaded to the chat-media bucket first and the message then stores
 * its public URL. Every failure is shown, never swallowed.
 */
@Composable
fun ChatScreen(
    friend: FriendRow,
    state: SocialUiState,
    onBack: () -> Unit,
    onRefresh: () -> Unit,
    onSendText: (String) -> Unit,
    onSendAttachment: (ByteArray, String, String, String?) -> Unit,
    onSendVoice: (ByteArray, Int) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val recorder = remember { VoiceRecorder(context) }

    var draft by remember(friend.id) { mutableStateOf("") }
    var localError by remember(friend.id) { mutableStateOf<String?>(null) }
    var reading by remember(friend.id) { mutableStateOf(false) }
    var recording by remember(friend.id) { mutableStateOf(false) }
    var elapsed by remember(friend.id) { mutableStateOf(0) }
    var showAttach by remember { mutableStateOf(false) }
    var showMicAsk by remember { mutableStateOf(false) }
    var showMicDenied by remember { mutableStateOf(false) }
    var playingId by remember { mutableStateOf<Long?>(null) }
    val player = remember { mutableStateOf<MediaPlayer?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.cancel()
            player.value?.let { runCatching { it.release() } }
            player.value = null
        }
    }

    LaunchedEffect(recording) {
        while (recording) {
            delay(500)
            elapsed = recorder.seconds()
        }
    }

    // ---- read one picked file, then hand it to the view model ----
    fun readPicked(uri: Uri) {
        localError = null
        reading = true
        scope.launch {
            val picked = withContext(Dispatchers.IO) {
                runCatching {
                    val resolver = context.contentResolver
                    val name = resolver
                        .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                        ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                        ?: uri.lastPathSegment
                        ?: "file"
                    val mime = resolver.getType(uri).orEmpty()
                    val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                        ?: error("empty")
                    Triple(name, mime, bytes)
                }
            }
            reading = false
            picked.onSuccess { (name, mime, bytes) ->
                if (bytes.size > MAX_UPLOAD_BYTES) {
                    localError = context.getString(R.string.chat_file_too_big)
                    return@onSuccess
                }
                val kind = when {
                    mime.startsWith("image/") -> "image"
                    mime.startsWith("video/") -> "video"
                    else -> "file"
                }
                val fromMime = MimeTypeMap.getSingleton()
                    .getExtensionFromMimeType(mime)
                    ?.lowercase()
                    ?.takeIf { it.isNotBlank() }
                val fromName = name.substringAfterLast('.', "")
                    .lowercase()
                    .takeIf { it.length in 1..6 }
                val extension = fromMime ?: fromName ?: "bin"
                val meta = if (kind == "file") "$name|${bytes.size}" else name
                onSendAttachment(bytes, extension, kind, meta)
            }.onFailure {
                localError = context.getString(R.string.chat_file_unreadable)
            }
        }
    }

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> if (uri != null) readPicked(uri) }

    val documentPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri -> if (uri != null) readPicked(uri) }

    fun startRecording() {
        if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)) {
            localError = context.getString(R.string.chat_mic_missing)
            return
        }
        if (recorder.start()) {
            recording = true
            elapsed = 0
            localError = null
        } else {
            localError = context.getString(R.string.chat_record_failed)
        }
    }

    fun finishRecording(send: Boolean) {
        recording = false
        if (!send) {
            recorder.cancel()
            return
        }
        val clip = recorder.stop()
        if (clip == null) {
            localError = context.getString(R.string.chat_record_failed)
        } else {
            onSendVoice(clip.bytes, clip.seconds)
        }
    }

    fun onMicTap() {
        if (recording) {
            finishRecording(true)
            return
        }
        if (AppPermissions.micGranted(context)) {
            startRecording()
        } else {
            showMicAsk = true
        }
    }

    val micLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            startRecording()
        } else {
            val activity = context as? Activity
            val permanent = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(
                activity,
                Manifest.permission.RECORD_AUDIO
            )
            if (permanent) {
                showMicDenied = true
            } else {
                localError = context.getString(R.string.chat_mic_denied_soft)
            }
        }
    }

    // ---- audio playback for voice notes ----
    fun toggleAudio(id: Long, url: String) {
        if (playingId == id) {
            player.value?.let { runCatching { it.release() } }
            player.value = null
            playingId = null
            return
        }
        player.value?.let { runCatching { it.release() } }
        player.value = null
        val mp = MediaPlayer()
        val started = runCatching {
            mp.setDataSource(url)
            mp.setOnPreparedListener {
                it.start()
                playingId = id
            }
            mp.setOnCompletionListener {
                playingId = null
                runCatching { it.release() }
                if (player.value === it) player.value = null
            }
            mp.setOnErrorListener { _, _, _ ->
                playingId = null
                localError = "This voice message cannot play."
                true
            }
            mp.prepareAsync()
        }
        if (started.isFailure) {
            runCatching { mp.release() }
            localError = "This voice message cannot play."
        } else {
            player.value = mp
            playingId = id
        }
    }

    LaunchedEffect(state.thread.size) {
        if (state.thread.isNotEmpty()) listState.animateScrollToItem(state.thread.lastIndex)
    }

    // New messages arrive without tapping Refresh, like a normal messenger.
    LaunchedEffect(friend.id) {
        while (true) {
            delay(4000)
            onRefresh()
        }
    }

    val busy = reading || state.chatSending

    Column(Modifier.fillMaxSize().imePadding().background(ChatPage)) {
        ChatHeader(friend = friend, onBack = onBack)

        val error = localError ?: state.chatError?.let { stringResource(R.string.chat_failed, it) }
        if (error != null) {
            Text(
                error,
                style = MaterialTheme.typography.bodySmall,
                color = ChatInk,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFFFE9DC))
                    .padding(10.dp)
            )
        }

        Box(Modifier.weight(1f).fillMaxWidth().chatDoodles()) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (state.thread.isEmpty()) {
                    item {
                        Text(
                            stringResource(
                                if (state.chatLoading) R.string.chat_loading else R.string.chat_empty_body
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = ChatMuted,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                } else {
                    item { DayChip(state.thread.first().createdAt) }
                }
                items(state.thread, key = { it.id }) { message ->
                    val mine = state.myId != null && message.senderId == state.myId
                    MessageRow(
                        message = message,
                        mine = mine,
                        friend = friend,
                        playing = playingId == message.id,
                        onToggleAudio = {
                            message.mediaUrl?.let { toggleAudio(message.id, it) }
                        },
                        onOpenFile = { url ->
                            val shown = runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                            }
                            if (shown.isFailure) {
                                localError = context.getString(R.string.chat_file_unreadable)
                            }
                        }
                    )
                }
            }
        }

        if (recording) {
            RecordingBar(
                seconds = elapsed,
                onStop = { finishRecording(true) },
                onCancel = { finishRecording(false) }
            )
        } else {
            ChatInputBar(
                draft = draft,
                onDraftChange = { draft = it },
                busy = busy,
                onAttach = { showAttach = true },
                onSend = {
                    val text = draft
                    draft = ""
                    onSendText(text)
                },
                onMic = { onMicTap() }
            )
        }
    }

    if (showAttach) {
        AttachSheet(
            onPhoto = {
                showAttach = false
                photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            onDocument = {
                showAttach = false
                documentPicker.launch(DOCUMENT_TYPES)
            },
            onDismiss = { showAttach = false }
        )
    }

    if (showMicAsk) {
        SkPermissionDialog(
            icon = Icons.Filled.Mic,
            title = stringResource(R.string.chat_mic_title),
            body = stringResource(R.string.chat_mic_body),
            allowLabel = stringResource(R.string.perm_allow),
            notNowLabel = stringResource(R.string.perm_not_now),
            onAllow = {
                showMicAsk = false
                micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            },
            onDismiss = { showMicAsk = false }
        )
    }

    if (showMicDenied) {
        SkPermissionDialog(
            icon = Icons.Filled.MicOff,
            title = stringResource(R.string.chat_mic_denied_title),
            body = stringResource(R.string.chat_mic_denied_body),
            allowLabel = stringResource(R.string.perm_open_settings),
            notNowLabel = stringResource(R.string.perm_not_now),
            onAllow = {
                showMicDenied = false
                AppPermissions.openAppSettings(context)
            },
            onDismiss = { showMicDenied = false }
        )
    }
}

/* ------------------------------- header ------------------------------- */

@Composable
private fun ChatHeader(friend: FriendRow, onBack: () -> Unit) {
    val name = friend.displayName.ifBlank { "@${friend.username}" }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 22.dp, bottomEnd = 22.dp))
            .background(ChatHeader)
            .padding(start = 6.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(CircleShape).clickable { onBack() },
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Filled.ArrowBack, contentDescription = null, tint = Color.White)
        }
        Box(
            Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(Color.White),
            contentAlignment = Alignment.Center
        ) {
            Text(
                initialsOf(name),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                ),
                color = ChatHeader
            )
        }
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                "@${friend.username}",
                style = MaterialTheme.typography.bodySmall,
                color = Color(0xFFCBE7A8)
            )
        }
    }
}

/* ------------------------------- bubbles ------------------------------- */

@Composable
private fun MessageRow(
    message: ChatMessage,
    mine: Boolean,
    friend: FriendRow,
    playing: Boolean,
    onToggleAudio: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start
    ) {
        if (!mine) {
            Box(
                Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(ChatHeader),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    initialsOf(friend.displayName.ifBlank { friend.username }),
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color(0xFFDDF0A8)
                )
            }
            Spacer(Modifier.width(8.dp))
        }

        ChatBubble(
            message = message,
            mine = mine,
            playing = playing,
            onToggleAudio = onToggleAudio,
            onOpenFile = onOpenFile
        )
    }
}

@Composable
private fun ChatBubble(
    message: ChatMessage,
    mine: Boolean,
    playing: Boolean,
    onToggleAudio: () -> Unit,
    onOpenFile: (String) -> Unit
) {
    val kind = message.mediaKind
    val url = message.mediaUrl
    val isAudio = kind == "audio" && url != null
    val isFile = (kind == "file" || kind == "image" || kind == "video") && url != null
    val shape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (mine) 18.dp else 6.dp,
        bottomEnd = if (mine) 6.dp else 18.dp
    )

    Column(
        Modifier
            .fillMaxWidth(0.82f)
            .clip(shape)
            .background(if (isFile) Color.White else if (mine) BubbleOut else BubbleIn)
            .then(
                if (isFile) Modifier.border(1.dp, BubbleLine, shape) else Modifier
            )
    ) {
        when {
            isFile -> FileContent(
                message = message,
                mine = mine,
                onOpen = { url?.let(onOpenFile) }
            )
            else -> Column(Modifier.padding(horizontal = 14.dp, vertical = 9.dp)) {
                if (isAudio) {
                    AudioContent(
                        seconds = message.body?.toIntOrNull() ?: 0,
                        playing = playing,
                        mine = mine,
                        onToggle = onToggleAudio
                    )
                } else if (!message.body.isNullOrBlank()) {
                    Text(
                        message.body,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChatInk
                    )
                }
                MetaRow(
                    createdAt = message.createdAt,
                    mine = mine,
                    modifier = Modifier.align(Alignment.End).padding(top = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun AudioContent(seconds: Int, playing: Boolean, mine: Boolean, onToggle: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(ChatHeader)
                .clickable { onToggle() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (playing) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                contentDescription = stringResource(R.string.chat_audio),
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Canvas(Modifier.width(96.dp).height(26.dp)) {
            val bars = 22
            val step = size.width / bars
            for (i in 0 until bars) {
                val fraction = 0.25f + ((i * 37 + 11) % 13) / 18f
                val barHeight = size.height * fraction.coerceIn(0.25f, 0.95f)
                drawRoundRect(
                    color = ChatHeader.copy(alpha = if (playing) 0.95f else 0.55f),
                    topLeft = Offset(i * step, (size.height - barHeight) / 2f),
                    size = Size(step * 0.5f, barHeight),
                    cornerRadius = CornerRadius(step * 0.25f)
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(
            formatDuration(seconds),
            style = MaterialTheme.typography.bodySmall,
            color = ChatTime
        )
    }
}

@Composable
private fun FileContent(message: ChatMessage, mine: Boolean, onOpen: () -> Unit) {
    val (name, bytes) = splitFileMeta(message.body, message.mediaKind)
    val kind = message.mediaKind
    val isPdf = name.endsWith(".pdf", ignoreCase = true)
    val tile = when {
        isPdf -> DocRed
        kind == "image" -> DocBlue
        kind == "video" -> DocBlue
        else -> DocBlue
    }
    val label = when {
        isPdf -> "PDF"
        kind == "image" -> "IMG"
        kind == "video" -> "VID"
        else -> "DOC"
    }
    Row(
        Modifier.fillMaxWidth().padding(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(9.dp)).background(tile),
            contentAlignment = Alignment.Center
        ) {
            if (isPdf) {
                Text(
                    "PDF",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = Color.White
                )
            } else {
                Icon(
                    when (kind) {
                        "image" -> Icons.Filled.Image
                        "video" -> Icons.Filled.Movie
                        else -> Icons.Filled.Description
                    },
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Column(Modifier.padding(start = 10.dp).weight(1f)) {
            Text(
                name,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp
                ),
                color = ChatInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (bytes > 0) {
                    Text(formatBytes(bytes), style = MaterialTheme.typography.bodySmall, color = ChatTime)
                    Text("  ·  ", style = MaterialTheme.typography.bodySmall, color = ChatTime)
                }
                Text(timeLabel(message.createdAt), style = MaterialTheme.typography.bodySmall, color = ChatTime)
                if (mine) {
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Filled.DoneAll, null, Modifier.size(13.dp), tint = TickBlue)
                }
            }
        }
        Box(
            Modifier
                .size(30.dp)
                .clip(CircleShape)
                .border(1.5.dp, ChatHeader, CircleShape)
                .clickable { onOpen() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.ArrowDownward,
                contentDescription = stringResource(R.string.chat_download),
                tint = ChatHeader,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MetaRow(createdAt: String?, mine: Boolean, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(timeLabel(createdAt), style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp), color = ChatTime)
        if (mine) {
            Spacer(Modifier.width(4.dp))
            Icon(Icons.Filled.DoneAll, null, Modifier.size(13.dp), tint = TickBlue)
        }
    }
}

@Composable
private fun DayChip(createdAt: String?) {
    val date = parseIso(createdAt) ?: Date()
    val day = SimpleDateFormat("d MMMM", Locale.getDefault()).format(date)
    val today = isToday(date)
    Text(
        if (today) stringResource(R.string.chat_today, day) else day,
        style = MaterialTheme.typography.bodySmall,
        color = ChatMuted,
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(ChatTrack)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    )
}

/* ------------------------------- input ------------------------------- */

@Composable
private fun ChatInputBar(
    draft: String,
    onDraftChange: (String) -> Unit,
    busy: Boolean,
    onAttach: () -> Unit,
    onSend: () -> Unit,
    onMic: () -> Unit
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(Color.White)
                .border(1.dp, BubbleLine, RoundedCornerShape(26.dp))
                .padding(start = 12.dp, end = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !busy) { onAttach() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Filled.AttachFile,
                    contentDescription = stringResource(R.string.chat_attach),
                    tint = ChatHeader,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(Modifier.weight(1f)) {
                if (draft.isEmpty()) {
                    Text(
                        stringResource(R.string.chat_placeholder),
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp),
                        color = Color(0xFF97A28F),
                        maxLines = 1
                    )
                }
                BasicTextField(
                    value = draft,
                    onValueChange = onDraftChange,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = ChatInk, fontSize = 15.sp),
                    singleLine = true,
                    cursorBrush = SolidColor(ChatHeader),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (busy) {
                Text(
                    stringResource(R.string.chat_sending),
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.sp),
                    color = ChatMuted
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(ChatHeader)
                .clickable(enabled = !busy) { if (draft.isNotBlank()) onSend() else onMic() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (draft.isNotBlank()) Icons.Filled.Send else Icons.Filled.Mic,
                contentDescription = stringResource(
                    if (draft.isNotBlank()) R.string.chat_send else R.string.chat_audio
                ),
                tint = Color(0xFFE8F7C7),
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

@Composable
private fun RecordingBar(seconds: Int, onStop: () -> Unit, onCancel: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
            .height(52.dp)
            .clip(RoundedCornerShape(26.dp))
            .background(Color.White)
            .border(1.dp, BubbleLine, RoundedCornerShape(26.dp))
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(10.dp).clip(CircleShape).background(DocRed))
        Spacer(Modifier.width(10.dp))
        Text(
            stringResource(R.string.chat_recording) + "  " + formatDuration(seconds),
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = ChatInk
        )
        Spacer(Modifier.weight(1f))
        Box(
            Modifier.size(32.dp).clip(CircleShape).clickable { onCancel() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Close,
                contentDescription = stringResource(R.string.chat_cancel_recording),
                tint = ChatMuted,
                modifier = Modifier.size(19.dp)
            )
        }
        Spacer(Modifier.width(6.dp))
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(ChatHeader).clickable { onStop() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Filled.Check,
                contentDescription = stringResource(R.string.chat_stop),
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun AttachSheet(onPhoto: () -> Unit, onDocument: () -> Unit, onDismiss: () -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(ChatPage)
                .padding(18.dp)
        ) {
            Text(
                stringResource(R.string.chat_attach_title),
                style = MaterialTheme.typography.headlineSmall,
                color = ChatInk
            )
            AttachRow(
                icon = Icons.Filled.Image,
                title = stringResource(R.string.chat_attach_photo),
                note = stringResource(R.string.chat_attach_photo_note),
                onClick = onPhoto
            )
            AttachRow(
                icon = Icons.Filled.Description,
                title = stringResource(R.string.chat_attach_doc),
                note = stringResource(R.string.chat_attach_doc_note),
                onClick = onDocument
            )
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .height(46.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White)
                    .border(1.dp, BubbleLine, RoundedCornerShape(14.dp))
                    .clickable { onDismiss() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.common_cancel),
                    style = MaterialTheme.typography.labelLarge,
                    color = ChatInk
                )
            }
        }
    }
}

@Composable
private fun AttachRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    note: String,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Color.White)
            .clickable { onClick() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(38.dp).clip(RoundedCornerShape(11.dp)).background(ChatTrack),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, null, Modifier.size(19.dp), tint = ChatHeader)
        }
        Column(Modifier.padding(start = 12.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = ChatInk
            )
            Text(note, style = MaterialTheme.typography.bodySmall, color = ChatMuted)
        }
    }
}

/* ------------------------------- helpers ------------------------------- */

/** Very light school doodles behind the messages, like the design. */
private fun Modifier.chatDoodles(): Modifier = drawBehind {
    val gap = size.width / 3.2f
    var row = 0
    var y = gap * 0.7f
    while (y < size.height) {
        var x = if (row % 2 == 0) gap * 0.4f else gap
        while (x < size.width) {
            drawCircle(Color(0x145C7A52), radius = 10f, center = Offset(x, y))
            drawRect(
                Color(0x0F5C7A52),
                topLeft = Offset(x + 26f, y + 14f),
                size = Size(18f, 13f)
            )
            x += gap
        }
        row++
        y += gap
    }
}

private fun splitFileMeta(body: String?, kind: String?): Pair<String, Long> {
    // Older video or photo messages have no name in the body, so fall back to
    // the media kind instead of showing a bare "File".
    val fallback = when (kind) {
        "video" -> "Video"
        "image" -> "Photo"
        else -> "File"
    }
    val raw = body?.trim().orEmpty()
    if (raw.isEmpty()) return fallback to 0L
    val name = raw.substringBefore('|')
    val bytes = raw.substringAfter('|', "").toLongOrNull() ?: 0L
    return name.ifBlank { fallback } to bytes
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> String.format(Locale.US, "%.1f MB", bytes / 1024.0 / 1024.0)
    bytes >= 1024L -> "${bytes / 1024L} KB"
    else -> "$bytes B"
}

private fun formatDuration(seconds: Int): String {
    val safe = seconds.coerceAtLeast(0)
    return String.format(Locale.US, "%d:%02d", safe / 60, safe % 60)
}

private fun parseIso(value: String?): Date? {
    if (value.isNullOrBlank()) return null
    val patterns = listOf(
        "yyyy-MM-dd'T'HH:mm:ss.SSSSSSXXX",
        "yyyy-MM-dd'T'HH:mm:ss.SSSXXX",
        "yyyy-MM-dd'T'HH:mm:ssXXX",
        "yyyy-MM-dd'T'HH:mm:ss"
    )
    for (pattern in patterns) {
        val parsed = runCatching {
            SimpleDateFormat(pattern, Locale.US).parse(value)
        }.getOrNull()
        if (parsed != null) return parsed
    }
    return null
}

private fun timeLabel(value: String?): String {
    val date = parseIso(value) ?: return ""
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(date)
}

private fun isToday(date: Date): Boolean {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { time = date }
    return now.get(Calendar.YEAR) == then.get(Calendar.YEAR) &&
        now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
}
